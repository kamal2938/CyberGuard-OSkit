"""FastAPI WebSocket & WebRTC-compatible streaming handler for real-time Voice Conversion.

Routes incoming client PCM audio chunks (`session_id`, `preset_id`, float32/base64 PCM)
through isolated per-session `RealtimeVoiceConverter` instances with VAD, latency
measurement, telemetry emission (`processing_ms`, `dropped_frames`, `voice_active`),
and guaranteed session teardown/cleanup on disconnect.
"""

from __future__ import annotations

import array
import asyncio
import base64
from dataclasses import dataclass, field
import json
import logging
import struct
import time
from typing import Any, Dict, List, Optional, Sequence

from audio_pipeline_dsp import is_speech_frame, measure_latency_ms
from edge_voice_inference_engine import EdgeVoiceInferenceEngine
from preset_voice_manager import PresetVoiceManager
from realtime_voice_converter import RealtimeVoiceConverter, SAMPLE_RATE_HZ

try:
    from fastapi import FastAPI, WebSocket, WebSocketDisconnect  # type: ignore[import-not-found]
except ImportError:  # pragma: no cover - optional dependency in headless test containers
    FastAPI = None  # type: ignore[assignment]
    WebSocket = Any  # type: ignore[assignment,misc]
    WebSocketDisconnect = Exception  # type: ignore[assignment,misc]


@dataclass
class StreamingClientPacket:
    """Incoming WebSocket/WebRTC audio payload from a connected client session."""

    session_id: str
    preset_id: str
    pcm_frames: List[float]


@dataclass
class StreamingServerResponse:
    """Converted audio frames paired with per-packet latency and VAD telemetry."""

    session_id: str
    preset_id: str
    converted_chunks: List[List[float]]
    processing_ms: float
    dropped_frames: int
    voice_active: bool
    sequence_id: int

    def to_telemetry_dict(self, include_b64_audio: bool = True) -> Dict[str, Any]:
        payload: Dict[str, Any] = {
            "session_id": self.session_id,
            "preset_id": self.preset_id,
            "sequence_id": self.sequence_id,
            "processing_ms": self.processing_ms,
            "dropped_frames": self.dropped_frames,
            "voice_active": self.voice_active,
            "chunk_count": len(self.converted_chunks),
        }
        if include_b64_audio:
            flat: List[float] = [s for ch in self.converted_chunks for s in ch]
            raw_bytes = array.array("f", flat).tobytes()
            payload["audio_f32_b64"] = base64.b64encode(raw_bytes).decode("ascii")
        return payload


@dataclass
class SessionConverterContext:
    """Isolated per-session voice conversion pipeline and state."""

    session_id: str
    converter: RealtimeVoiceConverter
    preset_manager: PresetVoiceManager
    edge_engine: EdgeVoiceInferenceEngine
    created_at_s: float = field(default_factory=time.time)
    sequence_id: int = 0
    is_closed: bool = False


