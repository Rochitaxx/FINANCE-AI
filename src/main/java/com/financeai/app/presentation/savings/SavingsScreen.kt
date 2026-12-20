package com.financeai.app.presentation.savings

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.core.ui.components.AmountText
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceHeroCard
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.StatusBadge
import com.financeai.app.domain.savings.SavingsCompletionEstimate
import com.financeai.app.domain.savings.SavingsProjectionCalculator
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SavingsScreen(
    viewModel: SavingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val spanishLocale = Locale.forLanguageTag("es-ES")
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", spanishLocale) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Ahorros",
                subtitle = "Objetivos, aportaciones y estimaciones",
            )
        },
        floatingActionButton = {
            if (state.isAuthenticated) {
                FloatingActionButton(
                    onClick = viewModel::openCreateDialog,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nuevo objetivo")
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
                FinanceHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Total ahorrado en metas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        StatusBadge(
                            text = "${state.completedCount}/${state.goals.size} completadas",
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AmountText(
                        money = state.totalSaved,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Objetivo global: ${MoneyFormatter.format(state.totalTarget)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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

            if (!state.isAuthenticated) {
                item {
                    EmptyStateView(
                        title = "Inicia sesión para gestionar tus ahorros",
                        description = "Tus objetivos se guardan de forma privada en users/{uid}/savingsGoals, calculando progreso y fecha estimada de cumplimiento.",
                        icon = Icons.Rounded.Savings,
                    )
                }
            } else if (state.goals.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin objetivos de ahorro aún",
                        description = "Crea un fondo de emergencia, viaje o meta personal y registra tus aportaciones.",
                        icon = Icons.Rounded.Savings,
                        actionLabel = "Crear objetivo",
                        onActionClick = viewModel::openCreateDialog,
                    )
                }
            } else {
                items(state.goals, key = { it.id }) { goal ->
                    val estimate = SavingsProjectionCalculator.estimateCompletion(goal)
                    val estimateLabel = when (estimate) {
                        SavingsCompletionEstimate.Completed -> "Objetivo cumplido"
                        SavingsCompletionEstimate.MissingMonthlyEstimate -> "Define aportación mensual para estimar fecha"
                        is SavingsCompletionEstimate.Projected ->
                            "Estimado: ${dateFormatter.format(estimate.estimatedDate)} (${estimate.monthsRemaining} ${if (estimate.monthsRemaining == 1L) "mes" else "meses"})"
                    }
                    val pct = (goal.progressRatio * 100f).toInt()

                    FinanceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goal.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${MoneyFormatter.format(goal.currentAmount)} de ${MoneyFormatter.format(goal.targetAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(
                                    text = "$pct%",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                                IconButton(onClick = { viewModel.openEditDialog(goal) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar objetivo")
                                }
                                IconButton(onClick = { viewModel.deleteGoal(goal.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar objetivo")
                                }
                            }

                            LinearProgressIndicator(
                                progress = { goal.progressRatio },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = estimateLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            FinanceSecondaryButton(
                                text = "Registrar aportación",
                                icon = Icons.Rounded.Add,
                                onClick = { viewModel.openContributionDialog(goal) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (state.isGoalDialogOpen) {
        AlertDialog(
            onDismissRequest = viewModel::dismissGoalDialog,
            title = {
                Text(if (state.editingGoal == null) "Nuevo objetivo de ahorro" else "Editar objetivo")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FinanceTextField(
                        value = state.nameInput,
                        onValueChange = viewModel::onNameChange,
                        label = "Nombre del objetivo",
                        placeholder = "Ej. Fondo de emergencia",
                    )
                    FinanceTextField(
                        value = state.targetInput,
                        onValueChange = viewModel::onTargetChange,
                        label = "Cantidad objetivo (${state.currency.code})",
                        placeholder = "3000,00",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    FinanceTextField(
                        value = state.initialSavedInput,
                        onValueChange = viewModel::onInitialSavedChange,
                        label = "Ahorrado actual (${state.currency.code})",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    FinanceTextField(
                        value = state.monthlyEstimateInput,
                        onValueChange = viewModel::onMonthlyEstimateChange,
                        label = "Aportación mensual estimada (opcional)",
                        placeholder = "300,00",
                        errorText = state.goalFormError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveGoal, enabled = !state.isSaving) {
                    Text(if (state.isSaving) "Guardando..." else "Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissGoalDialog) {
                    Text("Cancelar")
                }
            },
        )
    }

    state.contributionGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = viewModel::dismissContributionDialog,
            title = { Text("Aportar a ${goal.name}") },
            text = {
                FinanceTextField(
                    value = state.contributionInput,
                    onValueChange = viewModel::onContributionChange,
                    label = "Importe de la aportación (${goal.targetAmount.currency.code})",
                    placeholder = "100,00",
                    errorText = state.contributionError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::submitContribution, enabled = !state.isSaving) {
                    Text(if (state.isSaving) "Registrando..." else "Aportar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissContributionDialog) {
                    Text("Cancelar")
                }
            },
        )
    }
}
