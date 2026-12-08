package com.example.ui.voicechanger

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tanh

data class SpeechFrameAnalysis(
    val isSpeech: Boolean,
    val rmsEnergy: Float,
    val zeroCrossingRate: Float
)

data class PeakLimiterResult(
    val audio: FloatArray,
    val inputPeak: Float,
    val outputPeak: Float,
    val limiterEngaged: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PeakLimiterResult) return false
        return inputPeak == other.inputPeak &&
            outputPeak == other.outputPeak &&
            limiterEngaged == other.limiterEngaged &&
            audio.contentEquals(other.audio)
    }

    override fun hashCode(): Int {
        var result = audio.contentHashCode()
        result = 31 * result + inputPeak.hashCode()
        result = 31 * result + outputPeak.hashCode()
        result = 31 * result + limiterEngaged.hashCode()
        return result
    }
}

/**
 * Step-3 Modular Audio Pre-Processing & Post-Processing DSP Pipeline.
 */
object AudioPipelineDsp {

    /**
     * 1. Lightweight RMS energy + Zero-Crossing Rate (ZCR) VAD check so silent frames bypass inference.
     */
    fun isSpeechFrame(
        frame: FloatArray,
        sampleRate: Int = RealtimeVoiceConverter.SAMPLE_RATE_HZ,
        energyThreshold: Float = 0.012f,
        minZcr: Float = 0.005f,
        maxZcr: Float = 0.65f
    ): SpeechFrameAnalysis {
        val _sr = sampleRate // Kept explicit for sample-rate-aware callers
        if (frame.isEmpty()) {
            return SpeechFrameAnalysis(isSpeech = false, rmsEnergy = 0f, zeroCrossingRate = 0f)
        }
        var sumSq = 0.0
        for (sample in frame) {
            sumSq += sample * sample
        }
        val rms = sqrt(sumSq / frame.size).toFloat()
        if (frame.size < 2) {
            return SpeechFrameAnalysis(
                isSpeech = rms >= energyThreshold,
                rmsEnergy = rms,
                zeroCrossingRate = 0f
            )
        }

        var crossings = 0
        for (i in 1 until frame.size) {
            if ((frame[i] < 0f) != (frame[i - 1] < 0f)) {
                crossings++
            }
        }
        val zcr = crossings.toFloat() / (frame.size - 1).toFloat()
        val isSpeech = rms >= energyThreshold && zcr in minZcr..maxZcr
        return SpeechFrameAnalysis(
            isSpeech = isSpeech,
            rmsEnergy = rms,
            zeroCrossingRate = zcr
        )
    }

    /**
     * 2. Smooth Hann-windowed crossfade to eliminate boundary artifacts between chunks.
     */
    fun applyCrossfade(
        prevTail: FloatArray,
        currentChunk: FloatArray,
        overlapSamples: Int
    ): FloatArray {
        val out = currentChunk.copyOf()
        val overlap = min(overlapSamples, min(out.size, prevTail.size))
        if (overlap <= 0) return out

        val tailOffset = prevTail.size - overlap
        for (i in 0 until overlap) {
            val fadeIn = (0.5 * (1.0 - cos(PI * i / overlap))).toFloat()
            val fadeOut = 1f - fadeIn
            out[i] = (prevTail[tailOffset + i] * fadeOut + out[i] * fadeIn).coerceIn(-1f, 1f)
        }
        return out
    }

    /**
     * 3. Safe soft-knee peak limiting & clipping protection so converted audio never clips speakers.
     */
    fun normalizeAndLimit(
        audio: FloatArray,
        peakLimit: Float = 0.95f
    ): PeakLimiterResult {
        require(peakLimit in 0.01f..1.0f) { "peakLimit must be in (0.01, 1.0], got $peakLimit" }
        if (audio.isEmpty()) {
            return PeakLimiterResult(audio = audio, inputPeak = 0f, outputPeak = 0f, limiterEngaged = false)
        }

        var inPeak = 0f
        for (s in audio) {
            val a = abs(s)
            if (a > inPeak) inPeak = a
        }

        val knee = peakLimit * 0.92f
        if (inPeak <= knee) {
            return PeakLimiterResult(
                audio = audio.copyOf(),
                inputPeak = inPeak,
                outputPeak = inPeak,
                limiterEngaged = false
            )
        }

        val limited = FloatArray(audio.size)
        var outPeak = 0f
        for (i in audio.indices) {
            val soft = (tanh((audio[i] / peakLimit).toDouble()) * peakLimit).toFloat()
            limited[i] = soft
            val a = abs(soft)
            if (a > outPeak) outPeak = a
        }

        if (outPeak > peakLimit && outPeak > 0f) {
            val scale = peakLimit / outPeak
            outPeak = 0f
            for (i in limited.indices) {
                limited[i] = (limited[i] * scale).coerceIn(-peakLimit, peakLimit)
                val a = abs(limited[i])
                if (a > outPeak) outPeak = a
            }
        }

        return PeakLimiterResult(
            audio = limited,
            inputPeak = inPeak,
            outputPeak = outPeak,
            limiterEngaged = true
        )
    }

    /**
     * 4. High-resolution monotonic nanosecond-to-millisecond latency timing helper.
     */
    fun measureLatencyMs(startNs: Long, endNs: Long): Double {
        val delta = max(0L, endNs - startNs)
        return delta / 1_000_000.0
    }
}
