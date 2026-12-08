"""Modular NumPy audio pre-processing and post-processing pipeline for real-time Voice Conversion.

Provides low-overhead vectorized helpers for:
1. Lightweight RMS energy + Zero-Crossing Rate (ZCR) speech activity gating (`is_speech_frame`)
2. Smooth Hann-windowed overlap crossfading (`apply_crossfade`)
3. Safe soft-knee peak limiting & clipping protection (`normalize_and_limit`)
4. High-resolution nanosecond-to-millisecond latency timing (`measure_latency_ms`)
"""

from __future__ import annotations

import math
from typing import Sequence, Union

try:
    import numpy as np  # type: ignore[import-not-found]
except ImportError:  # pragma: no cover - standard Python ML environments include numpy
    np = None  # type: ignore[assignment]


AudioArrayLike = Union["np.ndarray", Sequence[float]]


def _as_float32_array(samples: AudioArrayLike) -> "np.ndarray":
    return np.asarray(samples, dtype=np.float32).reshape(-1)


def is_speech_frame(
    frame: AudioArrayLike,
    sample_rate: int = 16000,
    energy_threshold: float = 0.012,
    min_zcr: float = 0.005,
    max_zcr: float = 0.65,
) -> bool:
    """Lightweight energy + Zero-Crossing Rate (ZCR) VAD check to bypass silent frames.

    Args:
        frame: Normalized float32 PCM samples in ``[-1.0, 1.0]``.
        sample_rate: Audio sample rate in Hz (default 16000 Hz).
        energy_threshold: Minimum RMS amplitude required to qualify as speech.
        min_zcr: Minimum zero-crossing rate to filter pure DC/sub-sonic rumble.
        max_zcr: Maximum zero-crossing rate to filter high-frequency static hiss.

    Returns:
        True if the frame contains speech-band acoustic activity, False otherwise.
    """
    _ = sample_rate
    if np is not None:
        arr = _as_float32_array(frame)
        if arr.size == 0:
            return False
        rms = float(np.sqrt(np.mean(np.square(arr), dtype=np.float64)))
        if rms < energy_threshold:
            return False
        if arr.size < 2:
            return True
        signs = np.signbit(arr)
        crossings = int(np.count_nonzero(signs[1:] != signs[:-1]))
        zcr = crossings / float(arr.size - 1)
        return min_zcr <= zcr <= max_zcr

    # Pure-Python fallback when numpy is absent in minimal containers
    n = len(frame)
    if n == 0:
        return False
    rms = math.sqrt(sum(float(x) * float(x) for x in frame) / n)
    if rms < energy_threshold:
        return False
    if n < 2:
        return True
    crossings = sum(
        1 for i in range(1, n) if (frame[i] < 0.0) != (frame[i - 1] < 0.0)
    )
    zcr = crossings / float(n - 1)
    return min_zcr <= zcr <= max_zcr


def apply_crossfade(
    prev_tail: AudioArrayLike,
    current_chunk: AudioArrayLike,
    overlap_samples: int,
) -> "np.ndarray | list[float]":
    """Applies a smooth Hann-windowed crossfade to eliminate chunk boundary clicks or pops.

    Args:
        prev_tail: Trailing ``overlap_samples`` from the previous converted chunk.
        current_chunk: Newly converted audio chunk.
        overlap_samples: Number of boundary samples to crossfade smoothly.

    Returns:
        Crossfaded audio chunk matching ``current_chunk`` length.
    """
    if np is not None:
        curr = _as_float32_array(current_chunk).copy()
        prev = _as_float32_array(prev_tail)
        overlap = min(int(overlap_samples), curr.size, prev.size)
        if overlap <= 0:
            return curr

        t = np.linspace(0.0, math.pi, overlap, endpoint=False, dtype=np.float32)
        fade_in = 0.5 * (1.0 - np.cos(t))
        fade_out = 1.0 - fade_in
        curr[:overlap] = (prev[-overlap:] * fade_out) + (curr[:overlap] * fade_in)
        return np.clip(curr, -1.0, 1.0).astype(np.float32, copy=False)

    curr_list = [float(x) for x in current_chunk]
    prev_list = [float(x) for x in prev_tail]
    overlap = min(int(overlap_samples), len(curr_list), len(prev_list))
    if overlap <= 0:
        return curr_list
    tail_slice = prev_list[-overlap:]
    for i in range(overlap):
        fade_in = 0.5 * (1.0 - math.cos(math.pi * i / overlap))
        fade_out = 1.0 - fade_in
        blended = tail_slice[i] * fade_out + curr_list[i] * fade_in
        curr_list[i] = max(-1.0, min(1.0, blended))
    return curr_list


def normalize_and_limit(
    audio: AudioArrayLike,
    peak_limit: float = 0.95,
) -> "np.ndarray | list[float]":
    """Applies safe peak limiting and soft-clipping protection to prevent speaker distortion.

    Args:
        audio: Float PCM buffer.
        peak_limit: Maximum permitted absolute amplitude in ``(0.0, 1.0]`` (default 0.95).

    Returns:
        Peak-safe float32 audio constrained within ``[-peak_limit, peak_limit]``.
    """
    if not (0.0 < peak_limit <= 1.0):
        raise ValueError(f"peak_limit must be in (0.0, 1.0], got {peak_limit}")

    if np is not None:
        arr = _as_float32_array(audio)
        if arr.size == 0:
            return arr
        # Soft-knee tanh limiting scaled cleanly around peak_limit
        knee = peak_limit * 0.92
        peak = float(np.max(np.abs(arr)))
        if peak <= knee:
            return arr.copy()
        scaled = np.tanh(arr / peak_limit) * peak_limit
        out_peak = float(np.max(np.abs(scaled)))
        if out_peak > peak_limit and out_peak > 0.0:
            scaled = scaled * (peak_limit / out_peak)
        return np.clip(scaled, -peak_limit, peak_limit).astype(np.float32, copy=False)

    vals = [float(x) for x in audio]
    if not vals:
        return []
    peak = max(abs(v) for v in vals)
    knee = peak_limit * 0.92
    if peak <= knee:
        return vals
    limited = [math.tanh(v / peak_limit) * peak_limit for v in vals]
    out_peak = max(abs(v) for v in limited)
    if out_peak > peak_limit and out_peak > 0.0:
        scale = peak_limit / out_peak
        limited = [v * scale for v in limited]
    return [max(-peak_limit, min(peak_limit, v)) for v in limited]


def measure_latency_ms(start_ns: int, end_ns: int) -> float:
    """Converts high-resolution monotonic timestamps (ns) into non-negative milliseconds."""
    delta_ns = max(0, int(end_ns) - int(start_ns))
    return round(delta_ns / 1_000_000.0, 3)
