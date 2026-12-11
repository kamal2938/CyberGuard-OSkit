package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import kotlin.math.cos
import kotlin.math.sin
import com.example.data.FinanceBudgetEntity
import com.example.data.FinanceCustomCategoryEntity
import com.example.data.FinanceTransactionEntity
import com.example.data.ScanLogEntity
import com.example.domain.ChildFeaturePolicy
import com.example.ui.theme.AmberBadgeBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CleanUiFontFamily
import com.example.ui.theme.CyanBadgeBg
import com.example.ui.theme.CyanLight
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCardBg
import com.example.ui.theme.TerminalCardElevated
import com.example.ui.theme.TerminalHeaderBg
import com.example.ui.theme.TerminalVoid
import com.example.ui.theme.TerminalWindowBg
import com.example.ui.theme.ThreatRed

private enum class ModernChecksFilter {
    ALL,
    ISSUES,
    SECURITY,
    HEALTH
}

@Composable
internal fun ModernCyberGuardRootScreen(
    viewModel: CyberGuardViewModel,
    uiState: CyberGuardUiState,
    scanLogs: List<ScanLogEntity>,
    financeTransactions: List<FinanceTransactionEntity>,
    financeBudgets: List<FinanceBudgetEntity>,
    financeCustomCategories: List<FinanceCustomCategoryEntity>,
    onDownloadScanLog: () -> Unit,
    onDownloadFinanceReport: (List<FinanceTransactionEntity>, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectivePolicy = uiState.effectivePolicy
    val isFullOverlayOpen = uiState.showParentControlModal ||
        effectivePolicy.isAppPaused ||
        uiState.showSmartFinanceModal ||
        uiState.showVoiceChangerModal

    val homeWorkspace = uiState.firstEnabledWorkspaceOrNull() ?: LinuxWorkspace.WORKSTATION

    BackHandler(
        enabled = uiState.showCleanOptimizeDialog ||
            uiState.selectedModuleForDetail != null ||
            uiState.showInAppUpdaterSheet ||
            uiState.showParentPinDialog ||
            uiState.showParentDeployPopup ||
            uiState.showParentControlModal ||
            uiState.showMetricDetailWindow ||
            uiState.showSmartFinanceModal ||
            uiState.showVoiceChangerModal ||
            uiState.showLiveHealthModal ||
            uiState.showSuccessPopup ||
            uiState.isBotSetupExpanded ||
            uiState.activeWorkspace != homeWorkspace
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
            uiState.isBotSetupExpanded -> viewModel.closeBotSetupForm()
            else -> viewModel.selectWorkspace(homeWorkspace)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = TerminalVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isFullOverlayOpen) {
                ModernTopAppBar(
                    uiState = uiState,
                    onHealthClick = { viewModel.toggleLiveHealthModal(!uiState.showLiveHealthModal) },
                    onSwitchToClassic = { viewModel.setUseModernUi(false) },
                    onSecretParentGesture = viewModel::triggerSecretParentGesture
                )
            }
        },
        bottomBar = {
            if (!isFullOverlayOpen) {
                ModernBottomNavBar(
                    activeWorkspace = uiState.activeWorkspace,
                    policy = effectivePolicy,
                    isHealthModalOpen = uiState.showLiveHealthModal,
                    logsCount = scanLogs.size,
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
                        colors = listOf(TerminalVoid, Color(0xFF0A1222), TerminalVoid)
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
                    onDownloadReport = onDownloadFinanceReport,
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
                HardwareMetricDetailWindowScreen(
                    uiState = uiState,
                    onSelectMetric = viewModel::selectHealthMetric,
                    onCloseWindow = viewModel::closeMetricDetailWindow,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                )
            } else if (uiState.showLiveHealthModal) {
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
                        ModernHomePane(
                            uiState = uiState,
                            policy = effectivePolicy,
                            logsCount = scanLogs.size,
                            onRunScan = viewModel::runFullTerminalScan,
                            onOpenCleanOptimize = viewModel::openCleanOptimizeSheet,
                            onOpenHealth = { viewModel.openLiveHealthWithMetric(HealthMetricFocus.ALL) },
                            onOpenChecks = { viewModel.selectWorkspace(LinuxWorkspace.MODULES) },
                            onOpenReports = { viewModel.selectWorkspace(LinuxWorkspace.REPORTS) },
                            onOpenFinance = { viewModel.toggleSmartFinanceModal(true) },
                            onOpenVoiceChanger = { viewModel.toggleVoiceChangerModal(true) },
                            onOpenBotSetup = viewModel::openBotSetupForm,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        )
                    }

                    LinuxWorkspace.MODULES -> {
                        ModernChecksPane(
                            modules = uiState.auditModules,
                            isScanning = uiState.isScanning,
                            scanProgressPct = uiState.scanProgressPct,
                            scanProgressText = uiState.scanProgressText,
                            onRunScan = viewModel::runFullTerminalScan,
                            onScanSingleModule = viewModel::scanSingleModule,
                            onInspectModule = viewModel::openModuleDetail,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 820.dp)
                        )
                    }

                    LinuxWorkspace.REPORTS -> {
                        ForensicReportsPane(
                            scanLogs = scanLogs,
                            combinedLogText = viewModel.buildCombinedLogFileText(scanLogs),
                            onDownloadLogClick = onDownloadScanLog,
                            onShareLogClick = {
                                val combinedText = viewModel.buildCombinedLogFileText(scanLogs)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "CyberGuard Security & Health Report")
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
                        ModernToolsAndSettingsPane(
                            uiState = uiState,
                            policy = effectivePolicy,
                            onOpenFinance = { viewModel.toggleSmartFinanceModal(true) },
                            onOpenVoiceChanger = { viewModel.toggleVoiceChangerModal(true) },
                            onOpenBotSetup = viewModel::openBotSetupForm,
                            onBotTokenChange = viewModel::updateBotToken,
                            onChatIdChange = viewModel::updateChatId,
                            onSubmitBot = viewModel::submitAuthConfig,
                            onTestBot = viewModel::testTelegramConnection,
                            onBackToHome = { viewModel.selectWorkspace(homeWorkspace) },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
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
private fun ModernTopAppBar(
    uiState: CyberGuardUiState,
    onHealthClick: () -> Unit,
    onSwitchToClassic: () -> Unit,
    onSecretParentGesture: () -> Unit
) {
    var brandTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0C1527), TerminalHeaderBg)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        brandTapCount = if (now - lastTapMs > 3000L) 1 else brandTapCount + 1
                        lastTapMs = now
                        if (brandTapCount >= 5) {
                            brandTapCount = 0
                            onSecretParentGesture()
                        }
                    }
                    .testTag("modern_header_brand"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    PhosphorEmerald.copy(alpha = 0.24f),
                                    CyberCyan.copy(alpha = 0.16f)
                                )
                            )
                        )
                        .border(1.dp, PhosphorEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = PhosphorEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "CyberGuard",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldBadgeBg)
                                .border(1.dp, PhosphorEmerald.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                color = PhosphorEmerald,
                                fontSize = 9.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = "Security & Care",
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
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(11.dp),
                        color = CyanBadgeBg,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Parent Hub",
                                tint = CyberCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Compact 1-tap Classic View Switch Button (always visible, no scrolling needed)
                Surface(
                    onClick = onSwitchToClassic,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("header_switch_ui_button"),
                    shape = RoundedCornerShape(11.dp),
                    color = TerminalCardElevated,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = "Switch to Classic layout",
                            tint = CyanLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Classic",
                            color = CyanLight,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                val healthScore = uiState.hangDiagnosisCard.healthScore
                val healthColor = when {
                    healthScore >= 85 -> PhosphorEmerald
                    healthScore >= 65 -> AmberWarning
                    else -> ThreatRed
                }

                Surface(
                    onClick = onHealthClick,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("live_health_monitor_button"),
                    shape = RoundedCornerShape(11.dp),
                    color = if (uiState.showLiveHealthModal) healthColor else TerminalCardElevated,
                    border = BorderStroke(1.dp, healthColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = "Phone Health",
                            tint = if (uiState.showLiveHealthModal) Color.Black else healthColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$healthScore%",
                            color = if (uiState.showLiveHealthModal) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = TerminalBorder.copy(alpha = 0.55f), thickness = 1.dp)
    }
}

@Composable
private fun ModernBottomNavBar(
    activeWorkspace: LinuxWorkspace,
    policy: ChildFeaturePolicy,
    isHealthModalOpen: Boolean,
    logsCount: Int,
    onSelectWorkspace: (LinuxWorkspace) -> Unit
) {
    NavigationBar(
        containerColor = TerminalHeaderBg,
        contentColor = Color.White,
        windowInsets = WindowInsets.navigationBars,
        tonalElevation = 0.dp
    ) {
        val navItemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = PhosphorEmerald,
            selectedTextColor = Color.White,
            indicatorColor = EmeraldBadgeBg,
            unselectedIconColor = SlateMuted,
            unselectedTextColor = SlateMuted
        )

        if (policy.workstationEnabled) {
            val selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.WORKSTATION
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectWorkspace(LinuxWorkspace.WORKSTATION) },
                icon = {
                    Icon(
                        imageVector = if (selected) Icons.Filled.Shield else Icons.Outlined.Shield,
                        contentDescription = "Home"
                    )
                },
                label = {
                    Text("Home", fontFamily = CleanUiFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                },
                colors = navItemColors,
                modifier = Modifier.testTag("tab_console_button")
            )
        }

        if (policy.modulesEnabled) {
            val selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.MODULES
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectWorkspace(LinuxWorkspace.MODULES) },
                icon = {
                    Icon(
                        imageVector = if (selected) Icons.Filled.Security else Icons.Outlined.Security,
                        contentDescription = "Checks"
                    )
                },
                label = {
                    Text("Checks", fontFamily = CleanUiFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                },
                colors = navItemColors,
                modifier = Modifier.testTag("tab_modules_button")
            )
        }

        if (policy.reportsEnabled) {
            val selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.REPORTS
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectWorkspace(LinuxWorkspace.REPORTS) },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Article,
                        contentDescription = "Reports"
                    )
                },
                label = {
                    Text(
                        text = if (logsCount > 0) "Reports ($logsCount)" else "Reports",
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                },
                colors = navItemColors,
                modifier = Modifier.testTag("tab_logfile_button")
            )
        }

        if (policy.botApiEnabled) {
            val selected = !isHealthModalOpen && activeWorkspace == LinuxWorkspace.BOT_CONFIG
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectWorkspace(LinuxWorkspace.BOT_CONFIG) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Tools"
                    )
                },
                label = {
                    Text("Tools", fontFamily = CleanUiFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                },
                colors = navItemColors,
                modifier = Modifier.testTag("tab_bot_button")
            )
        }
    }
}

