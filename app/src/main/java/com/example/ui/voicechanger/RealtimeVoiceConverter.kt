package com.example.ui.voicechanger

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Stateful streaming cache preserved across chunks without reloading the base model.
 */
data class StreamingCacheState(
    val stepIndex: Int = 0,
    val prevSample: Float = 0f,
    val activePresetId: String = "neutral_01",
    val baseModelLoadCount: Int = 1,
    val presetSwitchCount: Int = 0,
    val overlapTailSize: Int = 0
)

/**
 * Real-time chunk processing latency and buffer drop telemetry.
 */
data class ConverterTelemetrySnapshot(
    val isEnabled: Boolean = false,
    val vadEnabled: Boolean = true,
    val vadRmsThreshold: Float = 0.012f,
    val sampleRateHz: Int = RealtimeVoiceConverter.SAMPLE_RATE_HZ,
    val chunkMs: Int = RealtimeVoiceConverter.DEFAULT_CHUNK_MS,
    val overlapMs: Int = RealtimeVoiceConverter.DEFAULT_OVERLAP_MS,
    val peakLimit: Float = 0.95f,
    val lastRmsEnergy: Float = 0f,
    val lastZeroCrossingRate: Float = 0f,
    val lastOutputPeak: Float = 0f,
    val limiterEngagedCount: Int = 0,
    val bufferFillPct: Int = 0,
    val lastInferenceMs: Double = 0.0,
    val avgInferenceMs: Double = 0.0,
    val maxInferenceMs: Double = 0.0,
    val estimatedE2eLatencyMs: Double = 0.0,
    val chunksProcessed: Int = 0,
    val vadSkippedChunks: Int = 0,
    val droppedChunks: Int = 0,
    val droppedFrames: Int = 0,
    val cache: StreamingCacheState = StreamingCacheState(),
    val edgeBackend: EdgeRuntimeBackend = EdgeRuntimeBackend.TFLITE_INT8,
    val edgeQuantization: String = "INT8",
    val edgeStateChannels: Int = 32,
    val edgeStateStep: Int = 0,
    val edgeStateResetCount: Int = 0,
    val edgeStateNorm: Float = 0f,
    val edgeErrorRecoveryCount: Int = 0,
    val lastEdgeError: String? = null,
    val lastInputWave: List<Float> = emptyList(),
    val lastOutputWave: List<Float> = emptyList(),
    val recentLogs: List<String> = emptyList()
)

/**
 * Fixed-capacity float32 PCM ring buffer with real-time overrun drop protection.
 */
class Float32RingBuffer(val capacitySamples: Int) {
    private val buffer = FloatArray(capacitySamples)
    private var writePos = 0
    private var readPos = 0
    private var count = 0

    val size: Int
        get() = count

    fun clear() {
        writePos = 0
        readPos = 0
        count = 0
    }

    fun push(frames: FloatArray): Int {
        var dropped = 0
        for (sample in frames) {
            val clamped = sample.coerceIn(-1.0f, 1.0f)
            if (count == capacitySamples) {
                readPos = (readPos + 1) % capacitySamples
                count--
                dropped++
            }
            buffer[writePos] = clamped
            writePos = (writePos + 1) % capacitySamples
            count++
        }
        return dropped
    }

    fun popChunk(numSamples: Int): FloatArray? {
        if (numSamples <= 0 || count < numSamples) return null
        val out = FloatArray(numSamples)
        for (i in 0 until numSamples) {
            out[i] = buffer[readPos]
            readPos = (readPos + 1) % capacitySamples
        }
        count -= numSamples
        return out
    }
}

/**
 * Real-time streaming Voice Conversion module (~200-300 ms target latency)
 * matching the modular Python `RealtimeVoiceConverter` specification.
 */
