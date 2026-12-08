package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.CyberGuardDatabase
import com.example.data.CyberGuardRepository
import com.example.domain.ForensicScanner
import com.example.domain.MountedFileTarget
import com.example.ui.CyberGuardRootScreen
import com.example.ui.CyberGuardViewModel
import com.example.ui.LinuxWorkspace
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `verify app name resource and entropy and health diagnostic scanner logic`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CyberGuard EDR", appName)

        // Verify Shannon Entropy calculation
        val zeros = ByteArray(1024) { 0 }
        assertEquals(0.0, ForensicScanner.calcEntropy(zeros), 0.01)

        val uniform = ByteArray(256) { it.toByte() }
        assertEquals(8.0, ForensicScanner.calcEntropy(uniform), 0.01)

        // Verify File Heuristic Scanner detects double-extension, ELF header, SHA-256 digest, and malware signature
        val scanner = ForensicScanner(context)
        val payloadBytes = byteArrayOf(0x7F, 0x45, 0x4C, 0x46) +
            "metasploit reverse_tcp payload".toByteArray(StandardCharsets.UTF_8)
        val targetA = MountedFileTarget(
            name = "statement.pdf.apk",
            sizeBytes = payloadBytes.size.toLong(),
            syntheticBytes = payloadBytes.copyOf()
        )
        val targetB = MountedFileTarget(
            name = "statement.pdf.apk",
            sizeBytes = payloadBytes.size.toLong(),
            syntheticBytes = payloadBytes.copyOf()
        )
        assertEquals(targetA, targetB)
        assertEquals(targetA.hashCode(), targetB.hashCode())

        val summary = scanner.scanMountedFiles(
            files = listOf(targetA),
            includeSystemAutoScan = true
        )
        assertTrue(summary.scannedCount >= 1)
        assertTrue(summary.sha256VerifiedCount >= 1)
        assertTrue(summary.sampleHashes.any { it.contains("SHA256:") })
        assertTrue(summary.hits.any { it.contains("Double_Ext_Trojan") })
        assertTrue(summary.hits.any { it.contains("Disguised_Executable_Header(7F454C46)") })
        assertTrue(summary.hits.any { it.contains("Malware_Signature[metasploit]") })

        // Verify 4 new Health & Hang Diagnostic stages + Live Background Apps & Files Consumer Detector
        val storageAudit = scanner.auditStorageAndIo()
        val ramThermalAudit = scanner.auditRamAndThermal()
        val uptimeAudit = scanner.auditUptimeAndLoad()
        val batteryAudit = scanner.auditBatteryAndSensors()
        val pkgAudit = scanner.auditInstalledPackages()
        val bgSnapshot = scanner.collectLiveBackgroundConsumers(
            mountedFiles = listOf(
                MountedFileTarget(
                    name = "statement.pdf.apk",
                    sizeBytes = payloadBytes.size.toLong(),
                    syntheticBytes = payloadBytes
                )
            ),
            currentRamPct = ramThermalAudit.ramUsagePct,
            currentCpuPct = 28
        )
        assertTrue(bgSnapshot.totalRunningApps >= 1)
        assertTrue(bgSnapshot.totalActiveFiles >= 1)
        assertTrue(bgSnapshot.topAppConsumer != null)
        assertTrue(bgSnapshot.topFileConsumer != null)

        val point = scanner.collectLiveTelemetrySnapshot("12:00:00")
        val hwDetails = scanner.collectLiveHardwareDetails(point, bgSnapshot.openFdCount)
        assertTrue(hwDetails.totalRamMb > 0L)
        assertTrue(hwDetails.cpuCores >= 1)
        assertTrue(hwDetails.totalDiskGb > 0.0)
        assertTrue(hwDetails.voltageMv > 0)

        val diagnosis = scanner.computeHealthAndHangDiagnosis(
            storage = storageAudit,
            ramThermal = ramThermalAudit,
            uptimeLoad = uptimeAudit,
            batterySensors = batteryAudit,
            pkgAudit = pkgAudit,
            bgSnapshot = bgSnapshot
        )
        assertTrue(diagnosis.healthScore in 15..100)
        assertTrue(diagnosis.rootCauses.isNotEmpty())
        assertTrue(diagnosis.actionableFixes.isNotEmpty())
    }

    @Test
    fun `verify workspace routing and 12 modules and live health modal`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = CyberGuardDatabase.getInstance(context)
        val repo = CyberGuardRepository(context, db.scanLogDao())
        val scanner = ForensicScanner(context)
        val viewModel = CyberGuardViewModel(context, repo, scanner, enableRealtimeTicker = false)

        assertEquals(12, viewModel.uiState.value.auditModules.size)

        composeTestRule.setContent {
            MyApplicationTheme {
                CyberGuardRootScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Initially in WORKSTATION workspace by default; navigate to BOT_CONFIG via bottom dock
        assertEquals(LinuxWorkspace.WORKSTATION, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("tab_bot_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.BOT_CONFIG, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("setup_telegram_bot_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("set_now_bot_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_and_boot_button").assertDoesNotExist()

        // Verify "Smart Finance" and "Voice Changer" single-row options are displayed below {Setup Telegram Bot} in Bot API workspace
        composeTestRule.onNodeWithTag("smart_finance_option_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_smart_finance_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_changer_option_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_voice_changer_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("personal_finance_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("voice_changer_full_screen").assertDoesNotExist()

        // Click "Voice Changer" -> opens clean Voice Changer page
        composeTestRule.onNodeWithTag("open_voice_changer_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.showVoiceChangerModal)
        composeTestRule.onNodeWithTag("voice_changer_full_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("exit_voice_changer_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, viewModel.uiState.value.showVoiceChangerModal)
        composeTestRule.onNodeWithTag("voice_changer_option_row").assertIsDisplayed()

        // Click "Smart Finance" -> opens full-display Smart Personal Finance page
        composeTestRule.onNodeWithTag("open_smart_finance_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.showSmartFinanceModal)
        composeTestRule.onNodeWithTag("personal_finance_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("finance_monthly_income_card").assertExists()
        composeTestRule.onNodeWithTag("finance_monthly_expense_card").assertExists()
        composeTestRule.onNodeWithTag("finance_current_balance_card").assertExists()

        // Open Google Sheet Database panel & verify script copy + URL connection state
        composeTestRule.onNodeWithTag("toggle_google_sheet_panel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sheet_db_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("copy_apps_script_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isAppsScriptCopied)
        composeTestRule.onNodeWithTag("input_google_sheet_url")
            .performScrollTo()
            .performTextInput("https://script.google.com/macros/s/AKfycbxDemoTestId/exec")
        composeTestRule.onNodeWithTag("save_google_sheet_url_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isGoogleSheetConnected)

        composeTestRule.onNodeWithTag("finance_amount_input").performScrollTo().performTextInput("1200")
        composeTestRule.onNodeWithTag("finance_save_entry_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Click "Exit" -> closes Smart Finance full-display page and returns to Bot API workspace
        composeTestRule.onNodeWithTag("exit_smart_finance_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, viewModel.uiState.value.showSmartFinanceModal)
        composeTestRule.onNodeWithTag("smart_finance_option_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_changer_option_row").assertIsDisplayed()

        // Click "Set Now" -> opens the Telegram Bot setup page
        composeTestRule.onNodeWithTag("set_now_bot_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isBotSetupExpanded)

        // Validation error when submitting empty Bot Token & Chat ID
        composeTestRule.onNodeWithTag("save_and_boot_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.showAuthError)

        // Enter credentials & save -> hides Bot Setup page and opens WORKSTATION
        // Verify that WORKSTATION does NOT contain Setup Telegram Bot, Smart Finance, or Voice Changer rows!
        composeTestRule.onNodeWithTag("input_bot_token").performScrollTo().performTextInput("123456:ABCDEF")
        composeTestRule.onNodeWithTag("input_chat_id").performScrollTo().performTextInput("987654321")
        composeTestRule.onNodeWithTag("save_and_boot_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isBotConfigured)
        assertEquals(LinuxWorkspace.WORKSTATION, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("setup_telegram_bot_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("smart_finance_option_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("voice_changer_option_row").assertDoesNotExist()

        // Verify Bot API tab is still accessible in bottom dock and contains Setup Telegram Bot, Smart Finance & Voice Changer rows
        composeTestRule.onNodeWithTag("tab_bot_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.BOT_CONFIG, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("setup_telegram_bot_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("smart_finance_option_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_changer_option_row").assertIsDisplayed()

        // Tap top @bot_username badge (config_api_button) to open Bot Setup for modification, then save to hide again
        composeTestRule.onNodeWithTag("config_api_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.BOT_CONFIG, viewModel.uiState.value.activeWorkspace)
        assertTrue(viewModel.uiState.value.isBotSetupExpanded)
        composeTestRule.onNodeWithTag("save_and_boot_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.WORKSTATION, viewModel.uiState.value.activeWorkspace)

        // Click RAM in top telemetry strip -> opens dedicated RAM Metric Detail Window with live graph & all details
        composeTestRule.onNodeWithTag("top_strip_ram").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.showLiveHealthModal)
        assertTrue(viewModel.uiState.value.showMetricDetailWindow)
        composeTestRule.onNodeWithTag("metric_detail_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_telemetry_graph_card").assertExists()
        composeTestRule.onNodeWithTag("health_details_ram").assertExists()
        composeTestRule.onNodeWithTag("live_bg_apps_files_card").assertExists()

        // Switch to CPU window -> shows CPU live graph & all CPU details
        composeTestRule.onNodeWithTag("window_tab_cpu").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("health_details_cpu").assertExists()

        // Switch to BATTERY window -> shows BATTERY live graph & all Battery details
        composeTestRule.onNodeWithTag("window_tab_battery").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("health_details_battery").assertExists()

        // Switch to DISK window -> shows DISK live graph & all Disk details
        composeTestRule.onNodeWithTag("window_tab_disk").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("health_details_disk").assertExists()

        // Close dedicated metric window -> returns to main Live Health Monitor screen
        composeTestRule.onNodeWithTag("close_metric_window_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, viewModel.uiState.value.showMetricDetailWindow)
        composeTestRule.onNodeWithTag("live_health_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_resource_consumer_banner").assertExists()

        // Clicking CPU card inside Health Monitor opens the dedicated CPU Detail Window
        composeTestRule.onNodeWithTag("health_card_cpu").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.showMetricDetailWindow)
        composeTestRule.onNodeWithTag("metric_detail_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("health_details_cpu").assertExists()

        // Close CPU window and close Live Health Modal
        composeTestRule.onNodeWithTag("close_metric_window_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("close_health_modal_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify Dock Navigation across all 4 Linux Workspaces & 12-Module Real-Device Sync
        composeTestRule.onNodeWithTag("tab_modules_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.MODULES, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("audit_modules_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("scan_all_12_modules_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("module_card_kernel_root").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.auditModules.any { it.id == "hw_telemetry" && it.detail.contains("RAM") })

        composeTestRule.onNodeWithTag("tab_logfile_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.REPORTS, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("view_log_file").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_console_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxWorkspace.WORKSTATION, viewModel.uiState.value.activeWorkspace)
        composeTestRule.onNodeWithTag("run_scan_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_console_box").assertExists()
    }
}
