"""Real-time streaming Voice Conversion module for low-latency audio (~200-300 ms).

Note on Transparency & Safety:
    This module performs acoustic preset voice modulation using pre-loaded speaker
    characteristic embeddings (formant, pitch, and spectral envelope transforms).
    It does NOT clone real individuals' voices or make biometric impersonation claims.
"""

from __future__ import annotations

import array
from collections import deque
from dataclasses import dataclass, field
import json
import logging
import math
import threading
import time
from typing import Callable, Deque, Dict, List, Optional, Sequence, Tuple


SAMPLE_RATE_HZ: int = 16000
DEFAULT_CHUNK_MS: int = 160
DEFAULT_OVERLAP_MS: int = 20
DEFAULT_MAX_BUFFER_CHUNKS: int = 4


class StructuredLogFormatter(logging.Formatter):
    """Formats log records as single-line structured JSON payloads."""

    def format(self, record: logging.LogRecord) -> str:
        payload: Dict[str, object] = {
            "timestamp": round(record.created, 3),
            "level": record.levelname,
            "logger": record.name,
            "message": record.getMessage(),
        }
        extra_fields = getattr(record, "structured_fields", None)
        if isinstance(extra_fields, dict):
            payload.update(extra_fields)
        return json.dumps(payload, sort_keys=True)


def create_structured_logger(name: str = "voice_changer.realtime_converter") -> logging.Logger:
    """Returns a configured logger emitting structured JSON log lines."""
    logger = logging.getLogger(name)
    if not logger.handlers:
        handler = logging.StreamHandler()
        handler.setFormatter(StructuredLogFormatter())
        logger.addHandler(handler)
        logger.setLevel(logging.INFO)
        logger.propagate = False
    return logger


def _log_event(
    logger: logging.Logger,
    level: int,
    message: str,
    **fields: object,
) -> None:
    logger.log(level, message, extra={"structured_fields": fields})


@dataclass(frozen=True)
class SpeakerEmbeddingPreset:
    """Pre-loaded acoustic speaker embedding descriptor (no identity cloning)."""

    preset_id: str
    display_name: str
    pitch_ratio: float
    formant_shift: float
    brightness: float
    embedding_vector: Tuple[float, ...]


DEFAULT_SPEAKER_PRESETS: Dict[str, SpeakerEmbeddingPreset] = {
    "neutral_clean": SpeakerEmbeddingPreset(
        preset_id="neutral_clean",
        display_name="Neutral Studio",
        pitch_ratio=1.00,
        formant_shift=1.00,
        brightness=0.00,
        embedding_vector=(0.0, 0.0, 0.0, 1.0),
    ),
    "warm_baritone": SpeakerEmbeddingPreset(
        preset_id="warm_baritone",
        display_name="Warm Baritone",
        pitch_ratio=0.82,
        formant_shift=0.88,
        brightness=-0.12,
        embedding_vector=(-0.45, -0.30, 0.25, 0.85),
    ),
    "crisp_alto": SpeakerEmbeddingPreset(
        preset_id="crisp_alto",
        display_name="Crisp Alto",
        pitch_ratio=1.22,
        formant_shift=1.12,
        brightness=0.18,
        embedding_vector=(0.40, 0.32, 0.15, 0.90),
    ),
    "deep_broadcast": SpeakerEmbeddingPreset(
        preset_id="deep_broadcast",
        display_name="Deep Broadcast",
        pitch_ratio=0.72,
        formant_shift=0.80,
        brightness=-0.20,
        embedding_vector=(-0.70, -0.50, 0.35, 0.78),
    ),
    "bright_tenor": SpeakerEmbeddingPreset(
        preset_id="bright_tenor",
        display_name="Bright Tenor",
        pitch_ratio=1.14,
        formant_shift=1.06,
        brightness=0.22,
        embedding_vector=(0.28, 0.22, 0.30, 0.92),
    ),
}


@dataclass
class StreamingCacheState:
    """Holds recurrent / stateful conversion caches across consecutive chunks."""

    step_index: int = 0
    phase_accumulator: float = 0.0
    prev_sample: float = 0.0
    overlap_tail: List[float] = field(default_factory=list)
    active_preset_id: str = "neutral_clean"
    base_model_load_count: int = 1
    preset_switch_count: int = 0

    def reset_audio_state(self) -> None:
        """Resets temporal audio buffers while keeping the base model loaded."""
        self.step_index = 0
        self.phase_accumulator = 0.0
        self.prev_sample = 0.0
        self.overlap_tail.clear()


