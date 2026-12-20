package com.financeai.app.presentation.budgets

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.designsystem.theme.FinanceTheme
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.core.ui.components.AmountText
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceHeroCard
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.StatusBadge
import com.financeai.app.domain.budgets.BudgetProgressCalculator
import com.financeai.app.domain.budgets.BudgetStatus
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun BudgetsScreen(
    onBackClick: () -> Unit,
    viewModel: BudgetsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val spanishLocale = Locale.forLanguageTag("es-ES")
    val monthTitle = "${
        state.selectedMonth.month.getDisplayName(TextStyle.FULL, spanishLocale)
            .replaceFirstChar { it.uppercase(spanishLocale) }
    } ${state.selectedMonth.year}"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Presupuestos",
                subtitle = "Límites mensuales por categoría",
                onBackClick = onBackClick,
            )
        },
        floatingActionButton = {
            if (state.isAuthenticated) {
                FloatingActionButton(
                    onClick = viewModel::openCreateDialog,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nuevo presupuesto")
                }
            }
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
                FinanceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = viewModel::previousMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mes anterior")
                        }
                        Text(monthTitle, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = viewModel::nextMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mes siguiente")
                        }
                    }
                }
            }

            item {
                FinanceHeroCard {
                    Text(
                        text = "Consumido / Presupuesto total",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AmountText(
                            money = state.totalSpent,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "de ${MoneyFormatter.format(state.totalLimit)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (!state.isAuthenticated) {
                item {
                    EmptyStateView(
                        title = "Inicia sesión para gestionar presupuestos",
                        description = "Los presupuestos se almacenan bajo users/{uid}/budgets y se calculan automáticamente cruzando tus gastos reales del mes.",
                        icon = Icons.Rounded.TrackChanges,
                    )
                }
            } else if (state.budgets.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin presupuestos en $monthTitle",
                        description = "Define un límite mensual por categoría para controlar tu gasto en tiempo real.",
                        icon = Icons.Rounded.TrackChanges,
                        actionLabel = "Crear presupuesto",
                        onActionClick = viewModel::openCreateDialog,
                    )
                }
            } else {
                items(state.budgets, key = { it.id }) { budget ->
                    val status = BudgetProgressCalculator.statusOf(budget)
                    val progressColor = when (status) {
                        BudgetStatus.ON_TRACK -> FinanceTheme.extendedColors.income
                        BudgetStatus.WARNING -> FinanceTheme.extendedColors.warning
                        BudgetStatus.EXCEEDED -> FinanceTheme.extendedColors.expense
                    }
                    val badgeContainer = when (status) {
                        BudgetStatus.ON_TRACK -> MaterialTheme.colorScheme.primaryContainer
                        BudgetStatus.WARNING -> FinanceTheme.extendedColors.warningContainer
                        BudgetStatus.EXCEEDED -> FinanceTheme.extendedColors.expenseContainer
                    }
                    FinanceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(budget.categoryName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${MoneyFormatter.format(budget.spentAmount)} de ${MoneyFormatter.format(budget.limitAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(
                                    text = status.label,
                                    containerColor = badgeContainer,
                                    contentColor = progressColor,
                                )
                                IconButton(onClick = { viewModel.openEditDialog(budget) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar presupuesto")
                                }
                                IconButton(onClick = { viewModel.deleteBudget(budget.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar presupuesto")
                                }
                            }
                            LinearProgressIndicator(
                                progress = { budget.progressRatio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = progressColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                item {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (state.isDialogOpen) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = {
                Text(if (state.editingBudget == null) "Nuevo presupuesto" else "Editar presupuesto")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.expenseCategories.isNotEmpty()) {
                        Text("Categoría", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.expenseCategories.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategoryId == cat.id,
                                    onClick = { viewModel.onCategorySelected(cat.id) },
                                    label = { Text(cat.name) },
                                )
                            }
                        }
                    }
                    FinanceTextField(
                        value = state.limitInput,
                        onValueChange = viewModel::onLimitChange,
                        label = "Límite mensual (${state.currency.code})",
                        placeholder = "400,00",
                        errorText = state.formError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveBudget, enabled = !state.isSaving) {
                    Text(if (state.isSaving) "Guardando..." else "Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog) {
                    Text("Cancelar")
                }
            },
        )
    }
}
