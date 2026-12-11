package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.CyberGuardDatabase
import com.example.data.CyberGuardRepository
import com.example.data.FinanceBudgetEntity
import com.example.data.FinanceCustomCategoryEntity
import com.example.data.FinanceTransactionEntity
import com.example.data.ScanLogEntity
import com.example.domain.AppReleaseConfig
import com.example.domain.BatterySensorsAuditResult
import com.example.domain.ChildFeaturePolicy
import com.example.domain.CleanExecutionResult
import com.example.domain.ControlledDeviceRecord
import com.example.domain.DetectedAppThreat
import com.example.domain.ForensicScanner
import com.example.domain.GoogleSheetDatabaseClient
import com.example.domain.InAppUpdateManager
import com.example.domain.JunkCleanSummary
import com.example.domain.LiveBackgroundAuditSnapshot
import com.example.domain.LiveHardwareDetails
import com.example.domain.LiveTelemetryPoint
import com.example.domain.ModuleReportSnapshot
import com.example.domain.MountedFileTarget
import com.example.domain.PackageAuditResult
import com.example.domain.RamThermalAuditResult
import com.example.domain.RemoteDeviceControlClient
import com.example.domain.StorageIoAuditResult
import com.example.domain.UptimeLoadAuditResult
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

enum class LinuxWorkspace {
    WORKSTATION,
    MODULES,
    REPORTS,
    BOT_CONFIG
}

enum class ConsoleLevel {
    MUTED,
    INFO,
    SUCCESS,
    WARNING,
    CRITICAL
}

data class ConsoleEntry(
    val id: Long = System.nanoTime() + Random.nextLong(1000),
    val timestamp: String,
    val tag: String,
    val message: String,
    val level: ConsoleLevel
)

enum class BotBadgeState {
    ONLINE,
    CHECKING,
    AUTH_WARNING
}

enum class ModuleAuditStatus {
    STANDBY,
    SCANNING,
    CLEAN,
    WARNING,
    CRITICAL
}

enum class ModuleCategory {
    SECURITY,
    HEALTH_HANG
}

data class AuditModuleItem(
    val id: String,
    val code: String,
    val title: String,
    val detail: String,
    val category: ModuleCategory = ModuleCategory.SECURITY,
    val status: ModuleAuditStatus = ModuleAuditStatus.STANDBY,
    val details: List<String> = emptyList(),
    val remediationHint: String = ""
)

enum class HealthMetricFocus {
    ALL,
    RAM,
    CPU,
    BATTERY,
    DISK
}

data class HangDiagnosisCardState(
    val isVisible: Boolean = true,
    val healthScore: Int = 96,
    val healthGrade: String = "EXCELLENT",
    val hangRiskLevel: String = "LOW (OPTIMAL)",
    val hasHangIssues: Boolean = false,
    val rootCauses: List<String> = listOf("System telemetry active — no hang bottlenecks detected"),
    val actionableFixes: List<String> = listOf("System is running smoothly. Keep at least 15% storage free."),
    val batteryVoltageMv: Int = 3980,
    val batteryTempC: String = "32.0°C",
    val diskUsagePct: Int = 42,
    val uptimeFormatted: String = "12.0h",
    val activeSensorsCount: Int = 18
)

data class CyberGuardUiState(
    val activeWorkspace: LinuxWorkspace = LinuxWorkspace.WORKSTATION,
    val isBotConfigured: Boolean = false,
    val isBotSetupExpanded: Boolean = false,
    val showSuccessPopup: Boolean = false,
    val showLiveHealthModal: Boolean = false,
    val showMetricDetailWindow: Boolean = false,
    val selectedHealthMetric: HealthMetricFocus = HealthMetricFocus.ALL,
    val showSmartFinanceModal: Boolean = false,
    val showVoiceChangerModal: Boolean = false,
    val deviceId: String = "",
    val isParentDevice: Boolean = false,
    val isParentModeUnlocked: Boolean = false,
    val showParentPinDialog: Boolean = false,
    val showParentControlModal: Boolean = false,
    val controlServerUrl: String = "",
    val isServerPinConfigured: Boolean = false,
    val pinDialogLoading: Boolean = false,
    val pinDialogError: String? = null,
    val pinDialogSuccess: String? = null,
    val childFeaturePolicy: ChildFeaturePolicy = ChildFeaturePolicy(),
    val controlledDevices: List<ControlledDeviceRecord> = emptyList(),
    val isParentFetching: Boolean = false,
    val parentPanelMessage: String? = null,
    val isParentPanelError: Boolean = false,
    val lastControlSyncTime: String = "",
    val appReleaseConfig: AppReleaseConfig = AppReleaseConfig(),
    val serverScriptVersion: Int = RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION,
    val showParentDeployPopup: Boolean = false,
    val isAppUpdateAvailable: Boolean = false,
    val showInAppUpdaterSheet: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgressPct: Int = 0,
    val updateDownloadedBytes: Long = 0L,
    val updateTotalBytes: Long = 0L,
    val updateStageText: String = "",
    val updateErrorText: String? = null,
    val downloadedApkPath: String? = null,
    val needsInstallPermission: Boolean = false,
    val isControlScriptCopied: Boolean = false,
    val googleSheetUrl: String = "",
    val isGoogleSheetConnected: Boolean = false,
    val isGoogleSheetSyncing: Boolean = false,
    val googleSheetSyncMessage: String? = null,
    val isGoogleSheetSyncSuccess: Boolean = true,
    val lastGoogleSheetSyncTime: String = "",
    val isAppsScriptCopied: Boolean = false,
    val inputBotToken: String = "",
    val inputChatId: String = "",
    val showAuthError: Boolean = false,
    val authErrorMessage: String = "Please enter both Bot Token and Chat ID.",
    val botTestStatusMessage: String? = null,
    val isBotTestSuccess: Boolean = false,
    val isTestingBot: Boolean = false,
    val botBadgeState: BotBadgeState = BotBadgeState.AUTH_WARNING,
    val botStatusText: String = "SETUP BOT",
    val statOverall: String = "READY",
    val isStatOverallThreat: Boolean = false,
    val statIp: String = "Scanning...",
    val isIpCopied: Boolean = false,
    val statIsp: String = "Local Network",
    val statPorts: String = "${ForensicScanner.BACKDOOR_PORTS.size} CLOSED",
    val isScanning: Boolean = false,
    val scanProgressPct: Int = 0,
    val scanProgressText: String = "Ready — Unified 12-module Security + Health & Hang Scan",
    val ramUsagePct: Int = 42,
    val cpuLoadPct: Int = 24,
    val batteryPct: Int = 85,
    val batteryTempC: Float = 32.0f,
    val batteryTempText: String = "32.0°C",
    val diskUsagePct: Int = 45,
    val batteryVoltageMv: Int = 3950,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val kernelBanner: String = "Linux ${(System.getProperty("os.version") ?: "6.1").substringBefore("-")} • Android ${Build.VERSION.RELEASE}",
    val mountedFiles: List<MountedFileTarget> = emptyList(),
    val liveTelemetryHistory: List<LiveTelemetryPoint> = emptyList(),
    val liveBgSnapshot: LiveBackgroundAuditSnapshot = LiveBackgroundAuditSnapshot(),
    val liveHardwareDetails: LiveHardwareDetails = LiveHardwareDetails(),
    val hangDiagnosisCard: HangDiagnosisCardState = HangDiagnosisCardState(),
    val auditModules: List<AuditModuleItem> = defaultAuditModules(),
    val selectedModuleForDetail: AuditModuleItem? = null,
    val latestDetectedApps: List<DetectedAppThreat> = emptyList(),
    val latestFileHits: List<String> = emptyList(),
    val latestAdvisories: List<String> = emptyList(),
    val latestAppsAuditedCount: Int = 0,
    val latestSideloadedCount: Int = 0,
    val latestFilesScannedCount: Int = 0,
    val latestDnsIntegrity: String = "Pending scan",
    val showCleanOptimizeDialog: Boolean = false,
    val isCleaningJunk: Boolean = false,
    val cleaningProgressPct: Int = 0,
    val junkCleanSummary: JunkCleanSummary = JunkCleanSummary(),
    val lastCleanResult: CleanExecutionResult? = null,
    val useModernUi: Boolean = true,
    val consoleLines: List<ConsoleEntry> = listOf(
        ConsoleEntry(
            timestamp = "00:00:00",
            tag = "KERNEL",
            message = "CyberGuard Unified Security + Health & Hang Engine ready.",
            level = ConsoleLevel.INFO
        ),
        ConsoleEntry(
            timestamp = "00:00:01",
            tag = "READY",
            message = "Tap 'RUN FULL SYSTEM SCAN' to execute all 12 Security & Health modules.",
            level = ConsoleLevel.SUCCESS
        )
    )
) {
    val effectivePolicy: ChildFeaturePolicy
        get() = if (isParentDevice) ChildFeaturePolicy.allEnabled() else childFeaturePolicy

    fun isWorkspaceEnabled(workspace: LinuxWorkspace): Boolean {
        val pol = effectivePolicy
        return when (workspace) {
            LinuxWorkspace.WORKSTATION -> pol.workstationEnabled
            LinuxWorkspace.MODULES -> pol.modulesEnabled
            LinuxWorkspace.REPORTS -> pol.reportsEnabled
            LinuxWorkspace.BOT_CONFIG -> pol.botApiEnabled
        }
    }

    fun firstEnabledWorkspaceOrNull(): LinuxWorkspace? {
        return LinuxWorkspace.entries.firstOrNull { isWorkspaceEnabled(it) }
    }

    companion object {
        fun defaultAuditModules(): List<AuditModuleItem> = listOf(
            // 8 Security Modules
            AuditModuleItem(
                id = "kernel_root",
                code = "MOD-01",
                title = "01. Kernel & Root Binary Check",
                detail = "Checks 9 system su paths & ROM build signature",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "adb_sec",
                code = "MOD-02",
                title = "02. USB Debugging & ADB Guard",
                detail = "Checks USB ADB state & developer flags",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "hw_telemetry",
                code = "MOD-03",
                title = "03. Hardware, RAM & Battery Sensor",
                detail = "Audits memory allocation, CPU cores & battery state",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "net_tunnel",
                code = "MOD-04",
                title = "04. Public IP, ISP & VPN Tunnel",
                detail = "Checks active network interfaces & proxy/VPN routing",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "tcp_backdoors",
                code = "MOD-05",
                title = "05. Localhost TCP Backdoor Ports",
                detail = "Probes 127.0.0.1 ports: 31337, 4444, 9050, 8080, 1337, 27042, 6667, 5555",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "doh_dns",
                code = "MOD-06",
                title = "06. Cloudflare DoH DNS Integrity",
                detail = "Verifies encrypted DNS resolution against hijacking",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "pkg_audit",
                code = "MOD-07",
                title = "07. Installed App & Spyware Audit",
                detail = "Scans installed apps for RAT, Spyware & Trojan permissions",
                category = ModuleCategory.SECURITY
            ),
            AuditModuleItem(
                id = "file_heuristics",
                code = "MOD-08",
                title = "08. Multi-Engine APK & File Antivirus",
                detail = "Deep-scans APK/ZIP entries, SHA-256 digests & malware signatures",
                category = ModuleCategory.SECURITY
            ),
            // 4 New Health & Hang Diagnostic Modules
            AuditModuleItem(
                id = "storage_io",
                code = "MOD-09",
                title = "09. Storage & Disk I/O Bottleneck",
                detail = "Audits internal flash free space & 64KB read/write I/O latency",
                category = ModuleCategory.HEALTH_HANG
            ),
            AuditModuleItem(
                id = "ram_thermal",
                code = "MOD-10",
                title = "10. RAM Pressure & Thermal Throttling",
                detail = "Detects low-memory swapping & CPU/battery overheating (°C)",
                category = ModuleCategory.HEALTH_HANG
            ),
            AuditModuleItem(
                id = "uptime_load",
                code = "MOD-11",
                title = "11. Uptime & Background Load",
                detail = "Checks hours since last reboot & CPU thread scheduling jitter",
                category = ModuleCategory.HEALTH_HANG
            ),
            AuditModuleItem(
                id = "battery_sensors",
                code = "MOD-12",
                title = "12. Battery Voltage & Sensors Health",
                detail = "Audits voltage (mV), battery health & active hardware sensors",
                category = ModuleCategory.HEALTH_HANG
            )
        )
    }
}

