package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

data class ChildFeaturePolicy(
    val workstationEnabled: Boolean = true,
    val modulesEnabled: Boolean = true,
    val reportsEnabled: Boolean = true,
    val botApiEnabled: Boolean = true,
    val telegramBotEnabled: Boolean = false,
    val smartFinanceEnabled: Boolean = false,
    val voiceChangerEnabled: Boolean = false,
    val isAppPaused: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("workstation", workstationEnabled)
        put("modules", modulesEnabled)
        put("reports", reportsEnabled)
        put("botApi", botApiEnabled)
        put("telegramBot", telegramBotEnabled)
        put("smartFinance", smartFinanceEnabled)
        put("voiceChanger", voiceChangerEnabled)
        put("isPaused", isAppPaused)
    }

    companion object {
        fun allEnabled(): ChildFeaturePolicy = ChildFeaturePolicy(
            workstationEnabled = true,
            modulesEnabled = true,
            reportsEnabled = true,
            botApiEnabled = true,
            telegramBotEnabled = true,
            smartFinanceEnabled = true,
            voiceChangerEnabled = true,
            isAppPaused = false
        )

        fun fromJson(obj: JSONObject?): ChildFeaturePolicy {
            if (obj == null) return ChildFeaturePolicy()
            return ChildFeaturePolicy(
                workstationEnabled = obj.optBoolean("workstation", true),
                modulesEnabled = obj.optBoolean("modules", true),
                reportsEnabled = obj.optBoolean("reports", true),
                botApiEnabled = obj.optBoolean("botApi", true),
                telegramBotEnabled = obj.optBoolean("telegramBot", false),
                smartFinanceEnabled = obj.optBoolean("smartFinance", false),
                voiceChangerEnabled = obj.optBoolean("voiceChanger", false),
                isAppPaused = obj.optBoolean("isPaused", false)
            )
        }
    }
}

data class ControlledDeviceRecord(
    val deviceId: String,
    val aliasName: String,
    val brandModel: String,
    val androidVersion: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val role: String,
    val lastSeenIso: String,
    val healthScore: Int,
    val ramUsagePct: Int,
    val storageUsagePct: Int,
    val batteryPct: Int,
    val policy: ChildFeaturePolicy
)

data class AppReleaseConfig(
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val apkDownloadUrl: String = "",
    val forceUpdate: Boolean = false,
    val releaseNotes: String = "",
    val updateScope: String = "ALL",
    val allowedDeviceIds: List<String> = emptyList()
) {
    fun isUpdateAvailable(currentVersionCode: Int): Boolean {
        return isUpdateAvailableForDevice(currentVersionCode, "")
    }

    fun isUpdateAvailableForDevice(currentVersionCode: Int, deviceId: String): Boolean {
        if (latestVersionCode <= currentVersionCode) return false
        if (!RemoteDeviceControlClient.isValidDownloadUrl(apkDownloadUrl)) return false
        if (updateScope.equals("SELECTED", ignoreCase = true)) {
            if (deviceId.isBlank()) return false
            return allowedDeviceIds.any { it.equals(deviceId.trim(), ignoreCase = true) }
        }
        return true
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("latestVersionCode", latestVersionCode)
        put("latestVersionName", latestVersionName)
        put("apkDownloadUrl", apkDownloadUrl)
        put("forceUpdate", forceUpdate)
        put("releaseNotes", releaseNotes)
        put("updateScope", updateScope)
        put("allowedDeviceIds", JSONArray(allowedDeviceIds))
    }

    companion object {
        fun fromJson(obj: JSONObject?): AppReleaseConfig {
            if (obj == null) return AppReleaseConfig()
            val arr = obj.optJSONArray("allowedDeviceIds")
            val parsedIds = mutableListOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "").trim()
                    if (id.isNotBlank()) parsedIds.add(id)
                }
            }
            val scope = obj.optString("updateScope", "ALL").trim().uppercase(Locale.US).ifBlank { "ALL" }
            return AppReleaseConfig(
                latestVersionCode = obj.optInt("latestVersionCode", 1),
                latestVersionName = obj.optString("latestVersionName", "1.0"),
                apkDownloadUrl = obj.optString("apkDownloadUrl", "").trim(),
                forceUpdate = obj.optBoolean("forceUpdate", false),
                releaseNotes = obj.optString("releaseNotes", "").trim(),
                updateScope = if (scope == "SELECTED") "SELECTED" else "ALL",
                allowedDeviceIds = parsedIds
            )
        }
    }
}

data class MetaStatusResult(
    val success: Boolean,
    val scriptVersion: Int = 1,
    val pinConfigured: Boolean = false,
    val appRelease: AppReleaseConfig = AppReleaseConfig(),
    val message: String = ""
)

