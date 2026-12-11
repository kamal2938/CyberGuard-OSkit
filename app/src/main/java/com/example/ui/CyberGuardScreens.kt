package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import kotlin.math.roundToInt
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ScanLogEntity
import com.example.domain.ActiveResourceConsumer
import com.example.domain.ChildFeaturePolicy
import com.example.domain.LiveBackgroundAuditSnapshot
import com.example.domain.LiveTelemetryPoint
import com.example.domain.ResourceConsumerKind
import com.example.ui.theme.AmberBadgeBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CleanUiFontFamily
import com.example.ui.theme.CyanBadgeBg
import com.example.ui.theme.CyanLight
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.EmeraldButton
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.RedButtonBg
import com.example.ui.theme.RedButtonBorder
import com.example.ui.theme.SlateDim
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCardBg
import com.example.ui.theme.TerminalCardElevated
import com.example.ui.theme.TerminalConsoleBg
import com.example.ui.theme.TerminalHeaderBg
import com.example.ui.theme.TerminalInputBg
import com.example.ui.theme.TerminalVoid
import com.example.ui.theme.TerminalWindowBg
import com.example.ui.theme.ThreatRed
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ReportViewMode {
    CARDS,
    DATA_TABLE,
    RAW_LOG
}

private enum class BgMonitorFilter {
    ALL,
    APPS,
    FILES
}

