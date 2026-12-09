package com.example.yungasdistribuidora.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Corporate dark palette scoped to presales, including dialogs and menus. */
object PresaleColors {
    val Background = Color(0xFF0B1F2D)
    val Header = Color(0xFF12394F)
    val Card = Color(0xFF153447)
    val Dialog = Color(0xFF1E3444)
    val Text = Color(0xFFF8FAFC)
    val SecondaryText = Color(0xFFCBD5E1)
    val Action = Color(0xFF2DD4BF)
    val OnAction = Background
    val Success = Color(0xFF4ADE80)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFF87171)
    val Outline = Color(0xFF94A3B8)
    val SuccessContainer = Color(0xFF163D32)
    val WarningContainer = Color(0xFF423923)
    val ErrorContainer = Color(0xFF492A32)
}

private val PresaleScheme = darkColorScheme(
    primary = PresaleColors.Action,
    onPrimary = PresaleColors.OnAction,
    primaryContainer = PresaleColors.Header,
    onPrimaryContainer = PresaleColors.Text,
    secondary = PresaleColors.Success,
    onSecondary = PresaleColors.OnAction,
    secondaryContainer = PresaleColors.SuccessContainer,
    onSecondaryContainer = PresaleColors.Success,
    tertiary = PresaleColors.Warning,
    onTertiary = PresaleColors.OnAction,
    tertiaryContainer = PresaleColors.WarningContainer,
    onTertiaryContainer = PresaleColors.Warning,
    background = PresaleColors.Background,
    onBackground = PresaleColors.Text,
    surface = PresaleColors.Card,
    onSurface = PresaleColors.Text,
    surfaceVariant = PresaleColors.Card,
    onSurfaceVariant = PresaleColors.SecondaryText,
    surfaceTint = PresaleColors.Action,
    surfaceContainer = PresaleColors.Card,
    surfaceContainerHigh = PresaleColors.Dialog,
    surfaceContainerHighest = PresaleColors.Dialog,
    outline = PresaleColors.Outline,
    outlineVariant = PresaleColors.Outline,
    error = PresaleColors.Error,
    onError = PresaleColors.OnAction,
    errorContainer = PresaleColors.ErrorContainer,
    onErrorContainer = PresaleColors.Error,
    inverseSurface = PresaleColors.SecondaryText,
    inverseOnSurface = PresaleColors.Background,
    inversePrimary = Color(0xFF086B60)
)

/** Preserves the existing app's dark-only theme and typography. */
@Composable
fun PresaleTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PresaleScheme, content = content)
}