@dataclass
class LatencyMetrics:
    """Tracks real-time chunk processing latency and buffer drop statistics."""

    last_inference_ms: float = 0.0
    avg_inference_ms: float = 0.0
    max_inference_ms: float = 0.0
    ring_buffer_latency_ms: float = 0.0
    estimated_e2e_latency_ms: float = 0.0
    chunks_processed: int = 0
    vad_skipped_chunks: int = 0
    dropped_chunks: int = 0
    dropped_frames: int = 0
    _recent_ms: Deque[float] = field(default_factory=lambda: deque(maxlen=32))

    def record_inference(self, duration_ms: float, chunk_ms: int, overlap_ms: int) -> None:
        self.last_inference_ms = round(duration_ms, 3)
        self._recent_ms.append(duration_ms)
        self.avg_inference_ms = round(sum(self._recent_ms) / len(self._recent_ms), 3)
        self.max_inference_ms = round(max(self.max_inference_ms, duration_ms), 3)
        self.ring_buffer_latency_ms = float(chunk_ms + overlap_ms)
        self.estimated_e2e_latency_ms = round(self.ring_buffer_latency_ms + duration_ms, 3)
        self.chunks_processed += 1


class Float32RingBuffer:
    """Fixed-capacity float32 PCM ring buffer with overrun drop protection."""

    def __init__(self, capacity_samples: int) -> None:
        if capacity_samples <= 0:
            raise ValueError("capacity_samples must be positive")
        self._capacity: int = capacity_samples
        self._buffer: array.array = array.array("f", [0.0]) * capacity_samples
        self._write_pos: int = 0
        self._read_pos: int = 0
        self._size: int = 0

    @property
    def capacity(self) -> int:
        return self._capacity

    @property
    def size(self) -> int:
        return self._size

    def clear(self) -> None:
        self._write_pos = 0
        self._read_pos = 0
        self._size = 0

    def push(self, frames: Sequence[float]) -> int:
        """Appends normalized float32 samples; drops oldest samples if full.

        Returns:
            Number of dropped frames due to buffer overflow.
        """
        dropped = 0
        for sample in frames:
            clamped = max(-1.0, min(1.0, float(sample)))
            if self._size == self._capacity:
                # Overwrite oldest sample (real-time drop protection)
                self._read_pos = (self._read_pos + 1) % self._capacity
                self._size -= 1
                dropped += 1
            self._buffer[self._write_pos] = clamped
            self._write_pos = (self._write_pos + 1) % self._capacity
            self._size += 1
        return dropped

    def pop_chunk(self, num_samples: int) -> Optional[List[float]]:
        """Pops `num_samples` if available, else returns None."""
        if num_samples <= 0 or self._size < num_samples:
            return None
        out: List[float] = [0.0] * num_samples
        for i in range(num_samples):
            out[i] = self._buffer[self._read_pos]
            self._read_pos = (self._read_pos + 1) % self._capacity
        self._size -= num_samples
        return out


def default_energy_vad(
    pcm_chunk: Sequence[float],
    sample_rate: int = SAMPLE_RATE_HZ,
    rms_threshold: float = 0.012,
) -> bool:
    """Default lightweight RMS energy Voice Activity Detector hook."""
    if not pcm_chunk:
        return False
    _ = sample_rate  # Reserved for frame-duration-aware extensions
    energy_sum = 0.0
    for sample in pcm_chunk:
        energy_sum += sample * sample
    rms = math.sqrt(energy_sum / len(pcm_chunk))
    return rms >= rms_threshold


class BaseConversionModel:
    """Base acoustic voice conversion kernel (loaded once; presets switch without reload)."""

    def __init__(self, sample_rate: int = SAMPLE_RATE_HZ) -> None:
        self.sample_rate = sample_rate
        self.is_loaded = True
        self.model_id = "cyberguard-vc-dsp-v1"

    def convert_chunk(
        self,
        chunk: Sequence[float],
        embedding: SpeakerEmbeddingPreset,
        cache: StreamingCacheState,
    ) -> List[float]:
        """Transforms a chunk conditioned on the selected speaker embedding."""
        n = len(chunk)
        if n == 0:
            return []

        pitch = max(0.5, min(2.0, embedding.pitch_ratio))
        brightness = embedding.brightness
        out: List[float] = [0.0] * n
        prev = cache.prev_sample

        # Resample-free phase-modulated formant & pitch approximation keeping chunk size fixed
        for i in range(n):
            src_pos = (i * pitch) % n
            idx0 = int(src_pos)
            idx1 = (idx0 + 1) % n
            frac = src_pos - idx0
            interpolated = chunk[idx0] * (1.0 - frac) + chunk[idx1] * frac

            # Mild spectral tilt controlled by preset brightness embedding
            high_passed = interpolated - prev
            shaped = interpolated + (brightness * 0.25 * high_passed)
            prev = interpolated

            # Gentle soft-clipping guard in [-1.0, 1.0]
            out[i] = max(-1.0, min(1.0, math.tanh(shaped)))

        cache.prev_sample = prev
        cache.step_index += 1
        return out


VadHook = Callable[[Sequence[float], int], bool]


