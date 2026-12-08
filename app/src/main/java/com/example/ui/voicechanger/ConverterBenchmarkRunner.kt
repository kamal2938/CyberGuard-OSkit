package com.example.ui.voicechanger

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

data class BenchmarkProfileConfig(
    val profileName: String,
    val chunkMs: Int,
    val vadThreshold: Float,
    val overlapMs: Int,
    val presetId: String = "male_01"
)

data class BenchmarkProfileResult(
    val profileName: String,
    val chunkMs: Int,
    val vadThreshold: Float,
    val overlapMs: Int,
    val frameIntervalMs: Int,
    val inputSampleCount: Int,
    val outputSampleCount: Int,
    val expectedMinOutputSamples: Int,
    val chunkCount: Int,
    val nanOrInfCount: Int,
    val minLatencyMs: Double,
    val avgLatencyMs: Double,
    val p95LatencyMs: Double,
    val maxLatencyMs: Double,
    val droppedFrames: Int,
    val vadSkippedChunks: Int,
    val integrityPassed: Boolean
)

data class BenchmarkComparisonReport(
    val frameIntervalMs: Int,
    val inputSamples: Int,
    val allIntegrityPassed: Boolean,
    val profiles: List<BenchmarkProfileResult>,
    val exportedJson: String
)

/**
 * Step-7 Real-Time Converter Benchmark Suite:
 * Evaluates `RealtimeVoiceConverter` by pushing realistic 20 ms frames (320 samples @ 16 kHz),
 * recording min/avg/p95/max chunk latency in ms, verifying sample counts, checking zero NaN/Inf,
 * counting dropped frames, and exporting comparison reports as JSON.
 */
object ConverterBenchmarkRunner {

    fun runSingleBenchmark(
        pcmStream: FloatArray,
        config: BenchmarkProfileConfig,
        frameMs: Int = 20
    ): BenchmarkProfileResult {
        val frameSamples = ((RealtimeVoiceConverter.SAMPLE_RATE_HZ * frameMs) / 1000).coerceAtLeast(1)
        val converter = RealtimeVoiceConverter(
            initialChunkMs = config.chunkMs,
            initialOverlapMs = config.overlapMs,
            vadHook = { chunk, sr, _ ->
                AudioPipelineDsp.isSpeechFrame(
                    frame = chunk,
                    sampleRate = sr,
                    energyThreshold = config.vadThreshold
                ).isSpeech
            }
        ).apply {
            switchPreset(config.presetId)
            setVadEnabled(true)
            setEnabled(true)
        }

        val chunkLatenciesMs = mutableListOf<Double>()
        var outputSampleCount = 0
        var chunkCount = 0
        var nanOrInfCount = 0

        var offset = 0
        while (offset < pcmStream.size) {
            val end = (offset + frameSamples).coerceAtMost(pcmStream.size)
            val frame = pcmStream.copyOfRange(offset, end)
            val startNs = System.nanoTime()
            val (chunks, _) = converter.processFrames(frame)
            val elapsedMs = AudioPipelineDsp.measureLatencyMs(startNs, System.nanoTime())

            if (chunks.isNotEmpty()) {
                val perChunkMs = elapsedMs / chunks.size.toDouble()
                for (ch in chunks) {
                    chunkLatenciesMs.add(perChunkMs)
                    outputSampleCount += ch.size
                    chunkCount++
                    for (sample in ch) {
                        if (!sample.isFinite()) nanOrInfCount++
                    }
                }
            }
            offset = end
        }

        val sorted = chunkLatenciesMs.sorted()
        val minMs = if (sorted.isNotEmpty()) round3(sorted.first()) else 0.0
        val avgMs = if (sorted.isNotEmpty()) round3(sorted.average()) else 0.0
        val p95Ms = if (sorted.isNotEmpty()) round3(percentile(sorted, 95.0)) else 0.0
        val maxMs = if (sorted.isNotEmpty()) round3(sorted.last()) else 0.0

        val snap = converter.getSnapshot()
        val chunkSamples = (RealtimeVoiceConverter.SAMPLE_RATE_HZ * config.chunkMs) / 1000
        val expectedCompleteChunks = pcmStream.size / chunkSamples
        val expectedMinSamples = expectedCompleteChunks * chunkSamples
        val integrityPassed = nanOrInfCount == 0 &&
            (outputSampleCount + snap.droppedFrames) >= expectedMinSamples &&
            chunkCount >= 1

        return BenchmarkProfileResult(
            profileName = config.profileName,
            chunkMs = config.chunkMs,
            vadThreshold = config.vadThreshold,
            overlapMs = config.overlapMs,
            frameIntervalMs = frameMs,
            inputSampleCount = pcmStream.size,
            outputSampleCount = outputSampleCount,
            expectedMinOutputSamples = expectedMinSamples,
            chunkCount = chunkCount,
            nanOrInfCount = nanOrInfCount,
            minLatencyMs = minMs,
            avgLatencyMs = avgMs,
            p95LatencyMs = p95Ms,
            maxLatencyMs = maxMs,
            droppedFrames = snap.droppedFrames,
            vadSkippedChunks = snap.vadSkippedChunks,
            integrityPassed = integrityPassed
        )
    }

