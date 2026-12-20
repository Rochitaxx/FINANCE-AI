package com.financeai.app.domain.ai

import com.financeai.app.core.common.DomainResult
import kotlinx.coroutines.flow.Flow

data class AiReplyResult(
    val conversationId: String,
    val replyText: String,
    val createdActionIds: List<String>,
)

data class PendingActionResolution(
    val status: PendingActionStatus,
    val message: String,
)

interface AiAgentRepository {
    fun observeConversations(uid: String): Flow<List<AiConversation>>
    fun observeMessages(uid: String, conversationId: String): Flow<List<AiMessage>>
    fun observePendingActions(uid: String): Flow<List<PendingAction>>
    fun observeAuditLogs(uid: String): Flow<List<AuditLog>>

    suspend fun sendMessage(
        uid: String,
        conversationId: String?,
        message: String,
    ): DomainResult<AiReplyResult>

    suspend fun resolvePendingAction(
        uid: String,
        action: PendingAction,
        approve: Boolean,
    ): DomainResult<PendingActionResolution>
}

/**
 * Reglas locales de verificación previas al envío de autorización al backend.
 */
object PendingActionPolicy {

    fun isExpired(action: PendingAction, nowEpochMillis: Long): Boolean =
        nowEpochMillis > action.expiresAtEpochMillis

    fun validateCanResolve(
        action: PendingAction,
        currentUid: String,
        nowEpochMillis: Long,
    ): String? = when {
        action.ownerUid != currentUid ->
            "Esta acción pertenece a otro usuario."
        action.status != PendingActionStatus.PENDING ->
            "La acción ya fue procesada (${action.status.label})."
        action.oneTimeToken.isBlank() || action.payloadHash.isBlank() ->
            "Falta la firma de verificación de la propuesta."
        isExpired(action, nowEpochMillis) ->
            "La propuesta ha caducado. Solicita una nueva al agente."
        else -> null
    }
}
