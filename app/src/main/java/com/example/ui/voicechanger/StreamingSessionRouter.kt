package com.example.ui.voicechanger

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class StreamingClientPacket(
    val sessionId: String,
    val presetId: String,
    val pcmFrames: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StreamingClientPacket) return false
        return sessionId == other.sessionId &&
            presetId == other.presetId &&
            pcmFrames.contentEquals(other.pcmFrames)
    }

    override fun hashCode(): Int {
        var result = sessionId.hashCode()
        result = 31 * result + presetId.hashCode()
        result = 31 * result + pcmFrames.contentHashCode()
        return result
    }
}

data class StreamingPacketResponse(
    val sessionId: String,
    val presetId: String,
    val sequenceId: Int,
    val convertedChunks: List<FloatArray>,
    val processingMs: Double,
    val droppedFrames: Int,
    val voiceActive: Boolean,
    val telemetryJson: String
)

data class SessionRouterUiState(
    val activeSessionIds: List<String> = emptyList(),
    val currentSessionId: String = "ws_sess_01",
    val sequenceId: Int = 0,
    val lastProcessingMs: Double = 0.0,
    val lastDroppedFrames: Int = 0,
    val lastVoiceActive: Boolean = false,
    val teardownCount: Int = 0,
    val lastTelemetryJson: String = "{\"status\":\"idle\",\"endpoint\":\"/ws/voice-convert/{session_id}\"}"
)

private class PerSessionContext(
    val sessionId: String,
    val converter: RealtimeVoiceConverter,
    var sequenceId: Int = 0
)

/**
 * Step-5 WebSocket / WebRTC Streaming Session Router:
 * Routes client PCM chunks by `session_id` + `preset_id` through dedicated per-session
 * `RealtimeVoiceConverter` pipelines with VAD, latency tracking, and teardown cleanup.
 */
class StreamingSessionRouter(
    private val presetManagerFactory: () -> PresetVoiceManager = { PresetVoiceManager() }
) {
    private val sessions = ConcurrentHashMap<String, PerSessionContext>()
    private var teardownCount: Int = 0
    private var lastResponse: StreamingPacketResponse? = null

    fun openSession(sessionId: String, presetId: String): SessionRouterUiState {
        val ctx = sessions.computeIfAbsent(sessionId) {
            val converter = RealtimeVoiceConverter(presetManager = presetManagerFactory()).apply {
                setEnabled(true)
                switchPreset(presetId)
            }
            PerSessionContext(sessionId = sessionId, converter = converter)
        }
        if (ctx.converter.getSnapshot().cache.activePresetId != presetId) {
            ctx.converter.switchPreset(presetId)
        }
        return snapshot(currentSessionId = sessionId)
    }

    fun routePacket(packet: StreamingClientPacket): Pair<StreamingPacketResponse, SessionRouterUiState> {
        val startNs = System.nanoTime()
        val ctx = sessions.computeIfAbsent(packet.sessionId) {
            val converter = RealtimeVoiceConverter(presetManager = presetManagerFactory()).apply {
                setEnabled(true)
                switchPreset(packet.presetId)
            }
            PerSessionContext(sessionId = packet.sessionId, converter = converter)
        }

        if (ctx.converter.getSnapshot().cache.activePresetId != packet.presetId) {
            ctx.converter.switchPreset(packet.presetId)
        }

        val vadResult = AudioPipelineDsp.isSpeechFrame(
            frame = packet.pcmFrames,
            sampleRate = RealtimeVoiceConverter.SAMPLE_RATE_HZ
        )
        val droppedBefore = ctx.converter.getSnapshot().droppedFrames
        val (convertedChunks, afterSnapshot) = ctx.converter.processFrames(packet.pcmFrames)
        val droppedDelta = (afterSnapshot.droppedFrames - droppedBefore).coerceAtLeast(0)

        val processingMs = AudioPipelineDsp.measureLatencyMs(startNs, System.nanoTime())
        ctx.sequenceId++

        val telemetryJson = String.format(
            Locale.US,
            "{\"session_id\":\"%s\",\"preset_id\":\"%s\",\"seq\":%d,\"processing_ms\":%.3f,\"dropped_frames\":%d,\"voice_active\":%s,\"chunks\":%d}",
            packet.sessionId,
            afterSnapshot.cache.activePresetId,
            ctx.sequenceId,
            processingMs,
            droppedDelta,
            vadResult.isSpeech,
            convertedChunks.size
        )

        val response = StreamingPacketResponse(
            sessionId = packet.sessionId,
            presetId = afterSnapshot.cache.activePresetId,
            sequenceId = ctx.sequenceId,
            convertedChunks = convertedChunks,
            processingMs = processingMs,
            droppedFrames = droppedDelta,
            voiceActive = vadResult.isSpeech,
            telemetryJson = telemetryJson
        )
        lastResponse = response
        return response to snapshot(currentSessionId = packet.sessionId)
    }

    /**
     * Enforces session teardown and resource cleanup on WebSocket/WebRTC disconnect.
     */
    fun teardownSession(sessionId: String, reason: String = "disconnect"): SessionRouterUiState {
        val removed = sessions.remove(sessionId)
        if (removed != null) {
            removed.converter.setEnabled(false)
            removed.converter.reset()
            removed.converter.edgeEngine.resetState("teardown:$reason")
            teardownCount++
            lastResponse = null
        }
        return snapshot(currentSessionId = sessionId).copy(
            lastTelemetryJson = "{\"event\":\"session_teardown\",\"session_id\":\"$sessionId\",\"reason\":\"$reason\",\"teardown_count\":$teardownCount}"
        )
    }

    fun snapshot(currentSessionId: String = "ws_sess_01"): SessionRouterUiState {
        val last = lastResponse
        return SessionRouterUiState(
            activeSessionIds = sessions.keys().toList().sorted(),
            currentSessionId = currentSessionId,
            sequenceId = last?.sequenceId ?: 0,
            lastProcessingMs = last?.processingMs ?: 0.0,
            lastDroppedFrames = last?.droppedFrames ?: 0,
            lastVoiceActive = last?.voiceActive ?: false,
            teardownCount = teardownCount,
            lastTelemetryJson = last?.telemetryJson
                ?: "{\"status\":\"ready\",\"active_sessions\":${sessions.size},\"endpoint\":\"/ws/voice-convert/{session_id}\"}"
        )
    }
}