class CyberGuardViewModel(
    private val appContext: Context,
    private val repository: CyberGuardRepository,
    private val scanner: ForensicScanner,
    private val enableRealtimeTicker: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(CyberGuardUiState())
    val uiState: StateFlow<CyberGuardUiState> = _uiState.asStateFlow()

    private val isSamplingTelemetry = AtomicBoolean(false)
    private var updateDownloadJob: Job? = null

    val scanLogs: StateFlow<List<ScanLogEntity>> = repository.allLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val financeTransactions: StateFlow<List<FinanceTransactionEntity>> = repository.allTransactions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val financeBudgets: StateFlow<List<FinanceBudgetEntity>> = repository.allBudgets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val financeCustomCategories: StateFlow<List<FinanceCustomCategoryEntity>> = repository.allCustomCategories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        val devId = repository.getOrCreateDeviceId()
        val savedIsParent = repository.isParentDevice()
        val savedControlUrl = repository.getControlServerUrl()
        val savedPinHint = repository.isServerPinConfiguredHint() || repository.getSavedParentPinHash().isNotBlank()
        val cachedPolicy = repository.getCachedChildPolicy()
        val cachedRelease = repository.getCachedAppRelease()
        val cachedUpdateAvailable = cachedRelease.isUpdateAvailableForDevice(BuildConfig.VERSION_CODE, devId)
        val savedModernUi = repository.useModernUi()

        _uiState.update {
            it.copy(
                deviceId = devId,
                isParentDevice = savedIsParent,
                isParentModeUnlocked = false,
                controlServerUrl = savedControlUrl,
                isServerPinConfigured = savedPinHint,
                childFeaturePolicy = cachedPolicy,
                appReleaseConfig = cachedRelease,
                isAppUpdateAvailable = cachedUpdateAvailable,
                useModernUi = savedModernUi
            )
        }

        val savedToken = repository.getSavedBotToken()
        val savedChatId = repository.getSavedChatId()
        val savedBotUsername = repository.getSavedBotUsername()
        if (savedToken.isNotBlank() && savedChatId.isNotBlank()) {
            val initialBotLabel = if (savedBotUsername.isNotBlank()) "@$savedBotUsername" else "@telegram_bot"
            _uiState.update {
                it.copy(
                    isBotConfigured = true,
                    isBotSetupExpanded = false,
                    inputBotToken = savedToken,
                    inputChatId = savedChatId,
                    activeWorkspace = LinuxWorkspace.WORKSTATION,
                    botBadgeState = BotBadgeState.ONLINE,
                    botStatusText = initialBotLabel
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isBotConfigured = false,
                    isBotSetupExpanded = false,
                    activeWorkspace = LinuxWorkspace.WORKSTATION,
                    botBadgeState = BotBadgeState.AUTH_WARNING,
                    botStatusText = "SETUP BOT"
                )
            }
        }
        enforceEffectivePolicyOnUi()
        val savedSheetUrl = repository.getSavedGoogleSheetUrl()
        val savedSheetLastSync = repository.getSavedLastSheetSyncTime()
        if (savedSheetUrl.isNotBlank()) {
            _uiState.update {
                it.copy(
                    googleSheetUrl = savedSheetUrl,
                    isGoogleSheetConnected = GoogleSheetDatabaseClient.isValidWebhookUrl(savedSheetUrl),
                    lastGoogleSheetSyncTime = savedSheetLastSync
                )
            }
        }

        // Defer heavy background initializations slightly so UI renders instantly on launch
        if (enableRealtimeTicker) {
            viewModelScope.launch(Dispatchers.Default) {
                delay(350L)
                sampleLiveTelemetryOnce()
                if (savedToken.isNotBlank() && savedChatId.isNotBlank()) {
                    verifyBotInBackground(savedToken)
                }
                probeInitialIpInBackground()
                startRealtimeHealthMonitorLoop()
                startRemoteDeviceControlSyncLoop()
            }
        }
    }

    private fun startRealtimeHealthMonitorLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(5000L)
                val cur = _uiState.value
                if (!cur.showParentControlModal && !cur.showSmartFinanceModal && !cur.showVoiceChangerModal) {
                    sampleLiveTelemetryOnce(forceHeavyRefresh = false)
                }
            }
        }
    }

    private fun startRemoteDeviceControlSyncLoop() {
        viewModelScope.launch {
            delay(600L)
            syncDevicePingWithControlServer()
            while (isActive) {
                delay(25_000L)
                syncDevicePingWithControlServer()
            }
        }
    }

    fun sampleLiveTelemetryOnce(forceHeavyRefresh: Boolean = false) {
        if (!isSamplingTelemetry.compareAndSet(false, true)) return
        try {
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            val point = scanner.collectLiveTelemetrySnapshot(timeStr)
            val bgSnap = scanner.collectLiveBackgroundConsumers(
                mountedFiles = _uiState.value.mountedFiles,
                currentRamPct = point.ramPct,
                currentCpuPct = point.cpuLoadPct,
                forceRefresh = forceHeavyRefresh
            )
            val hwDetails = scanner.collectLiveHardwareDetails(
                point = point,
                openFdCount = bgSnap.openFdCount,
                forceRefresh = forceHeavyRefresh
            )
            val liveDiag = scanner.computeHealthAndHangDiagnosis(
                storage = StorageIoAuditResult(
                    totalGb = hwDetails.totalDiskGb,
                    usedGb = hwDetails.usedDiskGb,
                    freeGb = hwDetails.freeDiskGb,
                    usagePct = hwDetails.diskUsagePct,
                    ioWriteLatencyMs = hwDetails.ioWriteLatencyMs,
                    isStorageCritical = hwDetails.isStorageCritical,
                    isIoSlow = hwDetails.isIoSlow
                ),
                ramThermal = RamThermalAuditResult(
                    ramUsagePct = hwDetails.ramUsagePct,
                    availMb = hwDetails.availRamMb,
                    thresholdMb = hwDetails.thresholdMb,
                    isLowMemoryState = hwDetails.isLowMemory,
                    batteryTempC = hwDetails.tempC,
                    isThermalThrottling = hwDetails.tempC >= 40.0f,
                    isHighRamPressure = hwDetails.ramUsagePct >= 82 || hwDetails.isLowMemory
                ),
                uptimeLoad = UptimeLoadAuditResult(
                    uptimeHours = hwDetails.uptimeHours,
                    uptimeFormatted = hwDetails.uptimeFormatted,
                    cpuJitterMs = hwDetails.cpuJitterMs,
                    needsReboot = hwDetails.uptimeHours >= 72.0,
                    highCpuJitter = hwDetails.cpuJitterMs > 25.0
                ),
                batterySensors = BatterySensorsAuditResult(
                    voltageMv = hwDetails.voltageMv,
                    tempC = hwDetails.tempC,
                    healthLabel = hwDetails.batteryHealthLabel,
                    technology = hwDetails.batteryTechnology,
                    totalSensorsCount = hwDetails.activeSensorsCount,
                    keySensorsPresent = hwDetails.activeSensorsCount > 0,
                    isBatteryDegraded = hwDetails.batteryHealthLabel != "GOOD" && hwDetails.batteryHealthLabel != "NORMAL"
                ),
                pkgAudit = PackageAuditResult(
                    totalUserApps = bgSnap.totalRunningApps,
                    sideloadedCount = 0,
                    highRiskPackages = emptyList()
                ),
                bgSnapshot = bgSnap
            )
            val rootAudit = scanner.auditKernelAndRootState()
            val secAudit = scanner.auditDeviceSecuritySettings()
            val topAppSummary = bgSnap.topAppConsumer?.let {
                "Top: ${it.name} (${it.cpuPercent}% CPU, ${it.ramMb.toInt()}MB)"
            } ?: "${bgSnap.totalRunningApps} Apps"

            _uiState.update { state ->
                val updatedHistory = (state.liveTelemetryHistory + point).takeLast(24)
                if (state.isScanning) {
                    // During an active 12-stage scan, update live waveform history & BG snapshot without
                    // overwriting scan-stage metrics mid-flight
                    state.copy(
                        cpuLoadPct = point.cpuLoadPct,
                        batteryPct = point.batteryPct,
                        liveTelemetryHistory = updatedHistory,
                        liveBgSnapshot = bgSnap,
                        liveHardwareDetails = hwDetails
                    )
                } else {
                    val syncedModules = state.auditModules.map { mod ->
                        if (mod.status == ModuleAuditStatus.SCANNING) {
                            mod
                        } else {
                            when (mod.id) {
                                "kernel_root" -> mod.copy(
                                    status = if (rootAudit.isRootDetected) ModuleAuditStatus.CRITICAL else ModuleAuditStatus.CLEAN,
                                    detail = rootAudit.summary
                                )
                                "adb_sec" -> mod.copy(
                                    status = if (secAudit.warnings.isNotEmpty()) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                                    detail = secAudit.summary
                                )
                                "hw_telemetry" -> mod.copy(
                                    status = ModuleAuditStatus.CLEAN,
                                    detail = "RAM ${hwDetails.usedRamMb}/${hwDetails.totalRamMb}MB (${hwDetails.ramUsagePct}%) • CPU ${hwDetails.cpuCores} Cores (${hwDetails.cpuAbi}) • Bat ${hwDetails.batteryPct}% (${String.format(Locale.US, "%.1f°C", hwDetails.tempC)})"
                                )
                                "storage_io" -> mod.copy(
                                    status = if (hwDetails.isStorageCritical || hwDetails.isIoSlow) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                                    detail = "Used ${hwDetails.usedDiskGb}/${hwDetails.totalDiskGb}GB (${hwDetails.diskUsagePct}%) • Free ${hwDetails.freeDiskGb}GB • I/O ${hwDetails.ioWriteLatencyMs}ms"
                                )
                                "ram_thermal" -> mod.copy(
                                    status = if (hwDetails.tempC >= 40.0f || hwDetails.ramUsagePct >= 82 || hwDetails.isLowMemory) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                                    detail = "RAM ${hwDetails.ramUsagePct}% (Free ${hwDetails.availRamMb}MB) • Temp ${String.format(Locale.US, "%.1f°C", hwDetails.tempC)} • LowMem: ${if (hwDetails.isLowMemory) "YES" else "NO"}"
                                )
                                "uptime_load" -> mod.copy(
                                    status = if (hwDetails.uptimeHours >= 72.0 || hwDetails.cpuJitterMs > 25.0) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                                    detail = "Uptime ${hwDetails.uptimeFormatted} • Jitter ${hwDetails.cpuJitterMs}ms • ${bgSnap.totalRunningApps} Apps & ${bgSnap.openFdCount} FDs • $topAppSummary"
                                )
                                "battery_sensors" -> mod.copy(
                                    status = if (hwDetails.batteryHealthLabel != "GOOD" && hwDetails.batteryHealthLabel != "NORMAL") ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                                    detail = "Health: ${hwDetails.batteryHealthLabel} • ${hwDetails.voltageMv}mV (${hwDetails.batteryTechnology}) • ${hwDetails.activeSensorsCount} Active Sensors"
                                )
                                else -> mod
                            }
                        }
                    }

                    state.copy(
                        ramUsagePct = point.ramPct,
                        cpuLoadPct = point.cpuLoadPct,
                        batteryPct = point.batteryPct,
                        batteryTempC = point.tempC,
                        batteryTempText = String.format(Locale.US, "%.1f°C", point.tempC),
                        diskUsagePct = point.diskPct,
                        batteryVoltageMv = point.voltageMv,
                        liveTelemetryHistory = updatedHistory,
                        liveBgSnapshot = bgSnap,
                        liveHardwareDetails = hwDetails,
                        auditModules = syncedModules,
                        hangDiagnosisCard = HangDiagnosisCardState(
                            isVisible = true,
                            healthScore = liveDiag.healthScore,
                            healthGrade = liveDiag.healthGrade,
                            hangRiskLevel = liveDiag.hangRiskLevel,
                            hasHangIssues = liveDiag.hasHangIssues,
                            rootCauses = liveDiag.rootCauses,
                            actionableFixes = liveDiag.actionableFixes,
                            batteryVoltageMv = hwDetails.voltageMv,
                            batteryTempC = String.format(Locale.US, "%.1f°C", hwDetails.tempC),
                            diskUsagePct = hwDetails.diskUsagePct,
                            uptimeFormatted = hwDetails.uptimeFormatted,
                            activeSensorsCount = hwDetails.activeSensorsCount
                        )
                    )
                }
            }
        } catch (_: Exception) {
        } finally {
            isSamplingTelemetry.set(false)
        }
    }

    fun toggleLiveHealthModal(show: Boolean) {
        _uiState.update {
            it.copy(
                showLiveHealthModal = show,
                showMetricDetailWindow = if (!show) false else it.showMetricDetailWindow,
                selectedHealthMetric = if (!show) HealthMetricFocus.ALL else it.selectedHealthMetric,
                showSmartFinanceModal = if (show) false else it.showSmartFinanceModal
            )
        }
        if (show) {
            viewModelScope.launch(Dispatchers.Default) {
                sampleLiveTelemetryOnce()
            }
        }
    }

    fun openLiveHealthWithMetric(metric: HealthMetricFocus) {
        _uiState.update {
            it.copy(
                showLiveHealthModal = true,
                showMetricDetailWindow = metric != HealthMetricFocus.ALL,
                selectedHealthMetric = metric,
                showSmartFinanceModal = false,
                showVoiceChangerModal = false
            )
        }
        viewModelScope.launch(Dispatchers.Default) {
            sampleLiveTelemetryOnce(forceHeavyRefresh = true)
        }
    }

    fun selectHealthMetric(metric: HealthMetricFocus) {
        _uiState.update {
            it.copy(
                selectedHealthMetric = metric,
                showMetricDetailWindow = metric != HealthMetricFocus.ALL
            )
        }
        viewModelScope.launch(Dispatchers.Default) {
            sampleLiveTelemetryOnce()
        }
    }

    fun closeMetricDetailWindow() {
        _uiState.update {
            it.copy(
                showMetricDetailWindow = false,
                selectedHealthMetric = HealthMetricFocus.ALL
            )
        }
    }

    fun toggleSmartFinanceModal(show: Boolean) {
        if (show && !_uiState.value.effectivePolicy.smartFinanceEnabled) {
            printConsole("POLICY", "Smart Finance is currently hidden by Administrator.", ConsoleLevel.WARNING)
            return
        }
        _uiState.update {
            it.copy(
                showSmartFinanceModal = show,
                showVoiceChangerModal = if (show) false else it.showVoiceChangerModal,
                showLiveHealthModal = if (show) false else it.showLiveHealthModal,
                showMetricDetailWindow = if (show) false else it.showMetricDetailWindow
            )
        }
    }

    fun toggleVoiceChangerModal(show: Boolean) {
        if (show && !_uiState.value.effectivePolicy.voiceChangerEnabled) {
            printConsole("POLICY", "Voice Changer is currently hidden by Administrator.", ConsoleLevel.WARNING)
            return
        }
        _uiState.update {
            it.copy(
                showVoiceChangerModal = show,
                showSmartFinanceModal = if (show) false else it.showSmartFinanceModal,
                showLiveHealthModal = if (show) false else it.showLiveHealthModal,
                showMetricDetailWindow = if (show) false else it.showMetricDetailWindow
            )
        }
    }

    fun selectWorkspace(workspace: LinuxWorkspace) {
        if (!_uiState.value.isWorkspaceEnabled(workspace)) {
            val fallback = _uiState.value.firstEnabledWorkspaceOrNull() ?: return
            _uiState.update { it.copy(activeWorkspace = fallback) }
            return
        }
        _uiState.update {
            it.copy(
                activeWorkspace = workspace,
                isBotSetupExpanded = false,
                showSmartFinanceModal = false,
                showVoiceChangerModal = false,
                showAuthError = false,
                botTestStatusMessage = null
            )
        }
        if (workspace == LinuxWorkspace.MODULES || workspace == LinuxWorkspace.WORKSTATION) {
            viewModelScope.launch(Dispatchers.Default) {
                sampleLiveTelemetryOnce()
            }
        }
    }

    fun openBotSetupForm() {
        val pol = _uiState.value.effectivePolicy
        if (!pol.botApiEnabled || !pol.telegramBotEnabled) {
            printConsole("POLICY", "Telegram Bot setup is currently disabled by Administrator.", ConsoleLevel.WARNING)
            return
        }
        _uiState.update {
            it.copy(
                activeWorkspace = LinuxWorkspace.BOT_CONFIG,
                isBotSetupExpanded = true,
                showLiveHealthModal = false,
                showSmartFinanceModal = false,
                showVoiceChangerModal = false,
                showAuthError = false,
                botTestStatusMessage = null
            )
        }
    }

    fun closeBotSetupForm() {
        _uiState.update {
            it.copy(
                isBotSetupExpanded = false,
                showAuthError = false,
                botTestStatusMessage = null
            )
        }
    }

    fun updateBotToken(value: String) {
        _uiState.update {
            it.copy(
                inputBotToken = value,
                showAuthError = false,
                botTestStatusMessage = null
            )
        }
    }

    fun updateChatId(value: String) {
        _uiState.update {
            it.copy(
                inputChatId = value,
                showAuthError = false,
                botTestStatusMessage = null
            )
        }
    }

    fun submitAuthConfig() {
        val token = _uiState.value.inputBotToken.trim()
        val chatId = _uiState.value.inputChatId.trim()

        if (token.isBlank() || chatId.isBlank()) {
            _uiState.update {
                it.copy(
                    showAuthError = true,
                    authErrorMessage = "Please enter both Bot Token and Chat ID."
                )
            }
            return
        }

        repository.saveAuthConfig(token, chatId)
        val savedUsername = repository.getSavedBotUsername()
        val botLabel = if (savedUsername.isNotBlank()) "@$savedUsername" else "@telegram_bot"
        _uiState.update {
            it.copy(
                isBotConfigured = true,
                isBotSetupExpanded = false,
                activeWorkspace = LinuxWorkspace.WORKSTATION,
                showSuccessPopup = false,
                showAuthError = false,
                botTestStatusMessage = null,
                botBadgeState = BotBadgeState.ONLINE,
                botStatusText = botLabel
            )
        }
        printConsole(
            "BOT",
            "Telegram Bot saved & hidden. Tap top $botLabel button anytime to modify.",
            ConsoleLevel.SUCCESS
        )
        verifyBotInBackground(token)
    }

    fun testTelegramConnection() {
        val token = _uiState.value.inputBotToken.trim()
        val chatId = _uiState.value.inputChatId.trim()

        if (token.isBlank() || chatId.isBlank()) {
            _uiState.update {
                it.copy(
                    showAuthError = true,
                    authErrorMessage = "Please enter both Bot Token and Chat ID to test."
                )
            }
            return
        }

        if (_uiState.value.isTestingBot) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTestingBot = true,
                    showAuthError = false,
                    botTestStatusMessage = "Verifying Bot Token & sending test ping..."
                )
            }

            val verifyRes = scanner.verifyTelegramBot(token)
            if (!verifyRes.isOnline) {
                _uiState.update {
                    it.copy(
                        isTestingBot = false,
                        isBotTestSuccess = false,
                        botBadgeState = BotBadgeState.AUTH_WARNING,
                        botStatusText = if (it.isBotConfigured) "@telegram_bot" else "BOT ERROR",
                        botTestStatusMessage = "Invalid Bot Token: ${verifyRes.errorDetail ?: "Check token"}"
                    )
                }
                return@launch
            }

            val pingResult = scanner.sendTelegramReport(
                token = token,
                chatId = chatId,
                markdownMessage = "✅ *CyberGuard Linux EDR Connected*\nUnified 12-module Security + Phone Health & Hang Diagnostic daemon is active.",
                plainTextFallback = "CyberGuard Linux EDR Connected: Unified 12-module daemon is active."
            )

            if (pingResult.success) {
                repository.saveAuthConfig(token, chatId)
                verifyRes.botUsername?.takeIf { it.isNotBlank() }?.let { repository.saveBotUsername(it) }
                val botLabel = verifyRes.botUsername?.let { "@$it" } ?: "@telegram_bot"
                _uiState.update {
                    it.copy(
                        isBotConfigured = true,
                        isTestingBot = false,
                        isBotTestSuccess = true,
                        botBadgeState = BotBadgeState.ONLINE,
                        botStatusText = botLabel,
                        botTestStatusMessage = "Connected ($botLabel) — Test message sent! Tap Save to close setup."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isTestingBot = false,
                        isBotTestSuccess = false,
                        botBadgeState = BotBadgeState.AUTH_WARNING,
                        botStatusText = verifyRes.botUsername?.let { u -> "@$u" } ?: "CHAT ERR",
                        botTestStatusMessage = "Bot valid, but message failed: ${pingResult.errorDetail ?: "Check Chat ID"}"
                    )
                }
            }
        }
    }

    fun openDashboard() {
        _uiState.update {
            it.copy(
                showSuccessPopup = false,
                isBotSetupExpanded = false,
                activeWorkspace = LinuxWorkspace.WORKSTATION
            )
        }
        printConsole("BOT", "Telegram Bot linked and ready for unified reports.", ConsoleLevel.SUCCESS)
        probeInitialIpInBackground()
    }

    fun reconfigureAuth() {
        _uiState.update {
            it.copy(
                showSuccessPopup = false,
                isBotSetupExpanded = true,
                activeWorkspace = LinuxWorkspace.BOT_CONFIG
            )
        }
    }

    fun mountFileUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (_uiState.value.isScanning) {
            printConsole("MOUNT", "Wait for active system scan to complete before staging new files.", ConsoleLevel.WARNING)
            return
        }
        viewModelScope.launch {
            val resolved = withContext(Dispatchers.IO) {
                uris.map { scanner.resolveUriMetadata(it) }
            }
            val existing = _uiState.value.mountedFiles
            val updatedList = (existing + resolved).distinctBy { "${it.name}|${it.uri}" }
            _uiState.update { state ->
                state.copy(mountedFiles = updatedList)
            }
            printConsole(
                "MOUNT",
                "Mounted ${resolved.size} file(s) — running instant SHA-256 & Malware Engine scan...",
                ConsoleLevel.INFO
            )
            runInstantMountedFileScan(updatedList)
            withContext(Dispatchers.Default) {
                sampleLiveTelemetryOnce()
            }
        }
    }

    fun mountDemoSuspectSample() {
        if (_uiState.value.isScanning) {
            printConsole("TEST", "Wait for active system scan to complete before staging test payload.", ConsoleLevel.WARNING)
            return
        }
        val demoPayload = (
            "ELF_DEMO_SAMPLE\n" +
                "metasploit reverse_tcp payload simulation\n" +
                "Runtime.getRuntime().exec(\"/system/bin/su\")\n" +
                "DexClassLoader AccessibilityService SmsManager"
            ).toByteArray(StandardCharsets.UTF_8)

        val demoHeader = byteArrayOf(0x7F, 0x45, 0x4C, 0x46) + demoPayload
        val demoSample = MountedFileTarget(
            name = "invoice_receipt.pdf.apk",
            sizeBytes = demoHeader.size.toLong(),
            uri = null,
            syntheticBytes = demoHeader
        )
        val existingWithoutDemo = _uiState.value.mountedFiles.filterNot { it.name == demoSample.name && it.uri == null }
        val updatedList = existingWithoutDemo + demoSample
        _uiState.update { state ->
            state.copy(mountedFiles = updatedList)
        }
        printConsole(
            "TEST",
            "Mounted test payload 'invoice_receipt.pdf.apk' — running instant virus check...",
            ConsoleLevel.WARNING
        )
        viewModelScope.launch {
            runInstantMountedFileScan(updatedList)
            withContext(Dispatchers.Default) {
                sampleLiveTelemetryOnce()
            }
        }
    }

    private suspend fun runInstantMountedFileScan(files: List<MountedFileTarget>) {
        val scanRes = scanner.scanMountedFiles(files = files, includeSystemAutoScan = false)
        if (scanRes.sampleHashes.isNotEmpty()) {
            printConsole(
                "SHA256",
                "File Digest: ${scanRes.sampleHashes.joinToString(" • ")}",
                ConsoleLevel.INFO
            )
        }
        if (scanRes.hits.isNotEmpty()) {
            scanRes.hits.forEach { hit ->
                printConsole("VIRUS-HIT", hit, ConsoleLevel.CRITICAL)
            }
            updateModuleState(
                "file_heuristics",
                ModuleAuditStatus.CRITICAL,
                "${scanRes.hits.size} threat(s) detected in ${scanRes.scannedCount} mounted file(s)!"
            )
            _uiState.update {
                it.copy(
                    statOverall = "${scanRes.hits.size} THREAT(S)",
                    isStatOverallThreat = true
                )
            }
        } else {
            printConsole(
                "ANTIVIRUS",
                "Instant File Check Clean: ${scanRes.scannedCount} file(s) verified (0 Viruses)",
                ConsoleLevel.SUCCESS
            )
            updateModuleState(
                "file_heuristics",
                ModuleAuditStatus.CLEAN,
                "${scanRes.scannedCount} mounted file(s) verified • 0 Viruses"
            )
            _uiState.update {
                it.copy(
                    statOverall = "CLEAN (${scanRes.scannedCount} FILE)",
                    isStatOverallThreat = false
                )
            }
        }
    }

    fun clearMountedFiles() {
        if (_uiState.value.isScanning) {
            printConsole("MOUNT", "Cannot clear staged files while a full system scan is in progress.", ConsoleLevel.WARNING)
            return
        }
        _uiState.update {
            it.copy(
                mountedFiles = emptyList(),
                statOverall = "READY",
                isStatOverallThreat = false
            )
        }
        updateModuleState(
            "file_heuristics",
            ModuleAuditStatus.STANDBY,
            "Deep-scans APK/ZIP entries, SHA-256 digests & malware signatures"
        )
        printConsole("MOUNT", "Cleared staged files and reset malware alert state.", ConsoleLevel.MUTED)
        viewModelScope.launch(Dispatchers.Default) {
            sampleLiveTelemetryOnce()
        }
    }

    fun clearLogFile() {
        viewModelScope.launch {
            repository.clearAllLogs()
            printConsole("LOGS", "Cleared all saved forensic & health reports.", ConsoleLevel.WARNING)
        }
    }

    private fun updateModuleState(
        moduleId: String,
        status: ModuleAuditStatus,
        detail: String,
        details: List<String> = emptyList(),
        remediationHint: String = ""
    ) {
        _uiState.update { state ->
            val updated = state.auditModules.map { item ->
                if (item.id == moduleId) {
                    item.copy(
                        status = status,
                        detail = detail,
                        details = details,
                        remediationHint = remediationHint
                    )
                } else {
                    item
                }
            }
            val refreshedSelected = if (state.selectedModuleForDetail?.id == moduleId) {
                updated.firstOrNull { it.id == moduleId }
            } else {
                state.selectedModuleForDetail
            }
            state.copy(
                auditModules = updated,
                selectedModuleForDetail = refreshedSelected
            )
        }
    }

    private fun verifyBotInBackground(token: String) {
        viewModelScope.launch {
            val savedUsername = repository.getSavedBotUsername()
            _uiState.update {
                it.copy(
                    botBadgeState = BotBadgeState.CHECKING,
                    botStatusText = if (savedUsername.isNotBlank()) "@$savedUsername" else "@telegram_bot"
                )
            }
            val result = scanner.verifyTelegramBot(token)
            if (result.isOnline) {
                result.botUsername?.takeIf { it.isNotBlank() }?.let { repository.saveBotUsername(it) }
                val label = result.botUsername?.let { "@$it" } ?: "@telegram_bot"
                _uiState.update {
                    it.copy(
                        botBadgeState = BotBadgeState.ONLINE,
                        botStatusText = label
                    )
                }
            } else {
                val fallbackLabel = repository.getSavedBotUsername().takeIf { it.isNotBlank() }?.let { "@$it" } ?: "@telegram_bot"
                _uiState.update {
                    it.copy(
                        botBadgeState = if (it.isBotConfigured) BotBadgeState.ONLINE else BotBadgeState.AUTH_WARNING,
                        botStatusText = if (it.isBotConfigured) fallbackLabel else "SETUP BOT"
                    )
                }
            }
        }
    }

    private fun probeInitialIpInBackground() {
        viewModelScope.launch {
            // Sync Network/IP (MOD-04), Local TCP Ports (MOD-05), DoH DNS (MOD-06),
            // Installed Apps (MOD-07), and Device APK/File Antivirus (MOD-08) with the real device
            val net = scanner.auditNetworkAndIp()
            val ifaceInfo = if (net.activeInterfaces.isNotEmpty()) net.activeInterfaces.joinToString("/") else "wlan0"
            if (net.lookupSucceeded && net.ipAddr != "Unknown") {
                _uiState.update {
                    it.copy(
                        statIp = net.ipAddr,
                        statIsp = "${net.ispName} • ${net.country}"
                    )
                }
            } else {
                _uiState.update { it.copy(statIp = "Offline") }
            }
            if (!_uiState.value.isScanning) {
                updateModuleState(
                    "net_tunnel",
                    if (net.isVpnActive) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                    "${net.ipAddr} (${net.ispName}) • Iface: $ifaceInfo • ${net.vpnFlag}"
                )
            }

            val openSpecs = scanner.probeLocalBackdoorPorts()
            if (!_uiState.value.isScanning) {
                val portCount = ForensicScanner.BACKDOOR_PORTS.size
                _uiState.update {
                    it.copy(statPorts = if (openSpecs.isEmpty()) "$portCount CLOSED" else "${openSpecs.size} OPEN!")
                }
                if (openSpecs.isEmpty()) {
                    updateModuleState(
                        "tcp_backdoors",
                        ModuleAuditStatus.CLEAN,
                        "All $portCount RAT/backdoor ports closed on 127.0.0.1",
                        details = ForensicScanner.BACKDOOR_PORTS.map { "Port ${it.port} (${it.name}): CLOSED" }
                    )
                } else {
                    updateModuleState(
                        "tcp_backdoors",
                        ModuleAuditStatus.CRITICAL,
                        "OPEN: ${openSpecs.joinToString { "${it.port}/${it.name}" }}",
                        details = openSpecs.map { "OPEN LISTENER: ${it.port} (${it.name})" },
                        remediationHint = "Disable USB/Wireless debugging or close active local proxy/tunnel services."
                    )
                }
            }

            val dnsState = scanner.verifyDnsOverHttps()
            if (!_uiState.value.isScanning) {
                val isDnsSecure = dnsState.startsWith("SECURE")
                updateModuleState(
                    "doh_dns",
                    if (isDnsSecure) ModuleAuditStatus.CLEAN else ModuleAuditStatus.WARNING,
                    dnsState,
                    details = listOf("DNS Integrity Check: $dnsState"),
                    remediationHint = if (isDnsSecure) "" else "Switch to Private DNS (dns.google or one.one.one.one) in Android Network Settings."
                )
            }

            val pkgAudit = scanner.auditInstalledPackages()
            if (!_uiState.value.isScanning) {
                val sampleAppsStr = if (pkgAudit.sampleAppNames.isNotEmpty()) {
                    " (${pkgAudit.sampleAppNames.take(3).joinToString(", ")})"
                } else {
                    ""
                }
                val appDetails = buildList {
                    add("Audited Apps: ${pkgAudit.totalUserApps} • Verified APKs: ${pkgAudit.verifiedApkCount} • Sideloaded: ${pkgAudit.sideloadedCount}")
                    pkgAudit.detectedApps.forEach { d ->
                        add("[${d.riskLevel}] ${d.appName} (${d.packageName}) — ${d.reason} [Source: ${d.installerLabel}]")
                    }
                }
                when {
                    pkgAudit.highRiskPackages.isNotEmpty() -> {
                        updateModuleState(
                            "pkg_audit",
                            ModuleAuditStatus.CRITICAL,
                            "${pkgAudit.highRiskPackages.size} risky app(s) in ${pkgAudit.totalUserApps} audited$sampleAppsStr",
                            details = appDetails,
                            remediationHint = "Inspect or uninstall flagged apps immediately from the security panel."
                        )
                    }
                    pkgAudit.advisoryPackages.isNotEmpty() -> {
                        updateModuleState(
                            "pkg_audit",
                            ModuleAuditStatus.WARNING,
                            "${pkgAudit.advisoryPackages.size} sensitive permission advisory in ${pkgAudit.totalUserApps} apps$sampleAppsStr",
                            details = appDetails,
                            remediationHint = "Review SMS, Call Log & Microphone permissions for listed apps."
                        )
                    }
                    else -> {
                        updateModuleState(
                            "pkg_audit",
                            ModuleAuditStatus.CLEAN,
                            "${pkgAudit.totalUserApps} Apps (${pkgAudit.verifiedApkCount} APKs)$sampleAppsStr • 0 Spyware",
                            details = appDetails
                        )
                    }
                }
            }

            val fileScan = scanner.scanMountedFiles(
                files = _uiState.value.mountedFiles,
                includeSystemAutoScan = true
            )
            if (!_uiState.value.isScanning) {
                val fileDetailsList = buildList {
                    add("Scanned: ${fileScan.scannedCount} total (${fileScan.userMountedCount} mounted + ${fileScan.autoDeviceFilesCount} device) • ${fileScan.sha256VerifiedCount} SHA-256")
                    fileScan.hits.forEach { add("THREAT: $it") }
                    fileScan.scannedFileDetails.forEach { add(it) }
                }
                if (fileScan.hits.isNotEmpty()) {
                    updateModuleState(
                        "file_heuristics",
                        ModuleAuditStatus.CRITICAL,
                        "${fileScan.hits.size} threat(s) in ${fileScan.scannedCount} device files/APKs!",
                        details = fileDetailsList,
                        remediationHint = "Remove infected or double-extension files from Downloads/mounted staging."
                    )
                } else {
                    updateModuleState(
                        "file_heuristics",
                        ModuleAuditStatus.CLEAN,
                        "${fileScan.scannedCount} Device APKs/Files (${fileScan.sha256VerifiedCount} SHA-256) • 0 Viruses",
                        details = fileDetailsList
                    )
                }
            }
            refreshJunkInspectionInternal()
        }
    }

    /**
     * Runs a real-time device scan on a single selected module (MOD-01..MOD-12) when tapped in the Modules tab.
     */
    fun scanSingleModule(moduleId: String) {
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            updateModuleState(moduleId, ModuleAuditStatus.SCANNING, "Scanning live device hardware & OS...")
            delay(180)
            try {
            when (moduleId) {
                "kernel_root" -> {
                    val rootAudit = withContext(Dispatchers.IO) { scanner.auditKernelAndRootState() }
                    val rootDetails = if (rootAudit.isRootDetected) {
                        rootAudit.rootIndicators.map { "INDICATOR: $it" }
                    } else {
                        listOf(
                            "Device: ${rootAudit.deviceModel} (${rootAudit.abi})",
                            "OS & Kernel: ${rootAudit.osVersion} • ${rootAudit.kernelRelease}",
                            "Security Patch: ${rootAudit.securityPatch} • Checked ${ForensicScanner.SU_BINARY_PATHS.size} paths & ${ForensicScanner.ROOT_MANAGER_PACKAGES.size} root managers"
                        )
                    }
                    updateModuleState(
                        "kernel_root",
                        if (rootAudit.isRootDetected) ModuleAuditStatus.CRITICAL else ModuleAuditStatus.CLEAN,
                        rootAudit.summary,
                        details = rootDetails,
                        remediationHint = if (rootAudit.isRootDetected) "Unroot device or restore official signed firmware." else ""
                    )
                    printConsole("MOD-01", rootAudit.summary, if (rootAudit.isRootDetected) ConsoleLevel.CRITICAL else ConsoleLevel.SUCCESS)
                }
                "adb_sec" -> {
                    val secAudit = withContext(Dispatchers.IO) { scanner.auditDeviceSecuritySettings() }
                    val secDetails = buildList {
                        add("USB Debugging (ADB): ${if (secAudit.adbEnabled) "ENABLED" else "DISABLED"}")
                        add("Wireless ADB: ${if (secAudit.wifiAdbEnabled) "ENABLED" else "DISABLED"}")
                        add("Developer Options: ${if (secAudit.devOptionsEnabled) "ON" else "OFF"}")
                        add("Active Accessibility Services: ${secAudit.accessibilityServicesCount}")
                        secAudit.warnings.forEach { add("WARNING: $it") }
                    }
                    updateModuleState(
                        "adb_sec",
                        if (secAudit.warnings.isNotEmpty()) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        secAudit.summary,
                        details = secDetails,
                        remediationHint = if (secAudit.adbEnabled || secAudit.wifiAdbEnabled) "Turn off USB/Wireless Debugging in Developer Options." else ""
                    )
                    printConsole("MOD-02", secAudit.summary, if (secAudit.warnings.isNotEmpty()) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
                "hw_telemetry" -> {
                    withContext(Dispatchers.Default) { sampleLiveTelemetryOnce(forceHeavyRefresh = true) }
                    val hw = _uiState.value.liveHardwareDetails
                    val ramThermal = withContext(Dispatchers.IO) { scanner.auditRamAndThermal() }
                    val summary = "RAM ${hw.usedRamMb}/${hw.totalRamMb}MB (${hw.ramUsagePct}%) • CPU ${hw.cpuCores} Cores (${hw.cpuAbi}) • Bat ${hw.batteryPct}% (${String.format(Locale.US, "%.1f°C", hw.tempC)})"
                    val isWarn = ramThermal.isThermalThrottling || ramThermal.isHighRamPressure
                    val hwDetails = listOf(
                        "RAM Used: ${hw.usedRamMb}MB / ${hw.totalRamMb}MB (Free ${hw.availRamMb}MB • LowMem: ${hw.isLowMemory})",
                        "CPU: ${hw.cpuCores} Cores • ABI: ${hw.cpuAbi} • Live Load: ${hw.cpuLoadPct}%",
                        "Battery: ${hw.batteryPct}% (${hw.powerSource}) • Temp: ${String.format(Locale.US, "%.1f°C", hw.tempC)} • ${hw.voltageMv}mV"
                    )
                    updateModuleState(
                        "hw_telemetry",
                        if (isWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        summary,
                        details = hwDetails,
                        remediationHint = if (isWarn) "Use Clean & Optimize to trim cache and inspect heavy background apps." else ""
                    )
                    printConsole("MOD-03", summary, if (isWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
                "net_tunnel" -> {
                    val net = scanner.auditNetworkAndIp()
                    val ifaceInfo = if (net.activeInterfaces.isNotEmpty()) net.activeInterfaces.joinToString("/") else "wlan0"
                    _uiState.update {
                        it.copy(
                            statIp = net.ipAddr,
                            statIsp = "${net.ispName} • ${net.country}"
                        )
                    }
                    val detail = "${net.ipAddr} (${net.ispName}) • Iface: $ifaceInfo • ${net.vpnFlag}"
                    updateModuleState(
                        "net_tunnel",
                        if (net.isVpnActive) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        detail,
                        details = listOf(
                            "Public IP: ${net.ipAddr}",
                            "ISP & Region: ${net.ispName} (${net.country})",
                            "Active Interfaces: $ifaceInfo",
                            "Tunnel Status: ${net.vpnFlag}"
                        ),
                        remediationHint = if (net.isVpnActive) "Verify you intentionally enabled a trusted VPN or proxy." else ""
                    )
                    printConsole("MOD-04", detail, if (net.isVpnActive) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
                "tcp_backdoors" -> {
                    val openSpecs = scanner.probeLocalBackdoorPorts()
                    val portCount = ForensicScanner.BACKDOOR_PORTS.size
                    _uiState.update {
                        it.copy(statPorts = if (openSpecs.isEmpty()) "$portCount CLOSED" else "${openSpecs.size} OPEN!")
                    }
                    if (openSpecs.isEmpty()) {
                        updateModuleState(
                            "tcp_backdoors",
                            ModuleAuditStatus.CLEAN,
                            "All $portCount RAT/backdoor ports closed on 127.0.0.1",
                            details = ForensicScanner.BACKDOOR_PORTS.map { "127.0.0.1:${it.port} (${it.name}) — CLOSED" }
                        )
                        printConsole("MOD-05", "All $portCount RAT/backdoor ports closed on 127.0.0.1", ConsoleLevel.SUCCESS)
                    } else {
                        val openStr = openSpecs.joinToString { "${it.port}/${it.name}" }
                        updateModuleState(
                            "tcp_backdoors",
                            ModuleAuditStatus.CRITICAL,
                            "OPEN: $openStr",
                            details = ForensicScanner.BACKDOOR_PORTS.map { spec ->
                                val isOpen = openSpecs.any { it.port == spec.port }
                                "127.0.0.1:${spec.port} (${spec.name}) — ${if (isOpen) "OPEN LISTENER!" else "CLOSED"}"
                            },
                            remediationHint = "Close the app/service listening on open debug or proxy ports immediately."
                        )
                        printConsole("MOD-05", "OPEN BACKDOOR PORTS: $openStr", ConsoleLevel.CRITICAL)
                    }
                }
                "doh_dns" -> {
                    val dnsState = scanner.verifyDnsOverHttps()
                    val isDnsSecure = dnsState.startsWith("SECURE")
                    updateModuleState(
                        "doh_dns",
                        if (isDnsSecure) ModuleAuditStatus.CLEAN else ModuleAuditStatus.WARNING,
                        dnsState,
                        details = listOf("Resolver Status: $dnsState"),
                        remediationHint = if (isDnsSecure) "" else "Enable Private DNS (DoT/DoH) in Android Network settings."
                    )
                    printConsole("MOD-06", "DNS Integrity: $dnsState", if (isDnsSecure) ConsoleLevel.SUCCESS else ConsoleLevel.WARNING)
                }
                "pkg_audit" -> {
                    val pkgAudit = scanner.auditInstalledPackages()
                    val sampleAppsStr = if (pkgAudit.sampleAppNames.isNotEmpty()) {
                        " (${pkgAudit.sampleAppNames.take(3).joinToString(", ")})"
                    } else {
                        ""
                    }
                    val appDetails = buildList {
                        add("Audited Apps: ${pkgAudit.totalUserApps} • Verified APKs: ${pkgAudit.verifiedApkCount} • Sideloaded: ${pkgAudit.sideloadedCount}")
                        pkgAudit.detectedApps.forEach { d ->
                            add("[${d.riskLevel}] ${d.appName} (${d.packageName}) — ${d.reason} [Source: ${d.installerLabel}]")
                        }
                    }
                    _uiState.update {
                        it.copy(
                            latestDetectedApps = pkgAudit.detectedApps,
                            latestAppsAuditedCount = pkgAudit.totalUserApps,
                            latestSideloadedCount = pkgAudit.sideloadedCount
                        )
                    }
                    when {
                        pkgAudit.highRiskPackages.isNotEmpty() -> {
                            val msg = "${pkgAudit.highRiskPackages.size} risky app(s) in ${pkgAudit.totalUserApps} audited$sampleAppsStr"
                            updateModuleState(
                                "pkg_audit",
                                ModuleAuditStatus.CRITICAL,
                                msg,
                                details = appDetails,
                                remediationHint = "Review and uninstall high-risk apps from Reports or Modules."
                            )
                            printConsole("MOD-07", msg, ConsoleLevel.CRITICAL)
                        }
                        pkgAudit.advisoryPackages.isNotEmpty() -> {
                            val msg = "${pkgAudit.advisoryPackages.size} permission advisory in ${pkgAudit.totalUserApps} apps$sampleAppsStr"
                            updateModuleState(
                                "pkg_audit",
                                ModuleAuditStatus.WARNING,
                                msg,
                                details = appDetails,
                                remediationHint = "Check sensitive SMS/Call/Mic permissions for listed apps."
                            )
                            printConsole("MOD-07", msg, ConsoleLevel.WARNING)
                        }
                        else -> {
                            val msg = "${pkgAudit.totalUserApps} Apps (${pkgAudit.verifiedApkCount} APKs)$sampleAppsStr • 0 Spyware"
                            updateModuleState("pkg_audit", ModuleAuditStatus.CLEAN, msg, details = appDetails)
                            printConsole("MOD-07", msg, ConsoleLevel.SUCCESS)
                        }
                    }
                }
                "file_heuristics" -> {
                    val fileScan = scanner.scanMountedFiles(
                        files = _uiState.value.mountedFiles,
                        includeSystemAutoScan = true
                    )
                    val fileDetailsList = buildList {
                        add("Scanned: ${fileScan.scannedCount} files/APKs • SHA-256 Verified: ${fileScan.sha256VerifiedCount}")
                        fileScan.hits.forEach { add("THREAT: $it") }
                        fileScan.scannedFileDetails.forEach { add(it) }
                    }
                    _uiState.update {
                        it.copy(
                            latestFileHits = fileScan.hits,
                            latestFilesScannedCount = fileScan.scannedCount
                        )
                    }
                    if (fileScan.hits.isNotEmpty()) {
                        val msg = "${fileScan.hits.size} virus/malware hit(s) in ${fileScan.scannedCount} files!"
                        updateModuleState(
                            "file_heuristics",
                            ModuleAuditStatus.CRITICAL,
                            msg,
                            details = fileDetailsList,
                            remediationHint = "Delete flagged APK/payload files or clear mounted staging."
                        )
                        printConsole("MOD-08", msg, ConsoleLevel.CRITICAL)
                    } else {
                        val msg = "${fileScan.scannedCount} Device APKs/Files (${fileScan.sha256VerifiedCount} SHA-256) • 0 Viruses"
                        updateModuleState("file_heuristics", ModuleAuditStatus.CLEAN, msg, details = fileDetailsList)
                        printConsole("MOD-08", msg, ConsoleLevel.SUCCESS)
                    }
                }
                "storage_io" -> {
                    val storageIo = scanner.auditStorageAndIo()
                    val isWarn = storageIo.isStorageCritical || storageIo.isIoSlow
                    updateModuleState(
                        "storage_io",
                        if (isWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        storageIo.summary,
                        details = listOf(
                            String.format(Locale.US, "Total: %.1f GB • Used: %.1f GB (%d%%)", storageIo.totalGb, storageIo.usedGb, storageIo.usagePct),
                            String.format(Locale.US, "Free Space: %.1f GB", storageIo.freeGb),
                            String.format(Locale.US, "64KB Flash Write-Read Latency: %.2f ms", storageIo.ioWriteLatencyMs)
                        ),
                        remediationHint = if (isWarn) "Free at least 3-5 GB storage and clear app cache." else ""
                    )
                    printConsole("MOD-09", storageIo.summary, if (isWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
                "ram_thermal" -> {
                    val ramThermal = withContext(Dispatchers.IO) { scanner.auditRamAndThermal() }
                    val isWarn = ramThermal.isThermalThrottling || ramThermal.isHighRamPressure
                    updateModuleState(
                        "ram_thermal",
                        if (isWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        ramThermal.summary,
                        details = listOf(
                            "RAM Used: ${ramThermal.ramUsagePct}% (Free: ${ramThermal.availMb} MB, LowMem Threshold: ${ramThermal.thresholdMb} MB)",
                            String.format(Locale.US, "Battery / Thermal Temp: %.1f°C", ramThermal.batteryTempC),
                            "Thermal Throttling: ${if (ramThermal.isThermalThrottling) "YES" else "NO"} • High RAM Pressure: ${if (ramThermal.isHighRamPressure) "YES" else "NO"}"
                        ),
                        remediationHint = if (isWarn) "Run Clean & Optimize and force-stop heavy background apps." else ""
                    )
                    printConsole("MOD-10", ramThermal.summary, if (isWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
                "uptime_load" -> {
                    val uptimeLoad = scanner.auditUptimeAndLoad()
                    val bgSnap = withContext(Dispatchers.IO) {
                        scanner.collectLiveBackgroundConsumers(
                            mountedFiles = _uiState.value.mountedFiles,
                            currentRamPct = _uiState.value.ramUsagePct,
                            currentCpuPct = _uiState.value.cpuLoadPct,
                            forceRefresh = true
                        )
                    }
                    val topAppSummary = bgSnap.topAppConsumer?.let {
                        "Top: ${it.name} (${it.cpuPercent}% CPU, ${it.ramMb.toInt()}MB)"
                    } ?: "${bgSnap.totalRunningApps} Apps"
                    val msg = "Uptime ${uptimeLoad.uptimeFormatted} • Jitter ${String.format(Locale.US, "%.2fms", uptimeLoad.cpuJitterMs)} • ${bgSnap.totalRunningApps} Apps & ${bgSnap.openFdCount} FDs • $topAppSummary"
                    val isWarn = uptimeLoad.needsReboot || uptimeLoad.highCpuJitter
                    val bgDetails = buildList {
                        add("System Uptime: ${uptimeLoad.uptimeFormatted} • Reboot Recommended: ${if (uptimeLoad.needsReboot) "YES (>72h)" else "NO"}")
                        add(String.format(Locale.US, "Scheduler Jitter: %.2f ms • Open File Descriptors: %d", uptimeLoad.cpuJitterMs, bgSnap.openFdCount))
                        bgSnap.consumers.take(5).forEach { c ->
                            add("${c.name} [${c.stateLabel}] — ${c.cpuPercent}% CPU, ${c.ramMb.toInt()}MB RAM")
                        }
                    }
                    updateModuleState(
                        "uptime_load",
                        if (isWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        msg,
                        details = bgDetails,
                        remediationHint = if (uptimeLoad.needsReboot) "Reboot phone to clear fragmented kernel memory." else ""
                    )
                    printConsole("MOD-11", msg, if (isWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
                "battery_sensors" -> {
                    val batSensors = withContext(Dispatchers.IO) { scanner.auditBatteryAndSensors() }
                    updateModuleState(
                        "battery_sensors",
                        if (batSensors.isBatteryDegraded) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                        batSensors.summary,
                        details = listOf(
                            "Battery Health: ${batSensors.healthLabel} (${batSensors.technology})",
                            String.format(Locale.US, "Voltage: %dmV • Temperature: %.1f°C", batSensors.voltageMv, batSensors.tempC),
                            "Hardware Sensors Active: ${batSensors.totalSensorsCount}"
                        ),
                        remediationHint = if (batSensors.isBatteryDegraded) "Avoid fast-charging while hot and check battery condition." else ""
                    )
                    printConsole("MOD-12", batSensors.summary, if (batSensors.isBatteryDegraded) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS)
                }
            }
            } catch (e: Exception) {
                val errMsg = "Module audit error: ${e.localizedMessage ?: "Unknown"}"
                updateModuleState(moduleId, ModuleAuditStatus.WARNING, errMsg)
                printConsole("MODULE", errMsg, ConsoleLevel.WARNING)
            }
        }
    }

    /**
     * Unified 12-Stage Security (MOD-01..MOD-08) + Phone Health & Hang Diagnostic (MOD-09..MOD-12) Scan
     */
    fun runFullTerminalScan() {
        if (_uiState.value.isScanning) return

        val token = repository.getSavedBotToken().ifBlank { _uiState.value.inputBotToken.trim() }
        val chatId = repository.getSavedChatId().ifBlank { _uiState.value.inputChatId.trim() }

        viewModelScope.launch {
            try {
                sampleLiveTelemetryOnce(forceHeavyRefresh = true)
                _uiState.update {
                    val targetWorkspace = if (it.activeWorkspace == LinuxWorkspace.MODULES) {
                        LinuxWorkspace.MODULES
                    } else {
                        LinuxWorkspace.WORKSTATION
                    }
                    it.copy(
                        activeWorkspace = targetWorkspace,
                        isScanning = true,
                        scanProgressPct = 4,
                        scanProgressText = "Initializing Unified 12-Module Security & Health Scan...",
                        auditModules = CyberGuardUiState.defaultAuditModules(),
                        consoleLines = emptyList()
                    )
                }

                val threats = mutableListOf<String>()
                val advisories = mutableListOf<String>()
                val scanId = "SCAN-" + (1..6).map { "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".random() }.joinToString("")
                printConsole("INIT", "Starting Unified 12-Stage Scan [$scanId]", ConsoleLevel.INFO)

            // 1. Kernel & Root Check (MOD-01)
            updateModuleState("kernel_root", ModuleAuditStatus.SCANNING, "Checking su binaries, root managers & ROM patch...")
            setProgress(8, "[1/12] Checking Kernel, SELinux & Root paths...")
            delay(120)
            val rootAudit = scanner.auditKernelAndRootState()
            if (rootAudit.isRootDetected) {
                threats.addAll(rootAudit.rootIndicators)
                printConsole("ROOT", "Root indicator found: ${rootAudit.rootIndicators.joinToString()}", ConsoleLevel.CRITICAL)
                updateModuleState(
                    "kernel_root",
                    ModuleAuditStatus.CRITICAL,
                    rootAudit.summary,
                    details = rootAudit.rootIndicators.map { "ROOT INDICATOR: $it" },
                    remediationHint = "Restore official signed firmware or remove root manager packages."
                )
            } else {
                printConsole("KERNEL", rootAudit.summary, ConsoleLevel.SUCCESS)
                updateModuleState(
                    "kernel_root",
                    ModuleAuditStatus.CLEAN,
                    rootAudit.summary,
                    details = listOf(
                        "Device: ${rootAudit.deviceModel} (${rootAudit.abi})",
                        "OS & Kernel: ${rootAudit.osVersion} • ${rootAudit.kernelRelease}",
                        "Security Patch: ${rootAudit.securityPatch} • 0 Root Artifacts"
                    )
                )
            }

            // 2. USB Debugging Check (MOD-02)
            updateModuleState("adb_sec", ModuleAuditStatus.SCANNING, "Checking USB/Wi-Fi ADB & Developer settings...")
            setProgress(16, "[2/12] Auditing USB Debugging & ADB security...")
            delay(120)
            val secAudit = scanner.auditDeviceSecuritySettings()
            val secDetails = buildList {
                add("USB Debugging (ADB): ${if (secAudit.adbEnabled) "ENABLED" else "DISABLED"}")
                add("Wireless ADB: ${if (secAudit.wifiAdbEnabled) "ENABLED" else "DISABLED"}")
                add("Developer Options: ${if (secAudit.devOptionsEnabled) "ON" else "OFF"}")
                add("Active Accessibility Services: ${secAudit.accessibilityServicesCount}")
                secAudit.warnings.forEach { add("WARNING: $it") }
            }
            if (secAudit.warnings.isNotEmpty()) {
                advisories.addAll(secAudit.warnings)
                printConsole("ADB", "Developer Advisory: ${secAudit.summary}", ConsoleLevel.WARNING)
                updateModuleState(
                    "adb_sec",
                    ModuleAuditStatus.WARNING,
                    secAudit.summary,
                    details = secDetails,
                    remediationHint = "Turn off USB/Wireless Debugging when not developing and audit Accessibility apps."
                )
            } else {
                printConsole("ADB", secAudit.summary, ConsoleLevel.SUCCESS)
                updateModuleState("adb_sec", ModuleAuditStatus.CLEAN, secAudit.summary, details = secDetails)
            }

            // 3. Hardware & Battery (MOD-03)
            updateModuleState("hw_telemetry", ModuleAuditStatus.SCANNING, "Reading memory & battery sensors...")
            setProgress(25, "[3/12] Auditing RAM, CPU & Battery telemetry...")
            delay(120)
            val hw = scanner.auditHardwareAndBattery()
            val hwWarn = hw.ramUsagePct >= 85 || hw.batteryTempC >= 40.0f
            printConsole(
                "HW",
                "RAM ${hw.ramInfo} (Free ${hw.availableRamInfo}) • ${hw.cpuCores} Cores • Bat ${hw.batteryInfo}",
                if (hwWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS
            )
            updateModuleState(
                "hw_telemetry",
                if (hwWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                hw.summary,
                details = listOf(
                    "RAM: ${hw.ramUsagePct}% used (${hw.availableRamInfo} free of ${hw.ramInfo})",
                    "CPU Cores: ${hw.cpuCores}",
                    "Battery: ${hw.batteryInfo} • Temp: ${hw.batteryTempFormatted}"
                ),
                remediationHint = if (hwWarn) "Cool device down or use Clean & Optimize to relieve memory load." else ""
            )

            // 4. Network & VPN Check (MOD-04)
            updateModuleState("net_tunnel", ModuleAuditStatus.SCANNING, "Inspecting IP, ISP & VPN interfaces...")
            setProgress(34, "[4/12] Auditing Public IP, ISP & VPN tunnels...")
            val net = scanner.auditNetworkAndIp()
            val ifaceInfo = if (net.activeInterfaces.isNotEmpty()) net.activeInterfaces.joinToString("/") else "wlan0"
            _uiState.update {
                it.copy(
                    statIp = net.ipAddr,
                    statIsp = "${net.ispName} • ${net.country}"
                )
            }
            if (net.lookupSucceeded) {
                printConsole("NET", "Public IP: ${net.ipAddr} (${net.ispName}) • Iface: $ifaceInfo", ConsoleLevel.SUCCESS)
            } else {
                printConsole("NET", "Public IP lookup unreachable • Iface: $ifaceInfo", ConsoleLevel.WARNING)
            }
            val netDetails = listOf(
                "Public IP: ${net.ipAddr}",
                "ISP & Country: ${net.ispName} (${net.country})",
                "Network Interfaces: $ifaceInfo",
                "VPN / Proxy Check: ${net.vpnFlag}"
            )
            if (net.isVpnActive) {
                advisories.add(net.vpnFlag)
                printConsole("TUNNEL", "Advisory: ${net.vpnFlag} detected on $ifaceInfo", ConsoleLevel.WARNING)
                updateModuleState(
                    "net_tunnel",
                    ModuleAuditStatus.WARNING,
                    "${net.ipAddr} (${net.ispName}) • Iface: $ifaceInfo • ${net.vpnFlag}",
                    details = netDetails,
                    remediationHint = "Confirm whether your VPN or proxy tunnel is trusted."
                )
            } else {
                updateModuleState(
                    "net_tunnel",
                    ModuleAuditStatus.CLEAN,
                    "${net.ipAddr} (${net.ispName}) • Iface: $ifaceInfo • No VPN",
                    details = netDetails
                )
            }

            // 5. Backdoor Ports Check (MOD-05)
            val totalBackdoorPorts = ForensicScanner.BACKDOOR_PORTS.size
            updateModuleState("tcp_backdoors", ModuleAuditStatus.SCANNING, "Scanning $totalBackdoorPorts RAT/backdoor ports...")
            setProgress(44, "[5/12] Probing localhost RAT & backdoor TCP ports...")
            val openSpecs = scanner.probeLocalBackdoorPorts()
            val openPortsFormatted = openSpecs.map { "${it.port}/${it.name}" }
            for (spec in openSpecs) {
                threats.add("Open Backdoor Port: ${spec.port} (${spec.name})")
                printConsole("PORT", "Open RAT/backdoor port: ${spec.port} (${spec.name})", ConsoleLevel.CRITICAL)
            }
            _uiState.update {
                it.copy(
                    statPorts = if (openSpecs.isEmpty()) "$totalBackdoorPorts CLOSED" else "${openSpecs.size} OPEN!"
                )
            }
            val portDetails = ForensicScanner.BACKDOOR_PORTS.map { spec ->
                val isOpen = openSpecs.any { it.port == spec.port }
                "Port ${spec.port} (${spec.name}): ${if (isOpen) "OPEN LISTENER!" else "CLOSED"}"
            }
            if (openSpecs.isEmpty()) {
                printConsole("PORTS", "All $totalBackdoorPorts RAT/backdoor ports closed on 127.0.0.1", ConsoleLevel.SUCCESS)
                updateModuleState(
                    "tcp_backdoors",
                    ModuleAuditStatus.CLEAN,
                    "All $totalBackdoorPorts RAT/backdoor ports closed on 127.0.0.1",
                    details = portDetails
                )
            } else {
                updateModuleState(
                    "tcp_backdoors",
                    ModuleAuditStatus.CRITICAL,
                    "OPEN: ${openPortsFormatted.joinToString()}",
                    details = portDetails,
                    remediationHint = "Stop unauthorized local proxy/ADB-over-TCP services listening on localhost."
                )
            }

            // 6. DNS Check (MOD-06)
            updateModuleState("doh_dns", ModuleAuditStatus.SCANNING, "Verifying Cloudflare/Google DoH...")
            setProgress(52, "[6/12] Verifying DNS-over-HTTPS security...")
            val dnsState = scanner.verifyDnsOverHttps()
            val isDnsSecure = dnsState.startsWith("SECURE")
            if (!isDnsSecure) {
                advisories.add("DNS_Status($dnsState)")
            }
            printConsole(
                "DNS",
                "Integrity: $dnsState",
                if (isDnsSecure) ConsoleLevel.SUCCESS else ConsoleLevel.WARNING
            )
            updateModuleState(
                "doh_dns",
                if (isDnsSecure) ModuleAuditStatus.CLEAN else ModuleAuditStatus.WARNING,
                dnsState,
                details = listOf("Encrypted DNS Verification: $dnsState"),
                remediationHint = if (isDnsSecure) "" else "Enable Private DNS (one.one.one.one or dns.google) in Android Network Settings."
            )

            // 7. Installed Apps Virus & Spyware Audit (MOD-07)
            updateModuleState("pkg_audit", ModuleAuditStatus.SCANNING, "Scanning installed apps & APK signatures...")
            setProgress(60, "[7/12] Auditing installed apps for RAT, Spyware & Trojan permissions...")
            val pkgAudit = scanner.auditInstalledPackages()
            val sampleAppsStr = if (pkgAudit.sampleAppNames.isNotEmpty()) {
                " (${pkgAudit.sampleAppNames.take(3).joinToString(", ")})"
            } else {
                ""
            }
            val pkgDetails = buildList {
                add("Audited: ${pkgAudit.totalUserApps} apps • Verified APKs: ${pkgAudit.verifiedApkCount} • Sideloaded: ${pkgAudit.sideloadedCount}")
                pkgAudit.detectedApps.forEach { d ->
                    add("[${d.riskLevel}] ${d.appName} (${d.packageName}) — ${d.reason} [Source: ${d.installerLabel}]")
                }
            }
            if (pkgAudit.advisoryPackages.isNotEmpty()) {
                advisories.addAll(pkgAudit.advisoryPackages)
            }
            when {
                pkgAudit.highRiskPackages.isNotEmpty() -> {
                    threats.addAll(pkgAudit.highRiskPackages)
                    pkgAudit.highRiskPackages.forEach { pkgHit ->
                        printConsole("SPYWARE", "Malware/Spyware App Risk: $pkgHit", ConsoleLevel.CRITICAL)
                    }
                    updateModuleState(
                        "pkg_audit",
                        ModuleAuditStatus.CRITICAL,
                        "${pkgAudit.highRiskPackages.size} risky app(s) in ${pkgAudit.totalUserApps} audited$sampleAppsStr",
                        details = pkgDetails,
                        remediationHint = "Open Reports or this module's detail view to uninstall risky apps."
                    )
                }
                pkgAudit.advisoryPackages.isNotEmpty() -> {
                    printConsole(
                        "APPS-WARN",
                        "${pkgAudit.advisoryPackages.size} app(s) hold sensitive SMS/Call/Mic permissions ($sampleAppsStr)",
                        ConsoleLevel.WARNING
                    )
                    updateModuleState(
                        "pkg_audit",
                        ModuleAuditStatus.WARNING,
                        "${pkgAudit.advisoryPackages.size} permission advisory in ${pkgAudit.totalUserApps} apps$sampleAppsStr",
                        details = pkgDetails,
                        remediationHint = "Review sensitive permissions on listed apps in Reports."
                    )
                }
                else -> {
                    printConsole(
                        "APPS",
                        "${pkgAudit.totalUserApps} installed apps (${pkgAudit.verifiedApkCount} APK binaries)$sampleAppsStr verified • 0 Trojans/Spyware",
                        ConsoleLevel.SUCCESS
                    )
                    updateModuleState(
                        "pkg_audit",
                        ModuleAuditStatus.CLEAN,
                        "${pkgAudit.totalUserApps} Apps (${pkgAudit.verifiedApkCount} APKs)$sampleAppsStr • 0 Spyware",
                        details = pkgDetails
                    )
                }
            }

            // 8. Multi-Engine File, APK Archive & SHA-256 Malware Scan (MOD-08)
            updateModuleState("file_heuristics", ModuleAuditStatus.SCANNING, "Scanning APK binaries, storage & SHA-256 hashes...")
            setProgress(68, "[8/12] Deep-scanning files, APK/ZIP entries, SHA-256 & entropy...")
            val fileScan = scanner.scanMountedFiles(
                files = _uiState.value.mountedFiles,
                includeSystemAutoScan = true
            )
            if (fileScan.sampleHashes.isNotEmpty()) {
                printConsole(
                    "SHA256",
                    "Verified ${fileScan.sha256VerifiedCount} binary/file hashes: ${fileScan.sampleHashes.take(3).joinToString(" • ")}",
                    ConsoleLevel.INFO
                )
            }
            val fileDetails = buildList {
                add("Total Scanned: ${fileScan.scannedCount} (${fileScan.userMountedCount} mounted + ${fileScan.autoDeviceFilesCount} device) • SHA-256: ${fileScan.sha256VerifiedCount}")
                fileScan.hits.forEach { add("VIRUS/THREAT HIT: $it") }
                fileScan.scannedFileDetails.forEach { add(it) }
            }
            if (fileScan.hits.isNotEmpty()) {
                threats.addAll(fileScan.hits)
                fileScan.hits.forEach { hit ->
                    printConsole("VIRUS-HIT", hit, ConsoleLevel.CRITICAL)
                }
                updateModuleState(
                    "file_heuristics",
                    ModuleAuditStatus.CRITICAL,
                    "${fileScan.hits.size} virus/malware hit(s) in ${fileScan.scannedCount} files!",
                    details = fileDetails,
                    remediationHint = "Delete suspicious Downloads APKs or clear staged payloads."
                )
            } else {
                printConsole(
                    "ANTIVIRUS",
                    "${fileScan.scannedCount} files/APKs scanned (${fileScan.userMountedCount} mounted + ${fileScan.autoDeviceFilesCount} device binaries) • 0 Viruses",
                    ConsoleLevel.SUCCESS
                )
                updateModuleState(
                    "file_heuristics",
                    ModuleAuditStatus.CLEAN,
                    "${fileScan.scannedCount} files/APKs (${fileScan.sha256VerifiedCount} SHA-256) • 0 Viruses",
                    details = fileDetails
                )
            }

            // =========================================================================
            // UNIFIED HEALTH & HANG DIAGNOSTIC PIPELINE (MOD-09 to MOD-12)
            // =========================================================================

            // 9. Storage & Disk I/O Bottleneck Audit (MOD-09)
            updateModuleState("storage_io", ModuleAuditStatus.SCANNING, "Benchmarking flash storage & free space...")
            setProgress(76, "[9/12] Auditing Storage capacity & Disk I/O latency...")
            val storageIo = scanner.auditStorageAndIo()
            val storageWarn = storageIo.isStorageCritical || storageIo.isIoSlow
            printConsole(
                "DISK-IO",
                storageIo.summary,
                if (storageWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS
            )
            updateModuleState(
                "storage_io",
                if (storageWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                storageIo.summary,
                details = listOf(
                    String.format(Locale.US, "Used: %.1f GB / %.1f GB (%d%%)", storageIo.usedGb, storageIo.totalGb, storageIo.usagePct),
                    String.format(Locale.US, "Available Space: %.1f GB", storageIo.freeGb),
                    String.format(Locale.US, "Flash I/O Latency: %.2f ms", storageIo.ioWriteLatencyMs)
                ),
                remediationHint = if (storageWarn) "Clear app cache and unused downloads to keep flash I/O fast." else ""
            )

            // 10. RAM Pressure & Thermal Throttling Audit (MOD-10)
            updateModuleState("ram_thermal", ModuleAuditStatus.SCANNING, "Measuring memory pressure & thermal state...")
            setProgress(83, "[10/12] Checking RAM pressure & thermal throttling (°C)...")
            delay(120)
            val ramThermal = scanner.auditRamAndThermal()
            val ramWarn = ramThermal.isThermalThrottling || ramThermal.isHighRamPressure
            printConsole(
                "THERMAL",
                ramThermal.summary,
                if (ramWarn) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS
            )
            updateModuleState(
                "ram_thermal",
                if (ramWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                ramThermal.summary,
                details = listOf(
                    "Memory Load: ${ramThermal.ramUsagePct}% • Free RAM: ${ramThermal.availMb} MB",
                    String.format(Locale.US, "Temperature: %.1f°C • Thermal Throttling: %s", ramThermal.batteryTempC, if (ramThermal.isThermalThrottling) "YES" else "NO")
                ),
                remediationHint = if (ramWarn) "Use Clean & Optimize to clear cache and force-stop heavy RAM apps." else ""
            )

            // 11. System Uptime & Background Load Audit (MOD-11)
            updateModuleState("uptime_load", ModuleAuditStatus.SCANNING, "Checking background apps, open files & uptime...")
            setProgress(90, "[11/12] Auditing Background Apps, Active Files & Uptime...")
            val uptimeLoad = scanner.auditUptimeAndLoad()
            val bgSnap = withContext(Dispatchers.IO) {
                scanner.collectLiveBackgroundConsumers(
                    mountedFiles = _uiState.value.mountedFiles,
                    currentRamPct = ramThermal.ramUsagePct,
                    currentCpuPct = _uiState.value.cpuLoadPct,
                    forceRefresh = true
                )
            }
            val topAppSummary = bgSnap.topAppConsumer?.let {
                "Top App: ${it.name} (${it.cpuPercent}% CPU, ${it.ramMb.toInt()}MB RAM)"
            } ?: "BG Apps: ${bgSnap.totalRunningApps}"
            val topFileSummary = bgSnap.topFileConsumer?.let {
                "Top File: ${it.name} (${it.ramMb.toInt()}MB)"
            } ?: "Open FDs: ${bgSnap.openFdCount}"

            printConsole(
                "BG-LOAD",
                "${bgSnap.totalRunningApps} BG Apps, ${bgSnap.totalActiveFiles} Active Files (${bgSnap.openFdCount} FDs) • $topAppSummary • $topFileSummary",
                if (uptimeLoad.needsReboot || uptimeLoad.highCpuJitter) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS
            )
            val uptimeWarn = uptimeLoad.needsReboot || uptimeLoad.highCpuJitter
            updateModuleState(
                "uptime_load",
                if (uptimeWarn) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                "${uptimeLoad.uptimeFormatted} Uptime • ${bgSnap.totalRunningApps} Apps & ${bgSnap.totalActiveFiles} Files • $topAppSummary",
                details = buildList {
                    add("Uptime: ${uptimeLoad.uptimeFormatted} • Reboot Needed: ${if (uptimeLoad.needsReboot) "YES" else "NO"}")
                    add(String.format(Locale.US, "CPU Jitter: %.2f ms • Running Apps: %d • Open FDs: %d", uptimeLoad.cpuJitterMs, bgSnap.totalRunningApps, bgSnap.openFdCount))
                    bgSnap.consumers.take(5).forEach { c ->
                        add("${c.name} [${c.stateLabel}] — ${c.cpuPercent}% CPU, ${c.ramMb.toInt()}MB RAM")
                    }
                },
                remediationHint = if (uptimeWarn) "Reboot phone or force-stop heavy background apps in Clean & Optimize." else ""
            )

            // 12. Battery Voltage, Health & Hardware Sensors Audit (MOD-12)
            updateModuleState("battery_sensors", ModuleAuditStatus.SCANNING, "Inspecting battery voltage & sensor bus...")
            setProgress(95, "[12/12] Auditing Battery voltage (mV) & hardware sensors...")
            delay(120)
            val batterySensors = scanner.auditBatteryAndSensors()
            printConsole(
                "SENSORS",
                batterySensors.summary,
                if (batterySensors.isBatteryDegraded) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS
            )
            updateModuleState(
                "battery_sensors",
                if (batterySensors.isBatteryDegraded) ModuleAuditStatus.WARNING else ModuleAuditStatus.CLEAN,
                batterySensors.summary,
                details = listOf(
                    "Health: ${batterySensors.healthLabel} (${batterySensors.technology})",
                    String.format(Locale.US, "Voltage: %dmV • Temp: %.1f°C", batterySensors.voltageMv, batterySensors.tempC),
                    "Sensors Detected: ${batterySensors.totalSensorsCount}"
                ),
                remediationHint = if (batterySensors.isBatteryDegraded) "Check battery health & avoid overheating while charging." else ""
            )

            // Compute Overall Health Score (0-100%) & Hang Root-Cause Diagnosis
            val healthDiag = scanner.computeHealthAndHangDiagnosis(
                storage = storageIo,
                ramThermal = ramThermal,
                uptimeLoad = uptimeLoad,
                batterySensors = batterySensors,
                pkgAudit = pkgAudit,
                openPortsCount = openSpecs.size,
                securityThreatsCount = threats.size,
                bgSnapshot = bgSnap
            )

            printConsole(
                "HEALTH",
                "Phone Health Score: ${healthDiag.healthScore}% (${healthDiag.healthGrade}) • Hang Risk: ${healthDiag.hangRiskLevel}",
                if (healthDiag.hasHangIssues) ConsoleLevel.WARNING else ConsoleLevel.SUCCESS
            )

            val statusText = when {
                threats.isNotEmpty() -> "${threats.size} THREAT(S)"
                advisories.isNotEmpty() -> "${advisories.size} ADVISORY"
                else -> "SAFE (${healthDiag.healthScore}%)"
            }

            val junkPreview = withContext(Dispatchers.IO) {
                scanner.inspectCleanableJunkAndRam(
                    activeUpdateApkPath = _uiState.value.downloadedApkPath,
                    mountedFilesCount = _uiState.value.mountedFiles.size,
                    bgSnapshot = bgSnap
                )
            }

            _uiState.update {
                it.copy(
                    statOverall = statusText,
                    isStatOverallThreat = threats.isNotEmpty(),
                    ramUsagePct = ramThermal.ramUsagePct,
                    batteryTempC = ramThermal.batteryTempC,
                    batteryTempText = String.format(Locale.US, "%.1f°C", ramThermal.batteryTempC),
                    diskUsagePct = storageIo.usagePct,
                    batteryVoltageMv = batterySensors.voltageMv,
                    liveBgSnapshot = bgSnap,
                    latestDetectedApps = pkgAudit.detectedApps,
                    latestFileHits = fileScan.hits,
                    latestAdvisories = advisories.distinct(),
                    latestAppsAuditedCount = pkgAudit.totalUserApps,
                    latestSideloadedCount = pkgAudit.sideloadedCount,
                    latestFilesScannedCount = fileScan.scannedCount,
                    latestDnsIntegrity = dnsState,
                    junkCleanSummary = junkPreview,
                    hangDiagnosisCard = HangDiagnosisCardState(
                        isVisible = true,
                        healthScore = healthDiag.healthScore,
                        healthGrade = healthDiag.healthGrade,
                        hangRiskLevel = healthDiag.hangRiskLevel,
                        hasHangIssues = healthDiag.hasHangIssues,
                        rootCauses = healthDiag.rootCauses,
                        actionableFixes = healthDiag.actionableFixes,
                        batteryVoltageMv = batterySensors.voltageMv,
                        batteryTempC = String.format(Locale.US, "%.1f°C", ramThermal.batteryTempC),
                        diskUsagePct = storageIo.usagePct,
                        uptimeFormatted = uptimeLoad.uptimeFormatted,
                        activeSensorsCount = batterySensors.totalSensorsCount
                    )
                )
            }

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val causesText = healthDiag.rootCauses.joinToString(" ; ")
            val fixesText = healthDiag.actionableFixes.joinToString(" ; ")
            val totalMalwareHits = fileScan.hits.size + pkgAudit.highRiskPackages.size
            val advisoriesSummary = if (advisories.isNotEmpty()) {
                "Advisories: ${advisories.distinct().joinToString(", ")}"
            } else {
                ""
            }

            val tgSentStatus: String
            if (token.isNotBlank() && chatId.isNotBlank()) {
                setProgress(98, "Dispatching Security + Health & Hang Report to Telegram...")
                val safeScanId = ForensicScanner.sanitizeForMarkdownCode(scanId)
                val safeTimestamp = ForensicScanner.sanitizeForMarkdownCode(timestamp)
                val safeStatus = ForensicScanner.sanitizeForMarkdownCode(statusText)
                val safeIpIsp = ForensicScanner.sanitizeForMarkdownCode("${net.ipAddr} (${net.ispName})")
                val safePorts = ForensicScanner.sanitizeForMarkdownCode(
                    if (openPortsFormatted.isEmpty()) "All Closed" else openPortsFormatted.joinToString(", ")
                )
                val safeDns = ForensicScanner.sanitizeForMarkdownCode(dnsState)
                val safeHw = ForensicScanner.sanitizeForMarkdownCode(
                    "RAM ${hw.ramInfo} (${ramThermal.ramUsagePct}%) | CPU ${hw.cpuCores}C | Bat ${hw.batteryInfo}"
                )
                val safeFiles = ForensicScanner.sanitizeForMarkdownCode(
                    "Apps: ${pkgAudit.totalUserApps} | Files: ${fileScan.scannedCount}"
                )
                val safeHealthScore = ForensicScanner.sanitizeForMarkdownCode(
                    "${healthDiag.healthScore}% (${healthDiag.healthGrade})"
                )
                val safeBatSensor = ForensicScanner.sanitizeForMarkdownCode(
                    "${batterySensors.healthLabel} | ${batterySensors.voltageMv}mV | ${String.format(Locale.US, "%.1f°C", batterySensors.tempC)} | ${batterySensors.totalSensorsCount} Sensors"
                )
                val safeStorageUptime = ForensicScanner.sanitizeForMarkdownCode(
                    "Disk ${storageIo.usagePct}% (${String.format(Locale.US, "%.1fGB", storageIo.freeGb)} free, I/O ${String.format(Locale.US, "%.1fms", storageIo.ioWriteLatencyMs)}) | Uptime ${uptimeLoad.uptimeFormatted}"
                )

                val detectionsMd = when {
                    threats.isNotEmpty() -> {
                        threats.joinToString("\n") { t -> "• `${ForensicScanner.sanitizeForMarkdownCode(t)}`" }
                    }
                    advisories.isNotEmpty() -> {
                        "• `0 Viruses/Malware (Safe)`\n• `${ForensicScanner.sanitizeForMarkdownCode(advisoriesSummary)}`"
                    }
                    else -> {
                        "• `None (Safe)`"
                    }
                }

                val hangCausesMd = healthDiag.rootCauses.joinToString("\n") { c ->
                    "• `${ForensicScanner.sanitizeForMarkdownCode(c)}`"
                }
                val hangFixesMd = healthDiag.actionableFixes.joinToString("\n") { f ->
                    "• `${ForensicScanner.sanitizeForMarkdownCode(f)}`"
                }

                val tgMarkdownMsg =
                    "🖥️ *CYBERGUARD LINUX EDR REPORT*\n" +
                        "🆔 *Scan ID:* `$safeScanId`\n" +
                        "🕒 *Time:* `$safeTimestamp`\n" +
                        "📊 *Status:* `$safeStatus`\n\n" +
                        "🌐 *Network & Security:*\n" +
                        "• IP: `$safeIpIsp`\n" +
                        "• Ports: `$safePorts`\n" +
                        "• DNS: `$safeDns`\n" +
                        "• Scanned: `$safeFiles`\n\n" +
                        "🚨 *Security Detections:*\n" +
                        "$detectionsMd\n\n" +
                        "🔋 *Phone Health Score ($safeHealthScore):*\n" +
                        "• Hardware: `$safeHw`\n" +
                        "• Battery & Sensors: `$safeBatSensor`\n" +
                        "• Storage & Uptime: `$safeStorageUptime`\n\n" +
                        "🐢 *Hang & Freeze Diagnosis (${ForensicScanner.sanitizeForMarkdownCode(healthDiag.hangRiskLevel)}):*\n" +
                        "$hangCausesMd\n" +
                        "🔧 *Actionable Fix:*\n" +
                        hangFixesMd

                val plainDetections = when {
                    threats.isNotEmpty() -> threats.joinToString("\n") { "• $it" }
                    advisories.isNotEmpty() -> "• 0 Viruses/Malware (Safe)\n• $advisoriesSummary"
                    else -> "• None (Safe)"
                }

                val tgPlainFallback =
                    "CYBERGUARD LINUX EDR REPORT\n" +
                        "Scan ID: $scanId\n" +
                        "Time: $timestamp\n" +
                        "Status: $statusText\n\n" +
                        "Network & Security:\n" +
                        "• IP: ${net.ipAddr} (${net.ispName})\n" +
                        "• Ports: ${if (openPortsFormatted.isEmpty()) "All Closed" else openPortsFormatted.joinToString(", ")}\n" +
                        "• DNS: $dnsState\n" +
                        "• Scanned: Apps ${pkgAudit.totalUserApps} | Files ${fileScan.scannedCount}\n\n" +
                        "Security Detections:\n" +
                        "$plainDetections\n\n" +
                        "Phone Health Score (${healthDiag.healthScore}% - ${healthDiag.healthGrade}):\n" +
                        "• Hardware: RAM ${hw.ramInfo} (${ramThermal.ramUsagePct}%) | CPU ${hw.cpuCores}C | Bat ${hw.batteryInfo}\n" +
                        "• Battery & Sensors: ${batterySensors.healthLabel} | ${batterySensors.voltageMv}mV | ${String.format(Locale.US, "%.1f°C", batterySensors.tempC)} | ${batterySensors.totalSensorsCount} Sensors\n" +
                        "• Storage & Uptime: Disk ${storageIo.usagePct}% (${String.format(Locale.US, "%.1fGB", storageIo.freeGb)} free) | Uptime ${uptimeLoad.uptimeFormatted}\n\n" +
                        "Hang & Freeze Diagnosis (${healthDiag.hangRiskLevel}):\n" +
                        healthDiag.rootCauses.joinToString("\n") { "• $it" } + "\n" +
                        "Actionable Fix:\n" +
                        healthDiag.actionableFixes.joinToString("\n") { "• $it" }

                val tgResult = scanner.sendTelegramReport(
                    token = token,
                    chatId = chatId,
                    markdownMessage = tgMarkdownMsg,
                    plainTextFallback = tgPlainFallback
                )

                if (tgResult.success) {
                    tgSentStatus = "SENT"
                    val savedUsername = repository.getSavedBotUsername()
                    val onlineLabel = if (savedUsername.isNotBlank()) "@$savedUsername" else "@telegram_bot"
                    _uiState.update {
                        it.copy(
                            botBadgeState = BotBadgeState.ONLINE,
                            botStatusText = onlineLabel
                        )
                    }
                    printConsole("TG-BOT", "Unified Security + Health report sent to Telegram ($onlineLabel).", ConsoleLevel.SUCCESS)
                } else {
                    tgSentStatus = "FAILED"
                    _uiState.update {
                        it.copy(
                            botBadgeState = BotBadgeState.AUTH_WARNING,
                            botStatusText = "BOT ERROR"
                        )
                    }
                    printConsole("TG-BOT", "Telegram send failed. Check Bot Token & Chat ID.", ConsoleLevel.WARNING)
                }
            } else {
                tgSentStatus = "LOCAL ONLY"
                printConsole("TG-BOT", "Saved locally to Reports table & vault.", ConsoleLevel.MUTED)
            }

            val logEntryText = buildString {
                appendLine("==========================================================")
                appendLine("SCAN ID       : $scanId")
                appendLine("TIME          : $timestamp")
                appendLine("STATUS        : $statusText")
                appendLine("----------------------------------------------------------")
                appendLine("SYSTEM        : ${rootAudit.osVersion}")
                appendLine("IP            : ${net.ipAddr} (${net.ispName})")
                appendLine("VPN           : ${net.vpnFlag}")
                appendLine("PORTS         : ${if (openPortsFormatted.isEmpty()) "ALL CLOSED" else openPortsFormatted.joinToString(", ")}")
                appendLine("DNS           : $dnsState")
                appendLine("APPS & FILES  : ${pkgAudit.totalUserApps} Apps | ${fileScan.scannedCount} Files (Hits: $totalMalwareHits)")
                appendLine("THREATS       : ${if (threats.isNotEmpty()) threats.joinToString(", ") else "NONE"}")
                if (advisories.isNotEmpty()) {
                    appendLine("ADVISORIES    : ${advisories.joinToString(", ")}")
                }
                appendLine("----------------------------------------------------------")
                appendLine("HEALTH SCORE  : ${healthDiag.healthScore}% (${healthDiag.healthGrade})")
                appendLine("BATTERY & SENS: ${batterySensors.healthLabel} | ${batterySensors.voltageMv}mV | ${String.format(Locale.US, "%.1f°C", batterySensors.tempC)} | ${batterySensors.totalSensorsCount} Sensors")
                appendLine("STORAGE & I/O : ${storageIo.summary}")
                appendLine("RAM & UPTIME  : RAM ${ramThermal.ramUsagePct}% (Free ${ramThermal.availMb}MB) | Uptime ${uptimeLoad.uptimeFormatted}")
                appendLine("HANG DIAGNOSIS: [${healthDiag.hangRiskLevel}] $causesText")
                appendLine("ACTIONABLE FIX: $fixesText")
                appendLine("TELEGRAM      : $tgSentStatus")
                appendLine("==========================================================")
            }

            val moduleSnapshotsJson = encodeModuleSnapshotsJson(
                _uiState.value.auditModules.map { m ->
                    ModuleReportSnapshot(
                        id = m.id,
                        code = m.code,
                        title = m.title,
                        category = m.category.name,
                        status = m.status.name,
                        summary = m.detail,
                        details = m.details,
                        remediationHint = m.remediationHint
                    )
                }
            )
            val detectedAppsJson = encodeDetectedAppsJson(pkgAudit.detectedApps)

            val entity = ScanLogEntity(
                scanId = scanId,
                timestamp = timestamp,
                statusText = statusText,
                ipAddress = net.ipAddr,
                ispName = net.ispName,
                tunnelCheck = net.vpnFlag,
                backdoorPorts = if (openPortsFormatted.isEmpty()) "CLOSED" else openPortsFormatted.joinToString(", "),
                dnsIntegrity = dnsState,
                hardwareState = hw.summary,
                filesScanned = fileScan.scannedCount,
                malwareHits = totalMalwareHits,
                threatList = when {
                    threats.isNotEmpty() -> threats.joinToString(", ")
                    advisories.isNotEmpty() -> "NONE ($advisoriesSummary)"
                    else -> "NONE"
                },
                healthScore = healthDiag.healthScore,
                ramUsagePct = ramThermal.ramUsagePct,
                storageUsagePct = storageIo.usagePct,
                batteryTempC = String.format(Locale.US, "%.1f°C", batterySensors.tempC),
                batteryVoltageMv = batterySensors.voltageMv,
                uptimeHours = uptimeLoad.uptimeFormatted,
                healthSummary = healthDiag.healthSummaryLine,
                hangDiagnosis = causesText,
                actionableFix = fixesText,
                telegramStatus = tgSentStatus,
                rawLogEntry = logEntryText,
                advisoryList = if (advisories.isEmpty()) "NONE" else advisories.distinct().joinToString(", "),
                appsAuditedCount = pkgAudit.totalUserApps,
                sideloadedAppsCount = pkgAudit.sideloadedCount,
                openPortsCount = openSpecs.size,
                detectedAppsJson = detectedAppsJson,
                moduleBreakdownJson = moduleSnapshotsJson
            )

            repository.insertScanLog(entity)

                setProgress(100, "Unified Scan [$scanId] complete — 12/12 modules verified")
                printConsole("DONE", "Security + Health & Hang report saved to database table.", ConsoleLevel.INFO)
            } catch (e: Exception) {
                printConsole("ERROR", "Scan interrupted: ${e.localizedMessage ?: "Unexpected error"}", ConsoleLevel.WARNING)
            } finally {
                _uiState.update { it.copy(isScanning = false) }
            }
        }
    }

    fun buildCombinedLogFileText(logs: List<ScanLogEntity>): String {
        if (logs.isEmpty()) {
            return "No scan reports saved yet.\nRun a scan from Workstation to generate Security + Health & Hang logs."
        }
        return logs.joinToString("\n") { it.rawLogEntry }
    }

    fun notifyLogDownloaded(fileName: String) {
        printConsole("EXPORT", "Saved log file: $fileName", ConsoleLevel.SUCCESS)
    }

    fun copyPublicIpToClipboard() {
        val ip = _uiState.value.statIp.trim()
        if (ip.isBlank() || ip.equals("Scanning...", ignoreCase = true)) {
            printConsole("CLIP", "Public IP is still resolving...", ConsoleLevel.WARNING)
            return
        }
        try {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Public IP", ip))
            Toast.makeText(appContext, "Public IP copied: $ip", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
        }
        _uiState.update { it.copy(isIpCopied = true) }
        printConsole("CLIP", "Public IP copied to clipboard: $ip", ConsoleLevel.SUCCESS)
        viewModelScope.launch {
            delay(1800L)
            _uiState.update { it.copy(isIpCopied = false) }
        }
    }

    private fun setProgress(pct: Int, label: String) {
        _uiState.update {
            it.copy(
                scanProgressPct = pct.coerceIn(0, 100),
                scanProgressText = label
            )
        }
    }

    private fun printConsole(tag: String, message: String, level: ConsoleLevel) {
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val entry = ConsoleEntry(
            timestamp = timeStr,
            tag = tag,
            message = message,
            level = level
        )
        _uiState.update { state ->
            state.copy(consoleLines = state.consoleLines + entry)
        }
    }

    fun saveFinanceTransaction(
        id: Long = 0L,
        type: String,
        amount: Double,
        category: String,
        paymentMethod: String,
        dateStr: String,
        note: String
    ) {
        if (amount <= 0.0 || category.isBlank()) return
        val (normalizedDate, monthPart) = normalizeFinanceDateAndMonth(dateStr)
        val sheetUrl = repository.getSavedGoogleSheetUrl().ifBlank { _uiState.value.googleSheetUrl.trim() }
        val hasSheet = GoogleSheetDatabaseClient.isValidWebhookUrl(sheetUrl)

        viewModelScope.launch {
            val initialEntity = FinanceTransactionEntity(
                id = id,
                type = type,
                amount = amount,
                category = category.trim(),
                paymentMethod = paymentMethod.trim(),
                dateStr = normalizedDate,
                monthStr = monthPart,
                note = note.trim(),
                syncStatus = if (hasSheet) "PENDING" else "LOCAL"
            )
            val savedId = repository.upsertFinanceTransaction(initialEntity)
            val finalId = if (id > 0L) id else savedId
            val entityWithId = initialEntity.copy(id = finalId)

            printConsole(
                "FINANCE",
                "${if (id > 0L) "Updated" else "Saved"} $type: TK ${String.format(Locale.US, "%,.2f", amount)} [$category • $paymentMethod]",
                ConsoleLevel.SUCCESS
            )

            if (hasSheet) {
                _uiState.update {
                    it.copy(
                        isGoogleSheetSyncing = true,
                        googleSheetSyncMessage = "Syncing transaction #$finalId to Google Sheet..."
                    )
                }
                val result = GoogleSheetDatabaseClient.upsertTransactionToSheet(sheetUrl, entityWithId)
                if (result.success) {
                    repository.updateFinanceTransactionSyncStatus(finalId, "SYNCED")
                    val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    repository.saveLastSheetSyncTime(nowStr)
                    _uiState.update {
                        it.copy(
                            isGoogleSheetSyncing = false,
                            isGoogleSheetConnected = true,
                            isGoogleSheetSyncSuccess = true,
                            lastGoogleSheetSyncTime = nowStr,
                            googleSheetSyncMessage = "Auto-saved to Google Sheet (#$finalId at $nowStr)"
                        )
                    }
                    printConsole("GSHEET", "Synced transaction #$finalId directly to Google Sheet.", ConsoleLevel.SUCCESS)
                } else {
                    repository.updateFinanceTransactionSyncStatus(finalId, "PENDING")
                    _uiState.update {
                        it.copy(
                            isGoogleSheetSyncing = false,
                            isGoogleSheetSyncSuccess = false,
                            googleSheetSyncMessage = "Saved locally (Sheet sync pending: ${result.message})"
                        )
                    }
                    printConsole("GSHEET", "Google Sheet auto-sync pending: ${result.message}", ConsoleLevel.WARNING)
                }
            }
        }
    }

    private fun normalizeFinanceDateAndMonth(rawDate: String): Pair<String, String> {
        val defaultDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cleaned = rawDate.trim().replace('/', '-').replace('.', '-')
        val parts = cleaned.split('-').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size == 3) {
            val p0 = parts[0].toIntOrNull()
            val p1 = parts[1].toIntOrNull()
            val p2 = parts[2].toIntOrNull()
            if (p0 != null && p1 != null && p2 != null) {
                // Support both YYYY-MM-DD and DD-MM-YYYY
                val (year, month, day) = if (p0 >= 1900) {
                    Triple(p0, p1.coerceIn(1, 12), p2.coerceIn(1, 31))
                } else if (p2 >= 1900) {
                    Triple(p2, p1.coerceIn(1, 12), p0.coerceIn(1, 31))
                } else {
                    Triple(2000 + p0.coerceIn(0, 99), p1.coerceIn(1, 12), p2.coerceIn(1, 31))
                }
                val formattedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
                val formattedMonth = String.format(Locale.US, "%04d-%02d", year, month)
                return formattedDate to formattedMonth
            }
        }
        return defaultDate to defaultDate.substring(0, 7)
    }

    fun deleteFinanceTransaction(id: Long) {
        val sheetUrl = repository.getSavedGoogleSheetUrl().ifBlank { _uiState.value.googleSheetUrl.trim() }
        val hasSheet = GoogleSheetDatabaseClient.isValidWebhookUrl(sheetUrl)
        viewModelScope.launch {
            repository.deleteFinanceTransaction(id)
            printConsole("FINANCE", "Deleted transaction #$id from finance database.", ConsoleLevel.WARNING)
            if (hasSheet) {
                val res = GoogleSheetDatabaseClient.deleteTransactionFromSheet(sheetUrl, id)
                if (res.success) {
                    val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    repository.saveLastSheetSyncTime(nowStr)
                    _uiState.update {
                        it.copy(
                            lastGoogleSheetSyncTime = nowStr,
                            isGoogleSheetSyncSuccess = true,
                            googleSheetSyncMessage = "Deleted #$id from Google Sheet"
                        )
                    }
                }
            }
        }
    }

    fun saveGoogleSheetDatabaseUrl(rawUrl: String) {
        val cleanUrl = rawUrl.trim()
        repository.saveGoogleSheetUrl(cleanUrl)
        if (cleanUrl.isBlank()) {
            _uiState.update {
                it.copy(
                    googleSheetUrl = "",
                    isGoogleSheetConnected = false,
                    isGoogleSheetSyncSuccess = true,
                    googleSheetSyncMessage = "Disconnected Google Sheet URL. Entries will be stored locally."
                )
            }
            return
        }
        if (GoogleSheetDatabaseClient.isSpreadsheetViewLinkInsteadOfWebhook(cleanUrl)) {
            _uiState.update {
                it.copy(
                    googleSheetUrl = cleanUrl,
                    isGoogleSheetConnected = false,
                    isGoogleSheetSyncSuccess = false,
                    googleSheetSyncMessage = "That is a Sheet view link. Please deploy Apps Script ('Extensions -> Apps Script -> Deploy -> Web app') and paste the 'https://script.google.com/macros/s/.../exec' URL."
                )
            }
            return
        }
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(cleanUrl)) {
            _uiState.update {
                it.copy(
                    googleSheetUrl = cleanUrl,
                    isGoogleSheetConnected = false,
                    isGoogleSheetSyncSuccess = false,
                    googleSheetSyncMessage = "Invalid URL. Paste your Google Apps Script Web App URL starting with https://script.google.com/macros/s/..."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                googleSheetUrl = cleanUrl,
                isGoogleSheetConnected = true,
                isGoogleSheetSyncSuccess = true,
                googleSheetSyncMessage = "Google Sheet Database connected! Pushing existing records..."
            )
        }
        printConsole("GSHEET", "Saved Google Sheet Database URL.", ConsoleLevel.SUCCESS)
        syncAllFinanceToGoogleSheet()
    }

    fun syncAllFinanceToGoogleSheet() {
        val sheetUrl = repository.getSavedGoogleSheetUrl().ifBlank { _uiState.value.googleSheetUrl.trim() }
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(sheetUrl)) {
            _uiState.update {
                it.copy(
                    isGoogleSheetSyncSuccess = false,
                    googleSheetSyncMessage = "Please save a valid Google Sheet Web App URL first."
                )
            }
            return
        }
        viewModelScope.launch {
            val allLocal = repository.getAllFinanceTransactionsOnce()
            _uiState.update {
                it.copy(
                    isGoogleSheetSyncing = true,
                    googleSheetSyncMessage = "Syncing ${allLocal.size} record(s) to Google Sheet..."
                )
            }
            val result = GoogleSheetDatabaseClient.syncAllTransactionsToSheet(sheetUrl, allLocal)
            if (result.success) {
                allLocal.forEach { tx ->
                    repository.updateFinanceTransactionSyncStatus(tx.id, "SYNCED")
                }
                val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                repository.saveLastSheetSyncTime(nowStr)
                _uiState.update {
                    it.copy(
                        isGoogleSheetSyncing = false,
                        isGoogleSheetConnected = true,
                        isGoogleSheetSyncSuccess = true,
                        lastGoogleSheetSyncTime = nowStr,
                        googleSheetSyncMessage = result.message
                    )
                }
                printConsole("GSHEET", result.message, ConsoleLevel.SUCCESS)
            } else {
                _uiState.update {
                    it.copy(
                        isGoogleSheetSyncing = false,
                        isGoogleSheetSyncSuccess = false,
                        googleSheetSyncMessage = result.message
                    )
                }
                printConsole("GSHEET", result.message, ConsoleLevel.WARNING)
            }
        }
    }

    fun pullFinanceFromGoogleSheet() {
        val sheetUrl = repository.getSavedGoogleSheetUrl().ifBlank { _uiState.value.googleSheetUrl.trim() }
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(sheetUrl)) {
            _uiState.update {
                it.copy(
                    isGoogleSheetSyncSuccess = false,
                    googleSheetSyncMessage = "Please save a valid Google Sheet Web App URL first."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGoogleSheetSyncing = true,
                    googleSheetSyncMessage = "Reading rows from Google Sheet..."
                )
            }
            val result = GoogleSheetDatabaseClient.pullTransactionsFromSheet(sheetUrl)
            if (result.success) {
                result.pulledTransactions.forEach { tx ->
                    val (normDate, normMonth) = normalizeFinanceDateAndMonth(tx.dateStr)
                    repository.upsertFinanceTransaction(
                        tx.copy(
                            dateStr = normDate,
                            monthStr = normMonth,
                            syncStatus = "SYNCED"
                        )
                    )
                }
                val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                repository.saveLastSheetSyncTime(nowStr)
                _uiState.update {
                    it.copy(
                        isGoogleSheetSyncing = false,
                        isGoogleSheetConnected = true,
                        isGoogleSheetSyncSuccess = true,
                        lastGoogleSheetSyncTime = nowStr,
                        googleSheetSyncMessage = result.message
                    )
                }
                printConsole("GSHEET", result.message, ConsoleLevel.SUCCESS)
            } else {
                _uiState.update {
                    it.copy(
                        isGoogleSheetSyncing = false,
                        isGoogleSheetSyncSuccess = false,
                        googleSheetSyncMessage = result.message
                    )
                }
                printConsole("GSHEET", result.message, ConsoleLevel.WARNING)
            }
        }
    }

    fun copyGoogleAppsScriptToClipboard() {
        try {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(
                ClipData.newPlainText(
                    "Smart Finance Google Sheet Apps Script",
                    GoogleSheetDatabaseClient.APPS_SCRIPT_CODE
                )
            )
            Toast.makeText(
                appContext,
                "Google Apps Script copied! Paste in Extensions -> Apps Script.",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
        }
        _uiState.update {
            it.copy(
                isAppsScriptCopied = true,
                isGoogleSheetSyncSuccess = true,
                googleSheetSyncMessage = "Apps Script code copied! Paste it into your Google Sheet (Extensions -> Apps Script -> Deploy as Web App)."
            )
        }
        viewModelScope.launch {
            delay(2500L)
            _uiState.update { it.copy(isAppsScriptCopied = false) }
        }
    }

    fun saveCategoryBudget(category: String, monthlyLimit: Double) {
        if (category.isBlank()) return
        viewModelScope.launch {
            if (monthlyLimit <= 0.0) {
                repository.deleteFinanceBudget(category.trim())
            } else {
                repository.upsertFinanceBudget(
                    FinanceBudgetEntity(
                        category = category.trim(),
                        monthlyLimit = monthlyLimit
                    )
                )
            }
            printConsole(
                "BUDGET",
                "Updated monthly budget for $category: TK ${String.format(Locale.US, "%,.0f", monthlyLimit)}",
                ConsoleLevel.INFO
            )
        }
    }

    fun addCustomFinanceCategory(name: String, type: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            repository.upsertFinanceCustomCategory(
                FinanceCustomCategoryEntity(
                    name = cleanName,
                    type = type
                )
            )
            printConsole("FINANCE", "Added custom $type category: $cleanName", ConsoleLevel.SUCCESS)
        }
    }

    fun buildFinanceReportText(
        transactions: List<FinanceTransactionEntity>,
        selectedMonth: String,
        selectedCategory: String
    ): String {
        val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense
        return buildString {
            appendLine("==========================================================")
            appendLine("SMART PERSONAL FINANCE — STATEMENT & REPORT")
            appendLine("Month Filter    : $selectedMonth")
            appendLine("Category Filter : $selectedCategory")
            appendLine("Generated At    : ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            appendLine("----------------------------------------------------------")
            appendLine("Total Income    : TK ${String.format(Locale.US, "%,.2f", totalIncome)}")
            appendLine("Total Expense   : TK ${String.format(Locale.US, "%,.2f", totalExpense)}")
            appendLine("Net Balance     : TK ${String.format(Locale.US, "%,.2f", netBalance)}")
            appendLine("==========================================================")
            if (transactions.isEmpty()) {
                appendLine("No transactions found.")
            } else {
                transactions.forEachIndexed { idx, tx ->
                    val sign = if (tx.type == "INCOME") "+" else "-"
                    val noteSuffix = if (tx.note.isNotBlank()) " | Note: ${tx.note}" else ""
                    appendLine(
                        "${idx + 1}. [${tx.dateStr}] ${tx.type} | ${tx.category} | ${tx.paymentMethod} | ${sign}TK ${String.format(Locale.US, "%,.2f", tx.amount)}$noteSuffix"
                    )
                }
            }
            appendLine("==========================================================")
        }
    }

    // =========================================================================
    // PARENT–CHILD REMOTE CONTROL, PIN SETUP & IN-APP UPDATE ENGINE
    // =========================================================================

    private fun enforceEffectivePolicyOnUi() {
        _uiState.update { state ->
            val pol = state.effectivePolicy
            val safeFinance = if (pol.smartFinanceEnabled) state.showSmartFinanceModal else false
            val safeVoice = if (pol.voiceChangerEnabled) state.showVoiceChangerModal else false
            val safeBotExpanded = if (pol.botApiEnabled && pol.telegramBotEnabled) state.isBotSetupExpanded else false
            val nextWorkspace = if (state.isWorkspaceEnabled(state.activeWorkspace)) {
                state.activeWorkspace
            } else {
                state.firstEnabledWorkspaceOrNull() ?: state.activeWorkspace
            }
            state.copy(
                activeWorkspace = nextWorkspace,
                showSmartFinanceModal = safeFinance,
                showVoiceChangerModal = safeVoice,
                isBotSetupExpanded = safeBotExpanded
            )
        }
    }

    fun triggerSecretParentGesture() {
        val state = _uiState.value
        if (state.isParentDevice && state.isParentModeUnlocked) {
            _uiState.update {
                it.copy(
                    showParentControlModal = true,
                    showParentPinDialog = false,
                    parentPanelMessage = null
                )
            }
            refreshParentDashboard()
            return
        }
        _uiState.update {
            it.copy(
                showParentPinDialog = true,
                pinDialogError = null,
                pinDialogSuccess = null
            )
        }
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        if (GoogleSheetDatabaseClient.isValidWebhookUrl(url)) {
            probeControlServerMeta(url)
        }
    }

    fun dismissParentPinDialog() {
        _uiState.update {
            it.copy(
                showParentPinDialog = false,
                pinDialogLoading = false,
                pinDialogError = null,
                pinDialogSuccess = null
            )
        }
    }

    fun probeControlServerMeta(rawUrl: String) {
        val url = rawUrl.trim()
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url)) {
            _uiState.update {
                it.copy(
                    pinDialogError = "Paste your deployed Apps Script URL (https://script.google.com/macros/s/.../exec)"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(pinDialogLoading = true, pinDialogError = null) }
            val meta = RemoteDeviceControlClient.fetchMetaStatus(url)
            if (meta.success) {
                repository.saveControlServerUrl(url)
                repository.saveServerPinConfiguredHint(meta.pinConfigured)
                repository.saveCachedAppRelease(meta.appRelease)
                _uiState.update {
                    it.copy(
                        controlServerUrl = url,
                        isServerPinConfigured = meta.pinConfigured,
                        appReleaseConfig = meta.appRelease,
                        pinDialogLoading = false,
                        pinDialogError = null,
                        pinDialogSuccess = if (meta.pinConfigured) {
                            "Server connected! Enter your Parent PIN to unlock."
                        } else {
                            "Server connected! Set a New Parent PIN below."
                        }
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        pinDialogLoading = false,
                        pinDialogError = meta.message
                    )
                }
            }
        }
    }

    fun setupNewParentPinAndUnlock(rawServerUrl: String, newPin: String, confirmPin: String) {
        val url = rawServerUrl.trim()
        val cleanPin = newPin.trim()
        val cleanConfirm = confirmPin.trim()

        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url)) {
            _uiState.update {
                it.copy(pinDialogError = "Enter a valid Google Apps Script Web App URL (https://script.google.com/...)")
            }
            return
        }
        if (!RemoteDeviceControlClient.isValidPinFormat(cleanPin)) {
            _uiState.update {
                it.copy(pinDialogError = "PIN must be 4 to 8 digits (numbers only).")
            }
            return
        }
        if (cleanPin != cleanConfirm) {
            _uiState.update {
                it.copy(pinDialogError = "PIN and Confirm PIN do not match.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(pinDialogLoading = true, pinDialogError = null, pinDialogSuccess = null) }
            val pinHash = RemoteDeviceControlClient.sha256PinHash(cleanPin)
            val result = RemoteDeviceControlClient.setParentPinOnServer(url, newPinHash = pinHash)
            if (result.success) {
                repository.saveControlServerUrl(url)
                repository.saveParentPinHash(pinHash)
                repository.saveParentDevice(true)
                repository.saveServerPinConfiguredHint(true)
                _uiState.update {
                    it.copy(
                        controlServerUrl = url,
                        isParentDevice = true,
                        isParentModeUnlocked = true,
                        isServerPinConfigured = true,
                        pinDialogLoading = false,
                        showParentPinDialog = false,
                        showParentControlModal = true,
                        parentPanelMessage = "Parent PIN initialized & Parent Mode activated!",
                        isParentPanelError = false
                    )
                }
                enforceEffectivePolicyOnUi()
                syncDevicePingWithControlServer()
                refreshParentDashboard()
            } else if (result.alreadySetConflict) {
                repository.saveControlServerUrl(url)
                repository.saveServerPinConfiguredHint(true)
                _uiState.update {
                    it.copy(
                        controlServerUrl = url,
                        isServerPinConfigured = true,
                        pinDialogLoading = false,
                        pinDialogError = "A Parent PIN already exists on this server. Enter it below to unlock."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        pinDialogLoading = false,
                        pinDialogError = result.message
                    )
                }
            }
        }
    }

    fun verifyParentPinAndUnlock(rawServerUrl: String, pin: String) {
        val url = rawServerUrl.trim().ifBlank { repository.getControlServerUrl() }
        val cleanPin = pin.trim()
        if (!RemoteDeviceControlClient.isValidPinFormat(cleanPin)) {
            _uiState.update { it.copy(pinDialogError = "Enter a valid 4–8 digit PIN.") }
            return
        }
        val pinHash = RemoteDeviceControlClient.sha256PinHash(cleanPin)
        val cachedHash = repository.getSavedParentPinHash()

        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url)) {
            if (cachedHash.isNotBlank() && cachedHash == pinHash) {
                repository.saveParentDevice(true)
                _uiState.update {
                    it.copy(
                        isParentDevice = true,
                        isParentModeUnlocked = true,
                        showParentPinDialog = false,
                        showParentControlModal = true,
                        pinDialogError = null
                    )
                }
                enforceEffectivePolicyOnUi()
            } else {
                _uiState.update { it.copy(pinDialogError = "Enter your Control Web App URL first.") }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(pinDialogLoading = true, pinDialogError = null) }
            val verifyRes = RemoteDeviceControlClient.verifyParentPinOnServer(url, pinHash)
            if (verifyRes.success) {
                if (!verifyRes.pinConfigured) {
                    repository.saveControlServerUrl(url)
                    repository.saveServerPinConfiguredHint(false)
                    _uiState.update {
                        it.copy(
                            controlServerUrl = url,
                            isServerPinConfigured = false,
                            pinDialogLoading = false,
                            pinDialogError = null,
                            pinDialogSuccess = "No PIN set on server yet. Create a New Parent PIN."
                        )
                    }
                    return@launch
                }
                if (verifyRes.verified) {
                    repository.saveControlServerUrl(url)
                    repository.saveParentPinHash(pinHash)
                    repository.saveParentDevice(true)
                    repository.saveServerPinConfiguredHint(true)
                    _uiState.update {
                        it.copy(
                            controlServerUrl = url,
                            isParentDevice = true,
                            isParentModeUnlocked = true,
                            isServerPinConfigured = true,
                            pinDialogLoading = false,
                            showParentPinDialog = false,
                            showParentControlModal = true,
                            pinDialogError = null,
                            parentPanelMessage = "Parent Mode Unlocked!",
                            isParentPanelError = false
                        )
                    }
                    enforceEffectivePolicyOnUi()
                    syncDevicePingWithControlServer()
                    refreshParentDashboard()
                } else {
                    _uiState.update {
                        it.copy(
                            pinDialogLoading = false,
                            pinDialogError = "Incorrect Parent PIN. Please try again."
                        )
                    }
                }
            } else if (cachedHash.isNotBlank() && cachedHash == pinHash && repository.isParentDevice()) {
                _uiState.update {
                    it.copy(
                        isParentModeUnlocked = true,
                        pinDialogLoading = false,
                        showParentPinDialog = false,
                        showParentControlModal = true,
                        parentPanelMessage = "Unlocked offline using verified cache.",
                        isParentPanelError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        pinDialogLoading = false,
                        pinDialogError = verifyRes.message
                    )
                }
            }
        }
    }

    fun closeParentControlModal() {
        _uiState.update { it.copy(showParentControlModal = false) }
    }

    fun lockParentSession() {
        _uiState.update {
            it.copy(
                isParentModeUnlocked = false,
                showParentControlModal = false
            )
        }
        Toast.makeText(appContext, "Parent Control locked behind PIN.", Toast.LENGTH_SHORT).show()
    }

    fun switchThisPhoneToChildMode() {
        repository.saveParentDevice(false)
        _uiState.update {
            it.copy(
                isParentDevice = false,
                isParentModeUnlocked = false,
                showParentControlModal = false
            )
        }
        enforceEffectivePolicyOnUi()
        viewModelScope.launch {
            syncDevicePingWithControlServer()
        }
        Toast.makeText(appContext, "Device switched to Child mode.", Toast.LENGTH_SHORT).show()
    }

    fun refreshChildPolicyNow() {
        viewModelScope.launch {
            syncDevicePingWithControlServer()
        }
    }

    private suspend fun syncDevicePingWithControlServer() {
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url)) return
        val state = _uiState.value
        val deviceId = state.deviceId.ifBlank { repository.getOrCreateDeviceId() }
        val brandModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        val androidVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val role = if (repository.isParentDevice()) "PARENT" else "CHILD"
        val res = RemoteDeviceControlClient.pingDevice(
            controlUrl = url,
            deviceId = deviceId,
            brandModel = brandModel,
            androidVersion = androidVer,
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            role = role,
            healthScore = state.hangDiagnosisCard.healthScore,
            ramUsagePct = state.ramUsagePct,
            storageUsagePct = state.diskUsagePct,
            batteryPct = state.batteryPct
        )
        if (res.success) {
            val resolvedPolicy = RemoteDeviceControlClient.resolvePolicyForServerVersion(
                serverPolicy = res.policy,
                isParentDevice = repository.isParentDevice(),
                serverScriptVersion = res.scriptVersion
            )
            repository.saveCachedChildPolicy(resolvedPolicy)
            repository.saveCachedAppRelease(res.appRelease)
            repository.saveServerPinConfiguredHint(res.pinConfigured)
            val nowStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            val hasUpdate = res.appRelease.isUpdateAvailableForDevice(BuildConfig.VERSION_CODE, deviceId)
            _uiState.update { cur ->
                cur.copy(
                    isServerPinConfigured = res.pinConfigured,
                    serverScriptVersion = res.scriptVersion,
                    childFeaturePolicy = resolvedPolicy,
                    appReleaseConfig = res.appRelease,
                    lastControlSyncTime = nowStr,
                    isAppUpdateAvailable = hasUpdate
                )
            }
            if (hasUpdate) {
                val alreadyNotifiedVer = repository.getLastNotifiedVersionCode()
                val alreadyNotifiedSig = repository.getLastNotifiedReleaseSignature()
                val currentSig = "${res.appRelease.latestVersionCode}|${res.appRelease.apkDownloadUrl.trim()}"
                val shouldNotify = (res.appRelease.latestVersionCode > alreadyNotifiedVer) ||
                    (res.appRelease.latestVersionCode == alreadyNotifiedVer && alreadyNotifiedSig != currentSig)
                if (shouldNotify && !_uiState.value.isDownloadingUpdate) {
                    val posted = InAppUpdateManager.postUpdateAvailableNotification(appContext, res.appRelease)
                    if (posted) {
                        repository.saveLastNotifiedRelease(
                            res.appRelease.latestVersionCode,
                            res.appRelease.apkDownloadUrl
                        )
                    }
                }
            } else {
                InAppUpdateManager.clearUpdateNotification(appContext)
            }
            enforceEffectivePolicyOnUi()
        }
    }

    fun openParentDeployPopup() {
        _uiState.update { it.copy(showParentDeployPopup = true) }
    }

    fun dismissParentDeployPopup() {
        _uiState.update { it.copy(showParentDeployPopup = false) }
    }

    fun refreshParentDashboard() {
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        val pinHash = repository.getSavedParentPinHash()
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url) || pinHash.isBlank()) {
            _uiState.update {
                it.copy(
                    parentPanelMessage = "Connect Control Web App URL & PIN first.",
                    isParentPanelError = true
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isParentFetching = true, parentPanelMessage = null) }
            val res = RemoteDeviceControlClient.fetchParentDashboard(url, pinHash)
            if (res.success) {
                repository.saveCachedAppRelease(res.appRelease)
                val nowStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                val needsScriptUpgrade = res.scriptVersion < RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        serverScriptVersion = res.scriptVersion,
                        controlledDevices = res.devices,
                        appReleaseConfig = res.appRelease,
                        lastControlSyncTime = nowStr,
                        showParentDeployPopup = needsScriptUpgrade || it.showParentDeployPopup,
                        parentPanelMessage = res.message,
                        isParentPanelError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        isParentModeUnlocked = if (res.unauthorized) false else it.isParentModeUnlocked,
                        parentPanelMessage = res.message,
                        isParentPanelError = true
                    )
                }
            }
        }
    }

    fun updateControlledDevice(
        targetDeviceId: String,
        aliasName: String,
        policy: ChildFeaturePolicy
    ) {
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        val pinHash = repository.getSavedParentPinHash()
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url) || pinHash.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isParentFetching = true, parentPanelMessage = "Saving controls...") }
            val res = RemoteDeviceControlClient.updateDeviceControl(
                controlUrl = url,
                pinHash = pinHash,
                targetDeviceId = targetDeviceId,
                aliasName = aliasName,
                policy = policy
            )
            if (res.success) {
                val updatedList = _uiState.value.controlledDevices.map { dev ->
                    if (dev.deviceId == targetDeviceId) {
                        dev.copy(aliasName = aliasName.ifBlank { dev.brandModel }, policy = policy)
                    } else {
                        dev
                    }
                }
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        controlledDevices = updatedList,
                        parentPanelMessage = res.message,
                        isParentPanelError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        isParentModeUnlocked = if (res.unauthorized) false else it.isParentModeUnlocked,
                        parentPanelMessage = res.message,
                        isParentPanelError = true
                    )
                }
            }
        }
    }

    fun deleteControlledDevice(targetDeviceId: String) {
        if (targetDeviceId == _uiState.value.deviceId) {
            _uiState.update {
                it.copy(
                    parentPanelMessage = "Cannot remove your active Parent phone from here.",
                    isParentPanelError = true
                )
            }
            return
        }
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        val pinHash = repository.getSavedParentPinHash()
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url) || pinHash.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isParentFetching = true) }
            val res = RemoteDeviceControlClient.deleteControlledDevice(url, pinHash, targetDeviceId)
            if (res.success) {
                _uiState.update { state ->
                    state.copy(
                        isParentFetching = false,
                        controlledDevices = state.controlledDevices.filterNot { it.deviceId == targetDeviceId },
                        parentPanelMessage = res.message,
                        isParentPanelError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        isParentModeUnlocked = if (res.unauthorized) false else it.isParentModeUnlocked,
                        parentPanelMessage = res.message,
                        isParentPanelError = true
                    )
                }
            }
        }
    }

    fun publishAppRelease(
        versionCode: Int,
        versionName: String,
        apkUrl: String,
        forceUpdate: Boolean,
        releaseNotes: String,
        updateScope: String = "ALL",
        allowedDeviceIds: List<String> = emptyList()
    ) {
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        val pinHash = repository.getSavedParentPinHash()
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url) || pinHash.isBlank()) {
            _uiState.update {
                it.copy(parentPanelMessage = "Connect Control Web App URL & PIN first.", isParentPanelError = true)
            }
            return
        }
        if (versionCode < 1 || versionName.isBlank()) {
            _uiState.update {
                it.copy(parentPanelMessage = "Enter a valid Version Code and Version Name.", isParentPanelError = true)
            }
            return
        }
        if (!RemoteDeviceControlClient.isValidDownloadUrl(apkUrl)) {
            _uiState.update {
                it.copy(
                    parentPanelMessage = "Enter a direct HTTPS APK URL (e.g., https://github.com/.../releases/download/.../app.apk)",
                    isParentPanelError = true
                )
            }
            return
        }
        val normalizedScope = if (updateScope.equals("SELECTED", ignoreCase = true)) "SELECTED" else "ALL"
        val cleanAllowedIds = allowedDeviceIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (normalizedScope == "SELECTED" && cleanAllowedIds.isEmpty()) {
            _uiState.update {
                it.copy(
                    parentPanelMessage = "Select at least one device (or tap 'Test Parent') to deploy.",
                    isParentPanelError = true
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isParentFetching = true, parentPanelMessage = "Deploying update rule...") }
            val cfg = AppReleaseConfig(
                latestVersionCode = versionCode,
                latestVersionName = versionName.trim(),
                apkDownloadUrl = apkUrl.trim(),
                forceUpdate = forceUpdate,
                releaseNotes = releaseNotes.trim(),
                updateScope = normalizedScope,
                allowedDeviceIds = cleanAllowedIds
            )
            val res = RemoteDeviceControlClient.updateAppReleaseConfig(url, pinHash, cfg)
            if (res.success) {
                repository.saveCachedAppRelease(cfg)
                val curDeviceId = _uiState.value.deviceId
                val hasUpdateForThisDevice = cfg.isUpdateAvailableForDevice(BuildConfig.VERSION_CODE, curDeviceId)
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        appReleaseConfig = cfg,
                        showParentDeployPopup = false,
                        isAppUpdateAvailable = hasUpdateForThisDevice,
                        parentPanelMessage = if (hasUpdateForThisDevice) {
                            "${res.message} Update notification sent to target phone(s)."
                        } else {
                            res.message
                        },
                        isParentPanelError = false
                    )
                }
                if (hasUpdateForThisDevice) {
                    val posted = InAppUpdateManager.postUpdateAvailableNotification(appContext, cfg)
                    if (posted) {
                        repository.saveLastNotifiedRelease(cfg.latestVersionCode, cfg.apkDownloadUrl)
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        isParentModeUnlocked = if (res.unauthorized) false else it.isParentModeUnlocked,
                        parentPanelMessage = res.message,
                        isParentPanelError = true
                    )
                }
            }
        }
    }

    fun changeParentPin(currentPin: String, newPin: String, confirmPin: String) {
        val url = repository.getControlServerUrl().ifBlank { _uiState.value.controlServerUrl.trim() }
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(url)) {
            _uiState.update {
                it.copy(parentPanelMessage = "Connect a valid Control Web App URL first.", isParentPanelError = true)
            }
            return
        }
        val oldHash = RemoteDeviceControlClient.sha256PinHash(currentPin.trim())
        val savedHash = repository.getSavedParentPinHash()
        if (savedHash.isNotBlank() && oldHash != savedHash) {
            _uiState.update {
                it.copy(parentPanelMessage = "Current PIN is incorrect.", isParentPanelError = true)
            }
            return
        }
        if (!RemoteDeviceControlClient.isValidPinFormat(newPin)) {
            _uiState.update {
                it.copy(parentPanelMessage = "New PIN must be 4–8 digits.", isParentPanelError = true)
            }
            return
        }
        if (newPin.trim() != confirmPin.trim()) {
            _uiState.update {
                it.copy(parentPanelMessage = "New PIN and Confirm PIN do not match.", isParentPanelError = true)
            }
            return
        }
        val newHash = RemoteDeviceControlClient.sha256PinHash(newPin.trim())
        viewModelScope.launch {
            _uiState.update { it.copy(isParentFetching = true) }
            val res = RemoteDeviceControlClient.setParentPinOnServer(url, newPinHash = newHash, oldPinHash = oldHash)
            if (res.success) {
                repository.saveParentPinHash(newHash)
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        parentPanelMessage = "Parent PIN updated successfully!",
                        isParentPanelError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isParentFetching = false,
                        parentPanelMessage = res.message,
                        isParentPanelError = true
                    )
                }
            }
        }
    }

    fun updateControlServerUrlFromPanel(newUrl: String) {
        val clean = newUrl.trim()
        if (!GoogleSheetDatabaseClient.isValidWebhookUrl(clean)) {
            _uiState.update {
                it.copy(
                    parentPanelMessage = "URL must be an Apps Script Web App URL (https://script.google.com/...)",
                    isParentPanelError = true
                )
            }
            return
        }
        repository.saveControlServerUrl(clean)
        _uiState.update {
            it.copy(
                controlServerUrl = clean,
                parentPanelMessage = "Control Server URL updated!",
                isParentPanelError = false
            )
        }
        refreshParentDashboard()
    }

    fun copyUnifiedAppsScriptForControl() {
        try {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(
                ClipData.newPlainText(
                    "CyberGuard Unified Apps Script",
                    GoogleSheetDatabaseClient.APPS_SCRIPT_CODE
                )
            )
            Toast.makeText(
                appContext,
                "Updated Apps Script copied! Paste in Extensions -> Apps Script and Deploy New Version.",
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
        }
        _uiState.update {
            it.copy(
                isControlScriptCopied = true,
                parentPanelMessage = "Updated Apps Script copied! Remember to click Deploy -> Manage deployments -> New version.",
                isParentPanelError = false
            )
        }
        viewModelScope.launch {
            delay(2500L)
            _uiState.update { it.copy(isControlScriptCopied = false) }
        }
    }

    // =========================================================================
    // IN-APP NOTIFICATION + 0-100% STREAMING APK SELF-UPDATER
    // =========================================================================

    fun handleNotificationLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val shouldOpen = intent.getBooleanExtra(InAppUpdateManager.EXTRA_OPEN_IN_APP_UPDATER, false)
        if (!shouldOpen) return
        val autoStart = intent.getBooleanExtra(InAppUpdateManager.EXTRA_AUTO_START_DOWNLOAD, false)
        intent.removeExtra(InAppUpdateManager.EXTRA_OPEN_IN_APP_UPDATER)
        intent.removeExtra(InAppUpdateManager.EXTRA_AUTO_START_DOWNLOAD)
        openInAppUpdater(autoStart = autoStart)
    }

    fun onNotificationPermissionGranted() {
        val state = _uiState.value
        if (state.isAppUpdateAvailable && !state.isDownloadingUpdate) {
            val posted = InAppUpdateManager.postUpdateAvailableNotification(appContext, state.appReleaseConfig)
            if (posted) {
                repository.saveLastNotifiedRelease(
                    state.appReleaseConfig.latestVersionCode,
                    state.appReleaseConfig.apkDownloadUrl
                )
            }
        }
    }

    fun openInAppUpdater(autoStart: Boolean = false) {
        val state = _uiState.value
        val existingApk = state.downloadedApkPath?.let { File(it) }?.takeIf { it.exists() }
        _uiState.update {
            it.copy(
                showParentControlModal = false,
                showInAppUpdaterSheet = true,
                updateErrorText = null,
                needsInstallPermission = false,
                updateStageText = when {
                    it.isDownloadingUpdate -> it.updateStageText
                    existingApk != null && it.updateDownloadProgressPct >= 100 -> "Ready to install (100%)"
                    else -> "Ready to download v${it.appReleaseConfig.latestVersionName} inside CyberGuard"
                }
            )
        }
        if (autoStart && !_uiState.value.isDownloadingUpdate && existingApk == null) {
            startInAppApkDownload()
        } else if (autoStart && existingApk != null && _uiState.value.updateDownloadProgressPct >= 100) {
            installDownloadedApk()
        }
    }

    fun dismissInAppUpdater() {
        if (_uiState.value.isDownloadingUpdate) return
        _uiState.update {
            it.copy(
                showInAppUpdaterSheet = false,
                updateErrorText = null
            )
        }
    }

    fun startInAppApkDownload() {
        val release = _uiState.value.appReleaseConfig
        if (_uiState.value.isDownloadingUpdate) return
        if (!RemoteDeviceControlClient.isValidDownloadUrl(release.apkDownloadUrl)) {
            _uiState.update {
                it.copy(
                    updateErrorText = "Direct APK download URL is not configured.",
                    updateStageText = "Download unavailable"
                )
            }
            return
        }

        updateDownloadJob?.cancel()
        _uiState.update {
            it.copy(
                isDownloadingUpdate = true,
                updateDownloadProgressPct = 0,
                updateDownloadedBytes = 0L,
                updateTotalBytes = 0L,
                updateStageText = "Connecting to release server (0%)...",
                updateErrorText = null,
                downloadedApkPath = null,
                needsInstallPermission = false
            )
        }

        updateDownloadJob = viewModelScope.launch {
            var lastProgressNotifyMs = 0L
            InAppUpdateManager.updateDownloadProgressNotification(appContext, release, 0, 0L, 0L)
            val result = InAppUpdateManager.downloadApkDirect(
                context = appContext,
                release = release,
                onProgress = { pct, downloaded, total ->
                    _uiState.update { cur ->
                        cur.copy(
                            updateDownloadProgressPct = pct,
                            updateDownloadedBytes = downloaded,
                            updateTotalBytes = if (total > 0L) total else 0L,
                            updateStageText = if (pct >= 100) {
                                "Download complete (100%) — Verifying APK..."
                            } else {
                                "Downloading update inside app ($pct%)..."
                            }
                        )
                    }
                    val nowMs = System.currentTimeMillis()
                    if (pct == 0 || pct >= 100 || (nowMs - lastProgressNotifyMs) >= 450L) {
                        lastProgressNotifyMs = nowMs
                        InAppUpdateManager.updateDownloadProgressNotification(
                            context = appContext,
                            release = release,
                            progressPct = pct,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    }
                }
            )

            result.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgressPct = 100,
                        updateDownloadedBytes = apkFile.length(),
                        updateTotalBytes = apkFile.length(),
                        downloadedApkPath = apkFile.absolutePath,
                        updateStageText = "Download 100% complete — Starting installer...",
                        updateErrorText = null
                    )
                }
                InAppUpdateManager.postDownloadReadyNotification(appContext, release)
                installDownloadedApk()
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) {
                    InAppUpdateManager.clearUpdateNotification(appContext)
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateDownloadProgressPct = 0,
                            updateStageText = "Download cancelled",
                            updateErrorText = null
                        )
                    }
                } else {
                    val msg = err.localizedMessage ?: "Failed to download APK inside app."
                    InAppUpdateManager.postDownloadFailedNotification(appContext, release, msg)
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateStageText = "Download failed",
                            updateErrorText = msg
                        )
                    }
                }
            }
        }
    }

    fun cancelInAppApkDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        InAppUpdateManager.clearUpdateNotification(appContext)
        _uiState.update {
            it.copy(
                isDownloadingUpdate = false,
                updateDownloadProgressPct = 0,
                updateStageText = "Download cancelled",
                updateErrorText = null
            )
        }
    }

    fun installDownloadedApk() {
        val path = _uiState.value.downloadedApkPath ?: return
        val apkFile = File(path)
        if (!apkFile.exists()) {
            _uiState.update {
                it.copy(
                    downloadedApkPath = null,
                    updateDownloadProgressPct = 0,
                    updateStageText = "Cached APK missing — tap Download to retry",
                    updateErrorText = "Cached APK file was cleared. Tap Download & Install again."
                )
            }
            return
        }
        if (!InAppUpdateManager.canInstallPackages(appContext)) {
            _uiState.update {
                it.copy(
                    needsInstallPermission = true,
                    updateStageText = "Allow 'Install unknown apps' permission for CyberGuard to finish updating",
                    updateErrorText = null
                )
            }
            return
        }
        val launched = InAppUpdateManager.launchApkInstaller(appContext, apkFile)
        if (launched) {
            InAppUpdateManager.clearUpdateNotification(appContext)
            _uiState.update {
                it.copy(
                    needsInstallPermission = false,
                    updateStageText = "Installer opened — Tap Install to complete update",
                    updateErrorText = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    updateErrorText = "Could not open Android package installer."
                )
            }
        }
    }

    fun openUnknownInstallSettings() {
        runCatching {
            appContext.startActivity(InAppUpdateManager.buildUnknownSourcesSettingsIntent(appContext))
        }.onFailure {
            _uiState.update {
                it.copy(updateErrorText = "Open Settings -> Apps -> CyberGuard -> Install unknown apps.")
            }
        }
    }

    fun recheckInstallPermissionAndResume() {
        val state = _uiState.value
        if (state.showInAppUpdaterSheet &&
            state.needsInstallPermission &&
            !state.downloadedApkPath.isNullOrBlank() &&
            InAppUpdateManager.canInstallPackages(appContext)
        ) {
            installDownloadedApk()
        }
    }

    fun openModuleDetail(module: AuditModuleItem) {
        _uiState.update { it.copy(selectedModuleForDetail = module) }
    }

    fun dismissModuleDetail() {
        _uiState.update { it.copy(selectedModuleForDetail = null) }
    }

    fun openCleanOptimizeSheet() {
        _uiState.update { it.copy(showCleanOptimizeDialog = true, lastCleanResult = null) }
        viewModelScope.launch {
            refreshJunkInspectionInternal()
        }
    }

    fun dismissCleanOptimizeSheet() {
        _uiState.update { it.copy(showCleanOptimizeDialog = false) }
    }

    fun setUseModernUi(enabled: Boolean) {
        repository.saveUseModernUi(enabled)
        _uiState.update { it.copy(useModernUi = enabled) }
    }

    private suspend fun refreshJunkInspectionInternal() {
        val current = _uiState.value
        val bg = withContext(Dispatchers.IO) {
            scanner.collectLiveBackgroundConsumers(
                mountedFiles = current.mountedFiles,
                currentRamPct = current.ramUsagePct,
                currentCpuPct = current.cpuLoadPct,
                forceRefresh = true
            )
        }
        val summary = scanner.inspectCleanableJunkAndRam(
            activeUpdateApkPath = current.downloadedApkPath,
            mountedFilesCount = current.mountedFiles.size,
            bgSnapshot = bg
        )
        _uiState.update {
            it.copy(
                liveBgSnapshot = bg,
                junkCleanSummary = summary
            )
        }
    }

    fun runCacheAndRamCleanup(alsoClearMountedFiles: Boolean = true) {
        if (_uiState.value.isCleaningJunk) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCleaningJunk = true, cleaningProgressPct = 0) }
            for (p in listOf(25, 50, 75, 90, 100)) {
                delay(150)
                _uiState.update { it.copy(cleaningProgressPct = p) }
            }
            if (alsoClearMountedFiles && _uiState.value.mountedFiles.isNotEmpty() && !_uiState.value.isScanning) {
                _uiState.update { it.copy(mountedFiles = emptyList()) }
                updateModuleState(
                    "file_heuristics",
                    ModuleAuditStatus.CLEAN,
                    "Mounted staging cleared • Ready for scan"
                )
            }
            val result = scanner.executeRealCacheAndJunkCleanup(_uiState.value.downloadedApkPath)
            withContext(Dispatchers.Default) {
                sampleLiveTelemetryOnce(forceHeavyRefresh = true)
            }
            refreshJunkInspectionInternal()
            _uiState.update {
                it.copy(
                    isCleaningJunk = false,
                    cleaningProgressPct = 100,
                    lastCleanResult = result,
                    ramUsagePct = result.ramAfterPct
                )
            }
            printConsole("CLEANUP", result.summaryText, ConsoleLevel.SUCCESS)
        }
    }

    private fun encodeDetectedAppsJson(apps: List<DetectedAppThreat>): String {
        return try {
            val arr = JSONArray()
            apps.forEach { d ->
                arr.put(
                    JSONObject().apply {
                        put("appName", d.appName)
                        put("packageName", d.packageName)
                        put("riskLevel", d.riskLevel)
                        put("category", d.category)
                        put("reason", d.reason)
                        put("installerLabel", d.installerLabel)
                        put("isSystemApp", d.isSystemApp)
                    }
                )
            }
            arr.toString()
        } catch (_: Exception) {
            "[]"
        }
    }

    private fun encodeModuleSnapshotsJson(modules: List<ModuleReportSnapshot>): String {
        return try {
            val arr = JSONArray()
            modules.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("code", m.code)
                        put("title", m.title)
                        put("category", m.category)
                        put("status", m.status)
                        put("summary", m.summary)
                        put("remediationHint", m.remediationHint)
                        val detArr = JSONArray()
                        m.details.forEach { detArr.put(it) }
                        put("details", detArr)
                    }
                )
            }
            arr.toString()
        } catch (_: Exception) {
            "[]"
        }
    }

    companion object {
        fun decodeDetectedAppsJson(raw: String): List<DetectedAppThreat> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            DetectedAppThreat(
                                appName = obj.optString("appName", "Unknown App"),
                                packageName = obj.optString("packageName", ""),
                                riskLevel = obj.optString("riskLevel", "ADVISORY"),
                                category = obj.optString("category", "Security Check"),
                                reason = obj.optString("reason", ""),
                                installerLabel = obj.optString("installerLabel", "Unknown"),
                                isSystemApp = obj.optBoolean("isSystemApp", false)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun decodeModuleSnapshotsJson(raw: String): List<ModuleReportSnapshot> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val detArr = obj.optJSONArray("details")
                        val details = buildList {
                            if (detArr != null) {
                                for (j in 0 until detArr.length()) {
                                    val line = detArr.optString(j)
                                    if (line.isNotBlank()) add(line)
                                }
                            }
                        }
                        add(
                            ModuleReportSnapshot(
                                id = obj.optString("id"),
                                code = obj.optString("code"),
                                title = obj.optString("title"),
                                category = obj.optString("category"),
                                status = obj.optString("status"),
                                summary = obj.optString("summary"),
                                details = details,
                                remediationHint = obj.optString("remediationHint", "")
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val db = CyberGuardDatabase.getInstance(appContext)
            val repo = CyberGuardRepository(appContext, db.scanLogDao(), db.financeDao())
            val scanner = ForensicScanner(appContext)
            return CyberGuardViewModel(appContext, repo, scanner) as T
        }
    }
}
