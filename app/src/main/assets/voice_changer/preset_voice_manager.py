"""Licensed/Synthetic Voice Preset Manager for Multi-Speaker Voice Conversion.

Manages categorized precomputed speaker embeddings across Male, Female, and Neutral
profiles (`male_01`, `female_01`, `neutral_01`, etc.) loaded from `.json` or `.npy`
files. Explicitly blocks arbitrary user-uploaded audio intended to clone real
individuals or celebrities.
"""

from __future__ import annotations

import ast
from dataclasses import dataclass
from enum import Enum
import json
import logging
import math
from pathlib import Path
import struct
from typing import Dict, List, Optional, Sequence, Tuple


BLOCKED_AUDIO_EXTENSIONS = {".wav", ".mp3", ".flac", ".ogg", ".m4a", ".aac", ".wma", ".opus"}
ALLOWED_LICENSE_PREFIXES = (
    "CyberGuard-Synthetic",
    "Synthetic-",
    "RoyaltyFree-",
    "CC0",
    "Apache-2.0",
    "MIT",
)


class VoiceCloningBlockedError(PermissionError):
    """Raised when arbitrary user audio is submitted for unauthorized voice cloning."""


class VoiceCategory(str, Enum):
    MALE = "Male"
    FEMALE = "Female"
    NEUTRAL = "Neutral"


@dataclass(frozen=True)
class VoicePresetMetadata:
    """Validated metadata and precomputed speaker embedding vector."""

    preset_id: str
    category: VoiceCategory
    display_name: str
    license_source: str
    sample_rate: int
    model_id: str
    pitch_ratio: float
    formant_shift: float
    brightness: float
    embedding_vector: Tuple[float, ...]

    @property
    def embedding_dim(self) -> int:
        return len(self.embedding_vector)


@dataclass(frozen=True)
class CompatibilityReport:
    """Result of validating a preset against the active conversion model."""

    preset_id: str
    is_compatible: bool
    reason: str
    expected_sample_rate: int
    preset_sample_rate: int
    expected_dim: int
    preset_dim: int


def parse_npy_float_vector(npy_bytes: bytes) -> List[float]:
    """Parses a 1D/2D NumPy `.npy` float32/float64 array without requiring numpy installed."""
    if len(npy_bytes) < 10 or npy_bytes[:6] != b"\x93NUMPY":
        raise ValueError("Invalid .npy magic header")

    major, _minor = npy_bytes[6], npy_bytes[7]
    if major == 1:
        header_len = struct.unpack("<H", npy_bytes[8:10])[0]
        data_offset = 10 + header_len
        header_str = npy_bytes[10:data_offset].decode("latin1")
    elif major in (2, 3):
        header_len = struct.unpack("<I", npy_bytes[8:12])[0]
        data_offset = 12 + header_len
        header_str = npy_bytes[12:data_offset].decode("utf-8")
    else:
        raise ValueError(f"Unsupported .npy version: {major}")

    header_dict = ast.literal_eval(header_str.strip())
    descr: str = header_dict["descr"]
    fortran_order: bool = bool(header_dict.get("fortran_order", False))
    shape: Tuple[int, ...] = tuple(header_dict["shape"])
    if fortran_order:
        raise ValueError("Fortran-ordered .npy embeddings are not supported")

    total_elems = 1
    for dim in shape:
        total_elems *= dim
    if total_elems <= 0:
        raise ValueError("Embedding .npy array is empty")

    payload = npy_bytes[data_offset:]
    endian = ">" if descr.startswith(">") else "<"
    if descr.endswith("f4"):
        fmt = f"{endian}{total_elems}f"
        expected_bytes = total_elems * 4
    elif descr.endswith("f8"):
        fmt = f"{endian}{total_elems}d"
        expected_bytes = total_elems * 8
    else:
        raise ValueError(f"Unsupported .npy dtype '{descr}'; expected float32 (f4) or float64 (f8)")

    if len(payload) < expected_bytes:
        raise ValueError("Truncated .npy embedding payload")

    return [float(x) for x in struct.unpack(fmt, payload[:expected_bytes])]


