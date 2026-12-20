package com.financeai.app.presentation.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.designsystem.theme.FinanceTheme
import com.financeai.app.core.ui.components.AmountText
import com.financeai.app.core.ui.components.ChartPaletteColors
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.ExpenseDonutChart
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.MonthlyComparisonBarChart
import com.financeai.app.domain.analytics.AnalyticsTimeframe
import java.util.Locale
import kotlin.math.abs

@Composable
fun AnalyticsScreen(
    onOpenBudgets: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val report = state.report
    val spanishLocale = Locale.forLanguageTag("es-ES")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Análisis",
                subtitle = "Evolución, categorías y tendencias",
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsTimeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = state.timeframe == tf,
                            onClick = { viewModel.onTimeframeSelected(tf) },
                            label = { Text(tf.label) },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FinanceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            "Ingresos del periodo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AmountText(
                            money = report.periodIncome,
                            color = FinanceTheme.extendedColors.income,
                        )
                    }
                    FinanceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            "Gastos del periodo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AmountText(
                            money = report.periodExpense,
                            color = FinanceTheme.extendedColors.expense,
                        )
                    }
                }
            }

            item {
                FinanceCard {
                    Text("Evolución mensual (Ingresos vs. Gastos)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    MonthlyComparisonBarChart(points = report.monthlyEvolution)
                }
            }

            item {
                val delta = report.trendSummary.expenseDeltaPercent
                val savingsRate = report.trendSummary.savingsRatePercent
                FinanceCard {
                    Text("Tendencias", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val isIncrease = (delta ?: 0f) > 0f
                        Icon(
                            imageVector = if (isIncrease) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = if (isIncrease) {
                                FinanceTheme.extendedColors.expense
                            } else {
                                FinanceTheme.extendedColors.income
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    delta == null -> "Sin datos del mes anterior para comparar gasto."
                                    delta > 0f -> "El gasto este mes sube un ${String.format(spanishLocale, "%.1f", delta)}% frente al mes pasado."
                                    delta < 0f -> "El gasto este mes baja un ${String.format(spanishLocale, "%.1f", abs(delta))}% frente al mes pasado."
                                    else -> "Gasto idéntico al mes anterior."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (savingsRate != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tasa de ahorro del periodo: ${String.format(spanishLocale, "%.1f", savingsRate)}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            item {
                FinanceCard {
                    Text("Distribución de gastos", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (report.expenseDistribution.isEmpty()) {
                        EmptyStateView(
                            title = "Sin gastos registrados en este periodo",
                            description = "Cuando registres gastos verás el reparto porcentual por categoría aquí.",
                            icon = Icons.Rounded.PieChart,
                        )
                    } else {
                        ExpenseDonutChart(
                            stats = report.expenseDistribution,
                            totalExpense = report.periodExpense,
                        )
                    }
                }
            }

            if (report.expenseDistribution.isNotEmpty()) {
                item {
                    Text("Estadísticas por categoría", style = MaterialTheme.typography.titleMedium)
                }
                itemsIndexed(report.expenseDistribution, key = { _, item -> item.categoryId }) { idx, stat ->
                    val barColor = ChartPaletteColors[idx % ChartPaletteColors.size]
                    FinanceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(stat.categoryName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${stat.transactionCount} movimiento(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AmountText(money = stat.amount)
                            }
                            LinearProgressIndicator(
                                progress = { (stat.percentage / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                FinanceSecondaryButton(
                    text = "Gestionar presupuestos mensuales",
                    icon = Icons.Rounded.BarChart,
                    onClick = onOpenBudgets,
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
