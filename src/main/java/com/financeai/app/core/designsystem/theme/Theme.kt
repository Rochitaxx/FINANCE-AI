package com.financeai.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.financeai.app.core.common.ThemeMode

@Immutable
data class FinanceExtendedColors(
    val income: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val cardBorder: Color,
    val surfaceElevated: Color,
)

private val DarkExtendedColors = FinanceExtendedColors(
    income = FinanceColors.Income,
    expense = FinanceColors.Expense,
    expenseContainer = FinanceColors.ExpenseContainerDark,
    warning = FinanceColors.Warning,
    warningContainer = FinanceColors.WarningContainerDark,
    info = FinanceColors.Info,
    cardBorder = FinanceColors.DarkBorder,
    surfaceElevated = FinanceColors.DarkSurfaceElevated,
)

private val LightExtendedColors = FinanceExtendedColors(
    income = FinanceColors.LightPrimaryGreen,
    expense = Color(0xFFD9383A),
    expenseContainer = FinanceColors.ExpenseContainerLight,
    warning = Color(0xFFC97E00),
    warningContainer = FinanceColors.WarningContainerLight,
    info = Color(0xFF1D74D6),
    cardBorder = FinanceColors.LightBorder,
    surfaceElevated = FinanceColors.LightSurfaceElevated,
)

val LocalFinanceColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = FinanceColors.PrimaryGreen,
    onPrimary = FinanceColors.OnPrimaryDark,
    primaryContainer = FinanceColors.PrimaryContainerDark,
    onPrimaryContainer = FinanceColors.SecondaryGreen,
    secondary = FinanceColors.SecondaryGreen,
    onSecondary = FinanceColors.OnPrimaryDark,
    secondaryContainer = FinanceColors.DarkSurfaceElevated,
    onSecondaryContainer = FinanceColors.DarkTextPrimary,
    background = FinanceColors.DarkBackground,
    onBackground = FinanceColors.DarkTextPrimary,
    surface = FinanceColors.DarkSurface,
    onSurface = FinanceColors.DarkTextPrimary,
    surfaceVariant = FinanceColors.DarkSurfaceElevated,
    onSurfaceVariant = FinanceColors.DarkTextSecondary,
    surfaceContainerLow = FinanceColors.DarkSurface,
    surfaceContainer = FinanceColors.DarkSurfaceElevated,
    surfaceContainerHigh = FinanceColors.DarkSurfaceHighest,
    outline = FinanceColors.DarkBorder,
    outlineVariant = FinanceColors.DarkBorder,
    error = FinanceColors.Expense,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = FinanceColors.LightPrimaryGreen,
    onPrimary = FinanceColors.OnPrimaryLight,
    primaryContainer = FinanceColors.PrimaryContainerLight,
    onPrimaryContainer = FinanceColors.LightTextPrimary,
    secondary = FinanceColors.LightSecondaryGreen,
    onSecondary = FinanceColors.OnPrimaryLight,
    secondaryContainer = FinanceColors.LightSurfaceElevated,
    onSecondaryContainer = FinanceColors.LightTextPrimary,
    background = FinanceColors.LightBackground,
    onBackground = FinanceColors.LightTextPrimary,
    surface = FinanceColors.LightSurface,
    onSurface = FinanceColors.LightTextPrimary,
    surfaceVariant = FinanceColors.LightSurfaceElevated,
    onSurfaceVariant = FinanceColors.LightTextSecondary,
    surfaceContainerLow = FinanceColors.LightSurface,
    surfaceContainer = FinanceColors.LightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFE2EBE6),
    outline = FinanceColors.LightBorder,
    outlineVariant = FinanceColors.LightBorder,
    error = Color(0xFFD9383A),
    onError = Color.White,
)

@Composable
fun FinanceAiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFinanceColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinanceTypography,
            shapes = FinanceShapes,
            content = content,
        )
    }
}

object FinanceTheme {
    val extendedColors: FinanceExtendedColors
        @Composable get() = LocalFinanceColors.current
}