class PresetVoiceManager:
    """Manages categorized, licensed/synthetic voice presets and blocks voice cloning uploads."""

    def __init__(
        self,
        active_model_id: str = "cyberguard-vc-dsp-v1",
        expected_sample_rate: int = 16000,
        expected_embedding_dim: int = 8,
        logger: Optional[logging.Logger] = None,
    ) -> None:
        self.active_model_id = active_model_id
        self.expected_sample_rate = expected_sample_rate
        self.expected_embedding_dim = expected_embedding_dim
        self._logger = logger or logging.getLogger("voice_changer.preset_manager")
        self._presets: Dict[str, VoicePresetMetadata] = {}
        self._active_preset_id: Optional[str] = None

    def register_preset(self, preset: VoicePresetMetadata) -> None:
        """Validates metadata and embedding norm before registering a preset."""
        self._validate_preset_integrity(preset)
        self._presets[preset.preset_id] = preset
        if self._active_preset_id is None:
            self._active_preset_id = preset.preset_id

    def validate_upload_request(self, source_name: str, is_cloning_request: bool = False) -> None:
        """Blocks arbitrary user-uploaded audio or real-person cloning attempts."""
        suffix = Path(source_name.strip().lower()).suffix
        lowered = source_name.lower()
        if is_cloning_request or suffix in BLOCKED_AUDIO_EXTENSIONS or "clone" in lowered or "celebrity" in lowered:
            self._logger.warning(
                "Blocked unauthorized voice cloning upload source=%s", source_name
            )
            raise VoiceCloningBlockedError(
                f"Blocked '{source_name}': arbitrary user audio uploads and cloning of real individuals or celebrities are strictly prohibited. Only precomputed licensed/synthetic presets (.json/.npy) are permitted."
            )

    def load_from_json_file(self, json_path: str | Path) -> List[VoicePresetMetadata]:
        """Loads and validates presets + embeddings from a `.json` bundle or single `.json` file."""
        path = Path(json_path)
        self.validate_upload_request(path.name)
        if path.suffix.lower() != ".json":
            raise ValueError(f"Expected .json preset file, got '{path.suffix}'")

        raw = json.loads(path.read_text(encoding="utf-8"))
        entries = raw["presets"] if isinstance(raw, dict) and "presets" in raw else [raw]
        loaded: List[VoicePresetMetadata] = []

        for item in entries:
            vec = item.get("embedding_vector")
            if vec is None and "embedding_npy_path" in item:
                npy_file = path.parent / item["embedding_npy_path"]
                self.validate_upload_request(npy_file.name)
                vec = parse_npy_float_vector(npy_file.read_bytes())

            preset = VoicePresetMetadata(
                preset_id=str(item["preset_id"]),
                category=VoiceCategory(str(item["category"])),
                display_name=str(item["display_name"]),
                license_source=str(item["license_source"]),
                sample_rate=int(item["sample_rate"]),
                model_id=str(item.get("model_id", self.active_model_id)),
                pitch_ratio=float(item.get("pitch_ratio", 1.0)),
                formant_shift=float(item.get("formant_shift", 1.0)),
                brightness=float(item.get("brightness", 0.0)),
                embedding_vector=tuple(float(v) for v in vec),
            )
            self.register_preset(preset)
            loaded.append(preset)
        return loaded

    def load_npy_embedding_with_metadata(
        self,
        npy_path: str | Path,
        preset_id: str,
        category: VoiceCategory,
        display_name: str,
        license_source: str,
        sample_rate: int = 16000,
        pitch_ratio: float = 1.0,
        formant_shift: float = 1.0,
        brightness: float = 0.0,
    ) -> VoicePresetMetadata:
        """Loads a precomputed `.npy` speaker embedding vector paired with validated metadata."""
        path = Path(npy_path)
        self.validate_upload_request(path.name)
        if path.suffix.lower() != ".npy":
            raise ValueError(f"Expected .npy embedding file, got '{path.suffix}'")

        vector = parse_npy_float_vector(path.read_bytes())
        preset = VoicePresetMetadata(
            preset_id=preset_id,
            category=category,
            display_name=display_name,
            license_source=license_source,
            sample_rate=sample_rate,
            model_id=self.active_model_id,
            pitch_ratio=pitch_ratio,
            formant_shift=formant_shift,
            brightness=brightness,
            embedding_vector=tuple(vector),
        )
        self.register_preset(preset)
        return preset

    def list_presets(self, category: Optional[VoiceCategory] = None) -> List[VoicePresetMetadata]:
        """Lists available licensed/synthetic presets, optionally filtered by Male/Female/Neutral."""
        items = list(self._presets.values())
        if category is not None:
            items = [p for p in items if p.category == category]
        return sorted(items, key=lambda p: (p.category.value, p.preset_id))

    def validate_compatibility(self, preset_id: str) -> CompatibilityReport:
        """Checks sample_rate, embedding dimension, license, and model ID compatibility."""
        if preset_id not in self._presets:
            raise KeyError(f"Unknown preset_id '{preset_id}'")
        p = self._presets[preset_id]
        issues: List[str] = []
        if p.sample_rate != self.expected_sample_rate:
            issues.append(f"sample_rate {p.sample_rate} != {self.expected_sample_rate}")
        if p.embedding_dim != self.expected_embedding_dim:
            issues.append(f"dim {p.embedding_dim} != {self.expected_embedding_dim}")
        if p.model_id != self.active_model_id:
            issues.append(f"model_id '{p.model_id}' != '{self.active_model_id}'")

        compatible = len(issues) == 0
        reason = "Compatible with active model" if compatible else "; ".join(issues)
        return CompatibilityReport(
            preset_id=p.preset_id,
            is_compatible=compatible,
            reason=reason,
            expected_sample_rate=self.expected_sample_rate,
            preset_sample_rate=p.sample_rate,
            expected_dim=self.expected_embedding_dim,
            preset_dim=p.embedding_dim,
        )

    def set_active_preset(self, preset_id: str) -> VoicePresetMetadata:
        """Selects an active preset after verifying model compatibility."""
        report = self.validate_compatibility(preset_id)
        if not report.is_compatible:
            raise ValueError(f"Incompatible preset '{preset_id}': {report.reason}")
        self._active_preset_id = preset_id
        return self._presets[preset_id]

    def get_active_preset(self) -> VoicePresetMetadata:
        if self._active_preset_id is None or self._active_preset_id not in self._presets:
            raise RuntimeError("No active preset selected")
        return self._presets[self._active_preset_id]

    def get_active_embedding(self) -> List[float]:
        """Fetches a clean copy of the active speaker embedding vector."""
        return list(self.get_active_preset().embedding_vector)

    def _validate_preset_integrity(self, preset: VoicePresetMetadata) -> None:
        if not preset.preset_id.strip():
            raise ValueError("preset_id cannot be empty")
        if not preset.license_source.startswith(ALLOWED_LICENSE_PREFIXES):
            raise ValueError(
                f"Unverified license_source '{preset.license_source}'; only licensed/synthetic presets allowed"
            )
        if not preset.embedding_vector:
            raise ValueError("embedding_vector cannot be empty")
        norm_sq = 0.0
        for v in preset.embedding_vector:
            if not math.isfinite(v):
                raise ValueError("embedding_vector contains NaN or Inf")
            norm_sq += v * v
        if norm_sq <= 1e-9:
            raise ValueError("embedding_vector norm must be non-zero")