@Composable
private fun ModernHomePane(
    uiState: CyberGuardUiState,
    policy: ChildFeaturePolicy,
    logsCount: Int,
    onRunScan: () -> Unit,
    onOpenCleanOptimize: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenChecks: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenVoiceChanger: () -> Unit,
    onOpenBotSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showActivityLog by rememberSaveable { mutableStateOf(false) }

    val highRiskApps = uiState.latestDetectedApps.count { it.riskLevel == "HIGH_RISK" }
    val advisoryApps = uiState.latestDetectedApps.count { it.riskLevel != "HIGH_RISK" }
    val totalThreats = highRiskApps + uiState.latestFileHits.size
    val totalAdvisories = advisoryApps + uiState.latestAdvisories.size
    val checkedCleanOrWarn = uiState.auditModules.count {
        it.status == ModuleAuditStatus.CLEAN || it.status == ModuleAuditStatus.WARNING
    }
    val criticalCount = uiState.auditModules.count { it.status == ModuleAuditStatus.CRITICAL }
    val warningCount = uiState.auditModules.count { it.status == ModuleAuditStatus.WARNING }
    val healthScore = uiState.hangDiagnosisCard.healthScore

    val heroAccent = when {
        uiState.isScanning -> CyberCyan
        totalThreats > 0 || criticalCount > 0 || uiState.isStatOverallThreat -> ThreatRed
        totalAdvisories > 0 || warningCount > 0 -> AmberWarning
        else -> PhosphorEmerald
    }

    val heroSecondary = when {
        uiState.isScanning -> PhosphorEmerald
        totalThreats > 0 || criticalCount > 0 || uiState.isStatOverallThreat -> AmberWarning
        totalAdvisories > 0 || warningCount > 0 -> CyberCyan
        else -> CyberCyan
    }

    val statusPillText = when {
        uiState.isScanning -> "SCANNING ACTIVE"
        totalThreats > 0 || criticalCount > 0 -> "THREAT ALERT"
        totalAdvisories > 0 || warningCount > 0 -> "ADVISORY CHECK"
        uiState.latestAppsAuditedCount > 0 -> "SYSTEM PROTECTED"
        else -> "READY TO SCAN"
    }

    val heroHeadline = when {
        uiState.isScanning -> "Scanning Your Phone..."
        totalThreats > 0 || criticalCount > 0 -> "Threats Found ($totalThreats)"
        totalAdvisories > 0 || warningCount > 0 -> "Minor Checks Suggested"
        uiState.latestAppsAuditedCount > 0 -> "Your Phone is Protected"
        else -> "Full Security & Speed Guard"
    }

    val heroSubline = when {
        uiState.isScanning -> uiState.scanProgressText
        totalThreats > 0 -> "$highRiskApps risky app(s) detected. Review & uninstall now."
        totalAdvisories > 0 -> "Core protection active • $totalAdvisories advisory note(s) found"
        uiState.latestAppsAuditedCount > 0 ->
            "${uiState.latestAppsAuditedCount} apps & ${uiState.latestFilesScannedCount} files verified safe"
        else -> "1-tap scan for spyware, privacy security, junk & lag fixes."
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (uiState.scanProgressPct.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "modern_scan_progress"
    )

    val dialTarget = if (uiState.isScanning) {
        (uiState.scanProgressPct.coerceIn(0, 100)) / 100f
    } else {
        (healthScore.coerceIn(0, 100)) / 100f
    }
    val animatedDial by animateFloatAsState(
        targetValue = dialTarget,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "modern_hero_dial"
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Flagship Atmospheric Hero Gauge Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            heroAccent.copy(alpha = 0.16f),
                            Color(0xFF0E1A31),
                            TerminalCardBg
                        )
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                heroAccent.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.12f),
                            radius = size.width * 0.58f
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.58f
                    )
                }
                .border(1.dp, heroAccent.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(heroAccent.copy(alpha = 0.14f))
                        .border(1.dp, heroAccent.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(heroAccent)
                    )
                    Text(
                        text = statusPillText,
                        color = heroAccent,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (policy.modulesEnabled) {
                    Surface(
                        onClick = onOpenChecks,
                        shape = RoundedCornerShape(50),
                        color = TerminalWindowBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Text(
                            text = "$checkedCleanOrWarn / ${uiState.auditModules.size} Checks",
                            color = SlateText,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Custom Canvas 270-degree Precision Arc Dial
            Box(
                modifier = Modifier.size(168.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    val strokePx = 13.dp.toPx()
                    val glowStrokePx = 22.dp.toPx()
                    val arcInset = glowStrokePx / 2f
                    val arcSize = Size(size.width - glowStrokePx, size.height - glowStrokePx)
                    val topLeft = Offset(arcInset, arcInset)

                    // Subtle radial tick ring
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val tickOuterR = (arcSize.width / 2f) + 7.dp.toPx()
                    val tickInnerR = tickOuterR - 4.dp.toPx()
                    val tickCount = 28
                    for (i in 0..tickCount) {
                        val deg = 135f + (270f * i / tickCount)
                        val rad = Math.toRadians(deg.toDouble())
                        val activeTick = (i.toFloat() / tickCount) <= animatedDial
                        drawLine(
                            color = if (activeTick) heroAccent.copy(alpha = 0.75f) else Color(0xFF23324D),
                            start = Offset(
                                center.x + (tickInnerR * cos(rad)).toFloat(),
                                center.y + (tickInnerR * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (tickOuterR * cos(rad)).toFloat(),
                                center.y + (tickOuterR * sin(rad)).toFloat()
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Background Track
                    drawArc(
                        color = Color(0xFF1A2742),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    val activeSweep = (270f * animatedDial).coerceAtLeast(if (animatedDial > 0f) 4f else 0f)
                    if (activeSweep > 0f) {
                        // Soft Glow Halo
                        drawArc(
                            color = heroAccent.copy(alpha = 0.22f),
                            startAngle = 135f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
                        )
                        // Vibrant Gradient Progress Arc
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(heroAccent, heroSecondary)
                            ),
                            startAngle = 135f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = when {
                            totalThreats > 0 || criticalCount > 0 -> Icons.Outlined.WarningAmber
                            uiState.isScanning -> Icons.Filled.Security
                            else -> Icons.Filled.CheckCircle
                        },
                        contentDescription = "Protection Score",
                        tint = heroAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (uiState.isScanning) "${uiState.scanProgressPct}%" else "$healthScore%",
                        color = Color.White,
                        fontSize = 34.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(heroAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (uiState.isScanning) "SCANNING" else uiState.hangDiagnosisCard.healthGrade,
                            color = heroAccent,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = heroHeadline,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = heroSubline,
                    color = SlateText,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }

            // Live Compact Telemetry Bar (RAM | Temp | Apps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalWindowBg.copy(alpha = 0.72f))
                    .border(1.dp, TerminalBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroTelemetryStat(
                    label = "RAM USED",
                    value = "${uiState.ramUsagePct}%",
                    valueColor = if (uiState.ramUsagePct >= 82) AmberWarning else PhosphorEmerald,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(TerminalBorder)
                )
                HeroTelemetryStat(
                    label = "TEMP",
                    value = uiState.batteryTempText,
                    valueColor = if (uiState.batteryTempC >= 40f) AmberWarning else CyanLight,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(TerminalBorder)
                )
                HeroTelemetryStat(
                    label = "APPS SAFE",
                    value = if (uiState.latestAppsAuditedCount > 0) "${uiState.latestAppsAuditedCount}" else "Ready",
                    valueColor = if (highRiskApps > 0) ThreatRed else Color.White,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = uiState.isScanning,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CyberCyan,
                        trackColor = Color(0xFF1E293B)
                    )
                    Text(
                        text = "${uiState.scanProgressPct}% Complete",
                        color = CyanLight,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            // Primary Gradient Action CTA
            Surface(
                onClick = onRunScan,
                enabled = !uiState.isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("run_scan_button"),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = if (uiState.isScanning) {
                                    listOf(
                                        PhosphorEmerald.copy(alpha = 0.35f),
                                        CyberCyan.copy(alpha = 0.35f)
                                    )
                                } else {
                                    listOf(PhosphorEmerald, CyberCyan)
                                }
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF041019),
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = if (uiState.isScanning) {
                                "Scanning System... ${uiState.scanProgressPct}%"
                            } else {
                                "Scan Phone Now"
                            },
                            color = Color(0xFF041019),
                            fontSize = 15.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            if (totalThreats > 0 && !uiState.isScanning && policy.reportsEnabled) {
                OutlinedButton(
                    onClick = onOpenReports,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ThreatRed.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ThreatRed.copy(alpha = 0.1f),
                        contentColor = ThreatRed
                    )
                ) {
                    Text(
                        text = "View & Remove Threats ($totalThreats)",
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 2. Big Quick Shortcuts Bento Hub
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quick Shortcuts",
                color = Color.White,
                fontSize = 17.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Tap any card to open",
                color = SlateMuted,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily
            )
        }

        // Row 1: Boost & Clean + Phone Health (Big 158dp+ Bento Cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val junkBytes = uiState.junkCleanSummary.totalCleanableBytes
            ModernBigBentoShortcutCard(
                icon = Icons.Outlined.CleaningServices,
                badgeText = if (junkBytes > 0L) "CLEANABLE" else "RAM ${uiState.ramUsagePct}%",
                title = "Boost & Clean",
                metricText = if (junkBytes > 0L) {
                    "${formatBytesReadable(junkBytes)} junk ready"
                } else {
                    "${100 - uiState.ramUsagePct}% RAM free"
                },
                progress = (uiState.ramUsagePct.coerceIn(5, 100)) / 100f,
                ctaText = "Clean Now",
                accentColor = PhosphorEmerald,
                gradientTop = Color(0xFF073126),
                onClick = onOpenCleanOptimize,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_clean_optimize_button")
            )

            ModernBigBentoShortcutCard(
                icon = Icons.Outlined.MonitorHeart,
                badgeText = "${uiState.batteryPct}% BAT",
                title = "Phone Health",
                metricText = "Score $healthScore% • ${uiState.batteryTempText}",
                progress = (healthScore.coerceIn(5, 100)) / 100f,
                ctaText = "Live Stats",
                accentColor = CyberCyan,
                gradientTop = Color(0xFF092A41),
                onClick = onOpenHealth,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hang_diagnosis_card")
            )
        }

        // Row 2: 12 Security Checks + Threat & Scan Reports (Big 158dp+ Bento Cards)
        if (policy.modulesEnabled || policy.reportsEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (policy.modulesEnabled) {
                    val checksAccent = if (criticalCount > 0) ThreatRed else Color(0xFF38BDF8)
                    ModernBigBentoShortcutCard(
                        icon = Icons.Outlined.Security,
                        badgeText = if (criticalCount > 0) "$criticalCount RISK" else "$checkedCleanOrWarn/12 OK",
                        title = "Security Checks",
                        metricText = if (criticalCount > 0) {
                            "$criticalCount issue(s) found"
                        } else {
                            "$checkedCleanOrWarn of 12 active"
                        },
                        progress = (checkedCleanOrWarn.coerceIn(1, 12)) / 12f,
                        ctaText = "Inspect All",
                        accentColor = checksAccent,
                        gradientTop = if (criticalCount > 0) Color(0xFF3B1121) else Color(0xFF0F2142),
                        onClick = onOpenChecks,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_checks")
                    )
                }

                if (policy.reportsEnabled) {
                    val reportsAccent = if (totalThreats > 0) ThreatRed else AmberWarning
                    ModernBigBentoShortcutCard(
                        icon = Icons.AutoMirrored.Outlined.Article,
                        badgeText = "$logsCount SAVED",
                        title = "Threat Reports",
                        metricText = if (totalThreats > 0) {
                            "$totalThreats threat(s) logged"
                        } else if (logsCount > 0) {
                            "$logsCount audit log(s)"
                        } else {
                            "Scan to save logs"
                        },
                        progress = if (logsCount > 0) 1f else 0.25f,
                        ctaText = "View Reports",
                        accentColor = reportsAccent,
                        gradientTop = if (totalThreats > 0) Color(0xFF381320) else Color(0xFF30210A),
                        onClick = onOpenReports,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_reports")
                    )
                }
            }
        }

        // 3. Big Featured Tool Shortcuts Right on Home
        val hasFeaturedTools = policy.smartFinanceEnabled || policy.voiceChangerEnabled || policy.telegramBotEnabled
        if (hasFeaturedTools) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Featured Tools",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "1-Tap Access",
                    color = EmeraldLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            if (policy.smartFinanceEnabled) {
                ModernFeaturedWideShortcutCard(
                    icon = Icons.Filled.AccountBalanceWallet,
                    badgeText = "PERSONAL FINANCE HUB",
                    title = "Smart Personal Finance",
                    subtitle = "Income, expenses, monthly budgets & Cloud Sync",
                    ctaText = "Open",
                    accentColor = PhosphorEmerald,
                    gradientColors = listOf(Color(0xFF063427), Color(0xFF0E213A), TerminalCardBg),
                    onClick = onOpenFinance,
                    modifier = Modifier.testTag("home_shortcut_finance")
                )
            }

            if (policy.voiceChangerEnabled && policy.telegramBotEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModernBigBentoShortcutCard(
                        icon = Icons.Filled.GraphicEq,
                        badgeText = "AUDIO FX",
                        title = "Voice Changer",
                        metricText = "Real-time voice effects",
                        progress = 0.85f,
                        ctaText = "Launch",
                        accentColor = CyberCyan,
                        gradientTop = Color(0xFF092A46),
                        onClick = onOpenVoiceChanger,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_voice_changer")
                    )

                    val botAccent = if (uiState.isBotConfigured) PhosphorEmerald else AmberWarning
                    ModernBigBentoShortcutCard(
                        icon = Icons.AutoMirrored.Outlined.Send,
                        badgeText = if (uiState.isBotConfigured) "CONNECTED" else "OPTIONAL",
                        title = "Telegram Alerts",
                        metricText = if (uiState.isBotConfigured) {
                            uiState.botStatusText
                        } else {
                            "Instant threat reports"
                        },
                        progress = if (uiState.isBotConfigured) 1f else 0.3f,
                        ctaText = if (uiState.isBotConfigured) "Manage" else "Setup Bot",
                        accentColor = botAccent,
                        gradientTop = if (uiState.isBotConfigured) Color(0xFF073026) else Color(0xFF2E220D),
                        onClick = onOpenBotSetup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_telegram_bot")
                    )
                }
            } else {
                if (policy.voiceChangerEnabled) {
                    ModernFeaturedWideShortcutCard(
                        icon = Icons.Filled.GraphicEq,
                        badgeText = "AUDIO STUDIO",
                        title = "Voice Changer",
                        subtitle = "Transform audio & apply real-time voice effects",
                        ctaText = "Launch",
                        accentColor = CyberCyan,
                        gradientColors = listOf(Color(0xFF082B46), Color(0xFF101C36), TerminalCardBg),
                        onClick = onOpenVoiceChanger,
                        modifier = Modifier.testTag("home_shortcut_voice_changer")
                    )
                }
                if (policy.telegramBotEnabled) {
                    val botAccent = if (uiState.isBotConfigured) PhosphorEmerald else AmberWarning
                    ModernFeaturedWideShortcutCard(
                        icon = Icons.AutoMirrored.Outlined.Send,
                        badgeText = if (uiState.isBotConfigured) "ONLINE" else "REMOTE ALERTS",
                        title = "Telegram Security Alerts",
                        subtitle = if (uiState.isBotConfigured) {
                            "Connected (${uiState.botStatusText}) • Sends scan alerts"
                        } else {
                            "Optional • Receive instant scan reports on Telegram"
                        },
                        ctaText = if (uiState.isBotConfigured) "Manage" else "Setup",
                        accentColor = botAccent,
                        gradientColors = listOf(Color(0xFF281F0C), Color(0xFF111B31), TerminalCardBg),
                        onClick = onOpenBotSetup,
                        modifier = Modifier.testTag("home_shortcut_telegram_bot")
                    )
                }
            }
        }

        // 4. Optional Collapsible Live Activity Log (kept hidden by default so UI stays clean)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TerminalCardBg)
                .border(1.dp, TerminalBorder.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { showActivityLog = !showActivityLog }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Live Scan Activity Log (Advanced)",
                        color = SlateText,
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (showActivityLog) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (showActivityLog) "Hide live log" else "Show live log",
                    tint = SlateMuted
                )
            }

            AnimatedVisibility(
                visible = showActivityLog,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                WarpTerminalStreamPane(
                    lines = uiState.consoleLines,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroTelemetryStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = SlateMuted,
            fontSize = 9.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModernBigBentoShortcutCard(
    icon: ImageVector,
    badgeText: String,
    title: String,
    metricText: String,
    progress: Float,
    ctaText: String,
    accentColor: Color,
    gradientTop: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 160.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(gradientTop, TerminalCardBg)
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.12f),
                            radius = size.width * 0.55f
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.12f),
                        radius = size.width * 0.55f
                    )
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = accentColor,
                        fontSize = 9.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metricText,
                    color = SlateText.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = TerminalWindowBg.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$ctaText →",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ModernFeaturedWideShortcutCard(
    icon: ImageVector,
    badgeText: String,
    title: String,
    subtitle: String,
    ctaText: String,
    accentColor: Color,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .background(Brush.horizontalGradient(colors = gradientColors))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(27.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = badgeText,
                    color = accentColor,
                    fontSize = 9.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = SlateText.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "$ctaText →",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

private fun friendlyModuleTitle(item: AuditModuleItem): String {
    return when (item.id) {
        "kernel_root" -> "System Integrity & Root Check"
        "adb_sec" -> "USB Debugging & Accessibility"
        "hw_telemetry" -> "Memory & Battery Status"
        "net_tunnel" -> "Network, IP & VPN Safety"
        "tcp_backdoors" -> "Hidden Port Protection"
        "doh_dns" -> "Safe Browsing & Encrypted DNS"
        "pkg_audit" -> "Installed Apps & Spyware Check"
        "file_heuristics" -> "Downloads & APK Virus Scan"
        "storage_io" -> "Storage Space & Speed"
        "ram_thermal" -> "RAM Pressure & Heating"
        "uptime_load" -> "Background Apps & Uptime"
        "battery_sensors" -> "Battery Health & Sensors"
        else -> item.title
    }
}

@Composable
private fun ModernChecksPane(
    modules: List<AuditModuleItem>,
    isScanning: Boolean,
    scanProgressPct: Int,
    scanProgressText: String,
    onRunScan: () -> Unit,
    onScanSingleModule: (String) -> Unit,
    onInspectModule: (AuditModuleItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by rememberSaveable { mutableStateOf(ModernChecksFilter.ALL) }
    val issuesCount = modules.count {
        it.status == ModuleAuditStatus.WARNING || it.status == ModuleAuditStatus.CRITICAL
    }

    val filteredModules = when (activeFilter) {
        ModernChecksFilter.ALL -> modules
        ModernChecksFilter.ISSUES -> modules.filter {
            it.status == ModuleAuditStatus.WARNING || it.status == ModuleAuditStatus.CRITICAL
        }
        ModernChecksFilter.SECURITY -> modules.filter { it.category == ModuleCategory.SECURITY }
        ModernChecksFilter.HEALTH -> modules.filter { it.category == ModuleCategory.HEALTH_HANG }
    }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val bannerAccent = if (issuesCount > 0) AmberWarning else PhosphorEmerald
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(bannerAccent.copy(alpha = 0.14f), TerminalCardBg)
                    )
                )
                .border(1.dp, bannerAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "12 Security & Health Checks",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (issuesCount > 0) {
                        "$issuesCount check(s) need review • Tap item for details"
                    } else {
                        "Tap any check to scan individually or view details"
                    },
                    color = SlateText.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )
            }
            Button(
                onClick = onRunScan,
                enabled = !isScanning,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhosphorEmerald,
                    contentColor = Color(0xFF041019)
                ),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("scan_all_12_modules_button")
            ) {
                Text(
                    text = if (isScanning) "$scanProgressPct%" else "Scan All",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
        }

        if (isScanning) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TerminalCardBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = scanProgressText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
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
                LinearProgressIndicator(
                    progress = { (scanProgressPct.coerceIn(0, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = PhosphorEmerald,
                    trackColor = Color(0xFF1E293B)
                )
            }
        }

        // Clean Filter Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModernFilterChip(
                label = "All (${modules.size})",
                selected = activeFilter == ModernChecksFilter.ALL,
                onClick = { activeFilter = ModernChecksFilter.ALL },
                modifier = Modifier.weight(1f)
            )
            ModernFilterChip(
                label = "Issues ($issuesCount)",
                selected = activeFilter == ModernChecksFilter.ISSUES,
                onClick = { activeFilter = ModernChecksFilter.ISSUES },
                modifier = Modifier.weight(1f)
            )
            ModernFilterChip(
                label = "Security",
                selected = activeFilter == ModernChecksFilter.SECURITY,
                onClick = { activeFilter = ModernChecksFilter.SECURITY },
                modifier = Modifier.weight(1f)
            )
            ModernFilterChip(
                label = "Speed",
                selected = activeFilter == ModernChecksFilter.HEALTH,
                onClick = { activeFilter = ModernChecksFilter.HEALTH },
                modifier = Modifier.weight(1f)
            )
        }

        if (filteredModules.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TerminalCardBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = PhosphorEmerald,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No Issues Detected",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "All checks in this category look healthy.",
                        color = SlateMuted,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("audit_modules_box"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredModules, key = { it.id }) { item ->
                    val (badgeColor, badgeLabel, icon) = when (item.status) {
                        ModuleAuditStatus.STANDBY -> Triple(SlateMuted, "Ready", Icons.Outlined.Schedule)
                        ModuleAuditStatus.SCANNING -> Triple(CyberCyan, "Checking", Icons.Outlined.Schedule)
                        ModuleAuditStatus.CLEAN -> Triple(PhosphorEmerald, "Safe", Icons.Outlined.CheckCircle)
                        ModuleAuditStatus.WARNING -> Triple(AmberWarning, "Check", Icons.Outlined.WarningAmber)
                        ModuleAuditStatus.CRITICAL -> Triple(ThreatRed, "Risk", Icons.Outlined.ErrorOutline)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(badgeColor.copy(alpha = 0.08f), TerminalCardBg)
                                )
                            )
                            .border(
                                1.dp,
                                if (item.status == ModuleAuditStatus.CRITICAL || item.status == ModuleAuditStatus.WARNING) {
                                    badgeColor.copy(alpha = 0.45f)
                                } else {
                                    TerminalBorder.copy(alpha = 0.7f)
                                },
                                RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = !isScanning) { onScanSingleModule(item.id) }
                            .padding(14.dp)
                            .testTag("module_card_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(11.dp))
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
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = friendlyModuleTitle(item),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.detail,
                                color = SlateMuted,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.15f))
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
                                    .heightIn(min = 34.dp)
                                    .testTag("inspect_module_${item.id}"),
                                shape = RoundedCornerShape(8.dp),
                                color = TerminalCardElevated
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "Details",
                                        tint = CyanLight,
                                        modifier = Modifier.size(13.dp)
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
}

@Composable
private fun ModernFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 38.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CyanBadgeBg else TerminalCardBg,
        border = BorderStroke(1.dp, if (selected) CyberCyan else TerminalBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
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
private fun ModernToolsAndSettingsPane(
    uiState: CyberGuardUiState,
    policy: ChildFeaturePolicy,
    onOpenFinance: () -> Unit,
    onOpenVoiceChanger: () -> Unit,
    onOpenBotSetup: () -> Unit,
    onBotTokenChange: (String) -> Unit,
    onChatIdChange: (String) -> Unit,
    onSubmitBot: () -> Unit,
    onTestBot: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isBotSetupExpanded && policy.telegramBotEnabled) {
        BotDaemonConfigPane(
            botToken = uiState.inputBotToken,
            chatId = uiState.inputChatId,
            isBotConfigured = uiState.isBotConfigured,
            isSetupExpanded = true,
            showError = uiState.showAuthError,
            errorMessage = uiState.authErrorMessage,
            botTestStatusMessage = uiState.botTestStatusMessage,
            isBotTestSuccess = uiState.isBotTestSuccess,
            isTestingBot = uiState.isTestingBot,
            botStatusText = uiState.botStatusText,
            isBotOnline = uiState.botBadgeState == BotBadgeState.ONLINE,
            showTelegramBotSection = true,
            onOpenSetupClick = onOpenBotSetup,
            onBotTokenChange = onBotTokenChange,
            onChatIdChange = onChatIdChange,
            onSubmit = onSubmitBot,
            onTestBotClick = onTestBot,
            onGoToWorkstation = onBackToHome,
            financeSectionContent = {},
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Tools & API",
                color = Color.White,
                fontSize = 20.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Manage utility apps & remote security alerts",
                color = SlateMuted,
                fontSize = 12.sp,
                fontFamily = CleanUiFontFamily
            )
        }

        // Section 1: Everyday Utilities
        if (policy.smartFinanceEnabled || policy.voiceChangerEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "UTILITY APPS",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )

                if (policy.smartFinanceEnabled) {
                    ModernToolRowCard(
                        icon = Icons.Filled.AccountBalanceWallet,
                        title = "Smart Personal Finance",
                        subtitle = "Track daily income, expenses, budgets & sync",
                        accentColor = PhosphorEmerald,
                        buttonLabel = "Open",
                        onClick = onOpenFinance,
                        modifier = Modifier.testTag("open_smart_finance_button")
                    )
                }

                if (policy.voiceChangerEnabled) {
                    ModernToolRowCard(
                        icon = Icons.Filled.GraphicEq,
                        title = "Voice Changer",
                        subtitle = "Transform audio & apply real-time voice effects",
                        accentColor = CyberCyan,
                        buttonLabel = "Open",
                        onClick = onOpenVoiceChanger,
                        modifier = Modifier.testTag("open_voice_changer_button")
                    )
                }
            }
        }

        // Section 2: Remote Security Alerts
        if (policy.telegramBotEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "REMOTE ALERTS",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
                ModernToolRowCard(
                    icon = Icons.AutoMirrored.Outlined.Send,
                    title = "Telegram Security Alerts",
                    subtitle = if (uiState.isBotConfigured) {
                        "Connected (${uiState.botStatusText}) • Sends scan alerts"
                    } else {
                        "Optional • Receive instant scan reports on Telegram"
                    },
                    accentColor = if (uiState.isBotConfigured) PhosphorEmerald else AmberWarning,
                    buttonLabel = if (uiState.isBotConfigured) "Edit" else "Setup",
                    onClick = onOpenBotSetup,
                    modifier = Modifier.testTag("set_now_bot_button")
                )
            }
        }

        // Section 3: UpComing API Notice (shown when all Bot/Utility APIs are pending or locked by policy)
        if (!policy.telegramBotEnabled && !policy.smartFinanceEnabled && !policy.voiceChangerEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CyanBadgeBg.copy(alpha = 0.55f), TerminalCardBg)
                        )
                    )
                    .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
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
}

@Composable
private fun ModernToolRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    buttonLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.12f), TerminalCardBg)
                    )
                )
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = SlateText.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "$buttonLabel →",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
