"""Test and benchmark script for RealtimeVoiceConverter (20 ms frame cadence).

Evaluates either a `.wav` audio file or a simulated real-time 16 kHz speech/silence
stream fed in realistic 20 ms (320-sample) frame intervals, measuring min/avg/p95/max
chunk latency in ms, validating sample count, zero NaN/Inf output, and dropped frames,
and exporting multi-setting comparisons to JSON.
"""

from __future__ import annotations

import argparse
from dataclasses import asdict, dataclass
import json
import math
from pathlib import Path
import struct
import time
from typing import Any, Dict, List, Optional, Sequence
import wave

from audio_pipeline_dsp import is_speech_frame
from realtime_voice_converter import RealtimeVoiceConverter, SAMPLE_RATE_HZ


@dataclass(frozen=True)
class BenchmarkSetting:
    """Parameter profile compared across benchmark runs."""

    profile_name: str
    chunk_ms: int
    vad_threshold: float
    overlap_ms: int
    preset_id: str = "warm_baritone"


@dataclass(frozen=True)
class BenchmarkRunResult:
    """Verified performance & signal integrity metrics for a single setting."""

    profile_name: str
    chunk_ms: int
    vad_threshold: float
    overlap_ms: int
    frame_interval_ms: int
    input_sample_count: int
    output_sample_count: int
    expected_min_output_samples: int
    chunk_count: int
    nan_or_inf_count: int
    min_latency_ms: float
    avg_latency_ms: float
    p95_latency_ms: float
    max_latency_ms: float
    dropped_frames: int
    vad_skipped_chunks: int
    integrity_passed: bool

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


def load_wav_as_16k_float32(wav_path: str) -> List[float]:
    """Loads a 16-bit PCM .wav file and converts it cleanly to normalized mono [-1, 1] at 16 kHz."""
    with wave.open(wav_path, "rb") as wf:
        channels = wf.getnchannels()
        sampwidth = wf.getsampwidth()
        src_rate = wf.getframerate()
        n_frames = wf.getnframes()
        raw = wf.readframes(n_frames)

    if sampwidth != 2:
        raise ValueError(f"Expected 16-bit PCM WAV (sampwidth=2), got sampwidth={sampwidth}")

    total_ints = len(raw) // 2
    samples_i16 = struct.unpack(f"<{total_ints}h", raw[: total_ints * 2])
    mono: List[float] = []
    for i in range(0, len(samples_i16), channels):
        frame_avg = sum(samples_i16[i : i + channels]) / float(channels)
        mono.append(max(-1.0, min(1.0, frame_avg / 32768.0)))

    if src_rate == SAMPLE_RATE_HZ or not mono:
        return mono

    # Simple linear resampler when WAV sample rate differs from 16 kHz
    target_len = max(1, int(len(mono) * (SAMPLE_RATE_HZ / float(src_rate))))
    resampled: List[float] = [0.0] * target_len
    ratio = (len(mono) - 1) / float(max(1, target_len - 1))
    for i in range(target_len):
        pos = i * ratio
        idx0 = int(pos)
        idx1 = min(len(mono) - 1, idx0 + 1)
        frac = pos - idx0
        resampled[i] = mono[idx0] * (1.0 - frac) + mono[idx1] * frac
    return resampled


