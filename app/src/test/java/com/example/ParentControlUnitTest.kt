package com.example

import com.example.domain.AppReleaseConfig
import com.example.domain.ChildFeaturePolicy
import com.example.domain.ControlledDeviceRecord
import com.example.domain.GoogleSheetDatabaseClient
import com.example.domain.RemoteDeviceControlClient
import com.example.ui.CyberGuardUiState
import com.example.ui.LinuxWorkspace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentControlUnitTest {

    @Test
    fun `sha256PinHash produces deterministic 64-char hex digest and differs across pins`() {
        val hashA1 = RemoteDeviceControlClient.sha256PinHash("1234")
        val hashA2 = RemoteDeviceControlClient.sha256PinHash(" 1234 ")
        val hashB = RemoteDeviceControlClient.sha256PinHash("5678")

        assertEquals(64, hashA1.length)
        assertTrue(hashA1.all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals(hashA1, hashA2)
        assertNotEquals(hashA1, hashB)
    }

    @Test
    fun `isValidPinFormat accepts 4 to 8 numeric digits only`() {
        assertTrue(RemoteDeviceControlClient.isValidPinFormat("1234"))
        assertTrue(RemoteDeviceControlClient.isValidPinFormat(" 98765432 "))
        assertFalse(RemoteDeviceControlClient.isValidPinFormat("123"))
        assertFalse(RemoteDeviceControlClient.isValidPinFormat("123456789"))
        assertFalse(RemoteDeviceControlClient.isValidPinFormat("12ab"))
        assertFalse(RemoteDeviceControlClient.isValidPinFormat(""))
    }

    @Test
    fun `isValidDownloadUrl requires https and meaningful host length`() {
        assertTrue(RemoteDeviceControlClient.isValidDownloadUrl("https://github.com/user/repo/releases/download/v1.1/app.apk"))
        assertFalse(RemoteDeviceControlClient.isValidDownloadUrl("https://github.com/user/repo/releases/tag/v1.1"))
        assertFalse(RemoteDeviceControlClient.isValidDownloadUrl("http://example.com/app.apk"))
        assertFalse(RemoteDeviceControlClient.isValidDownloadUrl("https://short"))
        assertFalse(RemoteDeviceControlClient.isValidDownloadUrl(""))
    }

    @Test
    fun `AppReleaseConfig isUpdateAvailableForDevice checks versionCode url and target devices`() {
        val allDevicesUpdate = AppReleaseConfig(
            latestVersionCode = 3,
            latestVersionName = "1.2",
            apkDownloadUrl = "https://drive.google.com/file/d/abc123/view",
            forceUpdate = true,
            releaseNotes = "Bug fixes",
            updateScope = "ALL",
            allowedDeviceIds = emptyList()
        )
        assertTrue(allDevicesUpdate.isUpdateAvailableForDevice(currentVersionCode = 2, deviceId = "CG-DEV1"))
        assertFalse(allDevicesUpdate.isUpdateAvailableForDevice(currentVersionCode = 3, deviceId = "CG-DEV1"))
        assertFalse(allDevicesUpdate.isUpdateAvailableForDevice(currentVersionCode = 4, deviceId = "CG-DEV1"))

        val selectedOnlyUpdate = allDevicesUpdate.copy(
            updateScope = "SELECTED",
            allowedDeviceIds = listOf("CG-ALPHA", "CG-BETA")
        )
        assertTrue(selectedOnlyUpdate.isUpdateAvailableForDevice(currentVersionCode = 2, deviceId = "CG-ALPHA"))
        assertTrue(selectedOnlyUpdate.isUpdateAvailableForDevice(currentVersionCode = 2, deviceId = "cg-beta"))
        assertFalse(selectedOnlyUpdate.isUpdateAvailableForDevice(currentVersionCode = 2, deviceId = "CG-GAMMA"))
        assertFalse(selectedOnlyUpdate.isUpdateAvailableForDevice(currentVersionCode = 2, deviceId = ""))

        val missingUrlUpdate = allDevicesUpdate.copy(apkDownloadUrl = "")
        assertFalse(missingUrlUpdate.isUpdateAvailableForDevice(currentVersionCode = 1, deviceId = "CG-ALPHA"))

        val insecureUrlUpdate = allDevicesUpdate.copy(apkDownloadUrl = "http://example.com/cyberguard.apk")
        assertFalse(insecureUrlUpdate.isUpdateAvailableForDevice(currentVersionCode = 1, deviceId = "CG-ALPHA"))
    }

    @Test
    fun `GoogleSheetDatabaseClient detects HTML login pages and validates pre-embedded webhook url`() {
        assertTrue(GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse("<!DOCTYPE html><html>Sign in</html>"))
        assertTrue(GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse("   <html><head><title>Sign in</title></head>"))
        assertTrue(GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse("Redirecting to https://accounts.google.com/v3/signin"))
        assertFalse(GoogleSheetDatabaseClient.isHtmlLoginOrErrorResponse("{\"status\":\"ok\",\"count\":2}"))

        assertTrue(GoogleSheetDatabaseClient.isValidWebhookUrl(RemoteDeviceControlClient.DEFAULT_CONTROL_SERVER_URL))
        assertTrue(GoogleSheetDatabaseClient.isValidWebhookUrl("https://script.google.com/macros/s/AKfycbx12345/exec"))
        assertFalse(GoogleSheetDatabaseClient.isValidWebhookUrl("https://docs.google.com/spreadsheets/d/12345/edit"))
        assertFalse(GoogleSheetDatabaseClient.isValidWebhookUrl("http://script.google.com/macros/s/abc/exec"))
    }

    @Test
    fun `ChildFeaturePolicy defaults to restricted Child tools with UpComing BOT API while Parent unlocks all`() {
        val defaultChild = ChildFeaturePolicy()
        assertTrue(defaultChild.workstationEnabled)
        assertTrue(defaultChild.modulesEnabled)
        assertTrue(defaultChild.reportsEnabled)
        assertTrue(defaultChild.botApiEnabled)
        assertFalse(defaultChild.telegramBotEnabled)
        assertFalse(defaultChild.smartFinanceEnabled)
        assertFalse(defaultChild.voiceChangerEnabled)
        assertFalse(defaultChild.isAppPaused)

        val restrictedPolicy = ChildFeaturePolicy(
            workstationEnabled = false,
            modulesEnabled = true,
            reportsEnabled = false,
            botApiEnabled = false,
            telegramBotEnabled = false,
            smartFinanceEnabled = false,
            voiceChangerEnabled = false,
            isAppPaused = true
        )

        val childState = CyberGuardUiState(
            isParentDevice = false,
            childFeaturePolicy = restrictedPolicy
        )
        assertEquals(LinuxWorkspace.WORKSTATION, CyberGuardUiState().activeWorkspace)
        assertEquals(restrictedPolicy, childState.effectivePolicy)
        assertFalse(childState.isWorkspaceEnabled(LinuxWorkspace.WORKSTATION))
        assertTrue(childState.isWorkspaceEnabled(LinuxWorkspace.MODULES))
        assertFalse(childState.isWorkspaceEnabled(LinuxWorkspace.REPORTS))
        assertFalse(childState.isWorkspaceEnabled(LinuxWorkspace.BOT_CONFIG))
        assertEquals(LinuxWorkspace.MODULES, childState.firstEnabledWorkspaceOrNull())

        val allLockedChildState = childState.copy(
            childFeaturePolicy = restrictedPolicy.copy(modulesEnabled = false)
        )
        assertNull(allLockedChildState.firstEnabledWorkspaceOrNull())

        val parentState = childState.copy(isParentDevice = true)
        assertEquals(ChildFeaturePolicy.allEnabled(), parentState.effectivePolicy)
        assertFalse(parentState.effectivePolicy.isAppPaused)
        assertTrue(parentState.effectivePolicy.telegramBotEnabled)
        assertTrue(parentState.effectivePolicy.smartFinanceEnabled)
        assertTrue(parentState.effectivePolicy.voiceChangerEnabled)
        assertTrue(parentState.isWorkspaceEnabled(LinuxWorkspace.WORKSTATION))
        assertTrue(parentState.isWorkspaceEnabled(LinuxWorkspace.MODULES))
        assertTrue(parentState.isWorkspaceEnabled(LinuxWorkspace.REPORTS))
        assertTrue(parentState.isWorkspaceEnabled(LinuxWorkspace.BOT_CONFIG))
    }

    @Test
    fun `multi-tab Apps Script contains v2 marker targeted update meta and SmartFinance isolation`() {
        val script = GoogleSheetDatabaseClient.APPS_SCRIPT_CODE
        assertTrue(RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION >= 2)
        assertTrue(script.contains("SCRIPT_VERSION = 2"))
        assertTrue(script.contains("DeviceControl"))
        assertTrue(script.contains("ControlMeta"))
        assertTrue(script.contains("SmartFinance"))
        assertTrue(script.contains("parent_set_pin"))
        assertTrue(script.contains("parent_verify_pin"))
        assertTrue(script.contains("parent_fetch"))
        assertTrue(script.contains("parent_update_device"))
        assertTrue(script.contains("parent_update_app_release"))
        assertTrue(script.contains("allowed_update_devices"))
        assertTrue(script.contains("migrateLegacyChildRowsIfNeeded"))
        assertTrue(script.contains("device_ping"))
        assertTrue(script.contains("LockService.getScriptLock()"))
    }

    @Test
    fun `resolvePolicyForServerVersion hides Bot tools on Child when server is still v1`() {
        val v1OpenPolicy = ChildFeaturePolicy.allEnabled()

        val clampedForChild = RemoteDeviceControlClient.resolvePolicyForServerVersion(
            serverPolicy = v1OpenPolicy,
            isParentDevice = false,
            serverScriptVersion = 1
        )
        assertTrue(clampedForChild.workstationEnabled)
        assertTrue(clampedForChild.modulesEnabled)
        assertTrue(clampedForChild.reportsEnabled)
        assertTrue(clampedForChild.botApiEnabled)
        assertFalse(clampedForChild.telegramBotEnabled)
        assertFalse(clampedForChild.smartFinanceEnabled)
        assertFalse(clampedForChild.voiceChangerEnabled)

        val allowedOnV2 = RemoteDeviceControlClient.resolvePolicyForServerVersion(
            serverPolicy = v1OpenPolicy,
            isParentDevice = false,
            serverScriptVersion = 2
        )
        assertEquals(v1OpenPolicy, allowedOnV2)
    }

    @Test
    fun `ControlledDeviceRecord preserves health summary without personal user data fields`() {
        val record = ControlledDeviceRecord(
            deviceId = "CG-1234567890",
            aliasName = "Client Shop Phone",
            brandModel = "Samsung SM-A546E",
            androidVersion = "Android 14 (SDK 34)",
            appVersionName = "1.2",
            appVersionCode = 3,
            role = "CHILD",
            lastSeenIso = "2026-12-05T10:00:00Z",
            healthScore = 92,
            ramUsagePct = 48,
            storageUsagePct = 61,
            batteryPct = 79,
            policy = ChildFeaturePolicy()
        )
        assertEquals("CHILD", record.role)
        assertEquals(92, record.healthScore)
        assertFalse(record.policy.smartFinanceEnabled)
        assertTrue(record.policy.botApiEnabled)
    }

    @Test
    fun `InAppUpdateManager formats megabytes cleanly and exposes expected intent extras`() {
        assertEquals("0.0 MB", com.example.domain.InAppUpdateManager.formatBytesMb(0L))
        assertEquals("1.0 MB", com.example.domain.InAppUpdateManager.formatBytesMb(1024L * 1024L))
        assertEquals("extra_open_in_app_updater", com.example.domain.InAppUpdateManager.EXTRA_OPEN_IN_APP_UPDATER)
        assertEquals("extra_auto_start_download", com.example.domain.InAppUpdateManager.EXTRA_AUTO_START_DOWNLOAD)
    }
}
