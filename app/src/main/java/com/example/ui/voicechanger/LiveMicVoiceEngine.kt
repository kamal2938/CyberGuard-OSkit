package com.example.ui.voicechanger

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.min
import kotlin.math.sqrt

data class LiveMicState(
    val isCapturing: Boolean = false,
    val isPlayingBack: Boolean = false,
    val liveMonitorEnabled: Boolean = false,
    val micLevel: Float = 0f,
    val recordedSamples: Int = 0,
    val recordedSeconds: Double = 0.0,
    val statusText: String = "Tap Start Live Mic to speak and convert your voice in real time."
)

/**
 * Real-time Android microphone capture pipeline:
 * Phone Mic (`AudioRecord` @ 16 kHz) -> `RealtimeVoiceConverter` (Preset + DSP + Edge INT8)
 * -> Optional live low-latency `AudioTrack` monitor + echo-free Replay buffer.
 */
class LiveMicVoiceEngine(
    private val converter: RealtimeVoiceConverter
) {
    companion object {
        private const val SAMPLE_RATE = RealtimeVoiceConverter.SAMPLE_RATE_HZ
        private const val FRAME_SAMPLES = 320 // 20 ms frames @ 16 kHz
        private const val MAX_RECORDED_SAMPLES = SAMPLE_RATE * 60 // 60 sec safety cap

        fun pcm16ToNormalizedFloat(pcm16: ShortArray, count: Int): FloatArray {
            val out = FloatArray(count)
            for (i in 0 until count) {
                out[i] = (pcm16[i] / 32768.0f).coerceIn(-1.0f, 1.0f)
            }
            return out
        }

        fun normalizedFloatToPcm16(frames: FloatArray): ShortArray {
            val out = ShortArray(frames.size)
            for (i in frames.indices) {
                out[i] = (frames[i].coerceIn(-1.0f, 1.0f) * 32767.0f).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            return out
        }

        fun computeRms(frames: FloatArray): Float {
            if (frames.isEmpty()) return 0f
            var sumSq = 0.0
            for (s in frames) {
                sumSq += s * s
            }
            return sqrt(sumSq / frames.size).toFloat().coerceIn(0f, 1f)
        }
    }

    private var captureJob: Job? = null
    private var playbackJob: Job? = null
    @Volatile
    private var liveMonitorFlag: Boolean = false
    private val recordedBufferLock = Any()
    private val recordedSamplesList = ArrayList<Float>(SAMPLE_RATE * 10)

    fun setLiveMonitorEnabled(enabled: Boolean) {
        liveMonitorFlag = enabled
    }

    @SuppressLint("MissingPermission")
    fun startCapture(
        scope: CoroutineScope,
        liveMonitorEnabled: Boolean,
        onTelemetry: (ConverterTelemetrySnapshot) -> Unit,
        onState: (LiveMicState) -> Unit
    ) {
        stopCapture(onState)
        liveMonitorFlag = liveMonitorEnabled
        synchronized(recordedBufferLock) {
            recordedSamplesList.clear()
        }

        captureJob = scope.launch(Dispatchers.IO) {
            val minRecBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(FRAME_SAMPLES * 4)

            val recorder = createRecorderWithAecFallback(minRecBuf)
            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                try {
                    recorder?.release()
                } catch (_: Throwable) {
                }
                withContext(Dispatchers.Main) {
                    onState(
                        LiveMicState(
                            isCapturing = false,
                            liveMonitorEnabled = liveMonitorFlag,
                            statusText = "Microphone hardware could not be initialized on this device."
                        )
                    )
                }
                return@launch
            }

            var liveTrack: AudioTrack? = null
            val shortBuf = ShortArray(FRAME_SAMPLES)
            var uiEmitCounter = 0

            try {
                recorder.startRecording()
                withContext(Dispatchers.Main) {
                    onState(
                        LiveMicState(
                            isCapturing = true,
                            liveMonitorEnabled = liveMonitorFlag,
                            statusText = "Listening on phone mic (16 kHz)..."
                        )
                    )
                }

                while (isActive) {
                    val readCount = recorder.read(shortBuf, 0, FRAME_SAMPLES)
                    if (readCount <= 0) continue

                    val floatFrame = pcm16ToNormalizedFloat(shortBuf, readCount)
                    val level = computeRms(floatFrame)
                    val (convertedChunks, snapshot) = converter.processFrames(floatFrame)

                    if (convertedChunks.isNotEmpty()) {
                        synchronized(recordedBufferLock) {
                            for (chunk in convertedChunks) {
                                val remaining = MAX_RECORDED_SAMPLES - recordedSamplesList.size
                                if (remaining <= 0) break
                                val take = min(remaining, chunk.size)
                                for (i in 0 until take) {
                                    recordedSamplesList.add(chunk[i])
                                }
                            }
                        }

                        if (liveMonitorFlag) {
                            if (liveTrack == null) {
                                liveTrack = createStreamingTrack()
                                liveTrack?.play()
                            }
                            liveTrack?.let { track ->
                                for (chunk in convertedChunks) {
                                    val pcm16 = normalizedFloatToPcm16(chunk)
                                    track.write(pcm16, 0, pcm16.size)
                                }
                            }
                        } else if (liveTrack != null) {
                            try {
                                liveTrack?.stop()
                                liveTrack?.release()
                            } catch (_: Throwable) {
                            }
                            liveTrack = null
                        }
                    }

                    uiEmitCounter++
                    if (uiEmitCounter % 4 == 0 || convertedChunks.isNotEmpty()) {
                        val totalSamples = synchronized(recordedBufferLock) { recordedSamplesList.size }
                        val secs = totalSamples.toDouble() / SAMPLE_RATE.toDouble()
                        withContext(Dispatchers.Main) {
                            onTelemetry(snapshot)
                            onState(
                                LiveMicState(
                                    isCapturing = true,
                                    liveMonitorEnabled = liveMonitorFlag,
                                    micLevel = level,
                                    recordedSamples = totalSamples,
                                    recordedSeconds = secs,
                                    statusText = if (liveMonitorFlag) {
                                        String.format(Locale.US, "Live Mic -> Earphone Monitor ON (%.1fs)", secs)
                                    } else {
                                        String.format(Locale.US, "Recording & converting voice... (%.1fs)", secs)
                                    }
                                )
                            )
                        }
                    }
                }
            } catch (sec: SecurityException) {
                withContext(Dispatchers.Main) {
                    onState(
                        LiveMicState(
                            isCapturing = false,
                            liveMonitorEnabled = liveMonitorFlag,
                            statusText = "Microphone permission required: ${sec.message ?: "denied"}"
                        )
                    )
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    onState(
                        LiveMicState(
                            isCapturing = false,
                            liveMonitorEnabled = liveMonitorFlag,
                            statusText = "Mic pipeline stopped: ${t.message ?: "error"}"
                        )
                    )
                }
            } finally {
                try {
                    recorder.stop()
                } catch (_: Throwable) {
                }
                try {
                    recorder.release()
                } catch (_: Throwable) {
                }
                try {
                    liveTrack?.stop()
                    liveTrack?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stopCapture(onState: (LiveMicState) -> Unit) {
        captureJob?.cancel()
        captureJob = null
        val totalSamples = synchronized(recordedBufferLock) { recordedSamplesList.size }
        val secs = totalSamples.toDouble() / SAMPLE_RATE.toDouble()
        onState(
            LiveMicState(
                isCapturing = false,
                liveMonitorEnabled = liveMonitorFlag,
                micLevel = 0f,
                recordedSamples = totalSamples,
                recordedSeconds = secs,
                statusText = if (totalSamples > 0) {
                    String.format(Locale.US, "Captured %.1fs converted voice. Tap Play Converted to listen.", secs)
                } else {
                    "Microphone stopped."
                }
            )
        )
    }

    fun replayRecordedConvertedAudio(
        scope: CoroutineScope,
        onState: (LiveMicState) -> Unit
    ) {
        val snapshotArray: FloatArray = synchronized(recordedBufferLock) {
            if (recordedSamplesList.isEmpty()) return
            FloatArray(recordedSamplesList.size) { recordedSamplesList[it] }
        }
        playbackJob?.cancel()
        playbackJob = scope.launch(Dispatchers.IO) {
            val totalSamples = snapshotArray.size
            val secs = totalSamples.toDouble() / SAMPLE_RATE.toDouble()
            withContext(Dispatchers.Main) {
                onState(
                    LiveMicState(
                        isCapturing = false,
                        isPlayingBack = true,
                        liveMonitorEnabled = liveMonitorFlag,
                        recordedSamples = totalSamples,
                        recordedSeconds = secs,
                        statusText = String.format(Locale.US, "Playing converted voice (%.1fs)...", secs)
                    )
                )
            }

            var track: AudioTrack? = null
            try {
                track = createStreamingTrack()
                track?.play()
                val pcm16 = normalizedFloatToPcm16(snapshotArray)
                var offset = 0
                val step = 1600
                while (offset < pcm16.size && isActive) {
                    val count = min(step, pcm16.size - offset)
                    track?.write(pcm16, offset, count)
                    offset += count
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
                withContext(Dispatchers.Main) {
                    onState(
                        LiveMicState(
                            isCapturing = false,
                            isPlayingBack = false,
                            liveMonitorEnabled = liveMonitorFlag,
                            recordedSamples = totalSamples,
                            recordedSeconds = secs,
                            statusText = String.format(Locale.US, "Playback complete (%.1fs converted voice).", secs)
                        )
                    )
                }
            }
        }
    }

    fun shutdown() {
        captureJob?.cancel()
        captureJob = null
        playbackJob?.cancel()
        playbackJob = null
    }

    @SuppressLint("MissingPermission")
    private fun createRecorderWithAecFallback(bufferBytes: Int): AudioRecord? {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        return try {
            AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .build()
        } catch (_: Throwable) {
            try {
                AudioRecord.Builder()
                    .setAudioSource(MediaRecorder.AudioSource.MIC)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun createStreamingTrack(): AudioTrack? {
        val minOutBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(FRAME_SAMPLES * 4)

        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minOutBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            null
        }
    }
}
