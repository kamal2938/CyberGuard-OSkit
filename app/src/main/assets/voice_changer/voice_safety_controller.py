"""Safety and transparency state controller for real-time voice conversion.

Enforces explicit user acknowledgment of anti-impersonation / anti-fraud terms
before voice conversion can be activated, and exposes clear UI status payloads
including a prominent active indicator and live-interaction participant notice.
"""

from __future__ import annotations

from dataclasses import asdict, dataclass
import json
import logging
import time
from typing import Any, Dict, Optional


TERMS_POLICY_TITLE = "Voice Conversion Safety & Transparency Terms"
TERMS_PROHIBITION_SUMMARY = (
    "Prohibited: impersonating real individuals, committing fraud, or engaging in "
    "non-consensual deception. Required: comply with all applicable local laws and "
    "disclose synthetic voice modification during live interactions."
)


@dataclass(frozen=True)
class SafetyStatusPayload:
    """UI-ready safety & transparency state snapshot."""

    voice_conversion_active: bool
    disclosure_acknowledged: bool
    active_preset_id: str
    prominent_indicator_visible: bool
    indicator_severity: str
    indicator_banner_text: str
    participant_notice_required: bool
    participant_notice_prompt: str
    terms_policy_title: str
    terms_prohibition_summary: str
    acknowledged_at_epoch_s: Optional[float]
    other_party_notified: bool

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)

    def to_json(self) -> str:
        return json.dumps(self.to_dict(), sort_keys=True)


@dataclass(frozen=True)
class SafetyActivationResult:
    """Outcome of attempting to enable/disable real-time voice conversion."""

    allowed: bool
    requires_acknowledgment: bool
    reason: str
    status: SafetyStatusPayload


class VoiceSafetyController:
    """Tracks safety acknowledgment, active conversion state, and live disclosure prompts."""

    def __init__(
        self,
        initial_preset_id: str = "neutral_01",
        logger: Optional[logging.Logger] = None,
    ) -> None:
        self._logger = logger or logging.getLogger("voice_changer.safety_controller")
        self._voice_conversion_active: bool = False
        self._disclosure_acknowledged: bool = False
        self._active_preset_id: str = initial_preset_id
        self._acknowledged_at_epoch_s: Optional[float] = None
        self._other_party_notified: bool = False

    @property
    def voice_conversion_active(self) -> bool:
        return self._voice_conversion_active

    @property
    def disclosure_acknowledged(self) -> bool:
        return self._disclosure_acknowledged

    @property
    def active_preset_id(self) -> str:
        return self._active_preset_id

    def acknowledge_disclosure(self, accepted: bool = True) -> SafetyStatusPayload:
        """Records explicit user acceptance (or rejection) of safety & legal compliance terms."""
        if not accepted:
            self._disclosure_acknowledged = False
            self._voice_conversion_active = False
            self._acknowledged_at_epoch_s = None
            self._other_party_notified = False
            self._logger.warning("User declined safety terms; voice conversion remains disabled.")
        else:
            self._disclosure_acknowledged = True
            self._acknowledged_at_epoch_s = round(time.time(), 3)
            self._logger.info("User explicitly acknowledged Voice Conversion Safety & Transparency Terms.")
        return self.get_status_payload()

    def revoke_disclosure(self) -> SafetyStatusPayload:
        """Revokes acknowledgment and immediately forces voice conversion off."""
        self._disclosure_acknowledged = False
        self._voice_conversion_active = False
        self._acknowledged_at_epoch_s = None
        self._other_party_notified = False
        self._logger.info("Disclosure revoked; forced voice_conversion_active=False.")
        return self.get_status_payload()

    def set_active_preset(self, preset_id: str) -> SafetyStatusPayload:
        """Updates tracked preset identifier for indicator and disclosure banners."""
        if preset_id.strip():
            self._active_preset_id = preset_id.strip()
        return self.get_status_payload()

    def mark_other_party_notified(self, notified: bool = True) -> SafetyStatusPayload:
        """Tracks whether the operator confirmed notifying the other party in live audio."""
        self._other_party_notified = bool(notified) if self._voice_conversion_active else False
        return self.get_status_payload()

    def set_voice_conversion_active(
        self,
        active: bool,
        preset_id: Optional[str] = None,
    ) -> SafetyActivationResult:
        """Enables or disables conversion while gating activation on explicit acknowledgment."""
        if preset_id and preset_id.strip():
            self._active_preset_id = preset_id.strip()

        if not active:
            self._voice_conversion_active = False
            self._other_party_notified = False
            return SafetyActivationResult(
                allowed=True,
                requires_acknowledgment=False,
                reason="Voice conversion disabled; unmodified passthrough active.",
                status=self.get_status_payload(),
            )

        if not self._disclosure_acknowledged:
            self._voice_conversion_active = False
            return SafetyActivationResult(
                allowed=False,
                requires_acknowledgment=True,
                reason=(
                    "Blocked: explicit acknowledgment required prohibiting impersonation, fraud, "
                    "and non-consensual deception and confirming local law compliance."
                ),
                status=self.get_status_payload(),
            )

        self._voice_conversion_active = True
        self._logger.info(
            "Voice conversion enabled under active disclosure (preset_id=%s).",
            self._active_preset_id,
        )
        return SafetyActivationResult(
            allowed=True,
            requires_acknowledgment=False,
            reason="Voice conversion active; live disclosure indicator enforced.",
            status=self.get_status_payload(),
        )

    def get_status_payload(self) -> SafetyStatusPayload:
        """Exposes full transparency & active-indicator payload for UI rendering."""
        active = self._voice_conversion_active
        indicator_text = (
            f"VOICE CONVERSION ACTIVE • PRESET: {self._active_preset_id}"
            if active
            else "VOICE CONVERSION OFF • UNMODIFIED AUDIO"
        )
        participant_prompt = (
            f"LIVE INTERACTION NOTICE: Real-time acoustic voice conversion is ON "
            f"(preset '{self._active_preset_id}'). Please inform the other party that your voice is modified."
            if active
            else "Enable voice conversion after accepting terms to generate a live participant notice."
        )
        return SafetyStatusPayload(
            voice_conversion_active=active,
            disclosure_acknowledged=self._disclosure_acknowledged,
            active_preset_id=self._active_preset_id,
            prominent_indicator_visible=active,
            indicator_severity="ACTIVE_ALERT" if active else "IDLE",
            indicator_banner_text=indicator_text,
            participant_notice_required=active,
            participant_notice_prompt=participant_prompt,
            terms_policy_title=TERMS_POLICY_TITLE,
            terms_prohibition_summary=TERMS_PROHIBITION_SUMMARY,
            acknowledged_at_epoch_s=self._acknowledged_at_epoch_s,
            other_party_notified=self._other_party_notified,
        )


if __name__ == "__main__":
    ctrl = VoiceSafetyController(initial_preset_id="male_01")
    blocked = ctrl.set_voice_conversion_active(True)
    assert not blocked.allowed and blocked.requires_acknowledgment
    assert not ctrl.get_status_payload().voice_conversion_active
    ctrl.acknowledge_disclosure(True)
    enabled = ctrl.set_voice_conversion_active(True, preset_id="female_01")
    payload = enabled.status
    assert payload.voice_conversion_active and payload.prominent_indicator_visible
    assert payload.participant_notice_required
    print("PYTHON_SAFETY_CONTROLLER_OK", payload.indicator_banner_text)
