package com.financeai.app.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceHeroCard
import com.financeai.app.core.ui.components.FinancePrimaryButton
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.StatusBadge
import com.financeai.app.core.ui.components.TrendLineChart
import com.financeai.app.domain.transactions.TransactionType

@Composable
fun DashboardScreen(
    onOpenIncomeForm: () -> Unit,
    onOpenExpenseForm: () -> Unit,
    onOpenAiAgent: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "FINANCE AI",
                subtitle = "Inicio • ${state.currency.code}",
                actions = {
                    IconButton(onClick = onOpenProfile) {
                        Icon(Icons.Rounded.Person, contentDescription = "Perfil")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Ajustes")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                FinanceHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Saldo total",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        StatusBadge(
                            text = if (state.isAuthenticated) "Sincronizado" else "Vista previa",
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AmountText(
                        money = state.totalBalance,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FinancePrimaryButton(
                            text = "Ingreso",
                            icon = Icons.Rounded.Add,
                            onClick = onOpenIncomeForm,
                            modifier = Modifier.weight(1f),
                        )
                        FinanceSecondaryButton(
                            text = "Gasto",
                            icon = Icons.Rounded.Remove,
                            onClick = onOpenExpenseForm,
                            modifier = Modifier.weight(1f),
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
                            text = "Ingresos del mes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AmountText(
                            money = state.monthlyIncome,
                            color = FinanceTheme.extendedColors.income,
                        )
                    }
                    FinanceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gastos del mes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AmountText(
                            money = state.monthlyExpense,
                            color = FinanceTheme.extendedColors.expense,
                        )
                    }
                }
            }

            item {
                FinanceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Ahorro neto del mes", style = MaterialTheme.typography.titleMedium)
                        AmountText(
                            money = state.monthlyNetSavings,
                            color = if (state.monthlyNetSavings.isNegative) {
                                FinanceTheme.extendedColors.expense
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }
            }

            item {
                FinanceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Evolución de ahorro (6 meses)", style = MaterialTheme.typography.titleMedium)
                        if (state.alertBudgetsCount > 0) {
                            StatusBadge(
                                text = "${state.alertBudgetsCount} alerta(s) presupuesto",
                                containerColor = FinanceTheme.extendedColors.warningContainer,
                                contentColor = FinanceTheme.extendedColors.warning,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TrendLineChart(points = state.evolutionPoints)
                }
            }

            item {
                FinanceCard(onClick = onOpenAiAgent) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Resumen del Agente IA", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    state.pendingAiActionsCount > 0 ->
                                        "Tienes ${state.pendingAiActionsCount} acción(es) propuesta(s) pendiente(s) de tu autorización."
                                    state.isAuthenticated ->
                                        "Consulta tus gastos, presupuestos o solicita propuestas al agente Gemini."
                                    else ->
                                        "Inicia sesión con Firebase y configura el backend para conversar con Gemini."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (state.recentTransactions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin movimientos recientes",
                        description = "Cuando registres ingresos o gastos aparecerán aquí ordenados por fecha.",
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        actionLabel = "Registrar gasto",
                        onActionClick = onOpenExpenseForm,
                    )
                }
            } else {
                item {
                    Text("Últimos movimientos", style = MaterialTheme.typography.titleMedium)
                }
                items(state.recentTransactions, key = { it.id }) { tx ->
                    val isIncome = tx.type == TransactionType.INCOME
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${tx.categoryName} • ${tx.accountName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AmountText(
                                money = if (isIncome) tx.amount else -tx.amount,
                                color = if (isIncome) {
                                    FinanceTheme.extendedColors.income
                                } else {
                                    FinanceTheme.extendedColors.expense
                                },
                                showPlusSign = isIncome,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
