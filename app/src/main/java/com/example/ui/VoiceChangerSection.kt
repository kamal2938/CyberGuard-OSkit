package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberBadgeBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CleanUiFontFamily
import com.example.ui.theme.CyanBadgeBg
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.RedButtonBg
import com.example.ui.theme.RedButtonBorder
import com.example.ui.theme.SlateDim
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCardBg
import com.example.ui.theme.TerminalCardElevated
import com.example.ui.theme.TerminalHeaderBg
import com.example.ui.theme.TerminalVoid
import com.example.ui.theme.ThreatRed
import com.example.ui.voicechanger.BenchmarkComparisonReport
import com.example.ui.voicechanger.CloningGuardResult
import com.example.ui.voicechanger.ConverterBenchmarkRunner
import com.example.ui.voicechanger.ConverterTelemetrySnapshot
import com.example.ui.voicechanger.EdgeRuntimeBackend
import com.example.ui.voicechanger.LiveMicState
import com.example.ui.voicechanger.LiveMicVoiceEngine
import com.example.ui.voicechanger.PresetVoiceManager
import com.example.ui.voicechanger.RealtimeVoiceConverter
import com.example.ui.voicechanger.StreamingClientPacket
import com.example.ui.voicechanger.StreamingSessionRouter
import com.example.ui.voicechanger.VoiceCategory
import com.example.ui.voicechanger.VoiceSafetyController
import com.example.ui.voicechanger.formatLatencyMs
import com.example.ui.voicechanger.generateTest16kPcmStream
import com.example.ui.voicechanger.playConverted16kPcmChunks
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Clean single-row "Voice Changer" option card shown directly below "Smart Finance" in the Bot API tab.
 */
