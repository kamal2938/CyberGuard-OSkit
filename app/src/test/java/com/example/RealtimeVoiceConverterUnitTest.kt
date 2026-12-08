package com.example

import com.example.ui.voicechanger.CloningGuardResult
import com.example.ui.voicechanger.PresetVoiceManager
import com.example.ui.voicechanger.RealtimeVoiceConverter
import com.example.ui.voicechanger.VoiceCategory
import com.example.ui.voicechanger.VoiceCloningBlockedException
import com.example.ui.voicechanger.generateTest16kPcmStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RealtimeVoiceConverterUnitTest {

    @Test
    fun `verify step 1 realtime voice converter ring buffer presets vad drop protection and safe enabled flag`() {
        val converter = RealtimeVoiceConverter(initialChunkMs = 160, initialOverlapMs = 20)
        val initial = converter.getSnapshot()
        assertFalse(initial.isEnabled)
        assertEquals(16000, initial.sampleRateHz)
        assertEquals(160, initial.chunkMs)
        assertEquals(20, initial.overlapMs)
        assertEquals(1, initial.cache.baseModelLoadCount)

        // Disabled passthrough keeps frames unmodified & safe
        val speechChunk = generateTest16kPcmStream(chunksCount = 1, chunkMs = 160, includeSilenceTail = false)
        val (bypassChunks, bypassState) = converter.processFrames(speechChunk)
        assertEquals(1, bypassChunks.size)
        assertEquals(2560, bypassChunks[0].size)
        assertEquals(1, bypassState.chunksProcessed)

        // Enable conversion & switch preset_id without reloading base model
        converter.setEnabled(true)
        val switched = converter.switchPreset("male_01")
        assertTrue(switched.isEnabled)
        assertEquals("male_01", switched.cache.activePresetId)
        assertEquals(1, switched.cache.baseModelLoadCount)
        assertEquals(1, switched.cache.presetSwitchCount)

        // Feed 3 speech chunks + 1 silence chunk -> VAD hook skips silence chunk
        val stream = generateTest16kPcmStream(chunksCount = 3, chunkMs = 160, includeSilenceTail = true)
        val (convertedChunks, afterStream) = converter.processFrames(stream)
        assertTrue(convertedChunks.isNotEmpty())
        assertEquals(1, afterStream.vadSkippedChunks)
        assertTrue(afterStream.estimatedE2eLatencyMs >= 160.0)
        assertTrue(afterStream.lastInferenceMs >= 0.0)

        // Buffer drop protection when burst exceeds ring buffer / real-time budget
        val hugeBurst = generateTest16kPcmStream(chunksCount = 6, chunkMs = 160, includeSilenceTail = false)
        val (_, afterBurst) = converter.processFrames(hugeBurst)
        assertTrue(afterBurst.droppedChunks > 0 || afterBurst.droppedFrames > 0)
    }

    @Test
    fun `verify step 2 preset voice manager categories npy parsing compatibility and cloning block`() {
        val manager = PresetVoiceManager()
        assertEquals(2, manager.listPresets(VoiceCategory.MALE).size)
        assertEquals(2, manager.listPresets(VoiceCategory.FEMALE).size)
        assertEquals(2, manager.listPresets(VoiceCategory.NEUTRAL).size)

        val compat = manager.validateCompatibility("female_01")
        assertTrue(compat.isCompatible)
        manager.setActivePreset("female_01")
        val emb = manager.getActiveEmbedding()
        assertEquals(8, emb.size)
        assertEquals("female_01", manager.getActivePreset().presetId)

        // Verify arbitrary user audio upload for cloning real people / celebrities is blocked
        val blockedResult = manager.validateUploadRequest("celebrity_voice_clip.wav", isCloningRequest = false)
        assertTrue(blockedResult is CloningGuardResult.Blocked)

        var threwOnCloning = false
        try {
            manager.inspectOrThrowOnCloningAttempt("person_sample.mp3", isCloningRequest = true)
        } catch (_: VoiceCloningBlockedException) {
            threwOnCloning = true
        }
        assertTrue(threwOnCloning)

        // Verify .npy float32 parser decodes precomputed vectors cleanly
        val headerBase = "{'descr': '<f4', 'fortran_order': False, 'shape': (8,), }"
        val totalHeader = (10 + headerBase.length + 1)
        val pad = (64 - (totalHeader % 64)) % 64
        val headerBytes = (headerBase + " ".repeat(pad) + "\n").toByteArray(Charsets.UTF_8)
        val buf = ByteBuffer.allocate(10 + headerBytes.size + 32).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(byteArrayOf(0x93.toByte(), 'N'.code.toByte(), 'U'.code.toByte(), 'M'.code.toByte(), 'P'.code.toByte(), 'Y'.code.toByte()))
        buf.put(1.toByte())
        buf.put(0.toByte())
        buf.putShort(headerBytes.size.toShort())
        buf.put(headerBytes)
        for (i in 1..8) buf.putFloat(i * 0.1f)

        val parsedVec = PresetVoiceManager.parseNpyFloatVector(buf.array())
        assertEquals(8, parsedVec.size)
        assertEquals(0.1f, parsedVec[0], 0.0001f)
        assertEquals(0.8f, parsedVec[7], 0.0001f)
    }

    @Test
    fun `verify step 3 audio dsp preprocessing and postprocessing functions`() {
        val speech = generateTest16kPcmStream(chunksCount = 1, chunkMs = 80, includeSilenceTail = false)
        val silence = FloatArray(1280) { 0.0002f }

        val speechRes = com.example.ui.voicechanger.AudioPipelineDsp.isSpeechFrame(speech, 16000, 0.012f)
        val silenceRes = com.example.ui.voicechanger.AudioPipelineDsp.isSpeechFrame(silence, 16000, 0.012f)
        assertTrue(speechRes.isSpeech)
        assertTrue(speechRes.zeroCrossingRate > 0f)
        assertFalse(silenceRes.isSpeech)

        val prevTail = FloatArray(320) { 0.5f }
        val currentChunk = FloatArray(640) { -0.5f }
        val faded = com.example.ui.voicechanger.AudioPipelineDsp.applyCrossfade(prevTail, currentChunk, 320)
        assertEquals(0.5f, faded[0], 0.01f)
        assertEquals(-0.5f, faded[320], 0.01f)

        val hot = floatArrayOf(1.9f, -1.75f, 0.35f)
        val limited = com.example.ui.voicechanger.AudioPipelineDsp.normalizeAndLimit(hot, peakLimit = 0.95f)
        assertTrue(limited.limiterEngaged)
        assertTrue(limited.outputPeak <= 0.95f)

        val latency = com.example.ui.voicechanger.AudioPipelineDsp.measureLatencyMs(2_000_000L, 14_750_000L)
        assertEquals(12.75, latency, 0.001)
    }

    @Test
    fun `verify step 4 edge voice inference engine state tensors backend switching and fault recovery`() {
        val engine = com.example.ui.voicechanger.EdgeVoiceInferenceEngine()
        val chunk = generateTest16kPcmStream(chunksCount = 1, chunkMs = 80, includeSilenceTail = false)
        val emb = floatArrayOf(-0.52f, -0.34f, 0.28f, 0.84f, -0.21f, 0.19f, -0.44f, 0.62f)

        val r1 = engine.infer(chunk, emb, pitchRatio = 0.82f, brightness = -0.12f)
        val r2 = engine.infer(chunk, emb, pitchRatio = 0.82f, brightness = -0.12f)
        assertFalse(r1.fallbackPassthrough)
        assertEquals(2, r2.stateStep)
        assertTrue(r2.inferenceMs >= 0.0)

        engine.switchBackend(com.example.ui.voicechanger.EdgeRuntimeBackend.ONNX_RUNTIME_INT8)
        assertEquals(0, engine.getStateStepCount())
        assertTrue(engine.getStateResetCount() >= 1)

        // Faulty inference falls back safely to passthrough without crashing
        val converter = RealtimeVoiceConverter(edgeEngine = engine)
        converter.setEnabled(true)
        val (out, snap) = converter.processFrames(
            generateTest16kPcmStream(chunksCount = 1, chunkMs = 160, includeSilenceTail = false),
            simulateInferenceFault = true
        )
        assertEquals(1, out.size)
        assertEquals(1, snap.edgeErrorRecoveryCount)
        assertTrue(snap.lastEdgeError != null)
    }

    @Test
    fun `verify step 5 streaming session router packet telemetry and disconnect teardown`() {
        val router = com.example.ui.voicechanger.StreamingSessionRouter()
        val speechChunk = generateTest16kPcmStream(chunksCount = 1, chunkMs = 160, includeSilenceTail = false)
        val silenceChunk = FloatArray(2560) { 0.0001f }

        val (speechResp, speechState) = router.routePacket(
            com.example.ui.voicechanger.StreamingClientPacket(
                sessionId = "sess_alpha",
                presetId = "male_01",
                pcmFrames = speechChunk
            )
        )
        assertEquals("sess_alpha", speechResp.sessionId)
        assertEquals("male_01", speechResp.presetId)
        assertTrue(speechResp.voiceActive)
        assertTrue(speechResp.processingMs >= 0.0)
        assertEquals(1, speechResp.sequenceId)
        assertTrue(speechState.activeSessionIds.contains("sess_alpha"))

        val (silenceResp, _) = router.routePacket(
            com.example.ui.voicechanger.StreamingClientPacket(
                sessionId = "sess_alpha",
                presetId = "female_01",
                pcmFrames = silenceChunk
            )
        )
        assertEquals("female_01", silenceResp.presetId)
        assertFalse(silenceResp.voiceActive)
        assertEquals(2, silenceResp.sequenceId)

        val afterTeardown = router.teardownSession("sess_alpha", reason = "client_disconnect")
        assertFalse(afterTeardown.activeSessionIds.contains("sess_alpha"))
        assertEquals(1, afterTeardown.teardownCount)
    }

    @Test
    fun `verify step 6 voice safety controller gating active indicator and live notice`() {
        val safety = com.example.ui.voicechanger.VoiceSafetyController(initialPresetId = "male_01")
        val blocked = safety.setVoiceConversionActive(true, presetId = "female_01")
        assertFalse(blocked.allowed)
        assertTrue(blocked.requiresAcknowledgment)
        assertFalse(blocked.status.voiceConversionActive)
        assertFalse(blocked.status.prominentIndicatorVisible)

        safety.acknowledgeDisclosure(true)
        val enabled = safety.setVoiceConversionActive(true, presetId = "female_01")
        assertTrue(enabled.allowed)
        assertTrue(enabled.status.voiceConversionActive)
        assertTrue(enabled.status.prominentIndicatorVisible)
        assertTrue(enabled.status.participantNoticeRequired)
        assertTrue(enabled.status.indicatorBannerText.contains("female_01"))

        val revoked = safety.revokeDisclosure()
        assertFalse(revoked.disclosureAcknowledged)
        assertFalse(revoked.voiceConversionActive)
        assertFalse(revoked.prominentIndicatorVisible)
    }

    @Test
    fun `verify step 7 20ms frame benchmark suite metrics integrity and json export`() {
        val report = com.example.ui.voicechanger.ConverterBenchmarkRunner.runComparisonSuite(
            presetId = "male_01",
            frameMs = 20
        )
        assertTrue(report.allIntegrityPassed)
        assertEquals(3, report.profiles.size)
        report.profiles.forEach { profile ->
            assertEquals(0, profile.nanOrInfCount)
            assertTrue(profile.outputSampleCount > 0)
            assertTrue(profile.minLatencyMs <= profile.avgLatencyMs)
            assertTrue(profile.avgLatencyMs <= profile.maxLatencyMs)
            assertTrue(profile.p95LatencyMs >= profile.minLatencyMs)
        }
        assertTrue(report.exportedJson.contains("\"frame_interval_ms\":20"))
        assertTrue(report.exportedJson.contains("\"nan_or_inf\":0"))
    }

    @Test
    fun `verify live mic pcm16 normalization conversion and real frame routing`() {
        val rawPcm16 = ShortArray(320) { idx ->
            (kotlin.math.sin(2.0 * kotlin.math.PI * 220.0 * idx / 16000.0) * 18000.0).toInt().toShort()
        }
        val normalized = com.example.ui.voicechanger.LiveMicVoiceEngine.pcm16ToNormalizedFloat(rawPcm16, rawPcm16.size)
        assertEquals(320, normalized.size)
        assertTrue(normalized.all { it in -1.0f..1.0f })
        assertTrue(com.example.ui.voicechanger.LiveMicVoiceEngine.computeRms(normalized) > 0.1f)

        val roundTrip16 = com.example.ui.voicechanger.LiveMicVoiceEngine.normalizedFloatToPcm16(normalized)
        assertEquals(320, roundTrip16.size)

        val converter = RealtimeVoiceConverter()
        converter.setEnabled(true)
        converter.switchPreset("female_01")
        // Feed 8 x 20ms live mic frames = 160ms chunk
        var totalChunks = 0
        repeat(8) {
            val (chunks, _) = converter.processFrames(normalized)
            totalChunks += chunks.size
        }
        assertTrue(totalChunks >= 1)
    }
}