data class DevicePingResult(
    val success: Boolean,
    val scriptVersion: Int = 1,
    val policy: ChildFeaturePolicy = ChildFeaturePolicy(),
    val aliasName: String = "",
    val pinConfigured: Boolean = false,
    val appRelease: AppReleaseConfig = AppReleaseConfig(),
    val message: String = ""
)

data class PinActionResult(
    val success: Boolean,
    val verified: Boolean = false,
    val pinConfigured: Boolean = false,
    val alreadySetConflict: Boolean = false,
    val message: String = ""
)

data class ParentFetchResult(
    val success: Boolean,
    val scriptVersion: Int = 1,
    val devices: List<ControlledDeviceRecord> = emptyList(),
    val appRelease: AppReleaseConfig = AppReleaseConfig(),
    val unauthorized: Boolean = false,
    val message: String = ""
)

data class SimpleControlActionResult(
    val success: Boolean,
    val message: String = "",
    val unauthorized: Boolean = false
)

object RemoteDeviceControlClient {

    /**
     * Pre-embedded Google Apps Script Web App URL for Zero-Setup Client APKs.
     */
    const val DEFAULT_CONTROL_SERVER_URL: String =
        "https://script.google.com/macros/s/AKfycby9PANtO9gJNaMHXlXwt4yfrxsMVtaBNLAveuYknHIXIE3nN3DDbzkaOnE2PYRTYh7h/exec"

    const val REQUIRED_SCRIPT_VERSION: Int = 2

