package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.domain.AppReleaseConfig
import com.example.domain.ChildFeaturePolicy
import com.example.domain.ControlledDeviceRecord
import com.example.domain.InAppUpdateManager
import com.example.domain.RemoteDeviceControlClient
import com.example.ui.theme.AmberBadgeBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CleanUiFontFamily
import com.example.ui.theme.CyanBadgeBg
import com.example.ui.theme.CyanLight
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldBadgeBg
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
import com.example.ui.theme.TerminalHeaderBg
import com.example.ui.theme.TerminalInputBg
import com.example.ui.theme.TerminalVoid
import com.example.ui.theme.ThreatRed

private enum class ParentHubTab {
    DEVICES,
    APP_UPDATE,
    SCRIPT_PIN
}

@Composable
fun ParentPinAuthDialog(
    initialServerUrl: String,
    isServerPinConfigured: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    successMessage: String?,
    isScriptCopied: Boolean,
    onCheckServerUrl: (String) -> Unit,
    onCopyUpdatedScript: () -> Unit,
    onSetupNewPin: (serverUrl: String, newPin: String, confirmPin: String) -> Unit,
    onVerifyPin: (serverUrl: String, pin: String) -> Unit,
    onDismiss: () -> Unit
) {
    var serverUrlInput by remember(initialServerUrl) { mutableStateOf(initialServerUrl) }
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }
    var showServerFieldInVerify by remember(initialServerUrl) {
        mutableStateOf(initialServerUrl.isBlank())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TerminalCardBg)
                .border(1.dp, CyberCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("parent_pin_auth_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanBadgeBg)
                            .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Parent Control",
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isServerPinConfigured) "PARENT CONTROL UNLOCK" else "SET NEW PARENT PIN",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isServerPinConfigured) {
                                "Enter your Parent PIN to open remote device controls"
                            } else {
                                "Connect your Google Sheet Web App URL & set your Parent PIN"
                            },
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("close_pin_dialog_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close PIN dialog",
                        tint = SlateText
                    )
                }
            }

            if (!isServerPinConfigured || showServerFieldInVerify) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "GOOGLE APPS SCRIPT WEB APP URL",
                        color = SlateMuted,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = { serverUrlInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parent_popup_url_input"),
                        placeholder = {
                            Text(
                                text = "https://script.google.com/macros/s/.../exec",
                                color = SlateDim,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = TerminalInputBg,
                            unfocusedContainerColor = TerminalInputBg,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = TerminalBorder
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCopyUpdatedScript,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .testTag("popup_copy_script_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isScriptCopied) PhosphorEmerald else CyanLight
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isScriptCopied) "Copied!" else "Copy Script",
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { onCheckServerUrl(serverUrlInput) },
                            enabled = !isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .testTag("popup_check_server_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PhosphorEmerald)
                        ) {
                            Text(
                                text = "Verify URL",
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(TerminalCardElevated)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Control Server Linked",
                        color = PhosphorEmerald,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Change URL",
                        color = CyanLight,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { showServerFieldInVerify = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isServerPinConfigured) "ENTER PARENT PIN" else "NEW PARENT PIN (4–8 DIGITS)",
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        if (raw.length <= 8 && raw.all { it.isDigit() }) {
                            pinInput = raw
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_pin_input"),
                    placeholder = {
                        Text(
                            text = "Enter 4–8 digit numeric PIN",
                            color = SlateDim,
                            fontSize = 13.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { pinVisible = !pinVisible },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (pinVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle PIN visibility",
                                tint = SlateText
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = if (isServerPinConfigured) ImeAction.Done else ImeAction.Next
                    ),
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 16.sp,
                        fontFamily = FiraCodeFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TerminalInputBg,
                        unfocusedContainerColor = TerminalInputBg,
                        focusedBorderColor = PhosphorEmerald,
                        unfocusedBorderColor = TerminalBorder
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            if (!isServerPinConfigured) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "CONFIRM NEW PIN",
                        color = SlateText,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { raw ->
                            if (raw.length <= 8 && raw.all { it.isDigit() }) {
                                confirmPinInput = raw
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parent_confirm_pin_input"),
                        placeholder = {
                            Text(
                                text = "Re-enter new PIN",
                                color = SlateDim,
                                fontSize = 13.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 16.sp,
                            fontFamily = FiraCodeFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = TerminalInputBg,
                            unfocusedContainerColor = TerminalInputBg,
                            focusedBorderColor = PhosphorEmerald,
                            unfocusedBorderColor = TerminalBorder
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyberCyan,
                    trackColor = TerminalBorder
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = ThreatRed,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("parent_pin_error_text")
                )
            }

            if (!successMessage.isNullOrBlank()) {
                Text(
                    text = successMessage,
                    color = PhosphorEmerald,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (isServerPinConfigured) {
                        onVerifyPin(serverUrlInput, pinInput)
                    } else {
                        onSetupNewPin(serverUrlInput, pinInput, confirmPinInput)
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("parent_pin_submit_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhosphorEmerald,
                    contentColor = Color.Black
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isServerPinConfigured) "Unlock Parent Hub" else "Set New PIN & Activate Parent",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun ParentControlFullScreen(
    currentDeviceId: String,
    controlServerUrl: String,
    devices: List<ControlledDeviceRecord>,
    appReleaseConfig: AppReleaseConfig,
    serverScriptVersion: Int = RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION,
    showDeployPopup: Boolean = false,
    isLoading: Boolean,
    statusMessage: String?,
    isErrorMessage: Boolean,
    lastSyncTime: String,
    isScriptCopied: Boolean,
    onRefreshDevices: () -> Unit,
    onOpenDeployPopup: () -> Unit = {},
    onDismissDeployPopup: () -> Unit = {},
    onSaveDevicePolicy: (targetDeviceId: String, aliasName: String, policy: ChildFeaturePolicy) -> Unit,
    onDeleteDevice: (targetDeviceId: String) -> Unit,
    onPublishAppRelease: (
        versionCode: Int,
        versionName: String,
        apkUrl: String,
        forceUpdate: Boolean,
        releaseNotes: String,
        updateScope: String,
        allowedDeviceIds: List<String>
    ) -> Unit,
    onChangeParentPin: (currentPin: String, newPin: String, confirmPin: String) -> Unit,
    onUpdateControlUrl: (String) -> Unit,
    onCopyUpdatedScript: () -> Unit,
    onLockSession: () -> Unit,
    onSwitchToChildMode: () -> Unit,
    onExitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(ParentHubTab.DEVICES) }
    val scriptNeedsUpgrade = serverScriptVersion < RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalVoid)
            .testTag("parent_control_fullscreen")
    ) {
        // Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalHeaderBg)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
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
                        .padding(end = 8.dp),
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
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Parent Hub",
                            tint = CyberCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "PARENT CONTROL HUB",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (lastSyncTime.isNotBlank()) {
                                "${devices.size} Device(s) • Synced $lastSyncTime"
                            } else {
                                "${devices.size} Registered Device(s) • Isolated Data"
                            },
                            color = PhosphorEmerald,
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
                    Surface(
                        onClick = onRefreshDevices,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("parent_refresh_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = CyanBadgeBg,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh Devices",
                                tint = CyberCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Sync",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = onLockSession,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("parent_lock_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = AmberBadgeBg,
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Lock Admin Panel",
                                tint = AmberWarning,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onExitClick,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("exit_parent_control_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = RedButtonBg,
                        border = BorderStroke(1.dp, RedButtonBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Exit Parent Hub",
                                tint = ThreatRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Exit",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Sub-Navigation Tabs (Clean 3-tab structure, zero duplication)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0F1D))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ParentTabChip(
                    label = "Devices (${devices.size})",
                    selected = activeTab == ParentHubTab.DEVICES,
                    accentColor = PhosphorEmerald,
                    onClick = { activeTab = ParentHubTab.DEVICES },
                    tag = "parent_tab_devices"
                )
                ParentTabChip(
                    label = "Deploy Update",
                    selected = activeTab == ParentHubTab.APP_UPDATE,
                    accentColor = CyberCyan,
                    onClick = { activeTab = ParentHubTab.APP_UPDATE },
                    tag = "parent_tab_update"
                )
                ParentTabChip(
                    label = "Script & PIN",
                    selected = activeTab == ParentHubTab.SCRIPT_PIN,
                    accentColor = AmberWarning,
                    onClick = { activeTab = ParentHubTab.SCRIPT_PIN },
                    tag = "parent_tab_script_pin"
                )
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyberCyan,
                    trackColor = TerminalBorder
                )
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(TerminalBorder)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (scriptNeedsUpgrade) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberBadgeBg)
                        .border(1.dp, AmberWarning.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { onOpenDeployPopup() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("parent_script_upgrade_banner"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Script v$serverScriptVersion outdated -> Update to v${RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION}",
                        color = AmberWarning,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Text(
                        text = "Update",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AmberWarning)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isErrorMessage) RedButtonBg else EmeraldBadgeBg)
                        .border(
                            1.dp,
                            if (isErrorMessage) ThreatRed.copy(alpha = 0.65f) else PhosphorEmerald.copy(alpha = 0.65f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("parent_status_banner")
                ) {
                    Text(
                        text = statusMessage,
                        color = if (isErrorMessage) ThreatRed else PhosphorEmerald,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (activeTab) {
                ParentHubTab.DEVICES -> {
                    ParentDevicesListPane(
                        currentDeviceId = currentDeviceId,
                        devices = devices,
                        onSaveDevicePolicy = onSaveDevicePolicy,
                        onDeleteDevice = onDeleteDevice
                    )
                }

                ParentHubTab.APP_UPDATE -> {
                    ParentAppUpdatePane(
                        currentDeviceId = currentDeviceId,
                        devices = devices,
                        appReleaseConfig = appReleaseConfig,
                        onPublishAppRelease = onPublishAppRelease
                    )
                }

                ParentHubTab.SCRIPT_PIN -> {
                    ParentScriptAndPinPane(
                        controlServerUrl = controlServerUrl,
                        isScriptCopied = isScriptCopied,
                        onCopyUpdatedScript = onCopyUpdatedScript,
                        onUpdateControlUrl = onUpdateControlUrl,
                        onChangeParentPin = onChangeParentPin,
                        onSwitchToChildMode = onSwitchToChildMode
                    )
                }
            }
        }
    }

    if (showDeployPopup) {
        ParentDeployUpdateDialog(
            serverScriptVersion = serverScriptVersion,
            isLoading = isLoading,
            isScriptCopied = isScriptCopied,
            onCopyUpdatedScript = onCopyUpdatedScript,
            onSyncServer = onRefreshDevices,
            onDismiss = onDismissDeployPopup
        )
    }
}

@Composable
private fun ParentTabChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 34.dp)
            .testTag(tag),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accentColor.copy(alpha = 0.2f) else TerminalCardBg,
        border = BorderStroke(1.dp, if (selected) accentColor else TerminalBorder)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else SlateMuted,
                fontSize = 12.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ParentDevicesListPane(
    currentDeviceId: String,
    devices: List<ControlledDeviceRecord>,
    onSaveDevicePolicy: (targetDeviceId: String, aliasName: String, policy: ChildFeaturePolicy) -> Unit,
    onDeleteDevice: (targetDeviceId: String) -> Unit
) {
    val childCount = devices.count { !it.role.equals("PARENT", ignoreCase = true) }
    val pausedCount = devices.count { it.policy.isAppPaused }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ParentStatPill("TOTAL", "${devices.size}", CyberCyan, Modifier.weight(1f))
        ParentStatPill("CHILD", "$childCount", PhosphorEmerald, Modifier.weight(1f))
        ParentStatPill("PAUSED", "$pausedCount", if (pausedCount > 0) ThreatRed else SlateMuted, Modifier.weight(1f))
    }

    if (devices.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalCardBg)
                .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Devices,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "No Devices Yet — Tap Sync",
                color = Color.White,
                fontSize = 13.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        devices.forEach { device ->
            ControlledDeviceCard(
                device = device,
                isThisPhone = device.deviceId == currentDeviceId,
                onSavePolicy = { alias, pol -> onSaveDevicePolicy(device.deviceId, alias, pol) },
                onDelete = { onDeleteDevice(device.deviceId) }
            )
        }
    }
}

@Composable
private fun ParentStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(TerminalCardBg)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = SlateMuted,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = color,
            fontSize = 15.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ControlledDeviceCard(
    device: ControlledDeviceRecord,
    isThisPhone: Boolean,
    onSavePolicy: (aliasName: String, policy: ChildFeaturePolicy) -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember(device.deviceId) { mutableStateOf(!isThisPhone) }
    var editingAlias by remember(device.deviceId) { mutableStateOf(false) }
    var aliasInput by remember(device.deviceId, device.aliasName) { mutableStateOf(device.aliasName) }
    var draftPolicy by remember(device.deviceId, device.policy) { mutableStateOf(device.policy) }

    val isParentRole = device.role.equals("PARENT", ignoreCase = true)
    val accent = when {
        draftPolicy.isAppPaused -> ThreatRed
        isParentRole -> CyberCyan
        else -> PhosphorEmerald
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(11.dp)
            .testTag("controlled_device_card_${device.deviceId}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = aliasInput.ifBlank { device.brandModel },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = { editingAlias = !editingAlias },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Rename device",
                            tint = CyberCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = "${device.brandModel} • ${device.androidVersion} • v${device.appVersionName}",
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${device.deviceId} • ${device.lastSeenIso.replace("T", " ").take(16)}",
                    color = SlateMuted,
                    fontSize = 10.sp,
                    fontFamily = FiraCodeFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            isThisPhone -> "THIS PHONE"
                            draftPolicy.isAppPaused -> "PAUSED"
                            isParentRole -> "PARENT"
                            else -> "CLIENT"
                        },
                        color = accent,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = if (expanded) "Hide Controls" else "Edit Controls",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Device Health Telemetry Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DeviceMetricMiniChip("Health", "${device.healthScore}%", if (device.healthScore >= 75) PhosphorEmerald else AmberWarning)
            DeviceMetricMiniChip("RAM", "${device.ramUsagePct}%", if (device.ramUsagePct >= 85) ThreatRed else CyberCyan)
            DeviceMetricMiniChip("Disk", "${device.storageUsagePct}%", if (device.storageUsagePct >= 88) ThreatRed else CyberCyan)
            DeviceMetricMiniChip("Battery", "${device.batteryPct}%", if (device.batteryPct <= 20) AmberWarning else PhosphorEmerald)
        }

        AnimatedVisibility(visible = editingAlias) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = aliasInput,
                    onValueChange = { aliasInput = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Enter device nickname", color = SlateDim, fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp, fontFamily = CleanUiFontFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TerminalInputBg,
                        unfocusedContainerColor = TerminalInputBg,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = TerminalBorder
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
                Button(
                    onClick = {
                        editingAlias = false
                        onSavePolicy(aliasInput, draftPolicy)
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                ) {
                    Text("Save Name", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TerminalCardElevated)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "FEATURE CONTROLS",
                    color = CyanLight,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )

                // Symmetrical 4-chip Preset Row (zero clipping)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ControlPresetChip(
                        label = "Default",
                        selected = draftPolicy == ChildFeaturePolicy(),
                        accentColor = CyanLight,
                        onClick = { draftPolicy = ChildFeaturePolicy() },
                        modifier = Modifier.weight(1f)
                    )
                    ControlPresetChip(
                        label = "Allow All",
                        selected = draftPolicy == ChildFeaturePolicy.allEnabled(),
                        accentColor = PhosphorEmerald,
                        onClick = { draftPolicy = ChildFeaturePolicy.allEnabled() },
                        modifier = Modifier.weight(1f)
                    )
                    ControlPresetChip(
                        label = "Scanner",
                        selected = !draftPolicy.isAppPaused &&
                            draftPolicy.workstationEnabled &&
                            draftPolicy.modulesEnabled &&
                            draftPolicy.reportsEnabled &&
                            !draftPolicy.botApiEnabled,
                        accentColor = CyberCyan,
                        onClick = {
                            draftPolicy = ChildFeaturePolicy(
                                workstationEnabled = true,
                                modulesEnabled = true,
                                reportsEnabled = true,
                                botApiEnabled = false,
                                telegramBotEnabled = false,
                                smartFinanceEnabled = false,
                                voiceChangerEnabled = false,
                                isAppPaused = false
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ControlPresetChip(
                        label = if (draftPolicy.isAppPaused) "Unpause" else "Pause",
                        selected = draftPolicy.isAppPaused,
                        accentColor = ThreatRed,
                        onClick = { draftPolicy = draftPolicy.copy(isAppPaused = !draftPolicy.isAppPaused) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Compact 2-Column Feature Toggle Grid (eliminates wasted horizontal & vertical gaps)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PolicyCompactToggleTile(
                            label = "Workstation",
                            checked = draftPolicy.workstationEnabled,
                            onCheckedChange = { draftPolicy = draftPolicy.copy(workstationEnabled = it) },
                            modifier = Modifier.weight(1f)
                        )
                        PolicyCompactToggleTile(
                            label = "Modules",
                            checked = draftPolicy.modulesEnabled,
                            onCheckedChange = { draftPolicy = draftPolicy.copy(modulesEnabled = it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PolicyCompactToggleTile(
                            label = "Reports",
                            checked = draftPolicy.reportsEnabled,
                            onCheckedChange = { draftPolicy = draftPolicy.copy(reportsEnabled = it) },
                            modifier = Modifier.weight(1f)
                        )
                        PolicyCompactToggleTile(
                            label = "Bot API Tab",
                            checked = draftPolicy.botApiEnabled,
                            onCheckedChange = { draftPolicy = draftPolicy.copy(botApiEnabled = it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PolicyCompactToggleTile(
                            label = "Telegram",
                            checked = draftPolicy.telegramBotEnabled && draftPolicy.botApiEnabled,
                            onCheckedChange = {
                                draftPolicy = draftPolicy.copy(
                                    telegramBotEnabled = it,
                                    botApiEnabled = if (it) true else draftPolicy.botApiEnabled
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PolicyCompactToggleTile(
                            label = "Finance",
                            checked = draftPolicy.smartFinanceEnabled && draftPolicy.botApiEnabled,
                            onCheckedChange = {
                                draftPolicy = draftPolicy.copy(
                                    smartFinanceEnabled = it,
                                    botApiEnabled = if (it) true else draftPolicy.botApiEnabled
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PolicyCompactToggleTile(
                            label = "Voice Lab",
                            checked = draftPolicy.voiceChangerEnabled && draftPolicy.botApiEnabled,
                            onCheckedChange = {
                                draftPolicy = draftPolicy.copy(
                                    voiceChangerEnabled = it,
                                    botApiEnabled = if (it) true else draftPolicy.botApiEnabled
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PolicyCompactToggleTile(
                            label = "Lock App",
                            checked = draftPolicy.isAppPaused,
                            isDanger = true,
                            onCheckedChange = { draftPolicy = draftPolicy.copy(isAppPaused = it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onSavePolicy(aliasInput, draftPolicy) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("save_device_policy_${device.deviceId}"),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save & Push Controls",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }

                    if (!isThisPhone) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("delete_device_${device.deviceId}"),
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, RedButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ThreatRed),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove Device",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceMetricMiniChip(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "$label:", color = SlateMuted, fontSize = 10.sp, fontFamily = CleanUiFontFamily)
        Text(text = value, color = color, fontSize = 10.sp, fontFamily = CleanUiFontFamily, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ControlPresetChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 34.dp),
        shape = RoundedCornerShape(7.dp),
        color = if (selected) accentColor.copy(alpha = 0.22f) else TerminalInputBg,
        border = BorderStroke(1.dp, if (selected) accentColor else TerminalBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else SlateText,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PolicyCompactToggleTile(
    label: String,
    checked: Boolean,
    isDanger: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isDanger) ThreatRed else PhosphorEmerald
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (checked) activeColor.copy(alpha = 0.12f) else TerminalInputBg,
        border = BorderStroke(1.dp, if (checked) activeColor.copy(alpha = 0.6f) else TerminalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (isDanger && checked) ThreatRed else if (checked) Color.White else SlateText,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
            CompactMiniToggle(checked = checked, activeColor = activeColor)
        }
    }
}

@Composable
private fun CompactMiniToggle(
    checked: Boolean,
    activeColor: Color
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 13.dp else 0.dp,
        label = "mini_toggle_thumb"
    )
    Box(
        modifier = Modifier
            .width(30.dp)
            .height(17.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (checked) activeColor else Color(0xFF1F2937))
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(13.dp)
                .clip(CircleShape)
                .background(if (checked) Color.Black else SlateText)
        )
    }
}

@Composable
private fun PolicySwitchRow(
    label: String,
    checked: Boolean,
    isDanger: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    val activeColor = if (isDanger) ThreatRed else PhosphorEmerald
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (checked) activeColor.copy(alpha = 0.1f) else TerminalInputBg,
        border = BorderStroke(1.dp, if (checked) activeColor.copy(alpha = 0.55f) else TerminalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (isDanger && checked) ThreatRed else Color.White,
                fontSize = 12.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = if (isDanger) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            CompactMiniToggle(checked = checked, activeColor = activeColor)
        }
    }
}

@Composable
private fun ParentAppUpdatePane(
    currentDeviceId: String,
    devices: List<ControlledDeviceRecord>,
    appReleaseConfig: AppReleaseConfig,
    onPublishAppRelease: (
        versionCode: Int,
        versionName: String,
        apkUrl: String,
        forceUpdate: Boolean,
        releaseNotes: String,
        updateScope: String,
        allowedDeviceIds: List<String>
    ) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TerminalCardBg)
            .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag("parent_app_update_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = "DEPLOY APK UPDATE",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Installed Build: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                    color = PhosphorEmerald,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )
            }
        }

        UpdateRolloutFormContent(
            currentDeviceId = currentDeviceId,
            devices = devices,
            appReleaseConfig = appReleaseConfig,
            publishButtonTag = "publish_app_update_button",
            onPublishAppRelease = onPublishAppRelease
        )
    }
}

@Composable
private fun ParentDeployUpdateDialog(
    serverScriptVersion: Int,
    isLoading: Boolean,
    isScriptCopied: Boolean,
    onCopyUpdatedScript: () -> Unit,
    onSyncServer: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TerminalCardBg)
                .border(1.dp, AmberWarning.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                .padding(16.dp)
                .testTag("parent_deploy_update_dialog"),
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
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = "Script Update",
                        tint = AmberWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "UPDATE APPS SCRIPT (v$serverScriptVersion -> v${RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION})",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("close_deploy_popup_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Popup",
                        tint = SlateText
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyberCyan,
                    trackColor = TerminalBorder
                )
            }

            Text(
                text = "1. Copy Script v${RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION}\n2. Google Sheet -> Extensions -> Apps Script -> Replace & Save\n3. Deploy -> Manage deployments -> New version -> Deploy",
                color = SlateText,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                lineHeight = 16.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCopyUpdatedScript,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("deploy_popup_copy_script_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScriptCopied) PhosphorEmerald else CyberCyan,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isScriptCopied) "Copied!" else "Copy Script v${RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION}",
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedButton(
                    onClick = onSyncServer,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("deploy_popup_sync_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PhosphorEmerald)
                ) {
                    Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Verify", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun UpdateRolloutFormContent(
    currentDeviceId: String,
    devices: List<ControlledDeviceRecord>,
    appReleaseConfig: AppReleaseConfig,
    publishButtonTag: String,
    onPublishAppRelease: (
        versionCode: Int,
        versionName: String,
        apkUrl: String,
        forceUpdate: Boolean,
        releaseNotes: String,
        updateScope: String,
        allowedDeviceIds: List<String>
    ) -> Unit
) {
    var versionCodeInput by remember(appReleaseConfig.latestVersionCode) {
        mutableStateOf(appReleaseConfig.latestVersionCode.coerceAtLeast(BuildConfig.VERSION_CODE).toString())
    }
    var versionNameInput by remember(appReleaseConfig.latestVersionName) {
        mutableStateOf(
            if (appReleaseConfig.latestVersionCode >= BuildConfig.VERSION_CODE && appReleaseConfig.latestVersionName.isNotBlank()) {
                appReleaseConfig.latestVersionName
            } else {
                BuildConfig.VERSION_NAME
            }
        )
    }
    var apkUrlInput by remember(appReleaseConfig.apkDownloadUrl) {
        mutableStateOf(appReleaseConfig.apkDownloadUrl)
    }
    var notesInput by remember(appReleaseConfig.releaseNotes) {
        mutableStateOf(appReleaseConfig.releaseNotes)
    }
    var forceUpdateChecked by remember(appReleaseConfig.forceUpdate) {
        mutableStateOf(appReleaseConfig.forceUpdate)
    }
    var updateScope by remember(appReleaseConfig.updateScope) {
        mutableStateOf(if (appReleaseConfig.updateScope.equals("SELECTED", ignoreCase = true)) "SELECTED" else "ALL")
    }
    var selectedDeviceIds by remember(appReleaseConfig.allowedDeviceIds) {
        mutableStateOf(appReleaseConfig.allowedDeviceIds.toSet())
    }

    val targetableDevices = remember(devices, currentDeviceId) {
        devices.sortedByDescending { it.deviceId == currentDeviceId }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Version Code (Int)", color = SlateText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = versionCodeInput,
                onValueChange = { raw -> if (raw.all { it.isDigit() }) versionCodeInput = raw },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TerminalInputBg,
                    unfocusedContainerColor = TerminalInputBg,
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = TerminalBorder
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Version Name", color = SlateText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = versionNameInput,
                onValueChange = { versionNameInput = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("e.g. 1.2", color = SlateDim, fontSize = 12.sp) },
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TerminalInputBg,
                    unfocusedContainerColor = TerminalInputBg,
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = TerminalBorder
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("APK Download URL (GitHub / Direct Link)", color = SlateText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = apkUrlInput,
            onValueChange = { apkUrlInput = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("https://github.com/user/repo/releases/download/v1.3/app.apk", color = SlateDim, fontSize = 12.sp) },
            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TerminalInputBg,
                unfocusedContainerColor = TerminalInputBg,
                focusedBorderColor = PhosphorEmerald,
                unfocusedBorderColor = TerminalBorder
            ),
            shape = RoundedCornerShape(8.dp)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Release Notes (Optional)", color = SlateText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = notesInput,
            onValueChange = { notesInput = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Bug fixes and new modules...", color = SlateDim, fontSize = 12.sp) },
            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TerminalInputBg,
                unfocusedContainerColor = TerminalInputBg,
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = TerminalBorder
            ),
            shape = RoundedCornerShape(8.dp)
        )
    }

    // Target Device Scope Selector
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("WHO CAN RECEIVE THIS UPDATE?", color = SlateText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ControlPresetChip(
                label = "Test Parent",
                selected = updateScope == "SELECTED" && currentDeviceId.isNotBlank() && selectedDeviceIds == setOf(currentDeviceId),
                accentColor = AmberWarning,
                onClick = {
                    if (currentDeviceId.isNotBlank()) {
                        updateScope = "SELECTED"
                        selectedDeviceIds = setOf(currentDeviceId)
                    }
                },
                modifier = Modifier.weight(1f)
            )
            ControlPresetChip(
                label = "Selected (${selectedDeviceIds.size})",
                selected = updateScope == "SELECTED" && selectedDeviceIds != setOf(currentDeviceId),
                accentColor = PhosphorEmerald,
                onClick = { updateScope = "SELECTED" },
                modifier = Modifier.weight(1f)
            )
            ControlPresetChip(
                label = "All Devices",
                selected = updateScope == "ALL",
                accentColor = CyberCyan,
                onClick = { updateScope = "ALL" },
                modifier = Modifier.weight(1f)
            )
        }
    }

    AnimatedVisibility(visible = updateScope == "SELECTED") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalInputBg)
                .border(1.dp, PhosphorEmerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Allow update on selected phones:",
                    color = PhosphorEmerald,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
                if (targetableDevices.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Children",
                            color = CyanLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                selectedDeviceIds = targetableDevices
                                    .filter { it.deviceId != currentDeviceId }
                                    .map { it.deviceId }
                                    .toSet()
                            }
                        )
                        Text(
                            text = "All",
                            color = PhosphorEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                selectedDeviceIds = targetableDevices.map { it.deviceId }.toSet()
                            }
                        )
                        Text(
                            text = "Clear",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { selectedDeviceIds = emptySet() }
                        )
                    }
                }
            }

            if (targetableDevices.isEmpty()) {
                Text(
                    text = "Tap Sync to load registered devices.",
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )
            } else {
                targetableDevices.forEach { dev ->
                    val isParentSelf = dev.deviceId == currentDeviceId
                    val checked = selectedDeviceIds.contains(dev.deviceId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedDeviceIds = if (checked) {
                                    selectedDeviceIds - dev.deviceId
                                } else {
                                    selectedDeviceIds + dev.deviceId
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedDeviceIds = if (isChecked) {
                                    selectedDeviceIds + dev.deviceId
                                } else {
                                    selectedDeviceIds - dev.deviceId
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = PhosphorEmerald,
                                uncheckedColor = SlateMuted,
                                checkmarkColor = Color.Black
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isParentSelf) {
                                    "${dev.aliasName.ifBlank { dev.brandModel }} (THIS PARENT PHONE)"
                                } else {
                                    dev.aliasName.ifBlank { dev.brandModel }
                                },
                                color = if (isParentSelf) AmberWarning else Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${dev.deviceId} • v${dev.appVersionName} (Code ${dev.appVersionCode})",
                                color = SlateMuted,
                                fontSize = 10.sp,
                                fontFamily = FiraCodeFontFamily
                            )
                        }
                    }
                }
            }
        }
    }

    PolicySwitchRow(
        label = "Mark Release as Mandatory (Server Metadata)",
        checked = forceUpdateChecked,
        isDanger = true
    ) {
        forceUpdateChecked = it
    }

    Button(
        onClick = {
            val code = versionCodeInput.toIntOrNull() ?: 0
            onPublishAppRelease(
                code,
                versionNameInput,
                apkUrlInput,
                forceUpdateChecked,
                notesInput,
                updateScope,
                selectedDeviceIds.toList()
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(publishButtonTag),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CyberCyan,
            contentColor = Color.Black
        )
    ) {
        Text(
            text = when {
                updateScope == "SELECTED" && currentDeviceId.isNotBlank() && selectedDeviceIds == setOf(currentDeviceId) ->
                    "Deploy Update to Parent Phone (Test Only)"
                updateScope == "SELECTED" ->
                    "Deploy Update to ${selectedDeviceIds.size} Selected Phone(s)"
                else ->
                    "Deploy Update to All Devices"
            },
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ParentScriptAndPinPane(
    controlServerUrl: String,
    isScriptCopied: Boolean,
    onCopyUpdatedScript: () -> Unit,
    onUpdateControlUrl: (String) -> Unit,
    onChangeParentPin: (currentPin: String, newPin: String, confirmPin: String) -> Unit,
    onSwitchToChildMode: () -> Unit
) {
    var urlInput by remember(controlServerUrl) { mutableStateOf(controlServerUrl) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    // 1. Unified Apps Script Card (Compact)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, PhosphorEmerald.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "GOOGLE APPS SCRIPT & SERVER URL",
            color = Color.White,
            fontSize = 13.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Paste in Google Sheet -> Apps Script -> Deploy -> New version.",
            color = SlateMuted,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily
        )

        Button(
            onClick = onCopyUpdatedScript,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .testTag("parent_copy_script_button"),
            shape = RoundedCornerShape(9.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScriptCopied) PhosphorEmerald else CyberCyan,
                contentColor = Color.Black
            )
        ) {
            Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isScriptCopied) "Apps Script v${RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION} Copied!" else "Copy Apps Script v${RemoteDeviceControlClient.REQUIRED_SCRIPT_VERSION}",
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("parent_control_url_input"),
            placeholder = { Text("https://script.google.com/macros/s/.../exec", color = SlateDim, fontSize = 12.sp) },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TerminalInputBg,
                unfocusedContainerColor = TerminalInputBg,
                focusedBorderColor = PhosphorEmerald,
                unfocusedBorderColor = TerminalBorder
            ),
            shape = RoundedCornerShape(8.dp)
        )

        OutlinedButton(
            onClick = { onUpdateControlUrl(urlInput) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PhosphorEmerald)
        ) {
            Text("Save Control Server URL & Sync", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }

    // 2. Change Parent PIN Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TerminalCardBg)
            .border(1.dp, AmberWarning.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "CHANGE PARENT PIN",
            color = Color.White,
            fontSize = 14.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold
        )
        OutlinedTextField(
            value = currentPin,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) currentPin = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Current PIN", color = SlateDim, fontSize = 12.sp) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = FiraCodeFontFamily),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TerminalInputBg,
                unfocusedContainerColor = TerminalInputBg,
                focusedBorderColor = AmberWarning,
                unfocusedBorderColor = TerminalBorder
            ),
            shape = RoundedCornerShape(8.dp)
        )
        OutlinedTextField(
            value = newPin,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("New PIN (4–8 digits)", color = SlateDim, fontSize = 12.sp) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = FiraCodeFontFamily),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TerminalInputBg,
                unfocusedContainerColor = TerminalInputBg,
                focusedBorderColor = AmberWarning,
                unfocusedBorderColor = TerminalBorder
            ),
            shape = RoundedCornerShape(8.dp)
        )
        OutlinedTextField(
            value = confirmPin,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Confirm New PIN", color = SlateDim, fontSize = 12.sp) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = FiraCodeFontFamily),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TerminalInputBg,
                unfocusedContainerColor = TerminalInputBg,
                focusedBorderColor = AmberWarning,
                unfocusedBorderColor = TerminalBorder
            ),
            shape = RoundedCornerShape(8.dp)
        )
        Button(
            onClick = {
                onChangeParentPin(currentPin, newPin, confirmPin)
                if (currentPin.isNotBlank() &&
                    RemoteDeviceControlClient.isValidPinFormat(newPin) &&
                    newPin.trim() == confirmPin.trim()
                ) {
                    currentPin = ""
                    newPin = ""
                    confirmPin = ""
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .testTag("change_parent_pin_button"),
            shape = RoundedCornerShape(9.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberWarning, contentColor = Color.Black)
        ) {
            Text("Update Parent PIN", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }

    // 3. Role Reset Card
    OutlinedButton(
        onClick = onSwitchToChildMode,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .testTag("switch_to_child_mode_button"),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, RedButtonBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ThreatRed)
    ) {
        Icon(imageVector = Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Switch This Phone Back to Child Mode", fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun ChildAppPausedScreen(
    deviceId: String,
    onRefreshStatus: () -> Unit,
    onSecretAdminTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tapCount by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp)
            .testTag("child_app_paused_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(TerminalCardBg)
                .border(1.dp, ThreatRed.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(RedButtonBg)
                    .border(1.dp, ThreatRed.copy(alpha = 0.7f), CircleShape)
                    .clickable {
                        tapCount++
                        if (tapCount >= 5) {
                            tapCount = 0
                            onSecretAdminTap()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PauseCircle,
                    contentDescription = "Access Paused",
                    tint = ThreatRed,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "Access Paused by Administrator",
                color = Color.White,
                fontSize = 18.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Your device features are temporarily paused by your administrator. Please contact support or tap below to re-check status.",
                color = SlateText,
                fontSize = 13.sp,
                fontFamily = CleanUiFontFamily,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(TerminalCardElevated)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Device ID: $deviceId",
                    color = CyanLight,
                    fontSize = 11.sp,
                    fontFamily = FiraCodeFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onRefreshStatus,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("child_paused_refresh_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberCyan,
                    contentColor = Color.Black
                )
            ) {
                Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Check Status Now",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun InAppUpdaterDialog(
    release: AppReleaseConfig,
    isDownloading: Boolean,
    progressPct: Int,
    downloadedBytes: Long,
    totalBytes: Long,
    stageText: String,
    errorText: String?,
    hasDownloadedApk: Boolean,
    needsInstallPermission: Boolean,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val safePct = progressPct.coerceIn(0, 100)
    val sizeSummary = when {
        totalBytes > 0L -> "${InAppUpdateManager.formatBytesMb(downloadedBytes)} / ${InAppUpdateManager.formatBytesMb(totalBytes)}"
        downloadedBytes > 0L -> InAppUpdateManager.formatBytesMb(downloadedBytes)
        else -> ""
    }

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading,
            usePlatformDefaultWidth = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TerminalCardBg)
                .border(1.dp, PhosphorEmerald.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .padding(18.dp)
                .testTag("in_app_updater_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldBadgeBg)
                            .border(1.dp, PhosphorEmerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = "In-App Update",
                            tint = PhosphorEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "CyberGuard Update v${release.latestVersionName}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Installed v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) -> v${release.latestVersionName} (Code ${release.latestVersionCode})",
                            color = CyanLight,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                }
                if (!isDownloading) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("close_updater_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close Updater",
                            tint = SlateText
                        )
                    }
                }
            }

            if (release.releaseNotes.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerminalCardElevated)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = release.releaseNotes,
                        color = SlateText,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        lineHeight = 17.sp
                    )
                }
            }

            // Live 0% -> 100% Progress Box inside the app
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TerminalInputBg)
                    .border(
                        1.dp,
                        if (errorText != null) ThreatRed.copy(alpha = 0.6f)
                        else if (safePct >= 100) PhosphorEmerald.copy(alpha = 0.7f)
                        else CyberCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stageText.ifBlank { "Ready for direct in-app update" },
                        color = if (errorText != null) ThreatRed else if (safePct >= 100) PhosphorEmerald else Color.White,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Text(
                        text = "$safePct%",
                        color = if (safePct >= 100) PhosphorEmerald else CyberCyan,
                        fontSize = 15.sp,
                        fontFamily = FiraCodeFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("updater_progress_pct_text")
                    )
                }

                LinearProgressIndicator(
                    progress = { safePct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (safePct >= 100) PhosphorEmerald else CyberCyan,
                    trackColor = Color(0xFF1E293B)
                )

                if (sizeSummary.isNotBlank()) {
                    Text(
                        text = "Downloaded: $sizeSummary",
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = FiraCodeFontFamily
                    )
                }
            }

            if (!errorText.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = ThreatRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = errorText,
                        color = ThreatRed,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when {
                isDownloading -> {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("cancel_in_app_update_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RedButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ThreatRed)
                    ) {
                        Text("Cancel Download", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                needsInstallPermission && hasDownloadedApk -> {
                    Button(
                        onClick = onOpenInstallPermissionSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("allow_unknown_sources_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberWarning,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(imageVector = Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Allow App Install Permission",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onInstallNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PhosphorEmerald)
                    ) {
                        Text("I Allowed It — Install Now", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                hasDownloadedApk && safePct >= 100 -> {
                    Button(
                        onClick = onInstallNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("install_downloaded_apk_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Install Update (100% Ready)",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }

                else -> {
                    Button(
                        onClick = onStartDownload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_in_app_update_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(imageVector = Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (errorText != null) "Retry In-App Update" else "Download & Install Inside App",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}


