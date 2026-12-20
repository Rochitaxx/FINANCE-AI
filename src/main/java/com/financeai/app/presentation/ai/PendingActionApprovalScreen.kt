package com.financeai.app.presentation.ai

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
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.designsystem.theme.FinanceTheme
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.StatusBadge
import com.financeai.app.domain.ai.PendingActionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PendingActionApprovalScreen(
    onBackClick: () -> Unit,
    viewModel: AiAgentViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val formatter = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-ES"))
    }
    val resolvedHistory = state.allActions.filter { it.status != PendingActionStatus.PENDING }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Autorizaciones y auditoría",
                subtitle = "Aprobación verificable de un solo uso",
                onBackClick = onBackClick,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.feedbackBanner?.let { banner ->
                item {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item {
                Text("Pendientes de aprobación", style = MaterialTheme.typography.titleMedium)
            }

            if (state.pendingActions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin acciones pendientes",
                        description = "Cuando el agente Gemini proponga registrar o modificar movimientos, presupuestos u objetivos, aparecerán aquí para tu aprobación explícita.",
                        icon = Icons.Rounded.VerifiedUser,
                    )
                }
            } else {
                items(state.pendingActions, key = { it.id }) { action ->
                    PendingActionInlineCard(
                        action = action,
                        isResolving = state.resolvingActionId == action.id,
                        onApprove = { viewModel.resolveAction(action, approve = true) },
                        onReject = { viewModel.resolveAction(action, approve = false) },
                    )
                }
            }

            if (resolvedHistory.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Historial de propuestas", style = MaterialTheme.typography.titleMedium)
                }
                items(resolvedHistory, key = { "hist_${it.id}" }) { action ->
                    val (bg, fg) = when (action.status) {
                        PendingActionStatus.EXECUTED ->
                            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                        PendingActionStatus.REJECTED,
                        PendingActionStatus.EXPIRED,
                        PendingActionStatus.FAILED,
                        -> FinanceTheme.extendedColors.expenseContainer to FinanceTheme.extendedColors.expense
                        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(action.summary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = formatter.format(Date(action.resolvedAtEpochMillis ?: action.createdAtEpochMillis)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusBadge(text = action.status.label, containerColor = bg, contentColor = fg)
                        }
                    }
                }
            }

            if (state.auditLogs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Registro de auditoría", style = MaterialTheme.typography.titleMedium)
                }
                items(state.auditLogs, key = { "log_${it.id}" }) { log ->
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${log.eventType} • ${formatter.format(Date(log.createdAtEpochMillis))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusBadge(
                                text = log.outcome,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