    fun sha256PinHash(pin: String): String {
        val clean = pin.trim()
        val salted = "CG_PARENT_V1:$clean"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(salted.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { String.format(Locale.US, "%02x", it.toInt() and 0xFF) }
    }

    fun isValidPinFormat(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length in 4..8 && clean.all { it.isDigit() }
    }

    fun isValidDownloadUrl(url: String): Boolean {
        val clean = url.trim()
        if (!clean.startsWith("https://", ignoreCase = true)) return false
        if (clean.length <= 12 || clean.any { it.isWhitespace() }) return false
        val lower = clean.lowercase(Locale.US)
        if (lower.contains("github.com/") && (lower.contains("/releases/tag/") || lower.contains("/tree/") || lower.contains("/blob/"))) {
            return false
        }
        val afterScheme = clean.substringAfter("://")
        val host = afterScheme.substringBefore('/')
        return host.contains('.') && host.length >= 4
    }

    fun resolvePolicyForServerVersion(
        serverPolicy: ChildFeaturePolicy,
        isParentDevice: Boolean,
        serverScriptVersion: Int
    ): ChildFeaturePolicy {
        if (!isParentDevice && serverScriptVersion < REQUIRED_SCRIPT_VERSION) {
            return serverPolicy.copy(
                telegramBotEnabled = false,
                smartFinanceEnabled = false,
                voiceChangerEnabled = false
            )
        }
        return serverPolicy
    }

    suspend fun fetchMetaStatus(controlUrl: String): MetaStatusResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext MetaStatusResult(false, message = "Invalid Web App URL.")
        }
        try {
            val payload = JSONObject().put("action", "meta_status")
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext MetaStatusResult(
                    false,
                    message = "Apps Script returned HTML login page. Redeploy with 'Who has access: Anyone'."
                )
            }
            val json = JSONObject(raw)
            if (!json.optString("status").equals("ok", ignoreCase = true)) {
                return@withContext MetaStatusResult(false, message = json.optString("message", "Server rejected request"))
            }
            MetaStatusResult(
                success = true,
                scriptVersion = json.optInt("scriptVersion", 1),
                pinConfigured = json.optBoolean("pinConfigured", false),
                appRelease = AppReleaseConfig.fromJson(json.optJSONObject("appRelease")),
                message = "Server connected"
            )
        } catch (e: Exception) {
            MetaStatusResult(false, message = e.localizedMessage ?: "Network error")
        }
    }

    suspend fun pingDevice(
        controlUrl: String,
        deviceId: String,
        brandModel: String,
        androidVersion: String,
        appVersionName: String,
        appVersionCode: Int,
        role: String,
        healthScore: Int,
        ramUsagePct: Int,
        storageUsagePct: Int,
        batteryPct: Int
    ): DevicePingResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext DevicePingResult(false, message = "Control server URL not set.")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "device_ping")
                put("deviceId", deviceId)
                put("brandModel", brandModel)
                put("androidVersion", androidVersion)
                put("appVersionName", appVersionName)
                put("appVersionCode", appVersionCode)
                put("role", role)
                put("healthScore", healthScore.coerceIn(0, 100))
                put("ramUsagePct", ramUsagePct.coerceIn(0, 100))
                put("storageUsagePct", storageUsagePct.coerceIn(0, 100))
                put("batteryPct", batteryPct.coerceIn(0, 100))
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext DevicePingResult(false, message = "Apps Script permission must be set to Anyone.")
            }
            val json = JSONObject(raw)
            if (!json.optString("status").equals("ok", ignoreCase = true)) {
                return@withContext DevicePingResult(false, message = json.optString("message", "Ping failed"))
            }
            val devObj = json.optJSONObject("device")
            val policy = ChildFeaturePolicy.fromJson(devObj?.optJSONObject("policy"))
            val alias = devObj?.optString("aliasName", "").orEmpty()
            DevicePingResult(
                success = true,
                scriptVersion = json.optInt("scriptVersion", 1),
                policy = policy,
                aliasName = alias,
                pinConfigured = json.optBoolean("pinConfigured", false),
                appRelease = AppReleaseConfig.fromJson(json.optJSONObject("appRelease")),
                message = "Synced"
            )
        } catch (e: Exception) {
            DevicePingResult(false, message = e.localizedMessage ?: "Offline")
        }
    }

    suspend fun setParentPinOnServer(
        controlUrl: String,
        newPinHash: String,
        oldPinHash: String = ""
    ): PinActionResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext PinActionResult(false, message = "Enter a valid https://script.google.com/... URL.")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "parent_set_pin")
                put("pinHash", newPinHash)
                if (oldPinHash.isNotBlank()) {
                    put("oldPinHash", oldPinHash)
                }
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext PinActionResult(
                    false,
                    message = "Apps Script returned HTML login page. Set 'Who has access: Anyone'."
                )
            }
            val json = JSONObject(raw)
            if (json.optString("status").equals("ok", ignoreCase = true)) {
                PinActionResult(success = true, verified = true, pinConfigured = true, message = "Parent PIN saved!")
            } else {
                val code = json.optString("code", "")
                PinActionResult(
                    success = false,
                    alreadySetConflict = code == "PIN_ALREADY_SET",
                    pinConfigured = code == "PIN_ALREADY_SET",
                    message = json.optString("message", "Could not save PIN")
                )
            }
        } catch (e: Exception) {
            PinActionResult(false, message = e.localizedMessage ?: "Connection failed")
        }
    }

    suspend fun verifyParentPinOnServer(
        controlUrl: String,
        pinHash: String
    ): PinActionResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext PinActionResult(false, message = "Enter a valid Control Web App URL.")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "parent_verify_pin")
                put("pinHash", pinHash)
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext PinActionResult(false, message = "Apps Script permission must be 'Anyone'.")
            }
            val json = JSONObject(raw)
            if (!json.optString("status").equals("ok", ignoreCase = true)) {
                return@withContext PinActionResult(false, message = json.optString("message", "Verification failed"))
            }
            val verified = json.optBoolean("verified", false)
            val configured = json.optBoolean("pinConfigured", true)
            PinActionResult(
                success = true,
                verified = verified,
                pinConfigured = configured,
                message = when {
                    !configured -> "No Parent PIN set on server yet."
                    verified -> "Parent PIN verified"
                    else -> "Incorrect Parent PIN"
                }
            )
        } catch (e: Exception) {
            PinActionResult(false, message = e.localizedMessage ?: "Network unreachable")
        }
    }

    suspend fun fetchParentDashboard(
        controlUrl: String,
        pinHash: String
    ): ParentFetchResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext ParentFetchResult(false, message = "Control Web App URL not configured.")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "parent_fetch")
                put("pinHash", pinHash)
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext ParentFetchResult(false, message = "Apps Script permission must be 'Anyone'.")
            }
            val json = JSONObject(raw)
            if (!json.optString("status").equals("ok", ignoreCase = true)) {
                val unauthorized = json.optString("code") == "UNAUTHORIZED"
                return@withContext ParentFetchResult(
                    success = false,
                    unauthorized = unauthorized,
                    message = json.optString("message", "Failed to fetch devices")
                )
            }
            val arr = json.optJSONArray("devices") ?: JSONArray()
            val list = parseDeviceList(arr)
            val release = AppReleaseConfig.fromJson(json.optJSONObject("appRelease"))
            ParentFetchResult(
                success = true,
                scriptVersion = json.optInt("scriptVersion", 1),
                devices = list,
                appRelease = release,
                message = "Loaded ${list.size} device(s)"
            )
        } catch (e: Exception) {
            ParentFetchResult(false, message = e.localizedMessage ?: "Failed to load devices")
        }
    }

    suspend fun updateDeviceControl(
        controlUrl: String,
        pinHash: String,
        targetDeviceId: String,
        aliasName: String,
        policy: ChildFeaturePolicy
    ): SimpleControlActionResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext SimpleControlActionResult(false, "Control URL missing")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "parent_update_device")
                put("pinHash", pinHash)
                put("targetDeviceId", targetDeviceId)
                put("aliasName", aliasName.trim())
                put("policy", policy.toJson())
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext SimpleControlActionResult(false, "Apps Script must allow 'Anyone' access")
            }
            val json = JSONObject(raw)
            if (json.optString("status").equals("ok", ignoreCase = true)) {
                SimpleControlActionResult(true, "Updated controls for ${aliasName.ifBlank { targetDeviceId }}")
            } else {
                val unauthorized = json.optString("code") == "UNAUTHORIZED"
                SimpleControlActionResult(
                    success = false,
                    message = json.optString("message", "Update failed"),
                    unauthorized = unauthorized
                )
            }
        } catch (e: Exception) {
            SimpleControlActionResult(false, e.localizedMessage ?: "Update failed")
        }
    }

    suspend fun deleteControlledDevice(
        controlUrl: String,
        pinHash: String,
        targetDeviceId: String
    ): SimpleControlActionResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext SimpleControlActionResult(false, "Control URL missing")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "parent_delete_device")
                put("pinHash", pinHash)
                put("targetDeviceId", targetDeviceId)
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext SimpleControlActionResult(false, "Apps Script must allow 'Anyone' access")
            }
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (json?.optString("status").equals("ok", ignoreCase = true)) {
                SimpleControlActionResult(true, "Removed device $targetDeviceId")
            } else {
                val unauthorized = json?.optString("code") == "UNAUTHORIZED"
                SimpleControlActionResult(
                    success = false,
                    message = json?.optString("message") ?: "Delete failed",
                    unauthorized = unauthorized
                )
            }
        } catch (e: Exception) {
            SimpleControlActionResult(false, e.localizedMessage ?: "Delete failed")
        }
    }

    suspend fun updateAppReleaseConfig(
        controlUrl: String,
        pinHash: String,
        release: AppReleaseConfig
    ): SimpleControlActionResult = withContext(Dispatchers.IO) {
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(controlUrl)) {
            return@withContext SimpleControlActionResult(false, "Control URL missing")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "parent_update_app_release")
                put("pinHash", pinHash)
                put("appRelease", release.toJson())
            }
            val raw = GoogleSheetDatabaseClient.executeAppsScriptPost(controlUrl.trim(), payload.toString())
            if (GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse(raw)) {
                return@withContext SimpleControlActionResult(false, "Apps Script must allow 'Anyone' access")
            }
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (json?.optString("status").equals("ok", ignoreCase = true)) {
                val scopeLabel = if (release.updateScope.equals("SELECTED", ignoreCase = true)) {
                    "${release.allowedDeviceIds.size} selected device(s)"
                } else {
                    "all devices"
                }
                SimpleControlActionResult(
                    success = true,
                    message = "Published v${release.latestVersionName} (Code ${release.latestVersionCode}) to $scopeLabel!"
                )
            } else {
                val unauthorized = json?.optString("code") == "UNAUTHORIZED"
                SimpleControlActionResult(
                    success = false,
                    message = json?.optString("message") ?: "Publish failed",
                    unauthorized = unauthorized
                )
            }
        } catch (e: Exception) {
            SimpleControlActionResult(false, e.localizedMessage ?: "Publish failed")
        }
    }

    internal fun parseDeviceList(arr: JSONArray): List<ControlledDeviceRecord> {
        val list = mutableListOf<ControlledDeviceRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val devId = o.optString("deviceId", "").trim()
            if (devId.isBlank()) continue
            list.add(
                ControlledDeviceRecord(
                    deviceId = devId,
                    aliasName = o.optString("aliasName", "").ifBlank { o.optString("brandModel", "Android Device") },
                    brandModel = o.optString("brandModel", "Android Device"),
                    androidVersion = o.optString("androidVersion", "Android"),
                    appVersionName = o.optString("appVersionName", "1.0"),
                    appVersionCode = o.optInt("appVersionCode", 1),
                    role = o.optString("role", "CHILD"),
                    lastSeenIso = o.optString("lastSeen", ""),
                    healthScore = o.optInt("healthScore", 100).coerceIn(0, 100),
                    ramUsagePct = o.optInt("ramUsagePct", 0).coerceIn(0, 100),
                    storageUsagePct = o.optInt("storageUsagePct", 0).coerceIn(0, 100),
                    batteryPct = o.optInt("batteryPct", 0).coerceIn(0, 100),
                    policy = ChildFeaturePolicy.fromJson(o.optJSONObject("policy"))
                )
            )
        }
        return list.sortedWith(
            compareByDescending<ControlledDeviceRecord> { it.role.equals("PARENT", ignoreCase = true) }
                .thenByDescending { it.lastSeenIso }
        )
    }
}
