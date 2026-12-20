package com.financeai.app.presentation.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.DomainResult
import com.financeai.app.domain.ai.AiAgentRepository
import com.financeai.app.domain.ai.AiConversation
import com.financeai.app.domain.ai.AiMessage
import com.financeai.app.domain.ai.AuditLog
import com.financeai.app.domain.ai.PendingAction
import com.financeai.app.domain.ai.PendingActionStatus
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiAgentUiState(
    val isAuthenticated: Boolean = false,
    val conversations: List<AiConversation> = emptyList(),
    val activeConversationId: String? = null,
    val messages: List<AiMessage> = emptyList(),
    val pendingActions: List<PendingAction> = emptyList(),
    val allActions: List<PendingAction> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val inputMessage: String = "",
    val isSending: Boolean = false,
    val resolvingActionId: String? = null,
    val feedbackBanner: String? = null,
)

private data class AiDraft(
    val activeConversationId: String? = null,
    val inputMessage: String = "",
    val isSending: Boolean = false,
    val resolvingActionId: String? = null,
    val feedbackBanner: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AiAgentViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val aiAgentRepository: AiAgentRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(AiDraft())

    private val conversationsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            aiAgentRepository.observeConversations(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    private val messagesFlow = combine(
        authRepository.sessionState,
        draft,
    ) { session, d -> session to d.activeConversationId }
        .flatMapLatest { (session, convId) ->
            if (session is AuthSessionState.Authenticated && !convId.isNullOrBlank()) {
                aiAgentRepository.observeMessages(session.user.uid, convId)
            } else {
                flowOf(emptyList())
            }
        }

    private val actionsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            aiAgentRepository.observePendingActions(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    private val auditFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            aiAgentRepository.observeAuditLogs(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<AiAgentUiState> = combine(
        authRepository.sessionState,
        conversationsFlow,
        messagesFlow,
        combine(actionsFlow, auditFlow) { a, l -> a to l },
        draft,
    ) { session, conversations, messages, actionsAndLogs, editor ->
        val (actions, logs) = actionsAndLogs
        val pendingOnly = actions.filter { it.status == PendingActionStatus.PENDING }
        AiAgentUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            conversations = conversations,
            activeConversationId = editor.activeConversationId,
            messages = messages,
            pendingActions = pendingOnly,
            allActions = actions,
            auditLogs = logs,
            inputMessage = editor.inputMessage,
            isSending = editor.isSending,
            resolvingActionId = editor.resolvingActionId,
            feedbackBanner = editor.feedbackBanner,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiAgentUiState(),
    )

    fun onInputChange(value: String) {
        draft.update { it.copy(inputMessage = value, feedbackBanner = null) }
    }

    fun selectConversation(conversationId: String?) {
        draft.update { it.copy(activeConversationId = conversationId, feedbackBanner = null) }
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: draft.value.inputMessage).trim()
        if (text.isEmpty() || draft.value.isSending) return

        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated
        if (session == null) {
            draft.update {
                it.copy(
                    feedbackBanner = "Inicia sesión con Firebase y configura GEMINI_API_KEY en Cloud Functions para consultar al agente.",
                )
            }
            return
        }

        val currentConvId = draft.value.activeConversationId
        viewModelScope.launch {
            draft.update {
                it.copy(
                    inputMessage = if (overrideText == null) "" else it.inputMessage,
                    isSending = true,
                    feedbackBanner = null,
                )
            }
            when (val res = aiAgentRepository.sendMessage(session.user.uid, currentConvId, text)) {
                is DomainResult.Success -> {
                    draft.update {
                        it.copy(
                            activeConversationId = res.data.conversationId.ifBlank { currentConvId },
                            isSending = false,
                        )
                    }
                }
                is DomainResult.Error -> {
                    draft.update {
                        it.copy(
                            isSending = false,
                            feedbackBanner = res.message,
                        )
                    }
                }
            }
        }
    }

    fun resolveAction(action: PendingAction, approve: Boolean) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        if (draft.value.resolvingActionId != null) return

        viewModelScope.launch {
            draft.update { it.copy(resolvingActionId = action.id, feedbackBanner = null) }
            when (val res = aiAgentRepository.resolvePendingAction(session.user.uid, action, approve)) {
                is DomainResult.Success -> {
                    draft.update {
                        it.copy(
                            resolvingActionId = null,
                            feedbackBanner = res.data.message,
                        )
                    }
                }
                is DomainResult.Error -> {
                    draft.update {
                        it.copy(
                            resolvingActionId = null,
                            feedbackBanner = res.message,
                        )
                    }
                }
            }
        }
    }
}