class RealtimeVoiceConverter:
    """Low-latency (~200-300 ms) streaming Voice Conversion engine.

    Features:
        - Normalized float32 PCM input (`[-1.0, 1.0]`) at 16000 Hz.
        - Configurable `chunk_ms` ring buffer (default 160 ms) + Hann overlap crossfading.
        - Hot-swappable pre-loaded speaker embeddings (`preset_id`) with zero model reload.
        - Pluggable VAD hook to bypass inference on silence frames.
        - Buffer drop protection when processing lags behind real-time cadence.
        - Explicit, safe `is_enabled` flag (clean passthrough when disabled).
    """

    def __init__(
        self,
        sample_rate: int = SAMPLE_RATE_HZ,
        chunk_ms: int = DEFAULT_CHUNK_MS,
        overlap_ms: int = DEFAULT_OVERLAP_MS,
        max_buffer_chunks: int = DEFAULT_MAX_BUFFER_CHUNKS,
        presets: Optional[Dict[str, SpeakerEmbeddingPreset]] = None,
        initial_preset_id: str = "neutral_clean",
        is_enabled: bool = False,
        vad_hook: Optional[VadHook] = None,
        vad_enabled: bool = True,
        logger: Optional[logging.Logger] = None,
    ) -> None:
        if sample_rate != SAMPLE_RATE_HZ:
            raise ValueError(f"Expected {SAMPLE_RATE_HZ} Hz sample rate, got {sample_rate}")
        if chunk_ms < 40 or chunk_ms > 500:
            raise ValueError(f"chunk_ms must be between 40 and 500 ms, got {chunk_ms}")
        if overlap_ms < 0 or overlap_ms >= chunk_ms // 2:
            raise ValueError(f"overlap_ms must be in [0, {chunk_ms // 2}), got {overlap_ms}")

        self._lock = threading.RLock()
        self.sample_rate: int = sample_rate
        self.chunk_ms: int = chunk_ms
        self.overlap_ms: int = overlap_ms
        self.chunk_samples: int = (sample_rate * chunk_ms) // 1000
        self.overlap_samples: int = (sample_rate * overlap_ms) // 1000
        self.max_buffer_chunks: int = max(2, max_buffer_chunks)

        self._logger = logger or create_structured_logger()
        self._presets: Dict[str, SpeakerEmbeddingPreset] = dict(presets or DEFAULT_SPEAKER_PRESETS)
        if initial_preset_id not in self._presets:
            raise KeyError(f"Unknown initial_preset_id: {initial_preset_id}")

        self._base_model = BaseConversionModel(sample_rate=sample_rate)
        self._ring_buffer = Float32RingBuffer(
            capacity_samples=self.chunk_samples * self.max_buffer_chunks
        )
        self._cache = StreamingCacheState(
            active_preset_id=initial_preset_id,
            base_model_load_count=1,
            preset_switch_count=0,
        )
        self._metrics = LatencyMetrics()
        self._is_enabled: bool = bool(is_enabled)
        self._vad_enabled: bool = bool(vad_enabled)
        self._vad_hook: VadHook = vad_hook or default_energy_vad

        _log_event(
            self._logger,
            logging.INFO,
            "RealtimeVoiceConverter initialized",
            sample_rate=self.sample_rate,
            chunk_ms=self.chunk_ms,
            overlap_ms=self.overlap_ms,
            preset_id=self._cache.active_preset_id,
            is_enabled=self._is_enabled,
        )

    @property
    def is_enabled(self) -> bool:
        """Explicit conversion state flag (False = safe unmodified passthrough)."""
        with self._lock:
            return self._is_enabled

    def set_enabled(self, enabled: bool) -> None:
        """Explicitly enables or disables voice conversion safely."""
        with self._lock:
            self._is_enabled = bool(enabled)
            if not self._is_enabled:
                self._cache.reset_audio_state()
            _log_event(
                self._logger,
                logging.INFO,
                "Voice converter state updated",
                is_enabled=self._is_enabled,
                preset_id=self._cache.active_preset_id,
            )

    @property
    def active_preset_id(self) -> str:
        with self._lock:
            return self._cache.active_preset_id

    @property
    def available_presets(self) -> List[str]:
        with self._lock:
            return list(self._presets.keys())

    @property
    def cache_state(self) -> StreamingCacheState:
        with self._lock:
            return self._cache

    @property
    def metrics(self) -> LatencyMetrics:
        with self._lock:
            return self._metrics

    def switch_preset(self, preset_id: str) -> SpeakerEmbeddingPreset:
        """Switches pre-loaded speaker embedding without reloading the base model."""
        with self._lock:
            if preset_id not in self._presets:
                raise KeyError(f"Speaker preset '{preset_id}' is not loaded")
            previous = self._cache.active_preset_id
            self._cache.active_preset_id = preset_id
            if previous != preset_id:
                self._cache.preset_switch_count += 1
            _log_event(
                self._logger,
                logging.INFO,
                "Switched speaker embedding preset without base model reload",
                previous_preset_id=previous,
                new_preset_id=preset_id,
                base_model_load_count=self._cache.base_model_load_count,
                preset_switch_count=self._cache.preset_switch_count,
            )
            return self._presets[preset_id]

    def set_vad_enabled(self, enabled: bool) -> None:
        with self._lock:
            self._vad_enabled = bool(enabled)

    def reset(self) -> None:
        """Clears buffered PCM frames and resets streaming temporal cache."""
        with self._lock:
            self._ring_buffer.clear()
            self._cache.reset_audio_state()
            _log_event(self._logger, logging.INFO, "Streaming buffer & cache reset")

    def process_frames(self, pcm_frames: Sequence[float]) -> List[List[float]]:
        """Ingests normalized float32 PCM frames (`[-1.0, 1.0]`) and emits converted chunks.

        Includes:
            - Buffer drop protection if queued samples exceed real-time capacity.
            - Explicit passthrough if `is_enabled` is False.
            - VAD hook to skip inference during silence.
            - Hann overlap crossfading between consecutive chunks.
        """
        with self._lock:
            if not pcm_frames:
                return []

            dropped_frames = self._ring_buffer.push(pcm_frames)
            if dropped_frames > 0:
                self._metrics.dropped_frames += dropped_frames
                self._metrics.dropped_chunks += max(1, dropped_frames // self.chunk_samples)
                _log_event(
                    self._logger,
                    logging.WARNING,
                    "Ring buffer overrun: dropped oldest PCM frames to preserve real-time latency",
                    dropped_frames=dropped_frames,
                    total_dropped_frames=self._metrics.dropped_frames,
                )

            outputs: List[List[float]] = []
            while True:
                # Drop protection if backlog exceeds max_buffer_chunks - 1 during lag spikes
                backlog_chunks = self._ring_buffer.size // self.chunk_samples
                if backlog_chunks > self.max_buffer_chunks - 1:
                    stale = self._ring_buffer.pop_chunk(self.chunk_samples)
                    if stale is not None:
                        self._metrics.dropped_chunks += 1
                        self._metrics.dropped_frames += len(stale)
                        _log_event(
                            self._logger,
                            logging.WARNING,
                            "Dropped stale audio chunk due to real-time deadline lag",
                            backlog_chunks=backlog_chunks,
                            total_dropped_chunks=self._metrics.dropped_chunks,
                        )
                    continue

                chunk = self._ring_buffer.pop_chunk(self.chunk_samples)
                if chunk is None:
                    break

                start_ns = time.perf_counter_ns()
                if not self._is_enabled:
                    # Safe explicit bypass: pass unmodified clamped PCM audio
                    converted = chunk
                elif self._vad_enabled and not self._vad_hook(chunk, self.sample_rate):
                    # Silence detected by VAD hook: skip model inference
                    self._metrics.vad_skipped_chunks += 1
                    converted = [0.0] * len(chunk)
                    self._cache.prev_sample = 0.0
                    _log_event(
                        self._logger,
                        logging.DEBUG,
                        "VAD detected silence; skipped voice conversion inference",
                        vad_skipped_chunks=self._metrics.vad_skipped_chunks,
                    )
                else:
                    embedding = self._presets[self._cache.active_preset_id]
                    converted = self._base_model.convert_chunk(chunk, embedding, self._cache)

                crossfaded = self._apply_overlap_crossfade(converted)
                elapsed_ms = (time.perf_counter_ns() - start_ns) / 1_000_000.0
                self._metrics.record_inference(elapsed_ms, self.chunk_ms, self.overlap_ms)

                budget_ms = float(self.chunk_ms)
                if elapsed_ms > budget_ms:
                    _log_event(
                        self._logger,
                        logging.WARNING,
                        "Inference exceeded real-time chunk budget",
                        inference_ms=round(elapsed_ms, 3),
                        budget_ms=budget_ms,
                    )

                outputs.append(crossfaded)

            return outputs

    def _apply_overlap_crossfade(self, chunk: List[float]) -> List[float]:
        """Applies Hann-window crossfade over `overlap_samples` to prevent clicks/pops."""
        overlap = min(self.overlap_samples, len(chunk))
        if overlap <= 0:
            return chunk

        result = list(chunk)
        prev_tail = self._cache.overlap_tail
        if len(prev_tail) == overlap:
            for i in range(overlap):
                alpha = 0.5 * (1.0 - math.cos(math.pi * i / overlap))
                result[i] = max(-1.0, min(1.0, prev_tail[i] * (1.0 - alpha) + result[i] * alpha))

        self._cache.overlap_tail = result[-overlap:]
        return result
