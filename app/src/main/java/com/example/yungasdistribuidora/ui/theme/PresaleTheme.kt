package com.example.yungasdistribuidora.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
