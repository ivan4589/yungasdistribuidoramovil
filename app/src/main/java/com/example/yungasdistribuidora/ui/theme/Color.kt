package com.example.yungasdistribuidora.ui.theme

import androidx.compose.ui.graphics.Color

// Global Theme Colors
val White = Color(0xFFFFFFFF)
val PrimaryNavy = Color(0xFF0B1F2D)
val SecondaryBlue = Color(0xFF12394F)
val TurquoiseAccent = Color(0xFF2DD4BF)
val CorporateGreen = Color(0xFF4ADE80)
val CardBackground = Color(0xFF153447)
val TextGray = Color(0xFFCBD5E1)
val ErrorRed = Color(0xFFFCA5A5)

// Presale & Global Dark Palette (High Contrast WCAG AA)
val PresaleDarkBg = PrimaryNavy
val PresaleDarkHeader = SecondaryBlue
val PresaleDarkCard = CardBackground
val PresaleDarkDialog = Color(0xFF1E3444)
val PresaleDarkTextPrimary = Color(0xFFF8FAFC)
val PresaleDarkTextSecondary = TextGray
val PresaleDarkAction = TurquoiseAccent
val PresaleDarkOnAction = PrimaryNavy
val PresaleDarkMoney = TurquoiseAccent
val PresaleDarkSuccess = CorporateGreen
val PresaleDarkSuccessContainer = Color(0xFF163D32)
val PresaleDarkError = ErrorRed
val PresaleDarkErrorContainer = Color(0xFF492A32)
val PresaleDarkWarning = Color(0xFFFBBF24)
val PresaleDarkWarningContainer = Color(0xFF423923)
val PresaleDarkOutline = Color(0xFF94A3B8)
val PresaleDarkDisabledBg = Color(0xFF1E293B)
val PresaleDarkDisabledText = Color(0xFF94A3B8)

// Centralized Semantic Presale Colors
object PresaleColors {
    val Background = PresaleDarkBg
    val Header = PresaleDarkHeader
    val Card = PresaleDarkCard
    val Dialog = PresaleDarkDialog
    val Text = PresaleDarkTextPrimary
    val TextPrimary = PresaleDarkTextPrimary
    val SecondaryText = PresaleDarkTextSecondary
    val TextSecondary = PresaleDarkTextSecondary
    val Action = PresaleDarkAction
    val OnAction = PresaleDarkOnAction
    val Money = PresaleDarkMoney
    val Success = PresaleDarkSuccess
    val SuccessContainer = PresaleDarkSuccessContainer
    val Error = PresaleDarkError
    val ErrorContainer = PresaleDarkErrorContainer
    val Warning = PresaleDarkWarning
    val WarningContainer = PresaleDarkWarningContainer
    val Outline = PresaleDarkOutline
    val DisabledContainer = PresaleDarkDisabledBg
    val DisabledContent = PresaleDarkDisabledText
}
