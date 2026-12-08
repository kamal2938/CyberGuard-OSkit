package com.example.ui.voicechanger

/**
 * Step-6 Safety & Transparency State Payload exposed directly to UI composables.
 */
data class SafetyStatusPayload(
    val voiceConversionActive: Boolean,
    val disclosureAcknowledged: Boolean,
    val activePresetId: String,
    val prominentIndicatorVisible: Boolean,
    val indicatorSeverity: String,
    val indicatorBannerText: String,
    val participantNoticeRequired: Boolean,
    val participantNoticePrompt: String,
    val termsPolicyTitle: String,
    val termsProhibitionSummary: String,
    val acknowledgedAtEpochMs: Long?,
    val otherPartyNotified: Boolean
)

data class SafetyActivationResult(
    val allowed: Boolean,
    val requiresAcknowledgment: Boolean,
    val reason: String,
    val status: SafetyStatusPayload
)

/**
 * Step-6 VoiceSafetyController:
 * Tracks `voice_conversion_active`, `disclosure_acknowledged`, and `active_preset_id`.
 * Blocks enabling real-time conversion until terms prohibiting impersonation, fraud,
 * and non-consensual deception (and requiring local law compliance) are explicitly acknowledged,
 * and supplies a prominent active indicator + other-party live interaction notice prompt.
 */
class VoiceSafetyController(
    initialPresetId: String = "neutral_01"
) {
    companion object {
        const val TERMS_POLICY_TITLE = "Voice Conversion Safety & Transparency Terms"
        const val TERMS_PROHIBITION_SUMMARY =
            "Prohibited: impersonating real individuals, committing fraud, or engaging in " +
                "non-consensual deception. Required: comply with all applicable local laws and " +
                "disclose synthetic voice modification during live interactions."
    }

    private var voiceConversionActive: Boolean = false
    private var disclosureAcknowledged: Boolean = false
    private var activePresetId: String = initialPresetId
    private var acknowledgedAtEpochMs: Long? = null
    private var otherPartyNotified: Boolean = false

    fun acknowledgeDisclosure(accepted: Boolean = true): SafetyStatusPayload {
        if (accepted) {
            disclosureAcknowledged = true
            acknowledgedAtEpochMs = System.currentTimeMillis()
        } else {
            disclosureAcknowledged = false
            voiceConversionActive = false
            acknowledgedAtEpochMs = null
            otherPartyNotified = false
        }
        return getStatusPayload()
    }

    fun revokeDisclosure(): SafetyStatusPayload {
        disclosureAcknowledged = false
        voiceConversionActive = false
        acknowledgedAtEpochMs = null
        otherPartyNotified = false
        return getStatusPayload()
    }

    fun setActivePreset(presetId: String): SafetyStatusPayload {
        if (presetId.isNotBlank()) {
            activePresetId = presetId.trim()
        }
        return getStatusPayload()
    }

    fun markOtherPartyNotified(notified: Boolean = true): SafetyStatusPayload {
        otherPartyNotified = if (voiceConversionActive) notified else false
        return getStatusPayload()
    }

    fun setVoiceConversionActive(
        active: Boolean,
        presetId: String? = null
    ): SafetyActivationResult {
        if (!presetId.isNullOrBlank()) {
            activePresetId = presetId.trim()
        }

        if (!active) {
            voiceConversionActive = false
            otherPartyNotified = false
            return SafetyActivationResult(
                allowed = true,
                requiresAcknowledgment = false,
                reason = "Voice conversion disabled; unmodified PCM passthrough active.",
                status = getStatusPayload()
            )
        }

        if (!disclosureAcknowledged) {
            voiceConversionActive = false
            return SafetyActivationResult(
                allowed = false,
                requiresAcknowledgment = true,
                reason = "Blocked: accept Safety & Legal Terms before enabling Voice Conversion.",
                status = getStatusPayload()
            )
        }

        voiceConversionActive = true
        return SafetyActivationResult(
            allowed = true,
            requiresAcknowledgment = false,
            reason = "Voice conversion active under explicit disclosure; prominent indicator enabled.",
            status = getStatusPayload()
        )
    }

    fun getStatusPayload(): SafetyStatusPayload {
        val active = voiceConversionActive
        val indicatorBannerText = if (active) {
            "VOICE CONVERSION ACTIVE • PRESET: $activePresetId"
        } else {
            "VOICE CONVERSION OFF • UNMODIFIED AUDIO"
        }
        val participantPrompt = if (active) {
            "LIVE INTERACTION NOTICE: Real-time acoustic voice conversion is ON (preset '$activePresetId'). Inform the other party that your voice is modified."
        } else {
            "Accept terms and enable Voice Conversion to generate the live participant notice."
        }
        return SafetyStatusPayload(
            voiceConversionActive = active,
            disclosureAcknowledged = disclosureAcknowledged,
            activePresetId = activePresetId,
            prominentIndicatorVisible = active,
            indicatorSeverity = if (active) "ACTIVE_ALERT" else "IDLE",
            indicatorBannerText = indicatorBannerText,
            participantNoticeRequired = active,
            participantNoticePrompt = participantPrompt,
            termsPolicyTitle = TERMS_POLICY_TITLE,
            termsProhibitionSummary = TERMS_PROHIBITION_SUMMARY,
            acknowledgedAtEpochMs = acknowledgedAtEpochMs,
            otherPartyNotified = otherPartyNotified
        )
    }
}
