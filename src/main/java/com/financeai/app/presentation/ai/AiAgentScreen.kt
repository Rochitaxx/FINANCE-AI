package com.financeai.app.presentation.ai

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.designsystem.theme.FinanceTheme
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinancePrimaryButton
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.StatusBadge
import com.financeai.app.domain.ai.AiMessageRole
import com.financeai.app.domain.ai.PendingAction

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAgentScreen(
    onOpenPendingApprovals: () -> Unit,
    viewModel: AiAgentViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val samplePrompts = listOf(
        "¿Cuánto he gastado este mes?",
        "¿Cuánto he ahorrado?",
        "¿Dónde gasto más dinero?",
        "¿Puedo ahorrar 300 euros al mes?",
        "Quiero registrar 50 euros de supermercado",
        "Prepara un presupuesto mensual de 400 euros para comida",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Agente IA",
                subtitle = "Gemini backend + autorización explícita",
                actions = {
                    IconButton(onClick = { viewModel.selectConversation(null) }) {
                        Icon(
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = "Nueva conversación",
                        )
                    }
                    IconButton(onClick = onOpenPendingApprovals) {
                        BadgedBox(
                            badge = {
                                if (state.pendingActions.isNotEmpty()) {
                                    Badge { Text("${state.pendingActions.size}") }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Acciones pendientes",
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.conversations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.activeConversationId == null,
                        onClick = { viewModel.selectConversation(null) },
                        label = { Text("Nueva") },
                    )
                    state.conversations.forEach { conv ->
                        FilterChip(
                            selected = state.activeConversationId == conv.id,
                            onClick = { viewModel.selectConversation(conv.id) },
                            label = { Text(conv.title.ifBlank { "Conversación" }) },
                        )
                    }
                }
            }

            if (state.isSending) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            state.feedbackBanner?.let { banner ->
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.pendingActions.isNotEmpty()) {
                    items(state.pendingActions, key = { "pending_${it.id}" }) { action ->
                        PendingActionInlineCard(
                            action = action,
                            isResolving = state.resolvingActionId == action.id,
                            onApprove = { viewModel.resolveAction(action, approve = true) },
                            onReject = { viewModel.resolveAction(action, approve = false) },
                        )
                    }
                }

                if (state.messages.isEmpty()) {
                    item {
                        FinanceCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text("Asistente financiero seguro", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Gemini consulta tus datos reales mediante herramientas en Firebase Cloud Functions. Ninguna operación de escritura se ejecuta sin tu aprobación explícita.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Prueba a preguntar:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            samplePrompts.forEach { sample ->
                                AssistChip(
                                    onClick = { viewModel.onInputChange(sample) },
                                    label = { Text(sample) },
                                )
                            }
                        }
                    }

                    if (!state.isAuthenticated) {
                        item {
                            EmptyStateView(
                                title = "Inicia sesión para conversar con FINANCE AI",
                                description = "Necesitas sesión Firebase Auth activa y Cloud Functions desplegadas con GEMINI_API_KEY.",
                                icon = Icons.Rounded.AutoAwesome,
                            )
                        }
                    }
                } else {
                    items(state.messages, key = { it.id }) { msg ->
                        val isUser = msg.role == AiMessageRole.USER
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = if (isUser) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                modifier = Modifier.fillMaxWidth(0.88f),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (isUser) "Tú" else "FINANCE AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = msg.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FinanceTextField(
                value = state.inputMessage,
                onValueChange = viewModel::onInputChange,
                label = "Pregunta a FINANCE AI",
                placeholder = "Escribe en lenguaje natural...",
                trailingIcon = {
                    IconButton(
                        onClick = { viewModel.sendMessage() },
                        enabled = state.inputMessage.isNotBlank() && !state.isSending,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar",
                        )
                    }
                },
            )
            Text(
                text = "Las respuestas de IA son informativas y no constituyen asesoramiento financiero regulado.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PendingActionInlineCard(
    action: PendingAction,
    isResolving: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    FinanceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = action.actionType.label,
                style = MaterialTheme.typography.labelLarge,
                color = FinanceTheme.extendedColors.warning,
            )
            StatusBadge(
                text = action.status.label,
                containerColor = FinanceTheme.extendedColors.warningContainer,
                contentColor = FinanceTheme.extendedColors.warning,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(action.summary, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Firma verificable: ${action.payloadHash.take(12)}… (un solo uso)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FinancePrimaryButton(
                text = if (isResolving) "Procesando..." else "Aprobar",
                icon = Icons.Rounded.Check,
                enabled = !isResolving,
                onClick = onApprove,
                modifier = Modifier.weight(1f),
            )
            FinanceSecondaryButton(
                text = "Rechazar",
                icon = Icons.Rounded.Close,
                enabled = !isResolving,
                onClick = onReject,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
