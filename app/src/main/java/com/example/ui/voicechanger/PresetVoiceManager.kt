package com.example.ui.voicechanger

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.SlateText
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.sqrt

enum class VoiceCategory(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    NEUTRAL("Neutral")
}

class VoiceCloningBlockedException(message: String) : SecurityException(message)

/**
 * Metadata and precomputed speaker embedding vector for a licensed/synthetic voice preset.
 */
data class VoicePresetMetadata(
    val presetId: String,
    val category: VoiceCategory,
    val displayName: String,
    val licenseSource: String,
    val sampleRate: Int,
    val modelId: String,
    val pitchRatio: Float,
    val formantShift: Float,
    val brightness: Float,
    val embeddingVector: FloatArray,
    val accentColor: Color
) {
    val embeddingDim: Int get() = embeddingVector.size

    fun embeddingNorm(): Float {
        var sumSq = 0.0
        for (v in embeddingVector) sumSq += v * v
        return sqrt(sumSq).toFloat()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VoicePresetMetadata) return false
        return presetId == other.presetId &&
            category == other.category &&
            displayName == other.displayName &&
            licenseSource == other.licenseSource &&
            sampleRate == other.sampleRate &&
            modelId == other.modelId &&
            embeddingVector.contentEquals(other.embeddingVector)
    }

    override fun hashCode(): Int {
        var result = presetId.hashCode()
        result = 31 * result + category.hashCode()
        result = 31 * result + embeddingVector.contentHashCode()
        return result
    }
}

data class CompatibilityReport(
    val presetId: String,
    val isCompatible: Boolean,
    val reason: String,
    val expectedSampleRate: Int,
    val presetSampleRate: Int,
    val expectedDim: Int,
    val presetDim: Int
)

sealed class CloningGuardResult {
    data class Allowed(val sourceName: String, val message: String) : CloningGuardResult()
    data class Blocked(val sourceName: String, val reason: String) : CloningGuardResult()
}

/**
 * Step-2 PresetVoiceManager:
 * Manages categorized licensed/synthetic speaker embeddings (Male, Female, Neutral),
 * validates `.json` and `.npy` vectors + metadata against the active model, and strictly
 * blocks arbitrary user-uploaded audio for cloning real individuals or celebrities.
 */
