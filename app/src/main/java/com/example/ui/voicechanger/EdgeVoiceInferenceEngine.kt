package com.example.ui.voicechanger

import kotlin.math.roundToInt
import kotlin.math.tanh

enum class EdgeRuntimeBackend(val label: String, val runtimeSignature: String) {
    TFLITE_INT8("TFLite INT8", "tflite.Interpreter(num_threads=2, quant=INT8)"),
    ONNX_RUNTIME_INT8("ONNX INT8", "ort.InferenceSession(CPUExecutionProvider, INT8)"),
    EDGE_DSP_Q8("Edge DSP Q8", "Quantized DSP Fallback Kernel (Q8)")
}

data class EdgeStreamingStateTensors(
    val stateH: FloatArray,
    val stateC: FloatArray,
    var prevSample: Float = 0f,
    var stepCount: Int = 0,
    var resetCount: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EdgeStreamingStateTensors) return false
        return stepCount == other.stepCount &&
            resetCount == other.resetCount &&
            prevSample == other.prevSample &&
            stateH.contentEquals(other.stateH) &&
            stateC.contentEquals(other.stateC)
    }

    override fun hashCode(): Int {
        var result = stateH.contentHashCode()
        result = 31 * result + stateC.contentHashCode()
        result = 31 * result + stepCount
        return result
    }
}

data class EdgeInferenceResult(
    val audioChunk: FloatArray,
    val inferenceMs: Double,
    val backendUsed: EdgeRuntimeBackend,
    val stateStep: Int,
    val fallbackPassthrough: Boolean = false,
    val errorMessage: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EdgeInferenceResult) return false
        return inferenceMs == other.inferenceMs &&
            backendUsed == other.backendUsed &&
            stateStep == other.stateStep &&
            fallbackPassthrough == other.fallbackPassthrough &&
            errorMessage == other.errorMessage &&
            audioChunk.contentEquals(other.audioChunk)
    }

    override fun hashCode(): Int {
        var result = audioChunk.contentHashCode()
        result = 31 * result + backendUsed.hashCode()
        result = 31 * result + stateStep
        return result
    }
}

/**
 * Step-4 EdgeVoiceInferenceEngine:
 * Fault-tolerant edge inference wrapper for quantized streaming Voice Conversion models
 * (structural equivalents for ONNX Runtime & TensorFlow Lite INT8 sessions on mobile hardware).
 */
class EdgeVoiceInferenceEngine(
    initialBackend: EdgeRuntimeBackend = EdgeRuntimeBackend.TFLITE_INT8,
    val stateChannels: Int = 32,
    val quantization: String = "INT8"
) {
    var activeBackend: EdgeRuntimeBackend = initialBackend
        private set

    private val state = EdgeStreamingStateTensors(
        stateH = FloatArray(stateChannels),
        stateC = FloatArray(stateChannels)
    )

    var totalInferences: Int = 0
        private set
    var errorRecoveryCount: Int = 0
        private set
    var lastInferenceMs: Double = 0.0
        private set
    var lastErrorMessage: String? = null
        private set

    fun getStateResetCount(): Int = state.resetCount
    fun getStateStepCount(): Int = state.stepCount
    fun getStateTensorNorm(): Float {
        var sum = 0.0
        for (v in state.stateH) sum += v * v
        return kotlin.math.sqrt(sum).toFloat()
    }

    fun switchBackend(backend: EdgeRuntimeBackend) {
        activeBackend = backend
        resetState("backend_switch:${backend.name}")
    }

    /**
     * Resets internal streaming state/cache tensors when starting/stopping or switching presets.
     */
    fun resetState(reason: String = "manual") {
        state.stateH.fill(0f)
        state.stateC.fill(0f)
        state.prevSample = 0f
        state.stepCount = 0
        state.resetCount++
        if (reason == "manual") {
            lastErrorMessage = null
        }
    }

    /**
     * Executes quantized streaming inference on `audioChunk` + `speakerEmbedding` while
     * maintaining `stateH`/`stateC` tensors across consecutive chunks and recovering safely on errors.
     */
    fun infer(
        audioChunk: FloatArray,
        speakerEmbedding: FloatArray,
        pitchRatio: Float = 1.0f,
        brightness: Float = 0.0f,
        simulateFault: Boolean = false
    ): EdgeInferenceResult {
        val startNs = System.nanoTime()
        return try {
            if (simulateFault) {
                throw IllegalStateException("Simulated INT8 NPU delegate fault / runtime timeout")
            }
            if (audioChunk.isEmpty()) {
                throw IllegalArgumentException("Empty audio_chunk")
            }
            if (speakerEmbedding.isEmpty()) {
                throw IllegalArgumentException("Empty speaker_embedding")
            }

            val n = audioChunk.size
            val out = FloatArray(n)
            val effectivePitch = pitchRatio.coerceIn(0.55f, 1.85f)
            val embDrive = (speakerEmbedding.firstOrNull()?.coerceIn(-1f, 1f) ?: 0f) * 0.03f
            var prev = state.prevSample
            var carry = state.stateH[0]

            for (i in 0 until n) {
                val raw0 = audioChunk[((i * effectivePitch) % n).toInt()]
                val srcPos = (i * effectivePitch) % n
                val idx0 = srcPos.toInt()
                val idx1 = (idx0 + 1) % n
                val frac = srcPos - idx0
                val s0 = if (raw0.isFinite()) raw0 else 0f
                val raw1 = audioChunk[idx1]
                val s1 = if (raw1.isFinite()) raw1 else 0f

                val interp = s0 * (1f - frac) + s1 * frac
                val high = interp - prev
                val mixed = interp + (brightness * 0.25f * high) + ((0.035f + embDrive * 0.1f) * carry)

                // Symmetric INT8 quantization step simulation
                val clipped = tanh(mixed.toDouble()).toFloat().coerceIn(-1f, 1f)
                val quantized = (clipped * 127f).roundToInt() / 127f
                out[i] = quantized
                prev = interp
                carry = 0.92f * carry + 0.08f * quantized
            }

            state.prevSample = prev
            state.stateH[0] = carry
            state.stateC[0] = prev
            state.stepCount++
            totalInferences++
            lastErrorMessage = null

            val elapsedMs = AudioPipelineDsp.measureLatencyMs(startNs, System.nanoTime())
            lastInferenceMs = elapsedMs
            EdgeInferenceResult(
                audioChunk = out,
                inferenceMs = elapsedMs,
                backendUsed = activeBackend,
                stateStep = state.stepCount,
                fallbackPassthrough = false,
                errorMessage = null
            )
        } catch (t: Throwable) {
            val elapsedMs = AudioPipelineDsp.measureLatencyMs(startNs, System.nanoTime())
            lastInferenceMs = elapsedMs
            errorRecoveryCount++
            lastErrorMessage = t.message ?: "Edge inference runtime error"
            resetState("runtime_error_recovery")

            val safePassthrough = FloatArray(audioChunk.size) { idx ->
                val v = audioChunk[idx]
                if (v.isFinite()) v.coerceIn(-1f, 1f) else 0f
            }
            EdgeInferenceResult(
                audioChunk = safePassthrough,
                inferenceMs = elapsedMs,
                backendUsed = activeBackend,
                stateStep = state.stepCount,
                fallbackPassthrough = true,
                errorMessage = lastErrorMessage
            )
        }
    }
}
