package com.financeai.app.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta oficial de FINANCE AI (Fintech Premium Dark & Light).
 */
object FinanceColors {
    // Paleta Oscura (predeterminada)
    val DarkBackground = Color(0xFF0B0F0D)
    val DarkSurface = Color(0xFF151C18)
    val DarkSurfaceElevated = Color(0xFF1C2520)
    val DarkSurfaceHighest = Color(0xFF232E28)
    val DarkBorder = Color(0xFF27342D)

    val PrimaryGreen = Color(0xFF16C784)
    val SecondaryGreen = Color(0xFF35D68B)
    val OnPrimaryDark = Color(0xFF062116)
    val PrimaryContainerDark = Color(0xFF103A29)

    val DarkTextPrimary = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFFA3ADA6)

    // Paleta Clara (opcional desde Ajustes)
    val LightBackground = Color(0xFFF4F7F5)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFECF2EE)
    val LightBorder = Color(0xFFD6E0DA)

    val LightPrimaryGreen = Color(0xFF0F9F68)
    val LightSecondaryGreen = Color(0xFF16C784)
    val OnPrimaryLight = Color(0xFFFFFFFF)
    val PrimaryContainerLight = Color(0xFFD8F5E8)

    val LightTextPrimary = Color(0xFF0D1511)
    val LightTextSecondary = Color(0xFF536159)

    // Semánticos financieros compartidos
    val Income = Color(0xFF16C784)
    val Expense = Color(0xFFFF6B6B)
    val ExpenseContainerDark = Color(0xFF3B1B1E)
    val ExpenseContainerLight = Color(0xFFFFE6E6)
    val Warning = Color(0xFFF5A623)
    val WarningContainerDark = Color(0xFF3A2A12)
    val WarningContainerLight = Color(0xFFFFF3DC)
    val Info = Color(0xFF4DA6FF)
}