@Composable
fun VoiceChangerOptionRowCard(
    onOpenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("voice_changer_option_row"),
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
                    imageVector = Icons.Outlined.GraphicEq,
                    contentDescription = "Voice Changer",
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = "Voice Changer",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Streaming Converter & Licensed Voice Presets",
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Button(
            onClick = onOpenClick,
            modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("open_voice_changer_button"),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhosphorEmerald,
                contentColor = Color.Black
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Open",
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Modular Voice Changer workspace hosting Step-1 (`RealtimeVoiceConverter`) and Step-2 (`PresetVoiceManager`).
 * Strictly isolated inside Voice Changer without affecting any other module or screen.
 */
@Composable
fun VoiceChangerFullScreen(
    onExitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val presetManager = remember(context) {
        PresetVoiceManager().apply { loadFromAndroidAssets(context) }
    }
    val converter = remember(presetManager) { RealtimeVoiceConverter(presetManager = presetManager) }
    val sessionRouter = remember(presetManager) { StreamingSessionRouter { presetManager } }
    val safetyController = remember { VoiceSafetyController(initialPresetId = presetManager.getActivePreset().presetId) }
    val liveMicEngine = remember(converter) { LiveMicVoiceEngine(converter) }

    var telemetry by remember { mutableStateOf(converter.getSnapshot()) }
    var sessionState by remember { mutableStateOf(sessionRouter.snapshot()) }
    var safetyStatus by remember { mutableStateOf(safetyController.getStatusPayload()) }
    var safetyGateNotice by remember { mutableStateOf<String?>(null) }
    var liveMicState by remember { mutableStateOf(LiveMicState()) }
    var benchmarkReport by remember { mutableStateOf<BenchmarkComparisonReport?>(null) }
    var benchmarkJsonCopied by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<VoiceCategory?>(null) }
    var presetVersion by remember { mutableIntStateOf(0) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            liveMicEngine.startCapture(
                scope = coroutineScope,
                liveMonitorEnabled = liveMicState.liveMonitorEnabled,
                onTelemetry = { telemetry = it },
                onState = { liveMicState = it }
            )
        } else {
            liveMicState = liveMicState.copy(
                isCapturing = false,
                statusText = "Microphone permission denied. Allow RECORD_AUDIO in settings to use Live Mic."
            )
        }
    }

    DisposableEffect(sessionRouter, liveMicEngine) {
        onDispose {
            liveMicEngine.shutdown()
            sessionRouter.teardownSession(sessionState.currentSessionId, reason = "dispose_disconnect")
        }
    }
    var guardBannerMessage by remember {
        mutableStateOf<Pair<Boolean, String>?>(null) // Pair(isBlocked, message)
    }
    var showStructuredLogs by remember { mutableStateOf(true) }
    var activePythonFile by remember { mutableStateOf<String?>(null) }
    var pythonCopiedNotice by remember { mutableStateOf(false) }

    val filteredPresets = remember(selectedCategory, presetVersion) {
        presetManager.listPresets(selectedCategory)
    }
    val activePreset = remember(telemetry.cache.activePresetId, presetVersion) {
        presetManager.getActivePreset()
    }
    val activeCompatibility = remember(telemetry.cache.activePresetId, presetVersion) {
        presetManager.validateCompatibility(activePreset.presetId)
    }

    val pythonModuleCode = remember(context, activePythonFile) {
        val fileName = activePythonFile ?: return@remember ""
        try {
            context.assets.open("voice_changer/$fileName")
                .bufferedReader()
                .use { it.readText() }
        } catch (_: Exception) {
            "# $fileName bundled in assets/voice_changer/"
        }
    }

    val presetFileValidatorLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        var displayName = uri.lastPathSegment ?: "selected_file"
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
        } catch (_: Exception) {
            // Fallback to URI last path segment
        }

        when (val guard = presetManager.validateUploadRequest(displayName)) {
            is CloningGuardResult.Blocked -> {
                guardBannerMessage = true to guard.reason
            }
            is CloningGuardResult.Allowed -> {
                try {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Unable to read selected file")
                    if (displayName.lowercase(Locale.US).endsWith(".json")) {
                        val added = presetManager.loadFromJsonString(String(bytes))
                        presetVersion++
                        guardBannerMessage = false to "Validated & loaded $added licensed preset(s) from '$displayName'."
                    } else {
                        val vec = PresetVoiceManager.parseNpyFloatVector(bytes)
                        guardBannerMessage = false to "Validated precomputed .npy vector '$displayName' (dim=${vec.size})."
                    }
                } catch (e: Exception) {
                    guardBannerMessage = true to "Rejected '$displayName': ${e.message ?: "Invalid schema"}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("voice_changer_full_screen")
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalHeaderBg)
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CyanBadgeBg)
                        .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Voice Changer",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Step 1–7 • Converter, Presets, DSP, Edge, WS, Safety & Bench",
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onExitClick,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("exit_voice_changer_button"),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, RedButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = RedButtonBg,
                    contentColor = ThreatRed
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = "Exit Voice Changer",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Exit",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(TerminalBorder)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Prominent Active Voice Conversion Indicator & Participant Notice (Step-6)
            if (safetyStatus.prominentIndicatorVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmeraldBadgeBg)
                        .border(1.5.dp, PhosphorEmerald, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .testTag("vc_prominent_active_indicator"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(PhosphorEmerald)
                            )
                            Text(
                                text = safetyStatus.indicatorBannerText,
                                color = PhosphorEmerald,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = safetyStatus.participantNoticePrompt,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(safetyStatus.participantNoticePrompt))
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = PhosphorEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Copy Live Notice",
                                color = PhosphorEmerald,
                                fontSize = 10.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                safetyStatus = safetyController.markOtherPartyNotified(!safetyStatus.otherPartyNotified)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag("vc_party_notified_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (safetyStatus.otherPartyNotified) PhosphorEmerald else AmberWarning
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = if (safetyStatus.otherPartyNotified) PhosphorEmerald else AmberWarning,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (safetyStatus.otherPartyNotified) "Other Party Notified" else "Mark Party Notified",
                                color = if (safetyStatus.otherPartyNotified) PhosphorEmerald else AmberWarning,
                                fontSize = 10.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Step-6 Safety & Transparency Terms Acknowledgment Controller
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(
                        1.dp,
                        if (safetyStatus.disclosureAcknowledged) PhosphorEmerald.copy(alpha = 0.5f) else AmberWarning.copy(alpha = 0.6f),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(14.dp)
                    .testTag("vc_safety_terms_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = if (safetyStatus.disclosureAcknowledged) PhosphorEmerald else AmberWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "SAFETY & TRANSPARENCY GATE",
                            color = if (safetyStatus.disclosureAcknowledged) PhosphorEmerald else AmberWarning,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Text(
                        text = if (safetyStatus.disclosureAcknowledged) "TERMS ACCEPTED" else "ACK REQUIRED",
                        color = if (safetyStatus.disclosureAcknowledged) PhosphorEmerald else AmberWarning,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = safetyStatus.termsProhibitionSummary,
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )

                safetyGateNotice?.let { notice ->
                    Text(
                        text = notice,
                        color = ThreatRed,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            safetyStatus = safetyController.acknowledgeDisclosure(true)
                            safetyGateNotice = null
                        },
                        enabled = !safetyStatus.disclosureAcknowledged,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("vc_accept_safety_terms_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black,
                            disabledContainerColor = EmeraldBadgeBg,
                            disabledContentColor = PhosphorEmerald
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (safetyStatus.disclosureAcknowledged) "Terms Acknowledged" else "Acknowledge & Accept Terms",
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    if (safetyStatus.disclosureAcknowledged) {
                        OutlinedButton(
                            onClick = {
                                safetyStatus = safetyController.revokeDisclosure()
                                telemetry = converter.setEnabled(false)
                            },
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("vc_revoke_safety_terms_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RedButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = RedButtonBg,
                                contentColor = ThreatRed
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Revoke",
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Microphone Real-Time Voice Conversion Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(
                        1.dp,
                        if (liveMicState.isCapturing) CyberCyan else TerminalBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(16.dp)
                    .testTag("vc_live_mic_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = if (liveMicState.isCapturing) PhosphorEmerald else CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "LIVE PHONE MICROPHONE CONVERTER",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Speak in mic -> converts to ${activePreset.displayName} (16 kHz)",
                                color = SlateMuted,
                                fontSize = 10.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        }
                    }
                    Text(
                        text = if (liveMicState.isCapturing) "LIVE MIC" else "IDLE",
                        color = if (liveMicState.isCapturing) PhosphorEmerald else SlateMuted,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Mic Input Level VU Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(TerminalVoid)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(4.dp))
                ) {
                    val levelFraction = (liveMicState.micLevel * 4.5f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(levelFraction)
                            .height(8.dp)
                            .background(if (telemetry.isEnabled) PhosphorEmerald else CyberCyan)
                    )
                }

                // Live Earphone Monitor Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalVoid)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Live Earphone Monitor (Real-Time Out)",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Use earphones for live output to avoid speaker mic echo",
                            color = SlateMuted,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                    Switch(
                        checked = liveMicState.liveMonitorEnabled,
                        onCheckedChange = { monOn ->
                            liveMicState = liveMicState.copy(liveMonitorEnabled = monOn)
                            liveMicEngine.setLiveMonitorEnabled(monOn)
                        },
                        modifier = Modifier.testTag("vc_live_monitor_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = CyberCyan,
                            uncheckedThumbColor = SlateText,
                            uncheckedTrackColor = TerminalCardBg
                        )
                    )
                }

                Text(
                    text = liveMicState.statusText,
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (liveMicState.isCapturing) {
                                liveMicEngine.stopCapture { liveMicState = it }
                            } else {
                                val gate = safetyController.setVoiceConversionActive(true, activePreset.presetId)
                                safetyStatus = gate.status
                                if (!gate.allowed) {
                                    safetyGateNotice = gate.reason
                                    liveMicState = liveMicState.copy(
                                        statusText = "Accept Safety & Transparency Terms above first to start conversion."
                                    )
                                } else {
                                    safetyGateNotice = null
                                    if (!telemetry.isEnabled) {
                                        telemetry = converter.setEnabled(true)
                                    }
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        liveMicEngine.startCapture(
                                            scope = coroutineScope,
                                            liveMonitorEnabled = liveMicState.liveMonitorEnabled,
                                            onTelemetry = { telemetry = it },
                                            onState = { liveMicState = it }
                                        )
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("vc_live_mic_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (liveMicState.isCapturing) ThreatRed else PhosphorEmerald,
                            contentColor = if (liveMicState.isCapturing) Color.White else Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (liveMicState.isCapturing) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (liveMicState.isCapturing) "Stop Mic" else "Start Live Mic",
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            liveMicEngine.replayRecordedConvertedAudio(coroutineScope) {
                                liveMicState = it
                            }
                        },
                        enabled = !liveMicState.isCapturing && !liveMicState.isPlayingBack && liveMicState.recordedSamples > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("vc_replay_mic_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (liveMicState.recordedSamples > 0 && !liveMicState.isCapturing) CyberCyan else TerminalBorder
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = if (liveMicState.recordedSamples > 0 && !liveMicState.isCapturing) CyberCyan else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (liveMicState.isPlayingBack) "Playing..." else "Play Converted",
                            color = if (liveMicState.recordedSamples > 0 && !liveMicState.isCapturing) CyberCyan else SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 1. Explicit Safe Enable & VAD Control Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(
                        1.dp,
                        if (telemetry.isEnabled) PhosphorEmerald.copy(alpha = 0.55f) else TerminalBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = if (telemetry.isEnabled) PhosphorEmerald else CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "RealtimeVoiceConverter (`is_enabled`)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = if (telemetry.isEnabled) {
                                "ACTIVE — Streaming 16kHz float32 PCM modulation"
                            } else {
                                "SAFE BYPASS — Unmodified PCM passthrough"
                            },
                            color = if (telemetry.isEnabled) PhosphorEmerald else SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Switch(
                        checked = telemetry.isEnabled,
                        onCheckedChange = { enabled ->
                            val gate = safetyController.setVoiceConversionActive(enabled, activePreset.presetId)
                            safetyStatus = gate.status
                            if (gate.allowed) {
                                safetyGateNotice = null
                                telemetry = converter.setEnabled(enabled)
                            } else {
                                safetyGateNotice = gate.reason
                                telemetry = converter.setEnabled(false)
                            }
                        },
                        modifier = Modifier.testTag("vc_enabled_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = PhosphorEmerald,
                            uncheckedThumbColor = SlateText,
                            uncheckedTrackColor = TerminalVoid
                        )
                    )
                }

                // VAD Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalVoid)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "VAD Silence Hook (RMS ≥ ${telemetry.vadRmsThreshold})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Skips conversion inference during silence frames",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                    Switch(
                        checked = telemetry.vadEnabled,
                        onCheckedChange = { vadOn ->
                            telemetry = converter.setVadEnabled(vadOn)
                        },
                        modifier = Modifier.testTag("vc_vad_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = CyberCyan,
                            uncheckedThumbColor = SlateText,
                            uncheckedTrackColor = TerminalCardBg
                        )
                    )
                }
            }

            // 2. Step-2: PresetVoiceManager (Categorized Male / Female / Neutral Licensed Embeddings & Anti-Cloning Guard)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PRESET VOICE MANAGER",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Licensed synthetic embeddings (.json/.npy) • No base reload",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                    Text(
                        text = "Loads: ${telemetry.cache.baseModelLoadCount} • Switches: ${telemetry.cache.presetSwitchCount}",
                        color = PhosphorEmerald,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("vc_model_reload_counter")
                    )
                }

                // Category Filter Tabs: All / Male / Female / Neutral
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryFilterChip(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        tag = "vc_cat_all",
                        modifier = Modifier.weight(1f)
                    )
                    VoiceCategory.entries.forEach { cat ->
                        CategoryFilterChip(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            tag = "vc_cat_${cat.name.lowercase(Locale.US)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Categorized Preset Cards
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredPresets.forEach { preset ->
                        val isSelected = preset.presetId == activePreset.presetId
                        val compat = presetManager.validateCompatibility(preset.presetId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) TerminalCardElevated else TerminalVoid)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) preset.accentColor else TerminalBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    telemetry = converter.switchPreset(preset.presetId)
                                    safetyStatus = safetyController.setActivePreset(preset.presetId)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("vc_preset_${preset.presetId}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) preset.accentColor else SlateDim)
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = preset.displayName,
                                            color = if (isSelected) preset.accentColor else Color.White,
                                            fontSize = 13.sp,
                                            fontFamily = CleanUiFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = preset.category.label.uppercase(Locale.US),
                                            color = preset.accentColor,
                                            fontSize = 9.sp,
                                            fontFamily = CleanUiFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(preset.accentColor.copy(alpha = 0.14f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${preset.presetId} • ${preset.licenseSource} • ${preset.sampleRate} Hz",
                                        color = SlateMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (compat.isCompatible) EmeraldBadgeBg else RedButtonBg)
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (compat.isCompatible) "COMPATIBLE" else "MISMATCH",
                                    color = if (compat.isCompatible) PhosphorEmerald else ThreatRed,
                                    fontSize = 9.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Active Embedding Metadata & Vector Preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalVoid)
                        .border(1.dp, activePreset.accentColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = PhosphorEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Active Embedding: ${activePreset.presetId} (${activePreset.category.label})",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "dim=${activePreset.embeddingDim} • ||v||=${String.format(Locale.US, "%.2f", activePreset.embeddingNorm())}",
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "Vector: [${activePreset.embeddingVector.joinToString(", ") { String.format(Locale.US, "%.2f", it) }}]",
                        color = SlateMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Model Check (${activePreset.modelId}): ${activeCompatibility.reason}",
                        color = SlateText,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily
                    )
                }

                // Anti-Cloning Protection & Preset File Validator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val res = presetManager.validateUploadRequest(
                                sourceName = "user_celebrity_clone_sample.wav",
                                isCloningRequest = true
                            )
                            if (res is CloningGuardResult.Blocked) {
                                guardBannerMessage = true to res.reason
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("vc_test_cloning_block_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RedButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = RedButtonBg.copy(alpha = 0.7f),
                            contentColor = ThreatRed
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Test Clone Block",
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                presetFileValidatorLauncher.launch(arrayOf("*/*"))
                            }.onFailure {
                                Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("vc_import_preset_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileOpen,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Validate .json/.npy",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                guardBannerMessage?.let { (isBlocked, msg) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isBlocked) RedButtonBg else EmeraldBadgeBg)
                            .border(
                                1.dp,
                                if (isBlocked) RedButtonBorder else PhosphorEmerald.copy(alpha = 0.6f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp)
                            .testTag("vc_cloning_guard_banner"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Outlined.Block else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (isBlocked) ThreatRed else PhosphorEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = msg,
                            color = if (isBlocked) ThreatRed else PhosphorEmerald,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3. Ring Buffer (`chunk_ms`) & Crossfade Configuration + Latency Telemetry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "RING BUFFER & STREAM LATENCY",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "${telemetry.sampleRateHz} Hz • ${telemetry.overlapMs} ms Hann Crossfade",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Configurable chunk_ms chips (default 160 ms)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(120, 160, 200, 240).forEach { ms ->
                        val active = telemetry.chunkMs == ms
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) CyanBadgeBg else TerminalVoid)
                                .border(
                                    1.dp,
                                    if (active) CyberCyan else TerminalBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    telemetry = converter.configureChunking(ms)
                                }
                                .padding(vertical = 8.dp)
                                .testTag("vc_chunk_${ms}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${ms} ms",
                                color = if (active) CyberCyan else SlateText,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Latency & Drop Protection Metrics Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConverterMetricTile(
                        label = "E2E LATENCY",
                        value = formatLatencyMs(telemetry.estimatedE2eLatencyMs),
                        accent = if (telemetry.estimatedE2eLatencyMs <= 300.0) PhosphorEmerald else AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "INFERENCE",
                        value = formatLatencyMs(telemetry.lastInferenceMs),
                        accent = CyberCyan,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "VAD SKIPPED",
                        value = "${telemetry.vadSkippedChunks}",
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "DROPS",
                        value = "${telemetry.droppedChunks}",
                        accent = if (telemetry.droppedChunks > 0) ThreatRed else PhosphorEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Step-3 DSP Pre/Post-Processing Strip (is_speech_frame + apply_crossfade + normalize_and_limit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConverterMetricTile(
                        label = "RMS ENERGY",
                        value = String.format(Locale.US, "%.3f", telemetry.lastRmsEnergy),
                        accent = CyberCyan,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "VAD ZCR",
                        value = String.format(Locale.US, "%.3f", telemetry.lastZeroCrossingRate),
                        accent = PhosphorEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "OUT PEAK",
                        value = String.format(Locale.US, "%.2f", telemetry.lastOutputPeak),
                        accent = if (telemetry.lastOutputPeak <= telemetry.peakLimit + 0.001f) PhosphorEmerald else ThreatRed,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "LIMIT HITS",
                        value = "${telemetry.limiterEngagedCount}",
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Peak Limit Selector (normalize_and_limit peak_limit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Peak Limiter:",
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    listOf(0.85f, 0.90f, 0.95f).forEach { limit ->
                        val active = kotlin.math.abs(telemetry.peakLimit - limit) < 0.01f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) EmeraldBadgeBg else TerminalVoid)
                                .border(1.dp, if (active) PhosphorEmerald else TerminalBorder, RoundedCornerShape(7.dp))
                                .clickable { telemetry = converter.setPeakLimit(limit) }
                                .padding(vertical = 6.dp)
                                .testTag("vc_peak_limit_${(limit * 100).toInt()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2f", limit),
                                color = if (active) PhosphorEmerald else SlateText,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                DualPcmWaveformCanvas(
                    telemetry = telemetry,
                    accentColor = activePreset.accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalVoid)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                )

                Text(
                    text = "Chunks Processed: ${telemetry.chunksProcessed} • Cache Step: ${telemetry.cache.stepIndex} • Ring Fill: ${telemetry.bufferFillPct}% • Dropped Frames: ${telemetry.droppedFrames}",
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val pcm = generateTest16kPcmStream(
                                chunksCount = 3,
                                chunkMs = telemetry.chunkMs,
                                includeSilenceTail = true
                            )
                            val (chunks, updated) = converter.processFrames(pcm)
                            telemetry = updated
                            coroutineScope.launch {
                                playConverted16kPcmChunks(chunks)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .testTag("vc_run_stream_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Test 16kHz Stream",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val burst = generateTest16kPcmStream(
                                chunksCount = 6,
                                chunkMs = telemetry.chunkMs,
                                includeSilenceTail = false
                            )
                            val (_, updated) = converter.processFrames(burst)
                            telemetry = updated
                        },
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .testTag("vc_test_overrun_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AmberBadgeBg.copy(alpha = 0.4f),
                            contentColor = AmberWarning
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Overrun Test",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            telemetry = converter.reset()
                        },
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .testTag("vc_reset_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset Converter",
                            tint = SlateText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 4. Step-4: EdgeVoiceInferenceEngine (ONNX Runtime / TFLite INT8 Wrapper & State Cache)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EDGE VOICE INFERENCE ENGINE (${telemetry.edgeQuantization})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = telemetry.edgeBackend.runtimeSignature,
                            color = SlateMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EmeraldBadgeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "STATE H/C [${telemetry.edgeStateChannels}]",
                            color = PhosphorEmerald,
                            fontSize = 9.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Backend Selector: TFLite INT8 / ONNX INT8 / Edge DSP Q8
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EdgeRuntimeBackend.entries.forEach { backend ->
                        val active = telemetry.edgeBackend == backend
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) CyanBadgeBg else TerminalVoid)
                                .border(1.dp, if (active) CyberCyan else TerminalBorder, RoundedCornerShape(8.dp))
                                .clickable { telemetry = converter.switchEdgeBackend(backend) }
                                .padding(vertical = 8.dp)
                                .testTag("vc_backend_${backend.name.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = backend.label,
                                color = if (active) CyberCyan else SlateText,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConverterMetricTile(
                        label = "STATE STEP",
                        value = "${telemetry.edgeStateStep}",
                        accent = CyberCyan,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "RESETS",
                        value = "${telemetry.edgeStateResetCount}",
                        accent = PhosphorEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "||STATE||",
                        value = String.format(Locale.US, "%.3f", telemetry.edgeStateNorm),
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "RECOVERIES",
                        value = "${telemetry.edgeErrorRecoveryCount}",
                        accent = if (telemetry.edgeErrorRecoveryCount > 0) AmberWarning else PhosphorEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { telemetry = converter.resetEdgeEngineState("manual_ui") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("vc_reset_engine_state_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Reset State",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!telemetry.isEnabled) {
                                converter.setEnabled(true)
                            }
                            val testChunk = generateTest16kPcmStream(chunksCount = 1, chunkMs = telemetry.chunkMs, includeSilenceTail = false)
                            val (_, updated) = converter.processFrames(testChunk, simulateInferenceFault = true)
                            telemetry = updated
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("vc_test_fault_guard_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AmberBadgeBg.copy(alpha = 0.4f),
                            contentColor = AmberWarning
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Test Fault Guard",
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                telemetry.lastEdgeError?.let { errMsg ->
                    Text(
                        text = "Graceful Fallback Passthrough Triggered: $errMsg",
                        color = AmberWarning,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily
                    )
                }
            }

            // 5. Step-5 WebSocket / WebRTC Streaming Session Handler
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(
                        1.dp,
                        if (sessionState.activeSessionIds.isNotEmpty()) PhosphorEmerald.copy(alpha = 0.55f) else TerminalBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(16.dp)
                    .testTag("vc_ws_streaming_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WEBSOCKET / WEBRTC STREAMING HANDLER",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "Session `${sessionState.currentSessionId}` • /ws/voice-convert/{session_id}",
                            color = SlateMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (sessionState.activeSessionIds.isNotEmpty()) EmeraldBadgeBg else AmberBadgeBg
                            )
                            .border(
                                1.dp,
                                if (sessionState.activeSessionIds.isNotEmpty()) PhosphorEmerald.copy(alpha = 0.6f) else AmberWarning.copy(alpha = 0.5f),
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (sessionState.activeSessionIds.isNotEmpty()) "CONNECTED" else "DISCONNECTED",
                            color = if (sessionState.activeSessionIds.isNotEmpty()) PhosphorEmerald else AmberWarning,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConverterMetricTile(
                        label = "PROC MS",
                        value = formatLatencyMs(sessionState.lastProcessingMs),
                        accent = CyberCyan,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "DROPPED",
                        value = "${sessionState.lastDroppedFrames}",
                        accent = if (sessionState.lastDroppedFrames > 0) AmberWarning else PhosphorEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "VAD ACTIVE",
                        value = if (sessionState.lastVoiceActive) "TRUE" else "FALSE",
                        accent = if (sessionState.lastVoiceActive) PhosphorEmerald else SlateMuted,
                        modifier = Modifier.weight(1f)
                    )
                    ConverterMetricTile(
                        label = "TEARDOWNS",
                        value = "${sessionState.teardownCount}",
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(TerminalVoid)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = sessionState.lastTelemetryJson,
                        color = SlateText,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val speechPcm = generateTest16kPcmStream(
                                chunksCount = 1,
                                chunkMs = telemetry.chunkMs,
                                includeSilenceTail = false
                            )
                            val (response, nextState) = sessionRouter.routePacket(
                                StreamingClientPacket(
                                    sessionId = sessionState.currentSessionId,
                                    presetId = activePreset.presetId,
                                    pcmFrames = speechPcm
                                )
                            )
                            sessionState = nextState
                            coroutineScope.launch {
                                playConverted16kPcmChunks(response.convertedChunks)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("vc_ws_send_packet_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Send PCM Chunk",
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            sessionState = sessionRouter.teardownSession(
                                sessionId = sessionState.currentSessionId,
                                reason = "client_disconnect"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("vc_ws_disconnect_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RedButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = RedButtonBg,
                            contentColor = ThreatRed
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Disconnect & Teardown",
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 6. Step-7 Real-Time Benchmark & Integrity Verification Suite (20 ms Frame Cadence)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp)
                    .testTag("vc_benchmark_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "20 MS FRAME BENCHMARK & JSON EXPORT",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "Min / Avg / P95 / Max ms • NaN/Inf check • chunk_ms vs VAD vs overlap",
                            color = SlateMuted,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                    Button(
                        onClick = {
                            benchmarkJsonCopied = false
                            benchmarkReport = ConverterBenchmarkRunner.runComparisonSuite(presetId = activePreset.presetId)
                        },
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("vc_run_benchmark_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Run Benchmark",
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                benchmarkReport?.let { report ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.profiles.forEach { row ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TerminalVoid)
                                    .border(
                                        1.dp,
                                        if (row.integrityPassed) PhosphorEmerald.copy(alpha = 0.45f) else ThreatRed,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${row.profileName} (${row.chunkMs}ms / VAD ${row.vadThreshold} / OV ${row.overlapMs}ms)",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (row.integrityPassed) "PASS" else "FAIL",
                                        color = if (row.integrityPassed) PhosphorEmerald else ThreatRed,
                                        fontSize = 10.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "min=%.3fms avg=%.3fms p95=%.3fms max=%.3fms | out=%d nan/inf=%d dropped=%d",
                                        row.minLatencyMs,
                                        row.avgLatencyMs,
                                        row.p95LatencyMs,
                                        row.maxLatencyMs,
                                        row.outputSampleCount,
                                        row.nanOrInfCount,
                                        row.droppedFrames
                                    ),
                                    color = SlateText,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(report.exportedJson))
                                benchmarkJsonCopied = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .testTag("vc_copy_benchmark_json_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = PhosphorEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (benchmarkJsonCopied) "Benchmark JSON Copied!" else "Copy Benchmark Summary JSON",
                                color = PhosphorEmerald,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 7. Structured Logs & Step 1-7 Python Modules Viewer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStructuredLogs = !showStructuredLogs },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_logs_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (showStructuredLogs) PhosphorEmerald else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            tint = if (showStructuredLogs) PhosphorEmerald else SlateText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Logs (${telemetry.recentLogs.size})",
                            color = if (showStructuredLogs) PhosphorEmerald else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "realtime_voice_converter.py") null else "realtime_voice_converter.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_python_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "realtime_voice_converter.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "realtime_voice_converter.py") CyberCyan else SlateText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Converter .py",
                            color = if (activePythonFile == "realtime_voice_converter.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "preset_voice_manager.py") null else "preset_voice_manager.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_preset_py_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "preset_voice_manager.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "preset_voice_manager.py") CyberCyan else SlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Presets .py",
                            color = if (activePythonFile == "preset_voice_manager.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "audio_pipeline_dsp.py") null else "audio_pipeline_dsp.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_dsp_py_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "audio_pipeline_dsp.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "audio_pipeline_dsp.py") CyberCyan else SlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "DSP .py",
                            color = if (activePythonFile == "audio_pipeline_dsp.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "edge_voice_inference_engine.py") null else "edge_voice_inference_engine.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_edge_py_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "edge_voice_inference_engine.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "edge_voice_inference_engine.py") CyberCyan else SlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Edge .py",
                            color = if (activePythonFile == "edge_voice_inference_engine.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "streaming_ws_handler.py") null else "streaming_ws_handler.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_ws_py_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "streaming_ws_handler.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "streaming_ws_handler.py") CyberCyan else SlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "WS .py",
                            color = if (activePythonFile == "streaming_ws_handler.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "voice_safety_controller.py") null else "voice_safety_controller.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_safety_py_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "voice_safety_controller.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "voice_safety_controller.py") CyberCyan else SlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Safety .py",
                            color = if (activePythonFile == "voice_safety_controller.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pythonCopiedNotice = false
                            activePythonFile = if (activePythonFile == "benchmark_voice_converter.py") null else "benchmark_voice_converter.py"
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("vc_toggle_bench_py_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activePythonFile == "benchmark_voice_converter.py") CyberCyan else TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = if (activePythonFile == "benchmark_voice_converter.py") CyberCyan else SlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Bench .py",
                            color = if (activePythonFile == "benchmark_voice_converter.py") CyberCyan else SlateText,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (showStructuredLogs) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TerminalVoid)
                            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        telemetry.recentLogs.takeLast(6).forEach { logLine ->
                            Text(
                                text = logLine,
                                color = SlateText,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                activePythonFile?.let { fileName ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TerminalVoid)
                            .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fileName,
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(pythonModuleCode))
                                    pythonCopiedNotice = true
                                },
                                modifier = Modifier.heightIn(min = 34.dp),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, TerminalBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Python Code",
                                    tint = PhosphorEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (pythonCopiedNotice) "Copied" else "Copy .py",
                                    color = PhosphorEmerald,
                                    fontSize = 10.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = pythonModuleCode.lines().take(36).joinToString("\n"),
                            color = SlateText,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CyanBadgeBg else TerminalVoid)
            .border(1.dp, if (selected) CyberCyan else TerminalBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) CyberCyan else SlateText,
            fontSize = 12.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ConverterMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalVoid)
            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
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
            color = accent,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun DualPcmWaveformCanvas(
    telemetry: ConverterTelemetrySnapshot,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        drawLine(
            color = Color(0xFF1A2938),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1f
        )

        val inputWave = telemetry.lastInputWave
        val outputWave = telemetry.lastOutputWave

        if (inputWave.size >= 2) {
            val inPath = Path()
            inputWave.forEachIndexed { idx, sample ->
                val x = (idx.toFloat() / (inputWave.size - 1).toFloat()) * w
                val y = midY - (sample.coerceIn(-1f, 1f) * (midY * 0.78f))
                if (idx == 0) inPath.moveTo(x, y) else inPath.lineTo(x, y)
            }
            drawPath(
                path = inPath,
                color = SlateDim.copy(alpha = 0.65f),
                style = Stroke(width = 1.6f)
            )
        }

        if (outputWave.size >= 2) {
            val outPath = Path()
            outputWave.forEachIndexed { idx, sample ->
                val x = (idx.toFloat() / (outputWave.size - 1).toFloat()) * w
                val y = midY - (sample.coerceIn(-1f, 1f) * (midY * 0.82f))
                if (idx == 0) outPath.moveTo(x, y) else outPath.lineTo(x, y)
            }
            drawPath(
                path = outPath,
                color = if (telemetry.isEnabled) accentColor else CyberCyan,
                style = Stroke(width = 2.6f)
            )
        }
    }
}
