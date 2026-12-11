package com.example

import com.example.data.ScanLogEntity
import com.example.domain.CleanExecutionResult
import com.example.domain.DetectedAppThreat
import com.example.domain.ForensicScanner
import com.example.domain.JunkCleanItem
import com.example.domain.JunkCleanSummary
import com.example.domain.ModuleReportSnapshot
import com.example.ui.CyberGuardUiState
import com.example.ui.CyberGuardViewModel
import com.example.ui.formatBytesReadable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleAndCleanupUnitTest {

    @Test
    fun `all 12 default modules exist with unique ids and codes`() {
        val modules = CyberGuardUiState.defaultAuditModules()
        assertEquals(12, modules.size)
        assertEquals(12, modules.map { it.id }.toSet().size)
        assertEquals(12, modules.map { it.code }.toSet().size)
        assertTrue(modules.any { it.id == "adb_sec" && it.code == "MOD-02" })
        assertTrue(modules.any { it.id == "doh_dns" && it.code == "MOD-06" })
        assertTrue(modules.any { it.id == "pkg_audit" && it.code == "MOD-07" })
        assertTrue(modules.any { it.id == "battery_sensors" && it.code == "MOD-12" })
    }

    @Test
    fun `backdoor ports list includes ADB over TCP port 5555 and matches default state`() {
        val ports = ForensicScanner.BACKDOOR_PORTS
        assertEquals(8, ports.size)
        assertTrue(ports.any { it.port == 5555 && it.name.contains("ADB") })
        assertTrue(ports.any { it.port == 4444 })
        assertTrue(ports.any { it.port == 27042 })
        assertEquals("8 CLOSED", CyberGuardUiState().statPorts)
        assertTrue(CyberGuardUiState().useModernUi)
        assertEquals(false, CyberGuardUiState(useModernUi = false).useModernUi)
    }

    @Test
    fun `decode helpers handle empty and malformed input without crashing`() {
        assertTrue(CyberGuardViewModel.decodeDetectedAppsJson("").isEmpty())
        assertTrue(CyberGuardViewModel.decodeDetectedAppsJson("[]").isEmpty())
        assertTrue(CyberGuardViewModel.decodeDetectedAppsJson("not-json").isEmpty())
        assertTrue(CyberGuardViewModel.decodeModuleSnapshotsJson("").isEmpty())
        assertTrue(CyberGuardViewModel.decodeModuleSnapshotsJson("[]").isEmpty())
        assertTrue(CyberGuardViewModel.decodeModuleSnapshotsJson("{bad}").isEmpty())
    }

    @Test
    fun `threat cleanup and module snapshot models preserve structured details`() {
        val threat = DetectedAppThreat(
            appName = "SpyTool",
            packageName = "com.example.spy",
            riskLevel = "HIGH_RISK",
            category = "Spyware Risk",
            reason = "Accessibility + SMS",
            installerLabel = "Sideloaded",
            isSystemApp = false
        )
        assertEquals("HIGH_RISK", threat.riskLevel)

        val snap = ModuleReportSnapshot(
            id = "pkg_audit",
            code = "MOD-07",
            title = "07. Installed App & Spyware Audit",
            category = "SECURITY",
            status = "CRITICAL",
            summary = "1 risky app detected",
            details = listOf("Audited 40 apps", "Sideloaded: 1"),
            remediationHint = "Uninstall com.example.spy"
        )
        assertEquals(2, snap.details.size)

        val junk = JunkCleanSummary(
            totalCleanableBytes = 2_097_152L,
            cacheFilesCount = 12,
            staleApkCount = 1,
            tempFilesCount = 3,
            items = listOf(
                JunkCleanItem("cache", "App Cache", "12 files", 2_097_152L, "CACHE", true)
            )
        )
        assertEquals(1, junk.staleApkCount)

        val cleanResult = CleanExecutionResult(
            freedBytes = 2_097_152L,
            freedFilesCount = 15,
            ramBeforePct = 78,
            ramAfterPct = 66,
            availRamBeforeMb = 900L,
            availRamAfterMb = 1420L,
            summaryText = "Cleaned 2.0 MB"
        )
        assertTrue(cleanResult.availRamAfterMb > cleanResult.availRamBeforeMb)
    }

    @Test
    fun `scanLogEntity preserves sensible security defaults for legacy and new rows`() {
        val log = ScanLogEntity(
            scanId = "#CG-100",
            timestamp = "2026-12-11 10:00:00",
            statusText = "SAFE",
            ipAddress = "1.2.3.4",
            ispName = "ISP",
            tunnelCheck = "Direct",
            backdoorPorts = "0 OPEN / 8 CLOSED",
            dnsIntegrity = "SECURE",
            hardwareState = "Device",
            filesScanned = 12,
            malwareHits = 0,
            threatList = "NONE",
            telegramStatus = "SKIPPED",
            rawLogEntry = "raw"
        )
        assertEquals("NONE", log.advisoryList)
        assertEquals(0, log.appsAuditedCount)
        assertEquals("[]", log.detectedAppsJson)
        assertEquals("[]", log.moduleBreakdownJson)
    }

    @Test
    fun `formatBytesReadable formats B KB MB GB cleanly`() {
        assertEquals("0 B", formatBytesReadable(0L))
        assertEquals("1 KB", formatBytesReadable(512L))
        assertEquals("2.5 MB", formatBytesReadable(2621440L))
        assertEquals("1.50 GB", formatBytesReadable(1610612736L))
    }
}
