package com.financeai.app.data.ai

import com.financeai.app.domain.ai.AiConversation
import com.financeai.app.domain.ai.AiMessage
import com.financeai.app.domain.ai.AiMessageRole
import com.financeai.app.domain.ai.AuditLog
import com.financeai.app.domain.ai.PendingAction
import com.financeai.app.domain.ai.PendingActionStatus
import com.financeai.app.domain.ai.PendingActionType

data class AiConversationDto(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val lastMessagePreview: String = "",
    val updatedAtEpochMillis: Long = 0L,
) {
    fun toDomain(): AiConversation = AiConversation(
        id = id,
        ownerUid = ownerUid,
        title = title,
        lastMessagePreview = lastMessagePreview,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
}

data class AiMessageDto(
    val id: String = "",
    val conversationId: String = "",
    val role: String = AiMessageRole.ASSISTANT.name,
    val content: String = "",
    val linkedPendingActionId: String? = null,
    val createdAtEpochMillis: Long = 0L,
) {
    fun toDomain(): AiMessage {
        val parsedRole = AiMessageRole.entries.firstOrNull { it.name == role } ?: AiMessageRole.ASSISTANT
        return AiMessage(
            id = id,
            conversationId = conversationId,
            role = parsedRole,
            content = content,
            linkedPendingActionId = linkedPendingActionId,
            createdAtEpochMillis = createdAtEpochMillis,
        )
    }
}

data class PendingActionDto(
    val id: String = "",
    val ownerUid: String = "",
    val actionType: String = PendingActionType.CREATE_TRANSACTION.wireValue,
    val summary: String = "",
    val payloadJson: String = "",
    val payloadHash: String = "",
    val status: String = PendingActionStatus.PENDING.wireValue,
    val oneTimeToken: String = "",
    val createdAtEpochMillis: Long = 0L,
    val expiresAtEpochMillis: Long = 0L,
    val resolvedAtEpochMillis: Long? = null,
) {
    fun toDomain(): PendingAction {
        val type = PendingActionType.entries.firstOrNull { it.wireValue == actionType }
            ?: PendingActionType.CREATE_TRANSACTION
        val parsedStatus = PendingActionStatus.entries.firstOrNull { it.wireValue == status }
            ?: PendingActionStatus.PENDING
        return PendingAction(
            id = id,
            ownerUid = ownerUid,
            actionType = type,
            summary = summary,
            payloadJson = payloadJson,
            payloadHash = payloadHash,
            status = parsedStatus,
            oneTimeToken = oneTimeToken,
            createdAtEpochMillis = createdAtEpochMillis,
            expiresAtEpochMillis = expiresAtEpochMillis,
            resolvedAtEpochMillis = resolvedAtEpochMillis,
        )
    }
}

data class AuditLogDto(
    val id: String = "",
    val ownerUid: String = "",
    val actionId: String? = null,
    val eventType: String = "",
    val outcome: String = "",
    val summary: String = "",
    val createdAtEpochMillis: Long = 0L,
) {
    fun toDomain(): AuditLog = AuditLog(
        id = id,
        ownerUid = ownerUid,
        actionId = actionId,
        eventType = eventType,
        outcome = outcome,
        summary = summary,
        createdAtEpochMillis = createdAtEpochMillis,
    )
}