class PresetVoiceManager(
    val activeModelId: String = DEFAULT_MODEL_ID,
    val expectedSampleRate: Int = RealtimeVoiceConverter.SAMPLE_RATE_HZ,
    val expectedEmbeddingDim: Int = DEFAULT_EMBEDDING_DIM
) {
    companion object {
        const val DEFAULT_MODEL_ID = "cyberguard-vc-dsp-v1"
        const val DEFAULT_EMBEDDING_DIM = 8

        private val BLOCKED_AUDIO_EXTENSIONS = setOf(
            ".wav", ".mp3", ".flac", ".ogg", ".m4a", ".aac", ".wma", ".opus"
        )
        private val ALLOWED_LICENSE_PREFIXES = listOf(
            "CyberGuard-Synthetic",
            "Synthetic-",
            "RoyaltyFree-",
            "CC0",
            "Apache-2.0",
            "MIT"
        )

        fun accentForCategory(category: VoiceCategory, id: String): Color = when (category) {
            VoiceCategory.MALE -> if (id.endsWith("01")) CyberCyan else Color(0xFF64FFDA)
            VoiceCategory.FEMALE -> if (id.endsWith("01")) PhosphorEmerald else AmberWarning
            VoiceCategory.NEUTRAL -> if (id.endsWith("01")) SlateText else Color(0xFFB388FF)
        }

        /**
         * Pure-Kotlin NumPy `.npy` (v1/v2) float32/float64 vector parser.
         */
        fun parseNpyFloatVector(npyBytes: ByteArray): FloatArray {
            if (npyBytes.size < 10 ||
                npyBytes[0] != 0x93.toByte() ||
                npyBytes[1] != 'N'.code.toByte() ||
                npyBytes[2] != 'U'.code.toByte() ||
                npyBytes[3] != 'M'.code.toByte() ||
                npyBytes[4] != 'P'.code.toByte() ||
                npyBytes[5] != 'Y'.code.toByte()
            ) {
                throw IllegalArgumentException("Invalid .npy magic header")
            }

            val major = npyBytes[6].toInt() and 0xFF
            val headerLen: Int
            val dataOffset: Int
            if (major == 1) {
                headerLen = ByteBuffer.wrap(npyBytes, 8, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
                dataOffset = 10 + headerLen
            } else if (major == 2 || major == 3) {
                headerLen = ByteBuffer.wrap(npyBytes, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
                dataOffset = 12 + headerLen
            } else {
                throw IllegalArgumentException("Unsupported .npy version: $major")
            }

            if (dataOffset > npyBytes.size) {
                throw IllegalArgumentException("Truncated .npy header")
            }

            val headerStart = if (major == 1) 10 else 12
            val headerStr = String(npyBytes, headerStart, headerLen, StandardCharsets.UTF_8)
            val descrMatch = Regex("'descr'\\s*:\\s*'([^']+)'").find(headerStr)
                ?: throw IllegalArgumentException("Missing 'descr' in .npy header")
            val descr = descrMatch.groupValues[1]
            val shapeMatch = Regex("'shape'\\s*:\\s*\\(([^)]*)\\)").find(headerStr)
                ?: throw IllegalArgumentException("Missing 'shape' in .npy header")

            val dims = shapeMatch.groupValues[1]
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
            if (dims.isEmpty()) throw IllegalArgumentException("Invalid .npy shape")
            val totalElems = dims.fold(1) { acc, d -> acc * d }
            if (totalElems <= 0) throw IllegalArgumentException("Empty .npy vector")

            val order = if (descr.startsWith(">")) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN
            val payloadBuffer = ByteBuffer.wrap(npyBytes, dataOffset, npyBytes.size - dataOffset).order(order)

            return when {
                descr.endsWith("f4") -> {
                    if (payloadBuffer.remaining() < totalElems * 4) {
                        throw IllegalArgumentException("Truncated float32 .npy payload")
                    }
                    FloatArray(totalElems) { payloadBuffer.float }
                }
                descr.endsWith("f8") -> {
                    if (payloadBuffer.remaining() < totalElems * 8) {
                        throw IllegalArgumentException("Truncated float64 .npy payload")
                    }
                    FloatArray(totalElems) { payloadBuffer.double.toFloat() }
                }
                else -> throw IllegalArgumentException("Unsupported .npy dtype '$descr'; expected float32/float64")
            }
        }
    }

    private val presets = linkedMapOf<String, VoicePresetMetadata>()
    private var activePresetId: String = "neutral_01"

    init {
        registerBuiltInDefaults()
    }

    private fun registerBuiltInDefaults() {
        val defaults = listOf(
            VoicePresetMetadata(
                presetId = "male_01",
                category = VoiceCategory.MALE,
                displayName = "Deep Studio Baritone",
                licenseSource = "CyberGuard-Synthetic-Audio-CC0-v1",
                sampleRate = 16000,
                modelId = activeModelId,
                pitchRatio = 0.80f,
                formantShift = 0.86f,
                brightness = -0.14f,
                embeddingVector = floatArrayOf(-0.52f, -0.34f, 0.28f, 0.84f, -0.21f, 0.19f, -0.44f, 0.62f),
                accentColor = accentForCategory(VoiceCategory.MALE, "male_01")
            ),
            VoicePresetMetadata(
                presetId = "male_02",
                category = VoiceCategory.MALE,
                displayName = "Warm Narrative Tenor",
                licenseSource = "CyberGuard-Synthetic-Audio-CC0-v1",
                sampleRate = 16000,
                modelId = activeModelId,
                pitchRatio = 0.90f,
                formantShift = 0.94f,
                brightness = 0.06f,
                embeddingVector = floatArrayOf(-0.28f, -0.15f, 0.42f, 0.78f, -0.11f, 0.31f, -0.18f, 0.54f),
                accentColor = accentForCategory(VoiceCategory.MALE, "male_02")
            ),
            VoicePresetMetadata(
                presetId = "female_01",
                category = VoiceCategory.FEMALE,
                displayName = "Clear Studio Alto",
                licenseSource = "CyberGuard-Synthetic-Audio-CC0-v1",
                sampleRate = 16000,
                modelId = activeModelId,
                pitchRatio = 1.24f,
                formantShift = 1.14f,
                brightness = 0.18f,
                embeddingVector = floatArrayOf(0.46f, 0.38f, 0.21f, 0.89f, 0.33f, -0.16f, 0.41f, 0.59f),
                accentColor = accentForCategory(VoiceCategory.FEMALE, "female_01")
            ),
            VoicePresetMetadata(
                presetId = "female_02",
                category = VoiceCategory.FEMALE,
                displayName = "Bright Lyric Soprano",
                licenseSource = "CyberGuard-Synthetic-Audio-CC0-v1",
                sampleRate = 16000,
                modelId = activeModelId,
                pitchRatio = 1.38f,
                formantShift = 1.22f,
                brightness = 0.24f,
                embeddingVector = floatArrayOf(0.64f, 0.51f, 0.17f, 0.93f, 0.48f, -0.22f, 0.55f, 0.67f),
                accentColor = accentForCategory(VoiceCategory.FEMALE, "female_02")
            ),
            VoicePresetMetadata(
                presetId = "neutral_01",
                category = VoiceCategory.NEUTRAL,
                displayName = "Neutral Reference Studio",
                licenseSource = "CyberGuard-Synthetic-Audio-CC0-v1",
                sampleRate = 16000,
                modelId = activeModelId,
                pitchRatio = 1.00f,
                formantShift = 1.00f,
                brightness = 0.00f,
                embeddingVector = floatArrayOf(0.05f, 0.04f, 0.12f, 0.96f, 0.02f, 0.08f, 0.03f, 0.24f),
                accentColor = accentForCategory(VoiceCategory.NEUTRAL, "neutral_01")
            ),
            VoicePresetMetadata(
                presetId = "neutral_02",
                category = VoiceCategory.NEUTRAL,
                displayName = "Balanced Comms Operator",
                licenseSource = "CyberGuard-Synthetic-Audio-CC0-v1",
                sampleRate = 16000,
                modelId = activeModelId,
                pitchRatio = 1.08f,
                formantShift = 1.04f,
                brightness = 0.10f,
                embeddingVector = floatArrayOf(0.18f, 0.12f, 0.26f, 0.91f, 0.14f, 0.09f, 0.17f, 0.43f),
                accentColor = accentForCategory(VoiceCategory.NEUTRAL, "neutral_02")
            )
        )
        defaults.forEach { presets[it.presetId] = it }
    }

    /**
     * Loads and validates bundled `voice_changer/presets/licensed_presets.json` from Android assets.
     */
    fun loadFromAndroidAssets(context: Context): Int {
        return try {
            val jsonText = context.assets.open("voice_changer/presets/licensed_presets.json")
                .bufferedReader()
                .use { it.readText() }
            loadFromJsonString(jsonText)
        } catch (_: Exception) {
            presets.size
        }
    }

    fun loadFromJsonString(jsonText: String): Int {
        val root = JSONObject(jsonText)
        val array: JSONArray = if (root.has("presets")) root.getJSONArray("presets") else JSONArray().put(root)
        var count = 0
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val id = obj.getString("preset_id").trim()
            val catStr = obj.getString("category").trim()
            val category = VoiceCategory.entries.firstOrNull {
                it.label.equals(catStr, ignoreCase = true) || it.name.equals(catStr, ignoreCase = true)
            } ?: throw IllegalArgumentException("Invalid category '$catStr'")

            val vecArr = obj.getJSONArray("embedding_vector")
            val vec = FloatArray(vecArr.length()) { idx -> vecArr.getDouble(idx).toFloat() }

            val metadata = VoicePresetMetadata(
                presetId = id,
                category = category,
                displayName = obj.getString("display_name"),
                licenseSource = obj.getString("license_source"),
                sampleRate = obj.getInt("sample_rate"),
                modelId = obj.optString("model_id", activeModelId),
                pitchRatio = obj.optDouble("pitch_ratio", 1.0).toFloat(),
                formantShift = obj.optDouble("formant_shift", 1.0).toFloat(),
                brightness = obj.optDouble("brightness", 0.0).toFloat(),
                embeddingVector = vec,
                accentColor = accentForCategory(category, id)
            )
            registerPreset(metadata)
            count++
        }
        return count
    }

    fun registerPreset(preset: VoicePresetMetadata) {
        validatePresetIntegrity(preset)
        presets[preset.presetId] = preset
    }

    /**
     * Rejects or blocks arbitrary user-uploaded audio intended for cloning real individuals or celebrities.
     */
    fun validateUploadRequest(sourceName: String, isCloningRequest: Boolean = false): CloningGuardResult {
        val trimmed = sourceName.trim()
        val lower = trimmed.lowercase(Locale.US)
        val hasAudioExt = BLOCKED_AUDIO_EXTENSIONS.any { lower.endsWith(it) }
        if (isCloningRequest || hasAudioExt || lower.contains("clone") || lower.contains("celebrity")) {
            return CloningGuardResult.Blocked(
                sourceName = trimmed,
                reason = "BLOCKED: Arbitrary audio uploads ('$trimmed') and real-person or celebrity voice cloning are prohibited. Use verified licensed/synthetic presets (.json/.npy) only."
            )
        }
        if (lower.endsWith(".json") || lower.endsWith(".npy")) {
            return CloningGuardResult.Allowed(
                sourceName = trimmed,
                message = "Precomputed preset source '$trimmed' accepted for schema & license validation."
            )
        }
        return CloningGuardResult.Blocked(
            sourceName = trimmed,
            reason = "BLOCKED: Unsupported preset format '$trimmed'. Only precomputed licensed/synthetic .json or .npy speaker embeddings are allowed."
        )
    }

    fun inspectOrThrowOnCloningAttempt(sourceName: String, isCloningRequest: Boolean = false) {
        val res = validateUploadRequest(sourceName, isCloningRequest)
        if (res is CloningGuardResult.Blocked) {
            throw VoiceCloningBlockedException(res.reason)
        }
    }

    fun listPresets(category: VoiceCategory? = null): List<VoicePresetMetadata> {
        val items = presets.values.let { list ->
            if (category == null) list else list.filter { it.category == category }
        }
        return items.sortedWith(compareBy({ it.category.ordinal }, { it.presetId }))
    }

    fun validateCompatibility(presetId: String): CompatibilityReport {
        val p = presets[presetId] ?: return CompatibilityReport(
            presetId = presetId,
            isCompatible = false,
            reason = "Preset '$presetId' not registered",
            expectedSampleRate = expectedSampleRate,
            presetSampleRate = 0,
            expectedDim = expectedEmbeddingDim,
            presetDim = 0
        )

        val issues = mutableListOf<String>()
        if (p.sampleRate != expectedSampleRate) {
            issues.add("sample_rate ${p.sampleRate} != $expectedSampleRate")
        }
        if (p.embeddingDim != expectedEmbeddingDim) {
            issues.add("dim ${p.embeddingDim} != $expectedEmbeddingDim")
        }
        if (p.modelId != activeModelId) {
            issues.add("model_id '${p.modelId}' != '$activeModelId'")
        }
        val compatible = issues.isEmpty()
        return CompatibilityReport(
            presetId = p.presetId,
            isCompatible = compatible,
            reason = if (compatible) "Compatible with $activeModelId" else issues.joinToString("; "),
            expectedSampleRate = expectedSampleRate,
            presetSampleRate = p.sampleRate,
            expectedDim = expectedEmbeddingDim,
            presetDim = p.embeddingDim
        )
    }

    fun setActivePreset(presetId: String): VoicePresetMetadata {
        val report = validateCompatibility(presetId)
        if (!report.isCompatible) {
            throw IllegalArgumentException("Incompatible preset '$presetId': ${report.reason}")
        }
        activePresetId = presetId
        return presets.getValue(presetId)
    }

    fun getActivePreset(): VoicePresetMetadata =
        presets[activePresetId] ?: presets.values.first()

    fun getActiveEmbedding(): FloatArray =
        getActivePreset().embeddingVector.copyOf()

    private fun validatePresetIntegrity(preset: VoicePresetMetadata) {
        if (preset.presetId.isBlank()) throw IllegalArgumentException("preset_id cannot be blank")
        val licenseOk = ALLOWED_LICENSE_PREFIXES.any { preset.licenseSource.startsWith(it) }
        if (!licenseOk) {
            throw IllegalArgumentException(
                "Unverified license_source '${preset.licenseSource}'. Only licensed/synthetic presets allowed."
            )
        }
        if (preset.embeddingVector.isEmpty()) {
            throw IllegalArgumentException("embedding_vector cannot be empty")
        }
        var normSq = 0.0
        for (v in preset.embeddingVector) {
            if (!v.isFinite()) throw IllegalArgumentException("embedding_vector contains NaN/Inf")
            normSq += v * v
        }
        if (normSq <= 1e-9) throw IllegalArgumentException("embedding_vector norm must be non-zero")
    }
}