class RealtimeVoiceConverter(
    val presetManager: PresetVoiceManager = PresetVoiceManager(),
    val edgeEngine: EdgeVoiceInferenceEngine = EdgeVoiceInferenceEngine(),
    initialChunkMs: Int = DEFAULT_CHUNK_MS,
    initialOverlapMs: Int = DEFAULT_OVERLAP_MS,
    private val maxBufferChunks: Int = DEFAULT_MAX_BUFFER_CHUNKS,
    private val vadHook: (FloatArray, Int, Float) -> Boolean = ::defaultEnergyVad
) {
    companion object {
        const val SAMPLE_RATE_HZ = 16000
        const val DEFAULT_CHUNK_MS = 160
        const val DEFAULT_OVERLAP_MS = 20
        const val DEFAULT_MAX_BUFFER_CHUNKS = 4

        fun defaultEnergyVad(pcmChunk: FloatArray, sampleRateHz: Int, rmsThreshold: Float): Boolean {
            return AudioPipelineDsp.isSpeechFrame(
                frame = pcmChunk,
                sampleRate = sampleRateHz,
                energyThreshold = rmsThreshold
            ).isSpeech
        }
    }

    private val lock = Any()

    private var chunkMs: Int = initialChunkMs.coerceIn(80, 320)
    private var overlapMs: Int = initialOverlapMs.coerceIn(0, 40)
    private var chunkSamples: Int = (SAMPLE_RATE_HZ * chunkMs) / 1000
    private var overlapSamples: Int = (SAMPLE_RATE_HZ * overlapMs) / 1000
    private var ringBuffer = Float32RingBuffer(chunkSamples * maxBufferChunks)

    private var isEnabled: Boolean = false
    private var vadEnabled: Boolean = true
    private var vadRmsThreshold: Float = 0.012f
    private var peakLimit: Float = 0.95f
    private var lastRmsEnergy: Float = 0f
    private var lastZeroCrossingRate: Float = 0f
    private var lastOutputPeak: Float = 0f
    private var limiterEngagedCount: Int = 0

    private var stepIndex: Int = 0
    private var prevSample: Float = 0f
    private var overlapTail: FloatArray = FloatArray(0)
    private var activePresetId: String = presetManager.getActivePreset().presetId
    private val baseModelLoadCount: Int = 1 // Base model stays loaded across preset switches
    private var presetSwitchCount: Int = 0

    private var lastInferenceMs: Double = 0.0
    private var avgInferenceMs: Double = 0.0
    private var maxInferenceMs: Double = 0.0
    private val recentDurations = ArrayDeque<Double>(32)
    private var chunksProcessed: Int = 0
    private var vadSkippedChunks: Int = 0
    private var droppedChunks: Int = 0
    private var droppedFrames: Int = 0

    private var lastInputWave: List<Float> = emptyList()
    private var lastOutputWave: List<Float> = emptyList()
    private val structuredLogs = ArrayDeque<String>(24)

    init {
        logStructured("INFO", "RealtimeVoiceConverter initialized", "\"chunk_ms\":$chunkMs,\"overlap_ms\":$overlapMs,\"sample_rate\":$SAMPLE_RATE_HZ,\"is_enabled\":$isEnabled")
    }

    fun setEnabled(enabled: Boolean): ConverterTelemetrySnapshot = synchronized(lock) {
        isEnabled = enabled
        resetAudioCacheLocked()
        edgeEngine.resetState(if (enabled) "stream_start" else "stream_stop")
        logStructured("INFO", "Voice converter state updated", "\"is_enabled\":$isEnabled,\"preset_id\":\"$activePresetId\",\"state_resets\":${edgeEngine.getStateResetCount()}")
        snapshotLocked()
    }

    fun switchEdgeBackend(backend: EdgeRuntimeBackend): ConverterTelemetrySnapshot = synchronized(lock) {
        edgeEngine.switchBackend(backend)
        logStructured("INFO", "Edge inference backend switched", "\"backend\":\"${backend.name}\",\"quantization\":\"${edgeEngine.quantization}\"")
        snapshotLocked()
    }

    fun resetEdgeEngineState(reason: String = "manual"): ConverterTelemetrySnapshot = synchronized(lock) {
        resetAudioCacheLocked()
        edgeEngine.resetState(reason)
        logStructured("INFO", "Edge inference state tensors reset", "\"reason\":\"$reason\",\"reset_count\":${edgeEngine.getStateResetCount()}")
        snapshotLocked()
    }

    fun setVadEnabled(enabled: Boolean): ConverterTelemetrySnapshot = synchronized(lock) {
        vadEnabled = enabled
        logStructured("INFO", "VAD silence gate updated", "\"vad_enabled\":$vadEnabled")
        snapshotLocked()
    }

    fun setPeakLimit(limit: Float): ConverterTelemetrySnapshot = synchronized(lock) {
        peakLimit = limit.coerceIn(0.50f, 1.00f)
        logStructured("INFO", "Peak limiter ceiling updated", "\"peak_limit\":$peakLimit")
        snapshotLocked()
    }

    fun configureChunking(newChunkMs: Int, newOverlapMs: Int = overlapMs): ConverterTelemetrySnapshot = synchronized(lock) {
        chunkMs = newChunkMs.coerceIn(80, 320)
        overlapMs = newOverlapMs.coerceIn(0, (chunkMs / 2) - 4)
        chunkSamples = (SAMPLE_RATE_HZ * chunkMs) / 1000
        overlapSamples = (SAMPLE_RATE_HZ * overlapMs) / 1000
        ringBuffer = Float32RingBuffer(chunkSamples * maxBufferChunks)
        resetAudioCacheLocked()
        edgeEngine.resetState("reconfigure_chunking")
        logStructured("INFO", "Reconfigured ring buffer", "\"chunk_ms\":$chunkMs,\"overlap_ms\":$overlapMs,\"chunk_samples\":$chunkSamples")
        snapshotLocked()
    }

    fun switchPreset(presetId: String): ConverterTelemetrySnapshot = synchronized(lock) {
        val compat = presetManager.validateCompatibility(presetId)
        if (!compat.isCompatible) {
            logStructured("WARNING", "Rejected incompatible preset", "\"preset_id\":\"$presetId\",\"reason\":\"${compat.reason}\"")
            return snapshotLocked()
        }
        val prev = activePresetId
        val selected = presetManager.setActivePreset(presetId)
        activePresetId = selected.presetId
        if (prev != activePresetId) {
            presetSwitchCount++
            edgeEngine.resetState("preset_switch:$activePresetId")
        }
        logStructured(
            "INFO",
            "Switched speaker preset without base model reload",
            "\"previous\":\"$prev\",\"preset_id\":\"$activePresetId\",\"category\":\"${selected.category.label}\",\"base_model_load_count\":$baseModelLoadCount,\"switch_count\":$presetSwitchCount"
        )
        snapshotLocked()
    }

    fun reset(): ConverterTelemetrySnapshot = synchronized(lock) {
        ringBuffer.clear()
        resetAudioCacheLocked()
        edgeEngine.resetState("manual_reset")
        logStructured("INFO", "Streaming buffer & cache reset", "\"chunk_ms\":$chunkMs")
        snapshotLocked()
    }

    fun getSnapshot(): ConverterTelemetrySnapshot = synchronized(lock) { snapshotLocked() }

    /**
     * Ingests normalized float32 PCM frames ([-1.0, 1.0]) at 16000 Hz and returns converted chunks.
     */
    fun processFrames(
        pcmFrames: FloatArray,
        simulatedLagMs: Long = 0L,
        simulateInferenceFault: Boolean = false
    ): Pair<List<FloatArray>, ConverterTelemetrySnapshot> = synchronized(lock) {
        if (pcmFrames.isEmpty()) return Pair(emptyList(), snapshotLocked())

        val droppedOnPush = ringBuffer.push(pcmFrames)
        if (droppedOnPush > 0) {
            droppedFrames += droppedOnPush
            droppedChunks += max(1, droppedOnPush / chunkSamples)
            logStructured(
                "WARNING",
                "Ring buffer overrun: dropped oldest PCM frames",
                "\"dropped_frames\":$droppedOnPush,\"total_dropped\":$droppedFrames"
            )
        }

        val outputs = mutableListOf<FloatArray>()
        while (true) {
            val backlogChunks = ringBuffer.size / chunkSamples
            if (backlogChunks > maxBufferChunks - 1) {
                val stale = ringBuffer.popChunk(chunkSamples) ?: break
                droppedChunks++
                droppedFrames += stale.size
                logStructured(
                    "WARNING",
                    "Dropped stale audio chunk due to deadline lag",
                    "\"backlog_chunks\":$backlogChunks,\"total_dropped_chunks\":$droppedChunks"
                )
                continue
            }

            val chunk = ringBuffer.popChunk(chunkSamples) ?: break
            lastInputWave = downsampleForPreview(chunk)
            val startNs = System.nanoTime()

            if (simulatedLagMs > 0L) {
                // Synthetic processing jitter check for overrun telemetry testing
                val spinUntil = startNs + (simulatedLagMs * 1_000_000L)
                while (System.nanoTime() < spinUntil) {
                    // Busy-wait short duration in test simulation
                }
            }

            val speechStats = AudioPipelineDsp.isSpeechFrame(
                frame = chunk,
                sampleRate = SAMPLE_RATE_HZ,
                energyThreshold = vadRmsThreshold
            )
            lastRmsEnergy = speechStats.rmsEnergy
            lastZeroCrossingRate = speechStats.zeroCrossingRate

            val converted: FloatArray = when {
                !isEnabled -> chunk
                vadEnabled && !(speechStats.isSpeech && vadHook(chunk, SAMPLE_RATE_HZ, vadRmsThreshold)) -> {
                    vadSkippedChunks++
                    prevSample = 0f
                    logStructured("DEBUG", "VAD skipped silence chunk", "\"vad_skipped\":$vadSkippedChunks,\"rms\":$lastRmsEnergy,\"zcr\":$lastZeroCrossingRate")
                    FloatArray(chunk.size)
                }
                else -> {
                    val preset = presetManager.getActivePreset()
                    val edgeResult = edgeEngine.infer(
                        audioChunk = chunk,
                        speakerEmbedding = preset.embeddingVector,
                        pitchRatio = preset.pitchRatio,
                        brightness = preset.brightness,
                        simulateFault = simulateInferenceFault
                    )
                    if (edgeResult.fallbackPassthrough) {
                        logStructured(
                            "ERROR",
                            "Edge inference error recovered via safe passthrough",
                            "\"backend\":\"${edgeResult.backendUsed.name}\",\"error\":\"${edgeResult.errorMessage}\",\"recoveries\":${edgeEngine.errorRecoveryCount}"
                        )
                    } else {
                        stepIndex++
                        prevSample = edgeResult.audioChunk.lastOrNull() ?: 0f
                    }
                    edgeResult.audioChunk
                }
            }

            val crossfaded = applyOverlapCrossfade(converted)
            val limiterResult = AudioPipelineDsp.normalizeAndLimit(crossfaded, peakLimit = peakLimit)
            lastOutputPeak = limiterResult.outputPeak
            if (limiterResult.limiterEngaged) {
                limiterEngagedCount++
            }
            lastOutputWave = downsampleForPreview(limiterResult.audio)

            val elapsedMs = AudioPipelineDsp.measureLatencyMs(startNs, System.nanoTime())
            recordInferenceLatency(elapsedMs)
            outputs.add(limiterResult.audio)
        }

        Pair(outputs, snapshotLocked())
    }

    private fun applyOverlapCrossfade(chunk: FloatArray): FloatArray {
        val overlap = min(overlapSamples, chunk.size)
        if (overlap <= 0) return chunk
        val out = AudioPipelineDsp.applyCrossfade(
            prevTail = overlapTail,
            currentChunk = chunk,
            overlapSamples = overlap
        )
        overlapTail = out.copyOfRange(out.size - overlap, out.size)
        return out
    }

    private fun recordInferenceLatency(durationMs: Double) {
        lastInferenceMs = durationMs
        if (recentDurations.size >= 32) recentDurations.removeFirst()
        recentDurations.addLast(durationMs)
        avgInferenceMs = recentDurations.average()
        maxInferenceMs = max(maxInferenceMs, durationMs)
        chunksProcessed++
    }

    private fun resetAudioCacheLocked() {
        stepIndex = 0
        prevSample = 0f
        overlapTail = FloatArray(0)
    }

    private fun downsampleForPreview(pcm: FloatArray, points: Int = 64): List<Float> {
        if (pcm.isEmpty()) return emptyList()
        val step = max(1, pcm.size / points)
        return (0 until min(points, pcm.size)).map { idx ->
            pcm[(idx * step).coerceIn(0, pcm.lastIndex)]
        }
    }

    private fun logStructured(level: String, message: String, fieldsJson: String) {
        val line = "{\"lvl\":\"$level\",\"msg\":\"$message\",$fieldsJson}"
        if (structuredLogs.size >= 24) structuredLogs.removeFirst()
        structuredLogs.addLast(line)
    }

    private fun snapshotLocked(): ConverterTelemetrySnapshot {
        val bufferFillPct = ((ringBuffer.size.toFloat() / ringBuffer.capacitySamples.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
        val e2eLatency = (chunkMs + overlapMs) + lastInferenceMs
        return ConverterTelemetrySnapshot(
            isEnabled = isEnabled,
            vadEnabled = vadEnabled,
            vadRmsThreshold = vadRmsThreshold,
            sampleRateHz = SAMPLE_RATE_HZ,
            chunkMs = chunkMs,
            overlapMs = overlapMs,
            peakLimit = peakLimit,
            lastRmsEnergy = lastRmsEnergy,
            lastZeroCrossingRate = lastZeroCrossingRate,
            lastOutputPeak = lastOutputPeak,
            limiterEngagedCount = limiterEngagedCount,
            bufferFillPct = bufferFillPct,
            lastInferenceMs = lastInferenceMs,
            avgInferenceMs = avgInferenceMs,
            maxInferenceMs = maxInferenceMs,
            estimatedE2eLatencyMs = e2eLatency,
            chunksProcessed = chunksProcessed,
            vadSkippedChunks = vadSkippedChunks,
            droppedChunks = droppedChunks,
            droppedFrames = droppedFrames,
            cache = StreamingCacheState(
                stepIndex = stepIndex,
                prevSample = prevSample,
                activePresetId = activePresetId,
                baseModelLoadCount = baseModelLoadCount,
                presetSwitchCount = presetSwitchCount,
                overlapTailSize = overlapTail.size
            ),
            edgeBackend = edgeEngine.activeBackend,
            edgeQuantization = edgeEngine.quantization,
            edgeStateChannels = edgeEngine.stateChannels,
            edgeStateStep = edgeEngine.getStateStepCount(),
            edgeStateResetCount = edgeEngine.getStateResetCount(),
            edgeStateNorm = edgeEngine.getStateTensorNorm(),
            edgeErrorRecoveryCount = edgeEngine.errorRecoveryCount,
            lastEdgeError = edgeEngine.lastErrorMessage,
            lastInputWave = lastInputWave,
            lastOutputWave = lastOutputWave,
            recentLogs = structuredLogs.toList()
        )
    }
}

/**
 * Generates normalized 16 kHz float32 PCM speech-like harmonic frames followed by a silence tail
 * to exercise VAD gating, crossfade overlap, and preset voice conversion.
 */
fun generateTest16kPcmStream(
    chunksCount: Int = 3,
    chunkMs: Int = RealtimeVoiceConverter.DEFAULT_CHUNK_MS,
    includeSilenceTail: Boolean = true
): FloatArray {
    val samplesPerChunk = (RealtimeVoiceConverter.SAMPLE_RATE_HZ * chunkMs) / 1000
    val totalChunks = chunksCount + if (includeSilenceTail) 1 else 0
    val out = FloatArray(samplesPerChunk * totalChunks)
    val speechSamples = samplesPerChunk * chunksCount

    for (i in 0 until speechSamples) {
        val t = i.toDouble() / RealtimeVoiceConverter.SAMPLE_RATE_HZ.toDouble()
        val f0 = 155.0 + 35.0 * sin(2.0 * PI * 3.0 * t)
        val fundamental = sin(2.0 * PI * f0 * t)
        val harmonic2 = 0.45 * sin(2.0 * PI * (f0 * 2.0) * t)
        val harmonic3 = 0.22 * sin(2.0 * PI * (f0 * 3.0) * t)
        val env = 0.55 + 0.35 * sin(2.0 * PI * 4.5 * t)
        out[i] = ((fundamental + harmonic2 + harmonic3) * 0.45 * env).toFloat().coerceIn(-1f, 1f)
    }
    // Remaining silence tail stays ~0.0002f to trigger VAD skip
    for (i in speechSamples until out.size) {
        out[i] = 0.0002f * sin(i.toDouble()).toFloat()
    }
    return out
}

/**
 * Plays normalized float32 [-1.0, 1.0] 16000 Hz PCM chunks via Android AudioTrack.
 */
suspend fun playConverted16kPcmChunks(chunks: List<FloatArray>) = withContext(Dispatchers.Default) {
    if (chunks.isEmpty()) return@withContext
    val totalSamples = chunks.sumOf { it.size }
    if (totalSamples == 0) return@withContext

    val pcm16 = ShortArray(totalSamples)
    var offset = 0
    for (chunk in chunks) {
        for (s in chunk) {
            pcm16[offset++] = (s.coerceIn(-1f, 1f) * 28000f).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    var track: AudioTrack? = null
    try {
        val minBuf = AudioTrack.getMinBufferSize(
            RealtimeVoiceConverter.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RealtimeVoiceConverter.SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track.play()
        var offset = 0
        val step = 1600
        while (offset < pcm16.size) {
            val count = min(step, pcm16.size - offset)
            track.write(pcm16, offset, count)
            offset += count
        }
        track.stop()
    } catch (_: Throwable) {
        // Safely ignore in headless/unit-test environments
    } finally {
        try {
            track?.release()
        } catch (_: Throwable) {
            // Ignore
        }
    }
}

fun formatLatencyMs(ms: Double): String = String.format(Locale.US, "%.2f ms", ms)