class VoiceStreamingSessionManager:
    """Manages per-session streaming converters and enforces cleanup on disconnect."""

    def __init__(self, logger: Optional[logging.Logger] = None) -> None:
        self._logger = logger or logging.getLogger("voice_changer.ws_handler")
        self._sessions: Dict[str, SessionConverterContext] = {}
        self._lock = asyncio.Lock()
        self.teardown_count: int = 0

    @property
    def active_session_ids(self) -> List[str]:
        return list(self._sessions.keys())

    async def get_or_create_session(
        self,
        session_id: str,
        preset_id: str = "neutral_clean",
    ) -> SessionConverterContext:
        async with self._lock:
            if session_id in self._sessions:
                return self._sessions[session_id]

            preset_mgr = PresetVoiceManager()
            converter = RealtimeVoiceConverter(
                sample_rate=SAMPLE_RATE_HZ,
                chunk_ms=160,
                overlap_ms=20,
                initial_preset_id="neutral_clean",
                is_enabled=True,
                vad_enabled=True,
            )
            edge_engine = EdgeVoiceInferenceEngine()
            ctx = SessionConverterContext(
                session_id=session_id,
                converter=converter,
                preset_manager=preset_mgr,
                edge_engine=edge_engine,
            )
            if preset_id in converter.available_presets:
                converter.switch_preset(preset_id)
            self._sessions[session_id] = ctx
            self._logger.info(
                json.dumps({"event": "session_opened", "session_id": session_id, "preset_id": preset_id})
            )
            return ctx

    async def route_audio_packet(self, packet: StreamingClientPacket) -> StreamingServerResponse:
        """Routes incoming client PCM through its dedicated per-session converter."""
        start_ns = time.perf_counter_ns()
        ctx = await self.get_or_create_session(packet.session_id, packet.preset_id)

        if packet.preset_id in ctx.converter.available_presets and ctx.converter.active_preset_id != packet.preset_id:
            ctx.converter.switch_preset(packet.preset_id)
            ctx.edge_engine.reset_state(reason=f"session_preset:{packet.preset_id}")

        voice_active = is_speech_frame(packet.pcm_frames, sample_rate=SAMPLE_RATE_HZ)
        dropped_before = ctx.converter.metrics.dropped_frames
        converted_chunks = ctx.converter.process_frames(packet.pcm_frames)
        dropped_delta = max(0, ctx.converter.metrics.dropped_frames - dropped_before)

        processing_ms = measure_latency_ms(start_ns, time.perf_counter_ns())
        ctx.sequence_id += 1

        return StreamingServerResponse(
            session_id=packet.session_id,
            preset_id=ctx.converter.active_preset_id,
            converted_chunks=converted_chunks,
            processing_ms=processing_ms,
            dropped_frames=dropped_delta,
            voice_active=voice_active,
            sequence_id=ctx.sequence_id,
        )

    async def teardown_session(self, session_id: str, reason: str = "client_disconnect") -> bool:
        """Enforces deterministic session teardown & resource cleanup on disconnect."""
        async with self._lock:
            ctx = self._sessions.pop(session_id, None)
            if ctx is None:
                return False
            ctx.is_closed = True
            ctx.converter.set_enabled(False)
            ctx.converter.reset()
            ctx.edge_engine.reset_state(reason=f"teardown:{reason}")
            self.teardown_count += 1
            self._logger.info(
                json.dumps(
                    {
                        "event": "session_teardown",
                        "session_id": session_id,
                        "reason": reason,
                        "teardown_count": self.teardown_count,
                    }
                )
            )
            return True


def decode_incoming_ws_payload(raw_text: str, default_session_id: str) -> StreamingClientPacket:
    """Parses JSON control/audio frame containing `session_id`, `preset_id`, and PCM data."""
    obj = json.loads(raw_text)
    session_id = str(obj.get("session_id") or default_session_id)
    preset_id = str(obj.get("preset_id") or "neutral_clean")
    if "audio_f32_b64" in obj:
        raw_bytes = base64.b64decode(obj["audio_f32_b64"])
        count = len(raw_bytes) // 4
        pcm = list(struct.unpack(f"<{count}f", raw_bytes[: count * 4]))
    else:
        pcm = [float(s) for s in obj.get("pcm_frames", [])]
    return StreamingClientPacket(session_id=session_id, preset_id=preset_id, pcm_frames=pcm)


session_manager = VoiceStreamingSessionManager()


def build_fastapi_app() -> Any:
    """Constructs the FastAPI WebSocket streaming application when fastapi is available."""
    if FastAPI is None:
        return None
    app = FastAPI(title="CyberGuard Realtime Voice Conversion Gateway")

    @app.websocket("/ws/voice-convert/{session_id}")
    async def websocket_voice_endpoint(websocket: WebSocket, session_id: str) -> None:
        await websocket.accept()
        await session_manager.get_or_create_session(session_id=session_id)
        try:
            while True:
                raw_msg = await websocket.receive_text()
                packet = decode_incoming_ws_payload(raw_msg, default_session_id=session_id)
                response = await session_manager.route_audio_packet(packet)
                await websocket.send_text(json.dumps(response.to_telemetry_dict()))
        except WebSocketDisconnect:
            pass
        finally:
            # Always clean up session buffers, caches & edge tensors on disconnect
            await session_manager.teardown_session(session_id, reason="websocket_disconnect")

    return app
