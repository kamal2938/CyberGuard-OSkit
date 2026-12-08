package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val CyberGuardColorScheme = darkColorScheme(
    primary = PhosphorEmerald,
    onPrimary = Color.Black,
    primaryContainer = EmeraldBadgeBg,
    onPrimaryContainer = PhosphorEmerald,
    secondary = CyberCyan,
    onSecondary = Color.Black,
    secondaryContainer = TerminalCardBg,
    onSecondaryContainer = CyanLight,
    tertiary = AmberWarning,
    onTertiary = Color.Black,
    error = ThreatRed,
    onError = Color.Black,
    background = TerminalVoid,
    onBackground = PhosphorEmerald,
    surface = TerminalWindowBg,
    onSurface = SlateText,
    surfaceVariant = TerminalCardBg,
    onSurfaceVariant = SlateMuted,
    outline = TerminalBorder
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = CyberGuardColorScheme,
        typography = Typography,
        content = content
    )
}