    fun runComparisonSuite(
        presetId: String = "male_01",
        frameMs: Int = 20,
        pcmStream: FloatArray = generateTest16kPcmStream(chunksCount = 6, chunkMs = 160, includeSilenceTail = true)
    ): BenchmarkComparisonReport {
        val configs = listOf(
            BenchmarkProfileConfig("ultra_low_latency", chunkMs = 120, vadThreshold = 0.008f, overlapMs = 15, presetId = presetId),
            BenchmarkProfileConfig("balanced_default", chunkMs = 160, vadThreshold = 0.012f, overlapMs = 20, presetId = presetId),
            BenchmarkProfileConfig("high_stability", chunkMs = 240, vadThreshold = 0.020f, overlapMs = 30, presetId = presetId)
        )
        val results = configs.map { runSingleBenchmark(pcmStream, it, frameMs = frameMs) }
        val allPassed = results.all { it.integrityPassed }
        val json = buildExportJson(frameMs, pcmStream.size, allPassed, results)

        return BenchmarkComparisonReport(
            frameIntervalMs = frameMs,
            inputSamples = pcmStream.size,
            allIntegrityPassed = allPassed,
            profiles = results,
            exportedJson = json
        )
    }

    private fun percentile(sortedVals: List<Double>, pct: Double): Double {
        if (sortedVals.isEmpty()) return 0.0
        if (sortedVals.size == 1) return sortedVals[0]
        val rank = (pct / 100.0) * (sortedVals.size - 1)
        val lo = floor(rank).toInt()
        val hi = ceil(rank).toInt()
        if (lo == hi) return sortedVals[lo]
        val w = rank - lo
        return sortedVals[lo] * (1.0 - w) + sortedVals[hi] * w
    }

    private fun round3(v: Double): Double =
        kotlin.math.round(v * 1000.0) / 1000.0

    private fun buildExportJson(
        frameMs: Int,
        inputSamples: Int,
        allPassed: Boolean,
        results: List<BenchmarkProfileResult>
    ): String {
        val profilesJson = results.joinToString(",") { r ->
            String.format(
                Locale.US,
                "{\"profile\":\"%s\",\"chunk_ms\":%d,\"vad_threshold\":%.3f,\"overlap_ms\":%d," +
                    "\"min_ms\":%.3f,\"avg_ms\":%.3f,\"p95_ms\":%.3f,\"max_ms\":%.3f," +
                    "\"output_samples\":%d,\"nan_or_inf\":%d,\"dropped_frames\":%d,\"pass\":%s}",
                r.profileName,
                r.chunkMs,
                r.vadThreshold,
                r.overlapMs,
                r.minLatencyMs,
                r.avgLatencyMs,
                r.p95LatencyMs,
                r.maxLatencyMs,
                r.outputSampleCount,
                r.nanOrInfCount,
                r.droppedFrames,
                r.integrityPassed
            )
        }
        return "{\"sample_rate_hz\":16000,\"frame_interval_ms\":$frameMs,\"input_samples\":$inputSamples,\"all_passed\":$allPassed,\"profiles\":[$profilesJson]}"
    }
}
