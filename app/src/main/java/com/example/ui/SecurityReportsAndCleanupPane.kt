package com.example.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.example.data.ScanLogEntity
import com.example.domain.CleanExecutionResult
import com.example.domain.DetectedAppThreat
import com.example.domain.JunkCleanSummary
import com.example.domain.LiveHardwareDetails
import com.example.domain.ModuleReportSnapshot
import com.example.ui.theme.AmberBadgeBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CleanUiFontFamily
import com.example.ui.theme.CyanBadgeBg
import com.example.ui.theme.CyanLight
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.RedButtonBg
import com.example.ui.theme.RedButtonBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCardBg
import com.example.ui.theme.TerminalCardElevated
import com.example.ui.theme.TerminalConsoleBg
import com.example.ui.theme.TerminalHeaderBg
import com.example.ui.theme.TerminalWindowBg
import com.example.ui.theme.ThreatRed
import java.util.Locale

internal fun formatBytesReadable(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

internal fun launchAppUninstall(context: Context, packageName: String) {
    val cleanPkg = packageName.trim()
    if (cleanPkg.isBlank() || cleanPkg == context.packageName) {
        Toast.makeText(context, "Cannot uninstall this package directly", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_DELETE, "package:$cleanPkg".toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        openAppSettingsDetails(context, cleanPkg)
    }
}

internal fun openAppSettingsDetails(context: Context, packageName: String) {
    val cleanPkg = packageName.trim()
    if (cleanPkg.isBlank() || cleanPkg == "system_server" || cleanPkg.startsWith("/")) {
        Toast.makeText(context, "System service cannot be opened in App Info", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:$cleanPkg".toUri()
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Could not open App Settings", Toast.LENGTH_SHORT).show()
    }
}

internal fun openDeveloperAdbSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

internal fun openNetworkDnsSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

internal fun openSystemStorageCleaner(context: Context) {
    val primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
        Intent(StorageManager.ACTION_MANAGE_STORAGE)
    } else {
        Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
    }.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(primaryIntent)
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}

/**
 * Compact Security + Clean & Optimize summary strip on the Workstation dashboard.
 * Surfaces active malware/spyware/advisory counts, audited apps, and instant Cleanup trigger.
 */
@Composable
fun SecuritySummaryBannerCard(
    uiState: CyberGuardUiState,
    onOpenReports: () -> Unit,
    onOpenCleanOptimize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val highRiskApps = uiState.latestDetectedApps.count { it.riskLevel == "HIGH_RISK" }
    val advisoryApps = uiState.latestDetectedApps.count { it.riskLevel != "HIGH_RISK" }
    val totalThreats = highRiskApps + uiState.latestFileHits.size
    val totalAdvisories = advisoryApps + uiState.latestAdvisories.size
    val warningModules = uiState.auditModules.count {
        it.status == ModuleAuditStatus.WARNING || it.status == ModuleAuditStatus.CRITICAL
    }

    val accentColor = when {
        totalThreats > 0 || uiState.isStatOverallThreat -> ThreatRed
        totalAdvisories > 0 || warningModules > 0 -> AmberWarning
        else -> PhosphorEmerald
    }

    val headline = when {
        totalThreats > 0 ->
            "ALERT: $totalThreats High-Risk Threat(s) • $highRiskApps Risky App(s)"
        totalAdvisories > 0 ->
            "Security: $totalAdvisories Advisory Note(s) • ${uiState.latestAppsAuditedCount} Apps Checked"
        uiState.latestAppsAuditedCount > 0 ->
            "12-Module Shield Active • ${uiState.latestAppsAuditedCount} Apps & ${uiState.latestFilesScannedCount} Files Clean"
        else ->
            "12-Module Security & RAM Optimizer Ready"
    }

    val subline = if (uiState.junkCleanSummary.totalCleanableBytes > 0L) {
        "Junk Ready: ${formatBytesReadable(uiState.junkCleanSummary.totalCleanableBytes)} • RAM ${uiState.ramUsagePct}% • DNS: ${uiState.latestDnsIntegrity.take(28)}"
    } else {
        "RAM ${uiState.ramUsagePct}% Free Boost Ready • Tap Details or Clean"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("security_summary_banner"),
        shape = RoundedCornerShape(10.dp),
        color = TerminalCardBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenReports),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (totalThreats > 0) Icons.Outlined.WarningAmber else Icons.Outlined.Shield,
                        contentDescription = "Security summary",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = headline,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subline,
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenReports,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .testTag("open_security_reports_chip"),
                    shape = RoundedCornerShape(8.dp),
                    color = CyanBadgeBg,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = CyanLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (totalThreats > 0) "Remove Threats ($totalThreats)" else "Threat Details",
                            color = if (totalThreats > 0) ThreatRed else CyanLight,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenCleanOptimize,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .testTag("open_clean_optimize_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldBadgeBg,
                    border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CleaningServices,
                            contentDescription = null,
                            tint = PhosphorEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Clean & Boost RAM",
                            color = PhosphorEmerald,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full 12-Module Security, Malware, Spyware & Remediation Section embedded in Report Cards.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportSecurityDetailsSection(
    report: ScanLogEntity,
    isNewestReport: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val detectedApps = androidx.compose.runtime.remember(report.detectedAppsJson) {
        CyberGuardViewModel.decodeDetectedAppsJson(report.detectedAppsJson)
    }
    val modules = androidx.compose.runtime.remember(report.moduleBreakdownJson) {
        CyberGuardViewModel.decodeModuleSnapshotsJson(report.moduleBreakdownJson)
    }
    val hasIssues = report.malwareHits > 0 ||
        detectedApps.any { it.riskLevel == "HIGH_RISK" } ||
        modules.any { it.status == "CRITICAL" || it.status == "WARNING" }

    var isModulesExpanded by rememberSaveable(report.id) {
        mutableStateOf(isNewestReport && hasIssues)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Security Audit KPI Strip
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A101E))
                .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SecurityMetricChip(
                label = "Apps: ${report.appsAuditedCount}",
                color = CyberCyan
            )
            SecurityMetricChip(
                label = "Sideloaded: ${report.sideloadedAppsCount}",
                color = if (report.sideloadedAppsCount > 0) AmberWarning else PhosphorEmerald
            )
            SecurityMetricChip(
                label = "Files: ${report.filesScanned}",
                color = SlateText
            )
            SecurityMetricChip(
                label = "Open Ports: ${report.openPortsCount}",
                color = if (report.openPortsCount > 0) ThreatRed else PhosphorEmerald
            )
            SecurityMetricChip(
                label = "Threats: ${report.malwareHits}",
                color = if (report.malwareHits > 0) ThreatRed else PhosphorEmerald
            )
            SecurityMetricChip(
                label = "DNS: ${report.dnsIntegrity.take(26)}",
                color = if (report.dnsIntegrity.contains("UNVERIFIED") || report.dnsIntegrity.contains("OFFLINE")) {
                    AmberWarning
                } else {
                    PhosphorEmerald
                }
            )
        }

        // Detected Malware / Spyware / Sideloaded Apps with Actionable Removal Controls
        if (detectedApps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF140B14))
                    .border(
                        1.dp,
                        if (detectedApps.any { it.riskLevel == "HIGH_RISK" }) {
                            ThreatRed.copy(alpha = 0.6f)
                        } else {
                            AmberWarning.copy(alpha = 0.55f)
                        },
                        RoundedCornerShape(8.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "🚨 Flagged Apps & Spyware Audit (${detectedApps.size})",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
                detectedApps.forEach { app ->
                    DetectedAppActionCard(
                        app = app,
                        onUninstallClick = { launchAppUninstall(context, app.packageName) },
                        onAppInfoClick = { openAppSettingsDetails(context, app.packageName) }
                    )
                }
            }
        }

        // Advisories & System Hardening Quick-Fixes
        if (report.advisoryList.isNotBlank() && report.advisoryList != "NONE") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmberBadgeBg.copy(alpha = 0.45f))
                    .border(1.dp, AmberWarning.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "⚠️ Security Advisories: ${report.advisoryList}",
                    color = AmberWarning,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (report.advisoryList.contains("ADB", ignoreCase = true) ||
                        report.advisoryList.contains("Dev", ignoreCase = true) ||
                        report.advisoryList.contains("Accessibility", ignoreCase = true)
                    ) {
                        SmallActionPillButton(
                            label = "Developer / Security Settings",
                            accentColor = AmberWarning,
                            onClick = { openDeveloperAdbSettings(context) }
                        )
                    }
                    if (report.dnsIntegrity.contains("UNVERIFIED", ignoreCase = true)) {
                        SmallActionPillButton(
                            label = "Private DNS Settings",
                            accentColor = CyberCyan,
                            onClick = { openNetworkDnsSettings(context) }
                        )
                    }
                }
            }
        }

        // Expandable 12-Module Detailed Audit Breakdown
        if (modules.isNotEmpty()) {
            val cleanCount = modules.count { it.status == "CLEAN" }
            val warnCount = modules.count { it.status == "WARNING" }
            val critCount = modules.count { it.status == "CRITICAL" }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A101E))
                    .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { isModulesExpanded = !isModulesExpanded }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🛡️ 12-Module Breakdown (${modules.size} Modules)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$cleanCount Clean • $warnCount Warning • $critCount Threat",
                            color = if (critCount > 0) ThreatRed else if (warnCount > 0) AmberWarning else PhosphorEmerald,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (isModulesExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isModulesExpanded) "Collapse 12-module breakdown" else "Expand 12-module breakdown",
                        tint = CyanLight,
                        modifier = Modifier.size(22.dp)
                    )
                }

                AnimatedVisibility(
                    visible = isModulesExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        modules.forEach { mod ->
                            ModuleSnapshotRowCard(mod = mod)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityMetricChip(
    label: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(5.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DetectedAppActionCard(
    app: DetectedAppThreat,
    onUninstallClick: () -> Unit,
    onAppInfoClick: () -> Unit
) {
    val isHighRisk = app.riskLevel == "HIGH_RISK"
    val accent = if (isHighRisk) ThreatRed else AmberWarning

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(TerminalCardBg)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    text = app.appName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.packageName} • Source: ${app.installerLabel}",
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
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (isHighRisk) "HIGH RISK" else "ADVISORY",
                    color = accent,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Text(
            text = "${app.category}: ${app.reason}",
            color = SlateText,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            lineHeight = 16.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!app.isSystemApp) {
                Button(
                    onClick = onUninstallClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("uninstall_app_${app.packageName}"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThreatRed,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Uninstall",
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            OutlinedButton(
                onClick = onAppInfoClick,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("app_info_${app.packageName}"),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanLight),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Permissions / Stop",
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SmallActionPillButton(
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 38.dp),
        shape = RoundedCornerShape(7.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = accentColor,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ModuleSnapshotRowCard(mod: ModuleReportSnapshot) {
    val badgeColor = when (mod.status) {
        "CRITICAL" -> ThreatRed
        "WARNING" -> AmberWarning
        "CLEAN" -> PhosphorEmerald
        else -> SlateMuted
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(TerminalConsoleBg)
            .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${mod.code} • ${mod.title}",
                color = Color.White,
                fontSize = 12.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = mod.status,
                    color = badgeColor,
                    fontSize = 9.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            text = mod.summary,
            color = SlateText,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            lineHeight = 15.sp
        )
        mod.details.forEach { bullet ->
            Text(
                text = "• $bullet",
                color = SlateMuted,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                lineHeight = 14.sp
            )
        }
        if (mod.remediationHint.isNotBlank()) {
            Text(
                text = "Next Step: ${mod.remediationHint}",
                color = CyanLight,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp
            )
        }
    }
}

/**
 * Full inspection dialog for any of the 12 modules, showing live evidence details,
 * remediation advice, and direct removal/cleanup shortcuts.
 */
@Composable
fun ModuleDetailInspectionDialog(
    module: AuditModuleItem,
    detectedApps: List<DetectedAppThreat>,
    fileHits: List<String>,
    onRescanModule: (String) -> Unit,
    onOpenCleanOptimize: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val badgeColor = when (module.status) {
        ModuleAuditStatus.STANDBY -> SlateMuted
        ModuleAuditStatus.SCANNING -> CyberCyan
        ModuleAuditStatus.CLEAN -> PhosphorEmerald
        ModuleAuditStatus.WARNING -> AmberWarning
        ModuleAuditStatus.CRITICAL -> ThreatRed
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 620.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TerminalWindowBg)
                .border(1.5.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .padding(14.dp)
                .testTag("module_detail_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${module.code} • ${module.title}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (module.category == ModuleCategory.HEALTH_HANG) {
                                "HEALTH & HANG MODULE • ${module.status.name}"
                            } else {
                                "SECURITY MODULE • ${module.status.name}"
                            },
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close module details",
                        tint = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalCardBg)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Summary",
                        color = CyanLight,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = module.detail,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily,
                        lineHeight = 18.sp
                    )
                }

                if (module.details.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TerminalConsoleBg)
                            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Detailed Telemetry & Checks",
                            color = PhosphorEmerald,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        module.details.forEach { line ->
                            Text(
                                text = "• $line",
                                color = SlateText,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                if (module.id == "pkg_audit" && detectedApps.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Flagged Apps Requiring Action (${detectedApps.size})",
                            color = ThreatRed,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        detectedApps.forEach { app ->
                            DetectedAppActionCard(
                                app = app,
                                onUninstallClick = { launchAppUninstall(context, app.packageName) },
                                onAppInfoClick = { openAppSettingsDetails(context, app.packageName) }
                            )
                        }
                    }
                }

                if (module.id == "file_heuristics" && fileHits.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(RedButtonBg)
                            .border(1.dp, RedButtonBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Detected File Signatures (${fileHits.size})",
                            color = ThreatRed,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        fileHits.forEach { hit ->
                            Text(
                                text = "• $hit",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                if (module.remediationHint.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanBadgeBg.copy(alpha = 0.55f))
                            .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Recommended Next Step",
                            color = CyanLight,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = module.remediationHint,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            lineHeight = 17.sp
                        )

                        when (module.id) {
                            "adb_sec" -> SmallActionPillButton(
                                label = "Open Developer / ADB Settings",
                                accentColor = AmberWarning,
                                onClick = { openDeveloperAdbSettings(context) }
                            )
                            "doh_dns" -> SmallActionPillButton(
                                label = "Open Network / Private DNS Settings",
                                accentColor = CyberCyan,
                                onClick = { openNetworkDnsSettings(context) }
                            )
                            "hw_telemetry", "storage_io", "ram_thermal", "file_heuristics", "uptime_load" -> SmallActionPillButton(
                                label = "Open Clean & Boost RAM",
                                accentColor = PhosphorEmerald,
                                onClick = {
                                    onDismiss()
                                    onOpenCleanOptimize()
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("close_module_detail_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerminalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateText)
                ) {
                    Text("Close", fontFamily = CleanUiFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * Play-compliant Cache Junk Cleaner & Live RAM/Process Optimizer Modal.
 */
@Composable
fun CleanOptimizeBottomDialog(
    ramUsagePct: Int,
    diskUsagePct: Int,
    hardwareDetails: LiveHardwareDetails,
    junkSummary: JunkCleanSummary,
    isCleaning: Boolean,
    cleaningProgressPct: Int,
    lastCleanResult: CleanExecutionResult?,
    onRunCleanup: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .widthIn(max = 640.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TerminalWindowBg)
                .border(1.5.dp, PhosphorEmerald.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(14.dp)
                .testTag("clean_optimize_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(EmeraldBadgeBg)
                            .border(1.dp, PhosphorEmerald.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CleaningServices,
                            contentDescription = null,
                            tint = PhosphorEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cache Cleaner & RAM Optimizer",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Trims runtime memory & optimizes system storage",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Clean & Optimize",
                        tint = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Cleanup Progress or Result Banner
                if (isCleaning || cleaningProgressPct > 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldBadgeBg)
                            .border(1.dp, PhosphorEmerald.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (cleaningProgressPct >= 100) "✅ 100% Cleanup Completed" else "Cleaning & Optimizing...",
                                color = PhosphorEmerald,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "$cleaningProgressPct%",
                                color = PhosphorEmerald,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (cleaningProgressPct.coerceIn(0, 100)) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = PhosphorEmerald,
                            trackColor = Color(0xFF090D18)
                        )
                    }
                } else if (lastCleanResult != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldBadgeBg)
                            .border(1.dp, PhosphorEmerald.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "✅ 100% Cleanup Completed Successfully",
                            color = PhosphorEmerald,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = lastCleanResult.summaryText,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            lineHeight = 17.sp
                        )
                    }
                }

                // 2. Cleanable Junk Action Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalConsoleBg)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Cache, Temp & Scan Buffers",
                            color = CyanLight,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = formatBytesReadable(junkSummary.totalCleanableBytes),
                            color = PhosphorEmerald,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Button(
                        onClick = onRunCleanup,
                        enabled = !isCleaning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .heightIn(min = 48.dp)
                            .testTag("run_clean_junk_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black
                        )
                    ) {
                        if (isCleaning) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Cleaning & Optimizing... $cleaningProgressPct%",
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Clean App Cache & Trim RAM (100%)",
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // 3. Android System Storage Manager Shortcut
                OutlinedButton(
                    onClick = { openSystemStorageCleaner(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_android_storage_cleaner_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanLight)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Android Storage Cleaner",
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