@Composable
fun CyberGuardRootScreen(
    viewModel: CyberGuardViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scanLogs by viewModel.scanLogs.collectAsStateWithLifecycle()
    val financeTransactions by viewModel.financeTransactions.collectAsStateWithLifecycle()
    val financeBudgets by viewModel.financeBudgets.collectAsStateWithLifecycle()
    val financeCustomCategories by viewModel.financeCustomCategories.collectAsStateWithLifecycle()
    var pendingFinanceReportText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onNotificationPermissionGranted()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.recheckInstallPermissionAndResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val createLogDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                val combinedText = viewModel.buildCombinedLogFileText(scanLogs)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(combinedText.toByteArray(StandardCharsets.UTF_8))
                    out.flush()
                }
                viewModel.notifyLogDownloaded(uri.lastPathSegment ?: "scan_reports.log")
            } catch (_: Exception) {
                // Handled gracefully
            }
        }
    }

    val createFinanceReportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && pendingFinanceReportText.isNotEmpty()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingFinanceReportText.toByteArray(StandardCharsets.UTF_8))
                    out.flush()
                }
                viewModel.notifyLogDownloaded(uri.lastPathSegment ?: "personal_finance_report.txt")
            } catch (_: Exception) {
                // Handled gracefully
            }
        }
    }

    val effectivePolicy = uiState.effectivePolicy

    if (uiState.useModernUi) {
        ModernCyberGuardRootScreen(
            viewModel = viewModel,
            uiState = uiState,
            scanLogs = scanLogs,
            financeTransactions = financeTransactions,
            financeBudgets = financeBudgets,
            financeCustomCategories = financeCustomCategories,
            onDownloadScanLog = {
                val datePart = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                runCatching {
                    createLogDocLauncher.launch("cyberguard_scan_reports_$datePart.log")
                }.onFailure {
                    Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                }
            },
            onDownloadFinanceReport = { filteredList, month, cat ->
                pendingFinanceReportText = viewModel.buildFinanceReportText(filteredList, month, cat)
                val datePart = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                runCatching {
                    createFinanceReportDocLauncher.launch("smart_finance_report_$datePart.txt")
                }.onFailure {
                    Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = modifier
        )
        return
    }

    val financeOptionRowContent: @Composable () -> Unit = {
        if (effectivePolicy.smartFinanceEnabled) {
            SmartFinanceOptionRowCard(
                onOpenClick = { viewModel.toggleSmartFinanceModal(true) }
            )
        }
        if (effectivePolicy.voiceChangerEnabled) {
            VoiceChangerOptionRowCard(
                onOpenClick = { viewModel.toggleVoiceChangerModal(true) }
            )
        }
        if (!effectivePolicy.telegramBotEnabled && !effectivePolicy.smartFinanceEnabled && !effectivePolicy.voiceChangerEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .testTag("bot_api_upcoming_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(EmeraldBadgeBg)
                        .border(1.dp, PhosphorEmerald.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "UpComing",
                        color = PhosphorEmerald,
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "BOT API — UpComing",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "New automation & extension modules will appear here in an upcoming release.",
                    color = SlateMuted,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        }
    }

    val isFullOverlayOpen = uiState.showParentControlModal ||
        effectivePolicy.isAppPaused ||
        uiState.showSmartFinanceModal ||
        uiState.showVoiceChangerModal

    val homeWorkspace = uiState.firstEnabledWorkspaceOrNull() ?: LinuxWorkspace.WORKSTATION

    BackHandler(
        enabled = uiState.showCleanOptimizeDialog || uiState.selectedModuleForDetail != null || uiState.showInAppUpdaterSheet || uiState.showParentPinDialog || uiState.showParentDeployPopup || uiState.showParentControlModal || uiState.showMetricDetailWindow || uiState.showSmartFinanceModal || uiState.showVoiceChangerModal || uiState.showLiveHealthModal || uiState.showSuccessPopup || uiState.isBotSetupExpanded || uiState.activeWorkspace != homeWorkspace
    ) {
        when {
            uiState.showCleanOptimizeDialog -> viewModel.dismissCleanOptimizeSheet()
            uiState.selectedModuleForDetail != null -> viewModel.dismissModuleDetail()
            uiState.showInAppUpdaterSheet -> viewModel.dismissInAppUpdater()
            uiState.showParentPinDialog -> viewModel.dismissParentPinDialog()
            uiState.showParentDeployPopup -> viewModel.dismissParentDeployPopup()
            uiState.showParentControlModal -> viewModel.closeParentControlModal()
            uiState.showMetricDetailWindow -> viewModel.closeMetricDetailWindow()
            uiState.showSmartFinanceModal -> viewModel.toggleSmartFinanceModal(false)
            uiState.showVoiceChangerModal -> viewModel.toggleVoiceChangerModal(false)
            uiState.showLiveHealthModal -> viewModel.toggleLiveHealthModal(false)
            uiState.showSuccessPopup -> viewModel.openDashboard()
            uiState.isBotSetupExpanded -> {
                if (uiState.isBotConfigured) {
                    viewModel.selectWorkspace(homeWorkspace)
                } else {
                    viewModel.closeBotSetupForm()
                }
            }
            else -> viewModel.selectWorkspace(homeWorkspace)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = TerminalVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isFullOverlayOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalHeaderBg)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    LinuxSystemPolybar(
                        uiState = uiState,
                        isHealthOpen = uiState.showLiveHealthModal,
                        showBotBadge = effectivePolicy.botApiEnabled && effectivePolicy.telegramBotEnabled,
                        onHealthMonitorClick = {
                            viewModel.toggleLiveHealthModal(!uiState.showLiveHealthModal)
                        },
                        onSwitchToModern = {
                            viewModel.setUseModernUi(true)
                        },
                        onBotBadgeClick = {
                            viewModel.openBotSetupForm()
                        },
                        onSecretParentGesture = {
                            viewModel.triggerSecretParentGesture()
                        }
                    )

                    LinuxResourceTelemetryStrip(
                        uiState = uiState,
                        onSelectMetric = viewModel::openLiveHealthWithMetric,
                        onStripClick = { viewModel.openLiveHealthWithMetric(HealthMetricFocus.ALL) }
                    )
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(TerminalBorder)
                    )
                }
            }
        },
        bottomBar = {
            if (!isFullOverlayOpen) {
                LinuxWorkspaceDock(
                    activeWorkspace = uiState.activeWorkspace,
                    policy = effectivePolicy,
                    isHealthModalOpen = uiState.showLiveHealthModal,
                    logsCount = scanLogs.size,
                    isBotConfigured = uiState.isBotConfigured,
                    onSelectWorkspace = { workspace ->
                        viewModel.toggleLiveHealthModal(false)
                        viewModel.selectWorkspace(workspace)
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(TerminalVoid, TerminalWindowBg, TerminalVoid)
                    )
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.showParentControlModal) {
                ParentControlFullScreen(
                    currentDeviceId = uiState.deviceId,
                    controlServerUrl = uiState.controlServerUrl,
                    devices = uiState.controlledDevices,
                    appReleaseConfig = uiState.appReleaseConfig,
                    serverScriptVersion = uiState.serverScriptVersion,
                    showDeployPopup = uiState.showParentDeployPopup,
                    isLoading = uiState.isParentFetching,
                    statusMessage = uiState.parentPanelMessage,
                    isErrorMessage = uiState.isParentPanelError,
                    lastSyncTime = uiState.lastControlSyncTime,
                    isScriptCopied = uiState.isControlScriptCopied,
                    onRefreshDevices = viewModel::refreshParentDashboard,
                    onOpenDeployPopup = viewModel::openParentDeployPopup,
                    onDismissDeployPopup = viewModel::dismissParentDeployPopup,
                    onSaveDevicePolicy = viewModel::updateControlledDevice,
                    onDeleteDevice = viewModel::deleteControlledDevice,
                    onPublishAppRelease = viewModel::publishAppRelease,
                    onChangeParentPin = viewModel::changeParentPin,
                    onUpdateControlUrl = viewModel::updateControlServerUrlFromPanel,
                    onCopyUpdatedScript = viewModel::copyUnifiedAppsScriptForControl,
                    onLockSession = viewModel::lockParentSession,
                    onSwitchToChildMode = viewModel::switchThisPhoneToChildMode,
                    onExitClick = viewModel::closeParentControlModal,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                )
            } else if (effectivePolicy.isAppPaused) {
                ChildAppPausedScreen(
                    deviceId = uiState.deviceId,
                    onRefreshStatus = viewModel::refreshChildPolicyNow,
                    onSecretAdminTap = viewModel::triggerSecretParentGesture,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (uiState.showSmartFinanceModal && effectivePolicy.smartFinanceEnabled) {
                SmartPersonalFinanceFullScreen(
                    transactions = financeTransactions,
                    budgets = financeBudgets,
                    customCategories = financeCustomCategories,
                    googleSheetUrl = uiState.googleSheetUrl,
                    isGoogleSheetConnected = uiState.isGoogleSheetConnected,
                    isGoogleSheetSyncing = uiState.isGoogleSheetSyncing,
                    googleSheetSyncMessage = uiState.googleSheetSyncMessage,
                    isGoogleSheetSyncSuccess = uiState.isGoogleSheetSyncSuccess,
                    lastGoogleSheetSyncTime = uiState.lastGoogleSheetSyncTime,
                    isAppsScriptCopied = uiState.isAppsScriptCopied,
                    onSaveGoogleSheetUrl = viewModel::saveGoogleSheetDatabaseUrl,
                    onPushAllToGoogleSheet = viewModel::syncAllFinanceToGoogleSheet,
                    onPullFromGoogleSheet = viewModel::pullFinanceFromGoogleSheet,
                    onCopyAppsScript = viewModel::copyGoogleAppsScriptToClipboard,
                    onSaveTransaction = viewModel::saveFinanceTransaction,
                    onDeleteTransaction = viewModel::deleteFinanceTransaction,
                    onSaveBudget = viewModel::saveCategoryBudget,
                    onAddCustomCategory = viewModel::addCustomFinanceCategory,
                    onDownloadReport = { filteredList, month, cat ->
                        pendingFinanceReportText = viewModel.buildFinanceReportText(filteredList, month, cat)
                        val datePart = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        runCatching {
                            createFinanceReportDocLauncher.launch("smart_finance_report_$datePart.txt")
                        }.onFailure {
                            Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onShareReport = { filteredList, month, cat ->
                        val reportText = viewModel.buildFinanceReportText(filteredList, month, cat)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Smart Personal Finance Report")
                            putExtra(Intent.EXTRA_TEXT, reportText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Share Personal Finance Report"))
                        }.onFailure {
                            Toast.makeText(context, "No share app available", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onExitClick = { viewModel.toggleSmartFinanceModal(false) },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                )
            } else if (uiState.showVoiceChangerModal && effectivePolicy.voiceChangerEnabled) {
                VoiceChangerFullScreen(
                    onExitClick = { viewModel.toggleVoiceChangerModal(false) },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                )
            } else if (uiState.showMetricDetailWindow && uiState.selectedHealthMetric != HealthMetricFocus.ALL) {
                // Dedicated New Window when user clicks RAM, CPU, BATTERY, or DISK
                HardwareMetricDetailWindowScreen(
                    uiState = uiState,
                    onSelectMetric = viewModel::selectHealthMetric,
                    onCloseWindow = viewModel::closeMetricDetailWindow,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                )
            } else if (uiState.showLiveHealthModal) {
                // Full-screen integrated Phone Health Monitor & Data Table view (no cramped popup clipping)
                LiveHealthMonitorFullScreen(
                    uiState = uiState,
                    scanLogs = scanLogs,
                    onSelectMetric = viewModel::selectHealthMetric,
                    onRunFullScan = viewModel::runFullTerminalScan,
                    onOpenCleanOptimize = viewModel::openCleanOptimizeSheet,
                    onDismiss = { viewModel.toggleLiveHealthModal(false) },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                )
            } else if (uiState.firstEnabledWorkspaceOrNull() == null) {
                ChildAppPausedScreen(
                    deviceId = uiState.deviceId,
                    onRefreshStatus = viewModel::refreshChildPolicyNow,
                    onSecretAdminTap = viewModel::triggerSecretParentGesture,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                when (uiState.activeWorkspace) {
                    LinuxWorkspace.WORKSTATION -> {
                        WorkstationTilingPane(
                            uiState = uiState,
                            logsCount = scanLogs.size,
                            onRunScan = viewModel::runFullTerminalScan,
                            onCopyIp = viewModel::copyPublicIpToClipboard,
                            onOpenLiveHealth = { viewModel.openLiveHealthWithMetric(HealthMetricFocus.ALL) },
                            onOpenCleanOptimize = viewModel::openCleanOptimizeSheet,
                            onOpenModules = { viewModel.selectWorkspace(LinuxWorkspace.MODULES) },
                            onOpenReports = { viewModel.selectWorkspace(LinuxWorkspace.REPORTS) },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 920.dp)
                        )
                    }

                    LinuxWorkspace.MODULES -> {
                        ModulesMatrixPane(
                            modules = uiState.auditModules,
                            isScanning = uiState.isScanning,
                            scanProgressPct = uiState.scanProgressPct,
                            scanProgressText = uiState.scanProgressText,
                            onRunScan = viewModel::runFullTerminalScan,
                            onScanSingleModule = viewModel::scanSingleModule,
                            onInspectModule = viewModel::openModuleDetail,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 920.dp)
                        )
                    }

                    LinuxWorkspace.REPORTS -> {
                        ForensicReportsPane(
                            scanLogs = scanLogs,
                            combinedLogText = viewModel.buildCombinedLogFileText(scanLogs),
                            onDownloadLogClick = {
                                val datePart = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                runCatching {
                                    createLogDocLauncher.launch("cyberguard_scan_reports_$datePart.log")
                                }.onFailure {
                                    Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onShareLogClick = {
                                val combinedText = viewModel.buildCombinedLogFileText(scanLogs)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "CyberGuard Forensic & Health Report")
                                    putExtra(Intent.EXTRA_TEXT, combinedText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Scan Report"))
                                }.onFailure {
                                    Toast.makeText(context, "No share app available", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onClearLogsClick = viewModel::clearLogFile,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 920.dp)
                        )
                    }

                    LinuxWorkspace.BOT_CONFIG -> {
                        BotDaemonConfigPane(
                            botToken = uiState.inputBotToken,
                            chatId = uiState.inputChatId,
                            isBotConfigured = uiState.isBotConfigured,
                            isSetupExpanded = uiState.isBotSetupExpanded,
                            showError = uiState.showAuthError,
                            errorMessage = uiState.authErrorMessage,
                            botTestStatusMessage = uiState.botTestStatusMessage,
                            isBotTestSuccess = uiState.isBotTestSuccess,
                            isTestingBot = uiState.isTestingBot,
                            botStatusText = uiState.botStatusText,
                            isBotOnline = uiState.botBadgeState == BotBadgeState.ONLINE,
                            showTelegramBotSection = effectivePolicy.telegramBotEnabled,
                            onOpenSetupClick = viewModel::openBotSetupForm,
                            onBotTokenChange = viewModel::updateBotToken,
                            onChatIdChange = viewModel::updateChatId,
                            onSubmit = viewModel::submitAuthConfig,
                            onTestBotClick = viewModel::testTelegramConnection,
                            onGoToWorkstation = {
                                viewModel.selectWorkspace(
                                    uiState.firstEnabledWorkspaceOrNull() ?: LinuxWorkspace.WORKSTATION
                                )
                            },
                            financeSectionContent = financeOptionRowContent,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 640.dp)
                        )
                    }
                }
            }
        }

        if (uiState.showSuccessPopup) {
            RegistrationSuccessDialog(
                onLaunchDashboard = viewModel::openDashboard
            )
        }

        if (uiState.showParentPinDialog) {
            ParentPinAuthDialog(
                initialServerUrl = uiState.controlServerUrl,
                isServerPinConfigured = uiState.isServerPinConfigured,
                isLoading = uiState.pinDialogLoading,
                errorMessage = uiState.pinDialogError,
                successMessage = uiState.pinDialogSuccess,
                isScriptCopied = uiState.isControlScriptCopied,
                onCheckServerUrl = viewModel::probeControlServerMeta,
                onCopyUpdatedScript = viewModel::copyUnifiedAppsScriptForControl,
                onSetupNewPin = viewModel::setupNewParentPinAndUnlock,
                onVerifyPin = viewModel::verifyParentPinAndUnlock,
                onDismiss = viewModel::dismissParentPinDialog
            )
        }

        if (uiState.showInAppUpdaterSheet) {
            InAppUpdaterDialog(
                release = uiState.appReleaseConfig,
                isDownloading = uiState.isDownloadingUpdate,
                progressPct = uiState.updateDownloadProgressPct,
                downloadedBytes = uiState.updateDownloadedBytes,
                totalBytes = uiState.updateTotalBytes,
                stageText = uiState.updateStageText,
                errorText = uiState.updateErrorText,
                hasDownloadedApk = !uiState.downloadedApkPath.isNullOrBlank(),
                needsInstallPermission = uiState.needsInstallPermission,
                onStartDownload = viewModel::startInAppApkDownload,
                onCancelDownload = viewModel::cancelInAppApkDownload,
                onInstallNow = viewModel::installDownloadedApk,
                onOpenInstallPermissionSettings = viewModel::openUnknownInstallSettings,
                onDismiss = viewModel::dismissInAppUpdater
            )
        }

        uiState.selectedModuleForDetail?.let { activeModule ->
            ModuleDetailInspectionDialog(
                module = activeModule,
                detectedApps = uiState.latestDetectedApps,
                fileHits = uiState.latestFileHits,
                onRescanModule = viewModel::scanSingleModule,
                onOpenCleanOptimize = viewModel::openCleanOptimizeSheet,
                onDismiss = viewModel::dismissModuleDetail
            )
        }

        if (uiState.showCleanOptimizeDialog) {
            CleanOptimizeBottomDialog(
                ramUsagePct = uiState.ramUsagePct,
                diskUsagePct = uiState.diskUsagePct,
                hardwareDetails = uiState.liveHardwareDetails,
                junkSummary = uiState.junkCleanSummary,
                isCleaning = uiState.isCleaningJunk,
                cleaningProgressPct = uiState.cleaningProgressPct,
                lastCleanResult = uiState.lastCleanResult,
                onRunCleanup = { viewModel.runCacheAndRamCleanup(alsoClearMountedFiles = true) },
                onDismiss = viewModel::dismissCleanOptimizeSheet
            )
        }
    }
}

@Composable
private fun LinuxSystemPolybar(
    uiState: CyberGuardUiState,
    isHealthOpen: Boolean,
    showBotBadge: Boolean,
    onHealthMonitorClick: () -> Unit,
    onSwitchToModern: () -> Unit,
    onBotBadgeClick: () -> Unit,
    onSecretParentGesture: () -> Unit
) {
    var brandTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapMs > 3000L) {
                        brandTapCount = 1
                    } else {
                        brandTapCount++
                    }
                    lastTapMs = now
                    if (brandTapCount >= 5) {
                        brandTapCount = 0
                        onSecretParentGesture()
                    }
                }
                .testTag("cyberguard_header_brand"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(EmeraldBadgeBg)
                    .border(1.dp, PhosphorEmerald.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = PhosphorEmerald,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CYBERGUARD OS",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uiState.kernelBanner,
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (uiState.isParentDevice) {
                Surface(
                    onClick = onSecretParentGesture,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("top_parent_badge_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = CyanBadgeBg,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Parent Hub",
                            tint = CyberCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Compact 1-tap switch back to Modern View
            Surface(
                onClick = onSwitchToModern,
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .testTag("header_switch_ui_button"),
                shape = RoundedCornerShape(8.dp),
                color = EmeraldBadgeBg,
                border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = "Modern View",
                        tint = PhosphorEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Modern",
                        color = PhosphorEmerald,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            // Real-time Phone Health Graph & Data Table trigger button
            Surface(
                onClick = onHealthMonitorClick,
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .testTag("live_health_monitor_button"),
                shape = RoundedCornerShape(8.dp),
                color = if (isHealthOpen) PhosphorEmerald else CyanBadgeBg,
                border = BorderStroke(
                    1.dp,
                    if (isHealthOpen) PhosphorEmerald else CyberCyan.copy(alpha = 0.65f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Phone Health Monitor",
                        tint = if (isHealthOpen) Color.Black else CyberCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Health",
                        color = if (isHealthOpen) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            if (showBotBadge) {
                val (badgeBg, badgeBorder, badgeText) = when (uiState.botBadgeState) {
                    BotBadgeState.ONLINE -> Triple(EmeraldBadgeBg, PhosphorEmerald.copy(alpha = 0.6f), PhosphorEmerald)
                    BotBadgeState.CHECKING -> Triple(CyanBadgeBg, CyberCyan.copy(alpha = 0.6f), CyberCyan)
                    BotBadgeState.AUTH_WARNING -> Triple(AmberBadgeBg, AmberWarning.copy(alpha = 0.6f), AmberWarning)
                }

                Surface(
                    onClick = onBotBadgeClick,
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("config_api_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(badgeText)
                        )
                        Text(
                            text = if (uiState.isParentDevice && !uiState.isBotConfigured) "BOT" else uiState.botStatusText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.isBotConfigured) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Modify Telegram Bot",
                                tint = badgeText,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinuxResourceTelemetryStrip(
    uiState: CyberGuardUiState,
    onSelectMetric: (HealthMetricFocus) -> Unit,
    onStripClick: () -> Unit
) {
    val tempColor = when {
        uiState.batteryTempC >= 41.5f -> ThreatRed
        uiState.batteryTempC >= 38.0f -> AmberWarning
        else -> PhosphorEmerald
    }
    val diskColor = when {
        uiState.diskUsagePct >= 90 -> ThreatRed
        uiState.diskUsagePct >= 80 -> AmberWarning
        else -> CyanLight
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0F1D))
            .clickable(onClick = onStripClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("top_resource_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ResourceMeterPill(
            label = "RAM",
            valueText = "${uiState.ramUsagePct}%",
            fraction = uiState.ramUsagePct / 100f,
            barColor = if (uiState.ramUsagePct >= 85) ThreatRed else CyberCyan,
            onClick = { onSelectMetric(HealthMetricFocus.RAM) },
            modifier = Modifier
                .weight(1f)
                .testTag("top_strip_ram")
        )
        ResourceMeterPill(
            label = "CPU",
            valueText = "${uiState.cpuLoadPct}%",
            fraction = uiState.cpuLoadPct / 100f,
            barColor = PhosphorEmerald,
            onClick = { onSelectMetric(HealthMetricFocus.CPU) },
            modifier = Modifier
                .weight(1f)
                .testTag("top_strip_cpu")
        )
        ResourceMeterPill(
            label = "TEMP",
            valueText = uiState.batteryTempText,
            fraction = ((uiState.batteryTempC - 20f) / 30f).coerceIn(0.1f, 1f),
            barColor = tempColor,
            onClick = { onSelectMetric(HealthMetricFocus.BATTERY) },
            modifier = Modifier
                .weight(1f)
                .testTag("top_strip_temp")
        )
        ResourceMeterPill(
            label = "DISK",
            valueText = "${uiState.diskUsagePct}%",
            fraction = uiState.diskUsagePct / 100f,
            barColor = diskColor,
            onClick = { onSelectMetric(HealthMetricFocus.DISK) },
            modifier = Modifier
                .weight(1f)
                .testTag("top_strip_disk")
        )
    }
}

@Composable
private fun ResourceMeterPill(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TerminalCardBg)
            .border(1.dp, TerminalBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = SlateMuted,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = valueText,
                color = Color.White,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF1E293B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.08f, 1f))
                    .fillMaxHeight()
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun WorkstationTilingPane(
    uiState: CyberGuardUiState,
    logsCount: Int,
    onRunScan: () -> Unit,
    onCopyIp: () -> Unit,
    onOpenLiveHealth: () -> Unit,
    onOpenCleanOptimize: () -> Unit,
    onOpenModules: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (uiState.scanProgressPct.coerceIn(0, 100)) / 100f,
        label = "scan_progress"
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Tiling Row: Cyber Radar Ring + 2x2 Telemetry Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CyberRadarTile(
                isScanning = uiState.isScanning,
                progressPct = uiState.scanProgressPct,
                statusLabel = uiState.statOverall,
                isThreat = uiState.isStatOverallThreat,
                modifier = Modifier
                    .width(118.dp)
                    .height(122.dp)
                    .testTag("stat_overall_card")
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinuxMetricTile(
                        title = if (uiState.isIpCopied) "IP COPIED ✓" else "PUBLIC IP",
                        value = uiState.statIp,
                        accentColor = if (uiState.isIpCopied) PhosphorEmerald else CyberCyan,
                        onClick = onCopyIp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_ip_card")
                    )
                    val isPortOpen = uiState.statPorts.contains("OPEN")
                    LinuxMetricTile(
                        title = "LOCAL PORTS",
                        value = uiState.statPorts,
                        accentColor = if (isPortOpen) ThreatRed else PhosphorEmerald,
                        onClick = onOpenModules,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_ports_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val passedModulesCount = uiState.auditModules.count {
                        it.status == ModuleAuditStatus.CLEAN || it.status == ModuleAuditStatus.WARNING
                    }
                    val criticalModulesCount = uiState.auditModules.count {
                        it.status == ModuleAuditStatus.CRITICAL
                    }
                    val totalModulesCount = uiState.auditModules.size
                    LinuxMetricTile(
                        title = "MODULES",
                        value = "$passedModulesCount / $totalModulesCount OK",
                        accentColor = if (criticalModulesCount > 0) ThreatRed else EmeraldLight,
                        onClick = onOpenModules,
                        modifier = Modifier.weight(1f)
                    )
                    LinuxMetricTile(
                        title = "SAVED LOGS",
                        value = "$logsCount Reports",
                        accentColor = AmberWarning,
                        onClick = onOpenReports,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_logs_card")
                    )
                }
            }
        }

        // Middle Tile: Command Execution Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalCardBg)
                .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRunScan,
                enabled = !uiState.isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("run_scan_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhosphorEmerald,
                    contentColor = Color.Black,
                    disabledContainerColor = EmeraldButton.copy(alpha = 0.45f),
                    disabledContentColor = Color.Black
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (uiState.isScanning) {
                        stringResource(R.string.term_btn_executing_scan)
                    } else {
                        stringResource(R.string.term_btn_run_scan)
                    },
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.scanProgressText,
                        color = SlateText,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${uiState.scanProgressPct}%",
                        color = PhosphorEmerald,
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = PhosphorEmerald,
                    trackColor = Color(0xFF090D18)
                )
            }
        }

        // Compact 12-Module Security & Clean/RAM Optimizer Summary Card
        SecuritySummaryBannerCard(
            uiState = uiState,
            onOpenReports = onOpenReports,
            onOpenCleanOptimize = onOpenCleanOptimize
        )

        // Compact 2-Line Hang & Phone Health Banner (keeps Live Console 100% visible below!)
        if (uiState.hangDiagnosisCard.isVisible) {
            CompactHangSummaryBanner(
                card = uiState.hangDiagnosisCard,
                onClick = onOpenLiveHealth
            )
        }

        // Bottom Expandable Tile: Warp-Style Block Terminal Stream (Always visible!)
        WarpTerminalStreamPane(
            lines = uiState.consoleLines,
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
        )
    }
}

@Composable
private fun CompactHangSummaryBanner(
    card: HangDiagnosisCardState,
    onClick: () -> Unit
) {
    val accentColor = when {
        card.healthScore < 65 -> ThreatRed
        card.hasHangIssues -> AmberWarning
        else -> PhosphorEmerald
    }
    val primaryReason = card.rootCauses.firstOrNull() ?: "System running smoothly"

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hang_diagnosis_card"),
        shape = RoundedCornerShape(10.dp),
        color = TerminalCardBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MonitorHeart,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Phone Health: ${card.healthScore}% (${card.healthGrade}) • ${card.batteryVoltageMv}mV",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = primaryReason,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(CyanBadgeBg)
                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Diagnosis →",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HangRootCauseAlertCard(
    card: HangDiagnosisCardState
) {
    val accentColor = when {
        card.healthScore < 65 -> ThreatRed
        card.hasHangIssues -> AmberWarning
        else -> PhosphorEmerald
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.MonitorHeart,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hang Diagnosis & Phone Health Fix",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Score: ${card.healthScore}% (${card.healthGrade}) • Hang Risk: ${card.hangRiskLevel}",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Fit-to-screen 2x2 Telemetry Grid (Never cuts off Uptime or Sensors!)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HealthTelemetryChip(
                    label = "Battery Voltage",
                    value = "${card.batteryVoltageMv}mV (${card.batteryTempC})",
                    modifier = Modifier.weight(1f)
                )
                HealthTelemetryChip(
                    label = "Flash Storage",
                    value = "${card.diskUsagePct}% Used",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HealthTelemetryChip(
                    label = "System Uptime",
                    value = card.uptimeFormatted,
                    modifier = Modifier.weight(1f)
                )
                HealthTelemetryChip(
                    label = "HW Sensors",
                    value = "${card.activeSensorsCount} Active",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Root Causes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0B111E))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (card.hasHangIssues) "Detected Hang & System Causes:" else "Phone Stability Diagnosis:",
                color = if (card.hasHangIssues) AmberWarning else PhosphorEmerald,
                fontSize = 12.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold
            )
            card.rootCauses.forEach { cause ->
                Text(
                    text = "• $cause",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    lineHeight = 17.sp
                )
            }
        }

        // Actionable Fixes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(EmeraldBadgeBg.copy(alpha = 0.45f))
                .border(1.dp, PhosphorEmerald.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Recommended Actionable Fix:",
                color = PhosphorEmerald,
                fontSize = 12.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold
            )
            card.actionableFixes.forEach { fix ->
                Text(
                    text = "✓ $fix",
                    color = SlateText,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun HealthTelemetryChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TerminalCardElevated)
            .border(1.dp, TerminalBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = SlateMuted,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun CyberRadarTile(
    isScanning: Boolean,
    progressPct: Int,
    statusLabel: String,
    isThreat: Boolean,
    modifier: Modifier = Modifier
) {
    val sweepAngle = if (isScanning) {
        val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sweep_angle"
        )
        animated
    } else {
        -90f
    }

    val ringColor = when {
        isThreat -> ThreatRed
        isScanning -> CyberCyan
        else -> PhosphorEmerald
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, ringColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.size(78.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 6.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = Color(0xFF1E293B),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidth)
                )

                drawCircle(
                    color = ringColor.copy(alpha = 0.15f),
                    radius = radius * 0.6f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                val sweep = if (isScanning) 110f else 360f
                drawArc(
                    color = ringColor,
                    startAngle = sweepAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Text(
                text = if (isScanning) "$progressPct%" else "EDR",
                color = Color.White,
                fontSize = 15.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Text(
            text = statusLabel,
            color = ringColor,
            fontSize = 12.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LinuxMetricTile(
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tileModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalCardBg)
            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    } else {
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalCardBg)
            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    }

    Column(
        modifier = tileModifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = title,
                color = SlateMuted,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Text(
            text = value,
            color = Color.White,
            fontSize = 14.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun WarpTerminalStreamPane(
    lines: List<ConsoleEntry>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalConsoleBg)
            .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
            .testTag("live_console_box")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalHeaderBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Terminal,
                    contentDescription = null,
                    tint = PhosphorEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "LIVE FORENSIC & HEALTH STREAM",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${lines.size} events",
                color = SlateMuted,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(TerminalBorder)
        )

        SelectionContainer(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(lines, key = { it.id }) { line ->
                    val accentColor = when (line.level) {
                        ConsoleLevel.MUTED -> SlateMuted
                        ConsoleLevel.INFO -> CyberCyan
                        ConsoleLevel.SUCCESS -> PhosphorEmerald
                        ConsoleLevel.WARNING -> AmberWarning
                        ConsoleLevel.CRITICAL -> ThreatRed
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0D1424))
                            .border(1.dp, accentColor.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = line.tag,
                                color = accentColor,
                                fontSize = 10.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Text(
                            text = line.message,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen, zero-clipping Linux btop-inspired Phone Health Monitor & Data Table view.
 */
@Composable
internal fun LiveHealthMonitorFullScreen(
    uiState: CyberGuardUiState,
    scanLogs: List<ScanLogEntity>,
    onSelectMetric: (HealthMetricFocus) -> Unit,
    onRunFullScan: () -> Unit,
    onOpenCleanOptimize: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFullSpreadsheet by rememberSaveable { mutableStateOf(false) }
    val hw = uiState.liveHardwareDetails

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("live_health_modal"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Top Header Card (with weight(1f) so title never overlaps the Close button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalCardBg)
                .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyanBadgeBg)
                        .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MonitorHeart,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phone Health & Live Telemetry",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap RAM, CPU, BATTERY, or DISK for live graph & full details",
                        color = CyanLight,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TerminalCardElevated)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                    .testTag("close_health_modal_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close Health Monitor",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Optional Live Scan Progress Banner when Scan is triggered from Health Monitor
        if (uiState.isScanning) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1426))
                    .border(1.dp, PhosphorEmerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.scanProgressText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${uiState.scanProgressPct}%",
                        color = PhosphorEmerald,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF1E293B))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((uiState.scanProgressPct / 100f).coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .background(PhosphorEmerald)
                    )
                }
            }
        }

        // 2. 4-Card Interactive Live Hardware Sensor Gauges (Tap any card to open its dedicated New Window)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiveSensorStatBox(
                title = "RAM",
                value = "${uiState.ramUsagePct}%",
                fraction = uiState.ramUsagePct / 100f,
                color = CyberCyan,
                selected = false,
                onClick = { onSelectMetric(HealthMetricFocus.RAM) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("health_card_ram")
            )
            LiveSensorStatBox(
                title = "CPU",
                value = "${uiState.cpuLoadPct}%",
                fraction = uiState.cpuLoadPct / 100f,
                color = PhosphorEmerald,
                selected = false,
                onClick = { onSelectMetric(HealthMetricFocus.CPU) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("health_card_cpu")
            )
            LiveSensorStatBox(
                title = "BATTERY",
                value = "${uiState.batteryPct}%",
                fraction = uiState.batteryPct / 100f,
                color = if (uiState.batteryTempC >= 40f) ThreatRed else AmberWarning,
                selected = false,
                onClick = { onSelectMetric(HealthMetricFocus.BATTERY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("health_card_battery")
            )
            LiveSensorStatBox(
                title = "DISK",
                value = "${uiState.diskUsagePct}%",
                fraction = uiState.diskUsagePct / 100f,
                color = CyanLight,
                selected = false,
                onClick = { onSelectMetric(HealthMetricFocus.DISK) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("health_card_disk")
            )
        }

        // 3. Overview Multi-Sensor Telemetry Graph Card
        RealTimeTelemetryGraphCard(
            uiState = uiState,
            points = uiState.liveTelemetryHistory,
            onSelectMetric = onSelectMetric
        )

        // 5. Real-Time Background Apps & Active Files CPU/RAM Consumer Detector
        RealTimeBgAppsAndFilesCard(
            snapshot = uiState.liveBgSnapshot
        )

        // Quick Cache & RAM Cleanup Action Card inside Health Monitor
        Surface(
            onClick = onOpenCleanOptimize,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("health_modal_clean_ram_button"),
            shape = RoundedCornerShape(10.dp),
            color = EmeraldBadgeBg,
            border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        tint = PhosphorEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Clean Cache Junk & Boost RAM",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Clear ${formatBytesReadable(uiState.junkCleanSummary.totalCleanableBytes)} cache/temp & Force Stop heavy background apps",
                            color = EmeraldLight,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "Optimize →",
                    color = PhosphorEmerald,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // 6. Full Hang Root-Cause Diagnosis & Actionable Fix Card
        if (uiState.hangDiagnosisCard.isVisible) {
            HangRootCauseAlertCard(
                card = uiState.hangDiagnosisCard
            )
        }

        // 4. Saved Phone Health Data Table Header + Single-Line Scan Action Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalCardBg)
                .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TableChart,
                        contentDescription = null,
                        tint = CyanLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saved Health Table (${scanLogs.size})",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Stored permanently on phone SQLite DB",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onRunFullScan,
                    enabled = !uiState.isScanning,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhosphorEmerald,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (uiState.isScanning) "${uiState.scanProgressPct}%" else "Scan & Save",
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            // Table Layout Mode Selector: Fit-to-Screen Table vs Full 11-Column Spreadsheet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportModePill(
                    label = "Fit-to-Screen Table",
                    selected = !showFullSpreadsheet,
                    onClick = { showFullSpreadsheet = false },
                    modifier = Modifier.weight(1f)
                )
                ReportModePill(
                    label = "Full 11-Col Spreadsheet",
                    selected = showFullSpreadsheet,
                    onClick = { showFullSpreadsheet = true },
                    modifier = Modifier.weight(1f)
                )
            }

            if (showFullSpreadsheet) {
                SavedHealthDataTable(
                    scanLogs = scanLogs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp)
                )
            } else {
                ResponsiveHealthDataTable(
                    scanLogs = scanLogs
                )
            }
        }
    }
}

/**
 * Fit-to-screen Phone Health Table that never requires awkward horizontal scrolling just to see key numbers,
 * while also displaying the Hang Diagnosis and Actionable Fix right below each row.
 */
@Composable
private fun ResponsiveHealthDataTable(
    scanLogs: List<ScanLogEntity>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalConsoleBg)
            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
    ) {
        // Fit-to-screen 5-column header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalHeaderBg)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SCAN / TIME",
                color = CyanLight,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1.45f),
                maxLines = 1
            )
            Text(
                text = "HEALTH",
                color = CyanLight,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = "RAM",
                color = CyanLight,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(0.75f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = "DISK",
                color = CyanLight,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(0.75f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = "TEMP / mV",
                color = CyanLight,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1.1f),
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(TerminalBorder)
        )

        if (scanLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No health records saved yet. Tap 'Scan & Save' above to record real-time phone health & hang diagnostics.",
                    color = SlateMuted,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                scanLogs.forEach { row ->
                    val healthColor = when {
                        row.healthScore >= 85 -> PhosphorEmerald
                        row.healthScore >= 65 -> AmberWarning
                        else -> ThreatRed
                    }
                    val shortTime = row.timestamp.substringAfter(" ").ifEmpty { row.timestamp }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, TerminalBorder.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.45f)) {
                                Text(
                                    text = row.scanId,
                                    color = CyberCyan,
                                    fontSize = 12.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = shortTime,
                                    color = SlateMuted,
                                    fontSize = 10.sp,
                                    fontFamily = CleanUiFontFamily,
                                    maxLines = 1
                                )
                            }

                            Box(
                                modifier = Modifier.weight(0.85f),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(healthColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${row.healthScore}%",
                                        color = healthColor,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            Text(
                                text = "${row.ramUsagePct}%",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.75f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )

                            Text(
                                text = "${row.storageUsagePct}%",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.75f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )

                            Column(
                                modifier = Modifier.weight(1.1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = row.batteryTempC,
                                    color = AmberWarning,
                                    fontSize = 11.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${row.batteryVoltageMv}mV • ${row.uptimeHours}",
                                    color = SlateMuted,
                                    fontSize = 10.sp,
                                    fontFamily = CleanUiFontFamily,
                                    maxLines = 1
                                )
                            }
                        }

                        // Compact Hang Diagnosis & Fix sub-row inside the table entry
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0B1220))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "🐢 ${row.hangDiagnosis}",
                                    color = SlateText,
                                    fontSize = 11.sp,
                                    fontFamily = CleanUiFontFamily,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "🔧 Fix: ${row.actionableFix}",
                                    color = PhosphorEmerald,
                                    fontSize = 11.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSensorStatBox(
    title: String,
    value: String,
    fraction: Float,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) color.copy(alpha = 0.16f) else TerminalCardBg
    val borderColor = if (selected) color else color.copy(alpha = 0.4f)
    val borderWidth = if (selected) 1.5.dp else 1.dp

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (selected) "● $title" else title,
            color = if (selected) color else SlateMuted,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 14.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF1E293B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.08f, 1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

@Composable
private fun RealTimeTelemetryGraphCard(
    uiState: CyberGuardUiState,
    points: List<LiveTelemetryPoint>,
    onSelectMetric: (HealthMetricFocus) -> Unit
) {
    val focus = uiState.selectedHealthMetric
    val graphTitle = when (focus) {
        HealthMetricFocus.ALL -> "LIVE TELEMETRY GRAPH"
        HealthMetricFocus.RAM -> "RAM LIVE GRAPH (${uiState.ramUsagePct}%)"
        HealthMetricFocus.CPU -> "CPU LIVE GRAPH (${uiState.cpuLoadPct}%)"
        HealthMetricFocus.BATTERY -> "BATTERY LIVE GRAPH (${uiState.batteryPct}%)"
        HealthMetricFocus.DISK -> "DISK LIVE GRAPH (${uiState.diskUsagePct}%)"
    }
    val focusAccent = when (focus) {
        HealthMetricFocus.ALL -> CyberCyan
        HealthMetricFocus.RAM -> CyberCyan
        HealthMetricFocus.CPU -> PhosphorEmerald
        HealthMetricFocus.BATTERY -> AmberWarning
        HealthMetricFocus.DISK -> CyanLight
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, focusAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("live_telemetry_graph_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Title + Live 2s Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = graphTitle,
                color = Color.White,
                fontSize = 13.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(EmeraldBadgeBg)
                    .border(1.dp, PhosphorEmerald.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "● LIVE 2s",
                    color = PhosphorEmerald,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // Row 2: Interactive Metric Selector Pills in overview mode (clicking RAM/CPU/BATTERY/DISK opens its dedicated window)
        if (focus == HealthMetricFocus.ALL) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GraphLegendPill(
                    label = "ALL",
                    color = CyberCyan,
                    selected = true,
                    onClick = { onSelectMetric(HealthMetricFocus.ALL) },
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("graph_tab_all")
                )
                GraphLegendPill(
                    label = "RAM ${uiState.ramUsagePct}%",
                    color = CyberCyan,
                    selected = false,
                    onClick = { onSelectMetric(HealthMetricFocus.RAM) },
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("graph_tab_ram")
                )
                GraphLegendPill(
                    label = "CPU ${uiState.cpuLoadPct}%",
                    color = PhosphorEmerald,
                    selected = false,
                    onClick = { onSelectMetric(HealthMetricFocus.CPU) },
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("graph_tab_cpu")
                )
                GraphLegendPill(
                    label = "BAT ${uiState.batteryPct}%",
                    color = AmberWarning,
                    selected = false,
                    onClick = { onSelectMetric(HealthMetricFocus.BATTERY) },
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("graph_tab_battery")
                )
                GraphLegendPill(
                    label = "DISK ${uiState.diskUsagePct}%",
                    color = CyanLight,
                    selected = false,
                    onClick = { onSelectMetric(HealthMetricFocus.DISK) },
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("graph_tab_disk")
                )
            }
        }

        // Row 3: Waveform Canvas with Y-Axis Scale Labels + Area Fill + Endpoint Dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF070B14))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Y-Axis Scale Column
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("100%", color = SlateMuted, fontSize = 9.sp, fontFamily = CleanUiFontFamily)
                Text("75%", color = SlateMuted, fontSize = 9.sp, fontFamily = CleanUiFontFamily)
                Text("50%", color = SlateMuted, fontSize = 9.sp, fontFamily = CleanUiFontFamily)
                Text("25%", color = SlateMuted, fontSize = 9.sp, fontFamily = CleanUiFontFamily)
                Text("0%", color = SlateMuted, fontSize = 9.sp, fontFamily = CleanUiFontFamily)
            }

            // Waveform Plot Area
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val width = size.width
                val height = size.height

                // Horizontal grid lines (0%, 25%, 50%, 75%, 100%)
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = height * frac
                    drawLine(
                        color = Color(0xFF162032),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Vertical grid lines
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val x = width * frac
                    drawLine(
                        color = Color(0xFF111A2B),
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 85% high-load warning threshold line when focused on a single metric
                if (focus != HealthMetricFocus.ALL) {
                    val warnY = height * 0.15f
                    drawLine(
                        color = ThreatRed.copy(alpha = 0.35f),
                        start = Offset(0f, warnY),
                        end = Offset(width, warnY),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (points.isNotEmpty()) {
                    val safePoints = if (points.size == 1) listOf(points.first(), points.first()) else points
                    val stepX = width / (safePoints.size - 1).coerceAtLeast(1)

                    fun drawMetricWaveform(
                        selector: (LiveTelemetryPoint) -> Int,
                        lineColor: Color,
                        fillAlpha: Float,
                        drawAllNodes: Boolean = false
                    ) {
                        val linePath = Path()
                        val fillPath = Path()
                        var lastPoint = Offset.Zero

                        safePoints.forEachIndexed { idx, pt ->
                            val x = idx * stepX
                            val normalized = (selector(pt).coerceIn(0, 100)) / 100f
                            val y = height - (normalized * height)
                            lastPoint = Offset(x, y)
                            if (idx == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        fillPath.lineTo(width, height)
                        fillPath.close()

                        if (fillAlpha > 0f) {
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lineColor.copy(alpha = fillAlpha),
                                        lineColor.copy(alpha = 0.0f)
                                    )
                                )
                            )
                        }

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = if (drawAllNodes) 3.dp.toPx() else 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )

                        if (drawAllNodes) {
                            safePoints.forEachIndexed { idx, pt ->
                                val x = idx * stepX
                                val normalized = (selector(pt).coerceIn(0, 100)) / 100f
                                val y = height - (normalized * height)
                                drawCircle(
                                    color = lineColor,
                                    radius = 3.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }

                        // Endpoint live indicator dot
                        drawCircle(
                            color = lineColor,
                            radius = 4.5.dp.toPx(),
                            center = lastPoint
                        )
                    }

                    when (focus) {
                        HealthMetricFocus.ALL -> {
                            drawMetricWaveform({ it.diskPct }, CyanLight, 0.06f)
                            drawMetricWaveform({ it.batteryPct }, AmberWarning, 0.08f)
                            drawMetricWaveform({ it.cpuLoadPct }, PhosphorEmerald, 0.14f)
                            drawMetricWaveform({ it.ramPct }, CyberCyan, 0.18f)
                        }
                        HealthMetricFocus.RAM -> {
                            drawMetricWaveform({ it.ramPct }, CyberCyan, 0.28f, drawAllNodes = true)
                        }
                        HealthMetricFocus.CPU -> {
                            drawMetricWaveform({ it.cpuLoadPct }, PhosphorEmerald, 0.28f, drawAllNodes = true)
                        }
                        HealthMetricFocus.BATTERY -> {
                            drawMetricWaveform({ it.batteryPct }, AmberWarning, 0.24f, drawAllNodes = true)
                            drawMetricWaveform(
                                { ((it.tempC - 15f) * 2f).roundToInt().coerceIn(5, 100) },
                                ThreatRed,
                                0.12f,
                                drawAllNodes = false
                            )
                        }
                        HealthMetricFocus.DISK -> {
                            drawMetricWaveform({ it.diskPct }, CyanLight, 0.28f, drawAllNodes = true)
                        }
                    }
                }
            }
        }

        // Row 4: Live Min / Avg / Peak / Current Stat Summary Bar for the Active Graph
        if (points.isNotEmpty()) {
            val values = when (focus) {
                HealthMetricFocus.ALL -> points.map { (it.ramPct + it.cpuLoadPct) / 2 }
                HealthMetricFocus.RAM -> points.map { it.ramPct }
                HealthMetricFocus.CPU -> points.map { it.cpuLoadPct }
                HealthMetricFocus.BATTERY -> points.map { it.batteryPct }
                HealthMetricFocus.DISK -> points.map { it.diskPct }
            }
            val minVal = values.minOrNull() ?: 0
            val maxVal = values.maxOrNull() ?: 0
            val avgVal = values.average().roundToInt()
            val curVal = values.lastOrNull() ?: 0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A101E))
                    .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MIN: $minVal%",
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "AVG: $avgVal%",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "PEAK: $maxVal%",
                    color = AmberWarning,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "LIVE: $curVal%",
                    color = focusAccent,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun GraphLegendPill(
    label: String,
    color: Color,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) color.copy(alpha = 0.2f) else Color(0xFF0A101E))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) color else color.copy(alpha = 0.35f),
                shape = RoundedCornerShape(6.dp)
            )
            .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod }
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dedicated Full-Screen Window that opens when the user clicks on RAM, CPU, BATTERY, or DISK.
 * Displays the live waveform chart, 3 KPI summary cards, complete non-truncated hardware/kernel specs,
 * and active processes/files consuming that resource.
 */
@Composable
internal fun HardwareMetricDetailWindowScreen(
    uiState: CyberGuardUiState,
    onSelectMetric: (HealthMetricFocus) -> Unit,
    onCloseWindow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = uiState.selectedHealthMetric
    val hw = uiState.liveHardwareDetails
    val points = uiState.liveTelemetryHistory

    val accentColor = when (focus) {
        HealthMetricFocus.RAM -> CyberCyan
        HealthMetricFocus.CPU -> PhosphorEmerald
        HealthMetricFocus.BATTERY -> AmberWarning
        HealthMetricFocus.DISK -> CyanLight
        HealthMetricFocus.ALL -> CyberCyan
    }

    val windowTitle = when (focus) {
        HealthMetricFocus.RAM -> "RAM Monitor"
        HealthMetricFocus.CPU -> "CPU Monitor"
        HealthMetricFocus.BATTERY -> "Battery Monitor"
        HealthMetricFocus.DISK -> "Disk Monitor"
        HealthMetricFocus.ALL -> "Hardware Monitor"
    }

    val primaryPct = when (focus) {
        HealthMetricFocus.RAM -> uiState.ramUsagePct
        HealthMetricFocus.CPU -> uiState.cpuLoadPct
        HealthMetricFocus.BATTERY -> uiState.batteryPct
        HealthMetricFocus.DISK -> uiState.diskUsagePct
        HealthMetricFocus.ALL -> uiState.ramUsagePct
    }

    val statusBadgeText = when (focus) {
        HealthMetricFocus.RAM -> if (hw.isLowMemory || hw.ramUsagePct >= 82) "HIGH PRESSURE" else "OPTIMAL"
        HealthMetricFocus.CPU -> if (hw.cpuJitterMs > 25.0 || hw.cpuLoadPct >= 85) "HIGH LOAD" else "OPTIMAL"
        HealthMetricFocus.BATTERY -> if (hw.tempC >= 40f) "HOT" else if (hw.isCharging) "CHARGING" else "HEALTHY"
        HealthMetricFocus.DISK -> if (hw.isStorageCritical) "LOW SPACE" else if (hw.isIoSlow) "SLOW I/O" else "OPTIMAL"
        HealthMetricFocus.ALL -> "ONLINE"
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("metric_detail_window"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Dedicated Window Top Header Bar with Close / Back Button (Clean single-line title, no extra text)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalCardBg)
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MonitorHeart,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Text(
                    text = windowTitle,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onCloseWindow,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerminalCardElevated,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .testTag("close_metric_window_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close Metric Window",
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Back",
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // 2. Quick Window Switcher Strip (Switch directly between RAM / CPU / BATTERY / DISK Windows)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphLegendPill(
                label = "RAM ${uiState.ramUsagePct}%",
                color = CyberCyan,
                selected = focus == HealthMetricFocus.RAM,
                onClick = { onSelectMetric(HealthMetricFocus.RAM) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("window_tab_ram")
            )
            GraphLegendPill(
                label = "CPU ${uiState.cpuLoadPct}%",
                color = PhosphorEmerald,
                selected = focus == HealthMetricFocus.CPU,
                onClick = { onSelectMetric(HealthMetricFocus.CPU) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("window_tab_cpu")
            )
            GraphLegendPill(
                label = "BAT ${uiState.batteryPct}%",
                color = AmberWarning,
                selected = focus == HealthMetricFocus.BATTERY,
                onClick = { onSelectMetric(HealthMetricFocus.BATTERY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("window_tab_battery")
            )
            GraphLegendPill(
                label = "DISK ${uiState.diskUsagePct}%",
                color = CyanLight,
                selected = focus == HealthMetricFocus.DISK,
                onClick = { onSelectMetric(HealthMetricFocus.DISK) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("window_tab_disk")
            )
        }

        // 3. Hero Live Gauge & 3-Tile KPI Summary Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalCardBg)
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (focus) {
                            HealthMetricFocus.RAM -> "RAM USAGE"
                            HealthMetricFocus.CPU -> "CPU LOAD"
                            HealthMetricFocus.BATTERY -> "BATTERY LEVEL"
                            HealthMetricFocus.DISK -> "DISK USAGE"
                            HealthMetricFocus.ALL -> "USAGE"
                        },
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (focus) {
                            HealthMetricFocus.BATTERY -> "$primaryPct% • ${uiState.batteryTempText}"
                            else -> "$primaryPct%"
                        },
                        color = Color.White,
                        fontSize = 26.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = statusBadgeText,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Full-width live progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((primaryPct / 100f).coerceIn(0.06f, 1f))
                        .fillMaxHeight()
                        .background(accentColor)
                )
            }

            // 3 Key KPI Tiles for the active metric
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (focus) {
                    HealthMetricFocus.RAM -> {
                        MetricKpiMiniTile("USED RAM", "${hw.usedRamMb} MB", CyberCyan, Modifier.weight(1f))
                        MetricKpiMiniTile("FREE RAM", "${hw.availRamMb} MB", PhosphorEmerald, Modifier.weight(1f))
                        MetricKpiMiniTile("TOTAL RAM", "${hw.totalRamMb} MB", Color.White, Modifier.weight(1f))
                    }
                    HealthMetricFocus.CPU -> {
                        MetricKpiMiniTile("CPU CORES", "${hw.cpuCores} Cores", PhosphorEmerald, Modifier.weight(1f))
                        MetricKpiMiniTile("JITTER", "${hw.cpuJitterMs} ms", CyberCyan, Modifier.weight(1f))
                        MetricKpiMiniTile("UPTIME", hw.uptimeFormatted, Color.White, Modifier.weight(1f))
                    }
                    HealthMetricFocus.BATTERY -> {
                        MetricKpiMiniTile("TEMP", String.format(Locale.US, "%.1f°C", hw.tempC), AmberWarning, Modifier.weight(1f))
                        MetricKpiMiniTile("VOLTAGE", "${hw.voltageMv} mV", CyberCyan, Modifier.weight(1f))
                        MetricKpiMiniTile("HEALTH", hw.batteryHealthLabel, PhosphorEmerald, Modifier.weight(1f))
                    }
                    HealthMetricFocus.DISK -> {
                        MetricKpiMiniTile("USED DISK", "${hw.usedDiskGb} GB", CyanLight, Modifier.weight(1f))
                        MetricKpiMiniTile("FREE DISK", "${hw.freeDiskGb} GB", PhosphorEmerald, Modifier.weight(1f))
                        MetricKpiMiniTile("I/O LATENCY", "${hw.ioWriteLatencyMs} ms", AmberWarning, Modifier.weight(1f))
                    }
                    HealthMetricFocus.ALL -> {}
                }
            }
        }

        // 4. Dedicated High-Precision Live Graph Chart for this Metric
        RealTimeTelemetryGraphCard(
            uiState = uiState,
            points = points,
            onSelectMetric = onSelectMetric
        )

        // 5. Complete Hardware & Kernel Details Card (Zero truncation!)
        SelectedMetricFullDetailsCard(
            uiState = uiState
        )

        // 6. Active Apps & Open Files Consuming this Metric
        RealTimeBgAppsAndFilesCard(
            snapshot = uiState.liveBgSnapshot
        )
    }
}

@Composable
private fun MetricKpiMiniTile(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A101E))
            .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            color = SlateMuted,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun SelectedMetricFullDetailsCard(
    uiState: CyberGuardUiState
) {
    val hw = uiState.liveHardwareDetails
    val focus = uiState.selectedHealthMetric
    val accentColor = when (focus) {
        HealthMetricFocus.ALL -> CyberCyan
        HealthMetricFocus.RAM -> CyberCyan
        HealthMetricFocus.CPU -> PhosphorEmerald
        HealthMetricFocus.BATTERY -> AmberWarning
        HealthMetricFocus.DISK -> CyanLight
    }
    val headerTitle = when (focus) {
        HealthMetricFocus.RAM -> "RAM DETAILS"
        HealthMetricFocus.CPU -> "CPU DETAILS"
        HealthMetricFocus.BATTERY -> "BATTERY DETAILS"
        HealthMetricFocus.DISK -> "DISK DETAILS"
        HealthMetricFocus.ALL -> "HARDWARE DETAILS"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("health_metric_details_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = headerTitle,
            color = accentColor,
            fontSize = 13.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold
        )

        when (focus) {
            HealthMetricFocus.RAM -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_details_ram"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareDetailKeyValueRow("Memory Occupancy", "${hw.ramUsagePct}% (${hw.usedRamMb} MB Used / ${String.format(Locale.US, "%.2f GB", hw.usedRamMb / 1024.0)})", CyberCyan)
                    HardwareDetailKeyValueRow("Available Free RAM", "${hw.availRamMb} MB (${String.format(Locale.US, "%.2f GB", hw.availRamMb / 1024.0)} Free)", PhosphorEmerald)
                    HardwareDetailKeyValueRow("Total Physical RAM", "${hw.totalRamMb} MB (${String.format(Locale.US, "%.2f GB", hw.totalRamMb / 1024.0)} Total)", Color.White)
                    HardwareDetailKeyValueRow(
                        "Kernel Low-Memory Threshold",
                        "${hw.thresholdMb} MB • Status: ${if (hw.isLowMemory || hw.ramUsagePct >= 82) "HIGH RAM PRESSURE" else "OPTIMAL (NO SWAPPING)"}",
                        if (hw.isLowMemory || hw.ramUsagePct >= 82) ThreatRed else PhosphorEmerald
                    )
                    HardwareDetailKeyValueRow("App JVM & Native C++ Heap", "JVM Used: ${hw.jvmHeapUsedMb} MB / Max ${hw.jvmHeapMaxMb} MB • Native Heap: ${hw.nativeHeapMb} MB", CyanLight)
                    HardwareDetailKeyValueRow(
                        "Top RAM Consumer Process",
                        uiState.liveBgSnapshot.topAppConsumer?.let { "${it.name} (${it.packageOrPath}) — ${it.ramMb.toInt()} MB (${it.ramPercent}% RAM)" } ?: "System Normal",
                        AmberWarning
                    )
                }
            }

            HealthMetricFocus.CPU -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_details_cpu"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareDetailKeyValueRow("Live CPU Utilization", "${hw.cpuLoadPct}% Active Processor Load", PhosphorEmerald)
                    HardwareDetailKeyValueRow("Processor Cores & ABI", "${hw.cpuCores} Logical CPU Cores • Architecture: ${hw.cpuAbi}", CyberCyan)
                    HardwareDetailKeyValueRow(
                        "Thread Scheduler Jitter",
                        "${hw.cpuJitterMs} ms (${if (hw.cpuJitterMs > 25.0) "HIGH JITTER DETECTED" else "SMOOTH REAL-TIME SCHEDULING"})",
                        if (hw.cpuJitterMs > 25.0) ThreatRed else PhosphorEmerald
                    )
                    HardwareDetailKeyValueRow("System Uptime Since Boot", "${hw.uptimeFormatted} (${hw.uptimeHours} hours continuous run)", Color.White)
                    HardwareDetailKeyValueRow("Linux Kernel & SoC Model", "${hw.kernelVersion} • Device: ${hw.deviceModel}", CyanLight)
                    HardwareDetailKeyValueRow(
                        "Top CPU Consumer Process",
                        uiState.liveBgSnapshot.topAppConsumer?.let { "${it.name} (${it.pidOrFd}) — ${it.cpuPercent}% CPU & ${it.ramMb.toInt()} MB RAM" } ?: "System Normal",
                        AmberWarning
                    )
                }
            }

            HealthMetricFocus.BATTERY -> {
                val tempFahrenheit = (hw.tempC * 9f / 5f) + 32f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_details_battery"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareDetailKeyValueRow(
                        "Battery Charge & State",
                        "${hw.batteryPct}% • ${if (hw.isCharging) "CHARGING ACTIVE" else "DISCHARGING ON BATTERY"}",
                        PhosphorEmerald
                    )
                    HardwareDetailKeyValueRow("Power Input Source", hw.powerSource, CyberCyan)
                    HardwareDetailKeyValueRow(
                        "Battery Thermal Sensor",
                        String.format(Locale.US, "%.1f°C (%.1f°F) • %s", hw.tempC, tempFahrenheit, if (hw.tempC >= 40f) "OVERHEATING" else if (hw.tempC >= 37f) "WARM" else "COOL / OPTIMAL"),
                        if (hw.tempC >= 40f) ThreatRed else AmberWarning
                    )
                    HardwareDetailKeyValueRow("Cell Voltage & Chemistry", "${hw.voltageMv} mV (${String.format(Locale.US, "%.2f V", hw.voltageMv / 1000.0)}) • ${hw.batteryTechnology}", Color.White)
                    HardwareDetailKeyValueRow(
                        "Battery Health Condition",
                        hw.batteryHealthLabel,
                        if (hw.batteryHealthLabel == "GOOD" || hw.batteryHealthLabel == "NORMAL") PhosphorEmerald else ThreatRed
                    )
                    HardwareDetailKeyValueRow("Active Hardware Sensors", "${hw.activeSensorsCount} Active Sensors: ${hw.sensorSampleNames}", CyanLight)
                }
            }

            HealthMetricFocus.DISK, HealthMetricFocus.ALL -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_details_disk"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareDetailKeyValueRow("Internal Flash Used", "${hw.diskUsagePct}% Used (${hw.usedDiskGb} GB / ${hw.totalDiskGb} GB Total Capacity)", CyanLight)
                    HardwareDetailKeyValueRow(
                        "Free Available Storage",
                        "${hw.freeDiskGb} GB Free (${if (hw.isStorageCritical) "CRITICAL LOW STORAGE" else "HEALTHY FREE SPACE"})",
                        if (hw.isStorageCritical) ThreatRed else PhosphorEmerald
                    )
                    HardwareDetailKeyValueRow(
                        "Flash I/O Write Latency",
                        "${hw.ioWriteLatencyMs} ms (${if (hw.isIoSlow) "SLOW I/O BOTTLENECK" else "HIGH-SPEED UFS / EMMC FLASH"})",
                        if (hw.isIoSlow) ThreatRed else PhosphorEmerald
                    )
                    HardwareDetailKeyValueRow("Open Linux File Descriptors", "${hw.openFdCount} Active Descriptors in /proc/self/fd", CyberCyan)
                    HardwareDetailKeyValueRow(
                        "Top Active File I/O Consumer",
                        uiState.liveBgSnapshot.topFileConsumer?.let { "${it.name} (${it.packageOrPath}) — ${it.fileSizeKb} KB (${it.stateLabel})" } ?: "SQLite WAL",
                        AmberWarning
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareDetailKeyValueRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A101E))
            .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = SlateMuted,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/**
 * Real-Time Background Apps & Active Open Files CPU/RAM Monitor Card.
 * Detects and highlights which app or open file is consuming the most CPU and RAM in real time.
 */
@Composable
private fun RealTimeBgAppsAndFilesCard(
    snapshot: LiveBackgroundAuditSnapshot
) {
    val context = LocalContext.current
    var activeFilter by rememberSaveable { mutableStateOf(BgMonitorFilter.ALL) }

    val filteredConsumers = when (activeFilter) {
        BgMonitorFilter.ALL -> snapshot.consumers
        BgMonitorFilter.APPS -> snapshot.consumers.filter { it.kind == ResourceConsumerKind.APP_PROCESS }
        BgMonitorFilter.FILES -> snapshot.consumers.filter { it.kind == ResourceConsumerKind.OPEN_FILE }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("live_bg_apps_files_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "ACTIVE BG APPS & OPEN FILES",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${snapshot.totalRunningApps} Running Apps • ${snapshot.totalActiveFiles} Active Files (${snapshot.openFdCount} Linux FDs)",
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AmberBadgeBg)
                    .border(1.dp, AmberWarning.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "TOP LOAD DETECT",
                    color = AmberWarning,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // 2. Top CPU & RAM Consumer Detection Spotlight Cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("top_resource_consumer_banner"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            snapshot.topAppConsumer?.let { topApp ->
                TopConsumerSpotlightTile(
                    badgeTitle = "HIGHEST CPU & RAM APP",
                    item = topApp,
                    accentColor = ThreatRed
                )
            }
            snapshot.topFileConsumer?.let { topFile ->
                TopConsumerSpotlightTile(
                    badgeTitle = "HIGHEST RAM / I/O ACTIVE FILE",
                    item = topFile,
                    accentColor = AmberWarning
                )
            }
        }

        // 3. Filter Mode Selector Pills (All / Apps / Files)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReportModePill(
                label = "All Active (${snapshot.consumers.size})",
                selected = activeFilter == BgMonitorFilter.ALL,
                onClick = { activeFilter = BgMonitorFilter.ALL },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bg_filter_all")
            )
            ReportModePill(
                label = "BG Apps (${snapshot.totalRunningApps})",
                selected = activeFilter == BgMonitorFilter.APPS,
                onClick = { activeFilter = BgMonitorFilter.APPS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bg_filter_apps")
            )
            ReportModePill(
                label = "Open Files (${snapshot.totalActiveFiles})",
                selected = activeFilter == BgMonitorFilter.FILES,
                onClick = { activeFilter = BgMonitorFilter.FILES },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bg_filter_files")
            )
        }

        // 4. Fit-to-Screen Live Process & File Resource Table
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalConsoleBg)
                .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                .testTag("live_bg_consumers_table")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalHeaderBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "APP / FILE & PATH",
                    color = CyanLight,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1.85f),
                    maxLines = 1
                )
                Text(
                    text = "STATE",
                    color = CyanLight,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1.05f),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = "CPU %",
                    color = CyanLight,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(0.75f),
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
                Text(
                    text = "RAM MB",
                    color = CyanLight,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(0.95f),
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(TerminalBorder)
            )

            filteredConsumers.forEach { consumer ->
                val isApp = consumer.kind == ResourceConsumerKind.APP_PROCESS
                val rowAccent = when {
                    consumer.isHighConsumer && isApp -> ThreatRed
                    consumer.isHighConsumer -> AmberWarning
                    isApp -> CyberCyan
                    else -> PhosphorEmerald
                }

                val isActionableApp = isApp &&
                    consumer.packageOrPath.isNotBlank() &&
                    consumer.packageOrPath != "system_server" &&
                    !consumer.packageOrPath.startsWith("/")

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isActionableApp) {
                                Modifier.clickable {
                                    openAppSettingsDetails(context, consumer.packageOrPath)
                                }
                            } else {
                                Modifier
                            }
                        )
                        .border(0.5.dp, TerminalBorder.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Column 1: App/File Name + Package/Path + High Load Badge
                    Column(
                        modifier = Modifier
                            .weight(1.85f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(rowAccent)
                            )
                            Text(
                                text = consumer.name,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (consumer.isHighConsumer) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(rowAccent.copy(alpha = 0.18f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "HIGH",
                                        color = rowAccent,
                                        fontSize = 8.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text(
                            text = consumer.packageOrPath,
                            color = SlateMuted,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Column 2: Type / State & PID/FD
                    Column(
                        modifier = Modifier.weight(1.05f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(rowAccent.copy(alpha = 0.14f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = consumer.stateLabel,
                                color = rowAccent,
                                fontSize = 9.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (consumer.fileSizeKb > 0L) {
                                "${consumer.pidOrFd} • ${consumer.fileSizeKb}KB"
                            } else {
                                consumer.pidOrFd
                            },
                            color = SlateMuted,
                            fontSize = 9.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Column 3: CPU %
                    Column(
                        modifier = Modifier.weight(0.75f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f%%", consumer.cpuPercent),
                            color = if (consumer.cpuPercent >= 14.0) ThreatRed else PhosphorEmerald,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isApp) "APP CPU" else "I/O CPU",
                            color = SlateMuted,
                            fontSize = 9.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1
                        )
                    }

                    // Column 4: RAM MB & %
                    Column(
                        modifier = Modifier.weight(0.95f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${consumer.ramMb.toInt()} MB",
                            color = if (consumer.ramMb >= 220.0) AmberWarning else Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "${consumer.ramPercent}% RAM",
                            color = SlateMuted,
                            fontSize = 9.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopConsumerSpotlightTile(
    badgeTitle: String,
    item: ActiveResourceConsumer,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A101E))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = badgeTitle,
                color = accentColor,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = "CPU ${String.format(Locale.US, "%.1f%%", item.cpuPercent)} • RAM ${item.ramMb.toInt()}MB (${item.ramPercent}%)",
                color = Color.White,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.packageOrPath,
                    color = SlateMuted,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${item.pidOrFd} • ${item.stateLabel}",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModulesMatrixPane(
    modules: List<AuditModuleItem>,
    isScanning: Boolean,
    scanProgressPct: Int,
    scanProgressText: String,
    onRunScan: () -> Unit,
    onScanSingleModule: (String) -> Unit,
    onInspectModule: (AuditModuleItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = "Security & Health Modules (${modules.size})",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap card to Scan • Tap Inspect for full evidence & removal",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onRunScan,
                enabled = !isScanning,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhosphorEmerald,
                    contentColor = Color.Black
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("scan_all_12_modules_button")
            ) {
                Text(
                    text = if (isScanning) "$scanProgressPct%" else "Scan All 12",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        if (isScanning) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1426))
                    .border(1.dp, PhosphorEmerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = scanProgressText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$scanProgressPct%",
                        color = PhosphorEmerald,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF1E293B))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((scanProgressPct / 100f).coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .background(PhosphorEmerald)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("audit_modules_box"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(modules, key = { it.id }) { item ->
                val (badgeColor, badgeLabel, icon) = when (item.status) {
                    ModuleAuditStatus.STANDBY -> Triple(SlateMuted, "STANDBY", Icons.Outlined.Schedule)
                    ModuleAuditStatus.SCANNING -> Triple(CyberCyan, "SCANNING", Icons.Outlined.Schedule)
                    ModuleAuditStatus.CLEAN -> Triple(PhosphorEmerald, "CLEAN", Icons.Outlined.CheckCircle)
                    ModuleAuditStatus.WARNING -> Triple(AmberWarning, "WARNING", Icons.Outlined.WarningAmber)
                    ModuleAuditStatus.CRITICAL -> Triple(ThreatRed, "THREAT", Icons.Outlined.ErrorOutline)
                }

                val categoryLabel = if (item.category == ModuleCategory.HEALTH_HANG) "HEALTH & HANG" else "SECURITY"
                val categoryColor = if (item.category == ModuleCategory.HEALTH_HANG) CyberCyan else PhosphorEmerald

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalCardBg)
                        .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable(enabled = !isScanning) { onScanSingleModule(item.id) }
                        .padding(12.dp)
                        .testTag("module_card_${item.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(categoryColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = categoryLabel,
                                    color = categoryColor,
                                    fontSize = 9.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = item.code,
                                color = SlateMuted,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.detail,
                            color = SlateText,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            lineHeight = 17.sp
                        )
                        if (item.remediationHint.isNotBlank() &&
                            (item.status == ModuleAuditStatus.WARNING || item.status == ModuleAuditStatus.CRITICAL)
                        ) {
                            Text(
                                text = "Action: ${item.remediationHint}",
                                color = badgeColor,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                color = badgeColor,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            onClick = { onInspectModule(item) },
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .testTag("inspect_module_${item.id}"),
                            shape = RoundedCornerShape(6.dp),
                            color = CyanBadgeBg,
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Inspect ${item.title}",
                                    tint = CyanLight,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Details",
                                    color = CyanLight,
                                    fontSize = 10.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ForensicReportsPane(
    scanLogs: List<ScanLogEntity>,
    combinedLogText: String,
    onDownloadLogClick: () -> Unit,
    onShareLogClick: () -> Unit,
    onClearLogsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var viewMode by rememberSaveable { mutableStateOf(ReportViewMode.CARDS) }

    Column(
        modifier = modifier
            .padding(12.dp)
            .testTag("view_log_file"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.term_logfile_header),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${scanLogs.size} saved record(s) on phone database",
                    color = SlateMuted,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onDownloadLogClick,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("download_log_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = CyanBadgeBg,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Save",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    onClick = onShareLogClick,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("share_log_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldBadgeBg,
                    border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            tint = PhosphorEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Share",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    onClick = onClearLogsClick,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("clear_log_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = RedButtonBg,
                    border = BorderStroke(1.dp, RedButtonBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = ThreatRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Clear",
                            color = ThreatRed,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // View Mode Switcher: Cards | Data Table | Raw .log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportModePill(
                label = "Report Cards",
                selected = viewMode == ReportViewMode.CARDS,
                onClick = { viewMode = ReportViewMode.CARDS },
                modifier = Modifier.weight(1f)
            )
            ReportModePill(
                label = "Saved Data Table",
                selected = viewMode == ReportViewMode.DATA_TABLE,
                onClick = { viewMode = ReportViewMode.DATA_TABLE },
                modifier = Modifier
                    .weight(1f)
                    .testTag("view_mode_table_button")
            )
            ReportModePill(
                label = "Raw .log File",
                selected = viewMode == ReportViewMode.RAW_LOG,
                onClick = { viewMode = ReportViewMode.RAW_LOG },
                modifier = Modifier.weight(1f)
            )
        }

        if (scanLogs.isEmpty() || viewMode == ReportViewMode.RAW_LOG) {
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TerminalConsoleBg)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                        .verticalScroll(vScroll)
                        .horizontalScroll(hScroll),
                    contentAlignment = if (scanLogs.isEmpty()) Alignment.Center else Alignment.TopStart
                ) {
                    Text(
                        text = combinedLogText,
                        color = if (scanLogs.isEmpty()) SlateMuted else SlateText,
                        fontSize = 13.sp,
                        fontFamily = if (scanLogs.isEmpty()) CleanUiFontFamily else FiraCodeFontFamily,
                        textAlign = if (scanLogs.isEmpty()) TextAlign.Center else TextAlign.Start,
                        lineHeight = 20.sp,
                        modifier = Modifier.testTag("log_file_content")
                    )
                }
            }
        } else if (viewMode == ReportViewMode.DATA_TABLE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .testTag("log_file_content")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ResponsiveHealthDataTable(scanLogs = scanLogs)
                    SavedHealthDataTable(
                        scanLogs = scanLogs,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("log_file_content"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(scanLogs, key = { _, item -> item.id }) { index, report ->
                    val isSafe = report.statusText.startsWith("SAFE", ignoreCase = true) ||
                        report.statusText.startsWith("CLEAN", ignoreCase = true)
                    val statusColor = if (isSafe) PhosphorEmerald else ThreatRed
                    val healthColor = when {
                        report.healthScore >= 85 -> PhosphorEmerald
                        report.healthScore >= 65 -> AmberWarning
                        else -> ThreatRed
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TerminalCardBg)
                            .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${report.scanId} • ${report.timestamp}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(healthColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "HEALTH ${report.healthScore}%",
                                        color = healthColor,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(statusColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = report.statusText,
                                        color = statusColor,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Text(
                            text = "IP: ${report.ipAddress} (${report.ispName})  •  Ports: ${report.backdoorPorts}",
                            color = CyberCyan,
                            fontSize = 13.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = "Device: ${report.hardwareState}",
                            color = SlateText,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily
                        )

                        // Full 12-Module Security, Spyware/Malware & Actionable Removal Section
                        ReportSecurityDetailsSection(
                            report = report,
                            isNewestReport = (index == 0)
                        )

                        // Block 1: Phone Health Score (0-100%)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0A101E))
                                .border(1.dp, healthColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "🔋 Phone Health Score (${report.healthScore}%)",
                                color = healthColor,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = report.healthSummary,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        }

                        // Block 2: Hang & Freeze Diagnosis + Actionable Fix
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0A101E))
                                .border(1.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "🐢 Hang & Freeze Diagnosis",
                                color = CyberCyan,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cause: ${report.hangDiagnosis}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily
                            )
                            Text(
                                text = "🔧 Fix: ${report.actionableFix}",
                                color = PhosphorEmerald,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        val threatLineColor = when {
                            report.threatList == "NONE" -> SlateMuted
                            report.threatList.startsWith("NONE") -> AmberWarning
                            else -> ThreatRed
                        }
                        Text(
                            text = "Security Threats: ${report.threatList}  •  Telegram: ${report.telegramStatus}",
                            color = threatLineColor,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) CyanBadgeBg else TerminalCardBg,
        border = BorderStroke(1.dp, if (selected) CyberCyan else TerminalBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else SlateMuted,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavedHealthDataTable(
    scanLogs: List<ScanLogEntity>,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalConsoleBg)
            .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
    ) {
        // Table Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalHeaderBg)
                .horizontalScroll(hScroll)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableHeaderCell("SCAN ID", 95.dp)
            TableHeaderCell("TIME", 135.dp)
            TableHeaderCell("HEALTH", 75.dp)
            TableHeaderCell("RAM %", 68.dp)
            TableHeaderCell("DISK %", 68.dp)
            TableHeaderCell("TEMP", 75.dp)
            TableHeaderCell("VOLTAGE", 82.dp)
            TableHeaderCell("UPTIME", 75.dp)
            TableHeaderCell("HANG CAUSE & DIAGNOSIS", 260.dp)
            TableHeaderCell("ACTIONABLE FIX", 260.dp)
            TableHeaderCell("SECURITY", 95.dp)
            TableHeaderCell("APPS / FILES", 105.dp)
            TableHeaderCell("SIDELOAD", 80.dp)
            TableHeaderCell("OPEN PORTS", 88.dp)
            TableHeaderCell("DNS STATUS", 180.dp)
            TableHeaderCell("THREATS & ADVISORIES", 260.dp)
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(TerminalBorder)
        )

        if (scanLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No health records saved yet. Tap 'Scan & Save' to record phone health & security data.",
                    color = SlateMuted,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(scanLogs, key = { it.id }) { row ->
                    val healthColor = when {
                        row.healthScore >= 85 -> PhosphorEmerald
                        row.healthScore >= 65 -> AmberWarning
                        else -> ThreatRed
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll)
                            .border(0.5.dp, TerminalBorder.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableBodyCell(row.scanId, 95.dp, CyberCyan, FontWeight.Bold)
                        TableBodyCell(row.timestamp, 135.dp, SlateText)
                        TableBodyCell("${row.healthScore}%", 75.dp, healthColor, FontWeight.ExtraBold)
                        TableBodyCell("${row.ramUsagePct}%", 68.dp, Color.White)
                        TableBodyCell("${row.storageUsagePct}%", 68.dp, Color.White)
                        TableBodyCell(row.batteryTempC, 75.dp, Color.White)
                        TableBodyCell("${row.batteryVoltageMv}mV", 82.dp, SlateText)
                        TableBodyCell(row.uptimeHours, 75.dp, SlateText)
                        TableBodyCell(row.hangDiagnosis, 260.dp, AmberWarning)
                        TableBodyCell(row.actionableFix, 260.dp, PhosphorEmerald)
                        TableBodyCell(
                            text = row.statusText,
                            width = 95.dp,
                            color = if (row.statusText.startsWith("SAFE", ignoreCase = true) ||
                                row.statusText.startsWith("CLEAN", ignoreCase = true)
                            ) {
                                PhosphorEmerald
                            } else {
                                ThreatRed
                            },
                            weight = FontWeight.Bold
                        )
                        TableBodyCell("${row.appsAuditedCount}A / ${row.filesScanned}F", 105.dp, CyberCyan)
                        TableBodyCell(
                            text = "${row.sideloadedAppsCount}",
                            width = 80.dp,
                            color = if (row.sideloadedAppsCount > 0) AmberWarning else PhosphorEmerald,
                            weight = FontWeight.Bold
                        )
                        TableBodyCell(
                            text = "${row.openPortsCount} OPEN",
                            width = 88.dp,
                            color = if (row.openPortsCount > 0) ThreatRed else PhosphorEmerald,
                            weight = FontWeight.Bold
                        )
                        TableBodyCell(
                            text = row.dnsIntegrity,
                            width = 180.dp,
                            color = if (row.dnsIntegrity.contains("UNVERIFIED") || row.dnsIntegrity.contains("OFFLINE")) {
                                AmberWarning
                            } else {
                                PhosphorEmerald
                            }
                        )
                        TableBodyCell(
                            text = listOfNotNull(
                                row.threatList.takeIf { it.isNotBlank() && it != "NONE" },
                                row.advisoryList.takeIf { it.isNotBlank() && it != "NONE" }?.let { "Adv: $it" }
                            ).ifEmpty { listOf("NONE") }.joinToString(" | "),
                            width = 260.dp,
                            color = if (row.malwareHits > 0) ThreatRed else SlateText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    width: Dp
) {
    Text(
        text = text,
        color = CyanLight,
        fontSize = 11.sp,
        fontFamily = CleanUiFontFamily,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
            .width(width)
            .padding(end = 8.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun TableBodyCell(
    text: String,
    width: Dp,
    color: Color,
    weight: FontWeight = FontWeight.Medium
) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontFamily = CleanUiFontFamily,
        fontWeight = weight,
        modifier = Modifier
            .width(width)
            .padding(end = 8.dp),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SetupTelegramBotRowCard(
    onSetNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onSetNowClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("setup_telegram_bot_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(CyanBadgeBg)
                    .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = "Setup Telegram Bot",
                color = Color.White,
                fontSize = 15.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Button(
            onClick = onSetNowClick,
            modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("set_now_bot_button"),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhosphorEmerald,
                contentColor = Color.Black
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Set Now",
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun BotDaemonConfigPane(
    botToken: String,
    chatId: String,
    isBotConfigured: Boolean,
    isSetupExpanded: Boolean,
    showError: Boolean,
    errorMessage: String,
    botTestStatusMessage: String?,
    isBotTestSuccess: Boolean,
    isTestingBot: Boolean,
    botStatusText: String,
    isBotOnline: Boolean,
    showTelegramBotSection: Boolean = true,
    onOpenSetupClick: () -> Unit,
    onBotTokenChange: (String) -> Unit,
    onChatIdChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onTestBotClick: () -> Unit,
    onGoToWorkstation: () -> Unit,
    financeSectionContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep both Token and Chat ID masked by default whenever the setup/modify page is opened
    var tokenVisible by remember { mutableStateOf(false) }
    var chatIdVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showTelegramBotSection) {
            if (!isSetupExpanded) {
                SetupTelegramBotRowCard(
                    onSetNowClick = onOpenSetupClick
                )
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = if (isBotConfigured) "Modify Telegram Bot ($botStatusText)" else "Telegram Alert Daemon",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isBotConfigured) {
                            "Bot Token & Chat ID are hidden. Update below and tap Save to hide this page."
                        } else {
                            stringResource(R.string.term_setup_instruction)
                        },
                        color = SlateMuted,
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isBotOnline) EmeraldBadgeBg else AmberBadgeBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = botStatusText,
                        color = if (isBotOnline) PhosphorEmerald else AmberWarning,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.term_label_bot_token),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = botToken,
                    onValueChange = onBotTokenChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_bot_token"),
                    textStyle = TextStyle(
                        fontFamily = CleanUiFontFamily,
                        fontSize = 15.sp,
                        color = Color.White
                    ),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.term_placeholder_bot_token),
                            color = SlateDim,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (tokenVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { tokenVisible = !tokenVisible },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (tokenVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = stringResource(R.string.cd_toggle_token_visibility),
                                tint = SlateText
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TerminalInputBg,
                        unfocusedContainerColor = TerminalInputBg,
                        focusedBorderColor = PhosphorEmerald,
                        unfocusedBorderColor = TerminalBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = PhosphorEmerald
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.term_label_chat_id),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = chatId,
                    onValueChange = onChatIdChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_chat_id"),
                    textStyle = TextStyle(
                        fontFamily = CleanUiFontFamily,
                        fontSize = 15.sp,
                        color = Color.White
                    ),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.term_placeholder_chat_id),
                            color = SlateDim,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (chatIdVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { chatIdVisible = !chatIdVisible },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (chatIdVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = "Toggle Chat ID visibility",
                                tint = SlateText
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TerminalInputBg,
                        unfocusedContainerColor = TerminalInputBg,
                        focusedBorderColor = PhosphorEmerald,
                        unfocusedBorderColor = TerminalBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = PhosphorEmerald
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            AnimatedVisibility(
                visible = showError,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = errorMessage,
                    color = ThreatRed,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("auth_error_text")
                )
            }

            if (!botTestStatusMessage.isNullOrBlank()) {
                Text(
                    text = botTestStatusMessage,
                    color = if (isBotTestSuccess) PhosphorEmerald else AmberWarning,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("bot_test_status_text")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        tokenVisible = false
                        chatIdVisible = false
                        onSubmit()
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 50.dp)
                        .testTag("save_and_boot_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhosphorEmerald,
                        contentColor = Color.Black
                    )
                ) {
                    Text(
                        text = if (isBotConfigured) "Save & Hide Setup" else stringResource(R.string.term_btn_save_boot),
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }

                OutlinedButton(
                    onClick = onTestBotClick,
                    enabled = !isTestingBot,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("test_bot_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanLight)
                ) {
                    Text(
                        text = if (isTestingBot) "Testing..." else "Test Ping",
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

                OutlinedButton(
                    onClick = {
                        tokenVisible = false
                        chatIdVisible = false
                        onGoToWorkstation()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_workstation_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerminalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateText)
                ) {
                    Text(
                        text = if (isBotConfigured) "Close & Back to Workstation" else "Open Workstation Without Bot",
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
        }

        // 'আমার প্রতিদিনের আয়-ব্যয়ের হিসাব' (Smart Personal Finance) & Voice Changer
        financeSectionContent()
    }
}

@Composable
private fun LinuxWorkspaceDock(
    activeWorkspace: LinuxWorkspace,
    policy: ChildFeaturePolicy,
    isHealthModalOpen: Boolean,
    logsCount: Int,
    isBotConfigured: Boolean,
    onSelectWorkspace: (LinuxWorkspace) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TerminalHeaderBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(TerminalBorder)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (policy.workstationEnabled) {
                LinuxDockItem(
                    label = stringResource(R.string.term_tab_console),
                    icon = Icons.Outlined.Terminal,
                    selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.WORKSTATION,
                    accentColor = PhosphorEmerald,
                    onClick = { onSelectWorkspace(LinuxWorkspace.WORKSTATION) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_console_button")
                )
            }

            if (policy.modulesEnabled) {
                LinuxDockItem(
                    label = stringResource(R.string.term_tab_modules),
                    icon = Icons.Outlined.GridView,
                    selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.MODULES,
                    accentColor = CyberCyan,
                    onClick = { onSelectWorkspace(LinuxWorkspace.MODULES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_modules_button")
                )
            }

            if (policy.reportsEnabled) {
                LinuxDockItem(
                    label = if (logsCount > 0) "Reports ($logsCount)" else stringResource(R.string.term_tab_logfile),
                    icon = Icons.AutoMirrored.Outlined.Article,
                    selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.REPORTS,
                    accentColor = AmberWarning,
                    onClick = { onSelectWorkspace(LinuxWorkspace.REPORTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_logfile_button")
                )
            }

            if (policy.botApiEnabled) {
                LinuxDockItem(
                    label = stringResource(R.string.term_tab_bot),
                    icon = Icons.AutoMirrored.Outlined.Send,
                    selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.BOT_CONFIG,
                    accentColor = CyberCyan,
                    onClick = { onSelectWorkspace(LinuxWorkspace.BOT_CONFIG) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_bot_button")
                )
            }
        }
    }
}

@Composable
private fun LinuxDockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) accentColor.copy(alpha = 0.16f) else TerminalCardBg
    val border = if (selected) accentColor.copy(alpha = 0.55f) else Color.Transparent
    val contentColor = if (selected) Color.White else SlateMuted

    Column(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accentColor else SlateMuted,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RegistrationSuccessDialog(
    onLaunchDashboard: () -> Unit
) {
    Dialog(
        onDismissRequest = onLaunchDashboard,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TerminalCardBg)
                .border(1.dp, PhosphorEmerald.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = PhosphorEmerald,
                modifier = Modifier.size(54.dp)
            )

            Text(
                text = stringResource(R.string.term_modal_title),
                color = Color.White,
                fontSize = 18.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.term_modal_body),
                color = SlateText,
                fontSize = 14.sp,
                fontFamily = CleanUiFontFamily,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Button(
                onClick = onLaunchDashboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("launch_dashboard_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhosphorEmerald,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = stringResource(R.string.term_btn_launch_dashboard),
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