def generate_simulated_pcm_stream(
    duration_ms: int = 1280,
    include_silence_segments: bool = True,
) -> List[float]:
    """Generates a deterministic 16 kHz normalized float32 stream with voiced + silent blocks."""
    total_samples = (SAMPLE_RATE_HZ * duration_ms) // 1000
    pcm: List[float] = [0.0] * total_samples
    for i in range(total_samples):
        if include_silence_segments and (total_samples // 2 <= i < (3 * total_samples) // 4):
            pcm[i] = 0.0005 * math.sin(2.0 * math.pi * 60.0 * i / SAMPLE_RATE_HZ)
        else:
            t = i / float(SAMPLE_RATE_HZ)
            pcm[i] = (
                0.42 * math.sin(2.0 * math.pi * 195.0 * t)
                + 0.22 * math.sin(2.0 * math.pi * 390.0 * t)
                + 0.10 * math.sin(2.0 * math.pi * 780.0 * t)
            )
    return pcm


def _percentile(sorted_vals: Sequence[float], pct: float) -> float:
    if not sorted_vals:
        return 0.0
    if len(sorted_vals) == 1:
        return sorted_vals[0]
    rank = (pct / 100.0) * (len(sorted_vals) - 1)
    lo = int(math.floor(rank))
    hi = int(math.ceil(rank))
    if lo == hi:
        return sorted_vals[lo]
    weight = rank - lo
    return sorted_vals[lo] * (1.0 - weight) + sorted_vals[hi] * weight


def run_single_benchmark(
    pcm_stream: Sequence[float],
    setting: BenchmarkSetting,
    frame_ms: int = 20,
    simulate_realtime_pace: bool = False,
) -> BenchmarkRunResult:
    """Feeds `pcm_stream` in `frame_ms` intervals and verifies latency + signal integrity."""
    frame_samples = max(1, (SAMPLE_RATE_HZ * frame_ms) // 1000)
    converter = RealtimeVoiceConverter(
        sample_rate=SAMPLE_RATE_HZ,
        chunk_ms=setting.chunk_ms,
        overlap_ms=setting.overlap_ms,
        initial_preset_id=setting.preset_id,
        is_enabled=True,
        vad_enabled=True,
        vad_hook=lambda chunk, sr: is_speech_frame(
            chunk,
            sample_rate=sr,
            energy_threshold=setting.vad_threshold,
        ),
    )

    chunk_latencies_ms: List[float] = []
    output_samples: List[float] = []
    chunk_count = 0

    for offset in range(0, len(pcm_stream), frame_samples):
        frame = pcm_stream[offset : offset + frame_samples]
        start_ns = time.perf_counter_ns()
        produced_chunks = converter.process_frames(frame)
        elapsed_ms = (time.perf_counter_ns() - start_ns) / 1_000_000.0

        if produced_chunks:
            per_chunk_ms = elapsed_ms / float(len(produced_chunks))
            for ch in produced_chunks:
                chunk_latencies_ms.append(per_chunk_ms)
                output_samples.extend(ch)
                chunk_count += 1

        if simulate_realtime_pace:
            time.sleep(frame_ms / 1000.0)

    nan_or_inf_count = sum(1 for s in output_samples if not math.isfinite(s))
    sorted_lat = sorted(chunk_latencies_ms)
    min_ms = round(sorted_lat[0], 3) if sorted_lat else 0.0
    avg_ms = round(sum(sorted_lat) / len(sorted_lat), 3) if sorted_lat else 0.0
    p95_ms = round(_percentile(sorted_lat, 95.0), 3)
    max_ms = round(sorted_lat[-1], 3) if sorted_lat else 0.0

    chunk_samples = (SAMPLE_RATE_HZ * setting.chunk_ms) // 1000
    expected_complete_chunks = len(pcm_stream) // chunk_samples
    expected_min_samples = expected_complete_chunks * chunk_samples
    dropped = converter.metrics.dropped_frames
    integrity_passed = (
        nan_or_inf_count == 0
        and len(output_samples) + dropped >= expected_min_samples
        and chunk_count >= 1
    )

    return BenchmarkRunResult(
        profile_name=setting.profile_name,
        chunk_ms=setting.chunk_ms,
        vad_threshold=setting.vad_threshold,
        overlap_ms=setting.overlap_ms,
        frame_interval_ms=frame_ms,
        input_sample_count=len(pcm_stream),
        output_sample_count=len(output_samples),
        expected_min_output_samples=expected_min_samples,
        chunk_count=chunk_count,
        nan_or_inf_count=nan_or_inf_count,
        min_latency_ms=min_ms,
        avg_latency_ms=avg_ms,
        p95_latency_ms=p95_ms,
        max_latency_ms=max_ms,
        dropped_frames=dropped,
        vad_skipped_chunks=converter.metrics.vad_skipped_chunks,
        integrity_passed=integrity_passed,
    )


def run_comparison_suite(
    pcm_stream: Optional[Sequence[float]] = None,
    wav_path: Optional[str] = None,
    frame_ms: int = 20,
    output_json_path: Optional[str] = None,
) -> Dict[str, Any]:
    """Runs benchmark across candidate `(chunk_ms, vad_threshold, overlap_ms)` settings and exports JSON."""
    if wav_path:
        audio = load_wav_as_16k_float32(wav_path)
        source_label = f"wav:{wav_path}"
    else:
        audio = list(pcm_stream) if pcm_stream is not None else generate_simulated_pcm_stream()
        source_label = "simulated_16k_pcm_stream"

    settings = [
        BenchmarkSetting("ultra_low_latency", chunk_ms=120, vad_threshold=0.008, overlap_ms=15),
        BenchmarkSetting("balanced_default", chunk_ms=160, vad_threshold=0.012, overlap_ms=20),
        BenchmarkSetting("high_stability", chunk_ms=240, vad_threshold=0.020, overlap_ms=30),
    ]

    results = [run_single_benchmark(audio, setting, frame_ms=frame_ms) for setting in settings]
    report: Dict[str, Any] = {
        "source": source_label,
        "sample_rate_hz": SAMPLE_RATE_HZ,
        "frame_interval_ms": frame_ms,
        "input_samples": len(audio),
        "all_integrity_checks_passed": all(r.integrity_passed for r in results),
        "profiles": [r.to_dict() for r in results],
    }

    if output_json_path:
        Path(output_json_path).write_text(json.dumps(report, indent=2), encoding="utf-8")

    return report


def print_benchmark_summary(report: Dict[str, Any]) -> None:
    print(f"Benchmark Source: {report['source']} ({report['input_samples']} samples @ {report['sample_rate_hz']} Hz, {report['frame_interval_ms']} ms frames)")
    for row in report["profiles"]:
        print(
            f"  [{row['profile_name']}] chunk={row['chunk_ms']}ms vad={row['vad_threshold']} overlap={row['overlap_ms']}ms | "
            f"min={row['min_latency_ms']}ms avg={row['avg_latency_ms']}ms p95={row['p95_latency_ms']}ms max={row['max_latency_ms']}ms | "
            f"out={row['output_sample_count']} nan_inf={row['nan_or_inf_count']} dropped={row['dropped_frames']} pass={row['integrity_passed']}"
        )


def main() -> None:
    parser = argparse.ArgumentParser(description="Benchmark RealtimeVoiceConverter on WAV or simulated stream.")
    parser.add_argument("--wav", type=str, default=None, help="Optional 16-bit PCM .wav input file.")
    parser.add_argument("--frame-ms", type=int, default=20, help="Frame push interval in ms (default 20 ms).")
    parser.add_argument("--export-json", type=str, default="voice_converter_benchmark.json", help="Output JSON path.")
    args = parser.parse_args()

    report = run_comparison_suite(wav_path=args.wav, frame_ms=args.frame_ms, output_json_path=args.export_json)
    print_benchmark_summary(report)


if __name__ == "__main__":
    suite = run_comparison_suite(frame_ms=20)
    print_benchmark_summary(suite)
    assert suite["all_integrity_checks_passed"], "Benchmark integrity verification failed!"
    print("PYTHON_BENCHMARK_SUITE_OK")
