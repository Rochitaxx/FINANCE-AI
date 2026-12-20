package com.financeai.app.domain.ai

enum class AiMessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
}

enum class PendingActionStatus(val wireValue: String, val label: String) {
    PENDING("pending", "Pendiente"),
    APPROVED("approved", "Aprobada"),
    REJECTED("rejected", "Rechazada"),
    EXPIRED("expired", "Expirada"),
    EXECUTED("executed", "Ejecutada"),
    FAILED("failed", "Fallida"),
}

enum class PendingActionType(val wireValue: String, val label: String) {
    CREATE_TRANSACTION("create_transaction_proposal", "Registrar movimiento"),
    UPDATE_TRANSACTION("update_transaction_proposal", "Editar movimiento"),
    DELETE_TRANSACTION("delete_transaction_proposal", "Eliminar movimiento"),
    CREATE_BUDGET("create_budget_proposal", "Crear presupuesto"),
    CREATE_SAVINGS_GOAL("create_savings_goal_proposal", "Crear objetivo de ahorro"),
}

data class AiConversation(
    val id: String,
    val ownerUid: String,
    val title: String,
    val lastMessagePreview: String,
    val updatedAtEpochMillis: Long,
)

data class AiMessage(
    val id: String,
    val conversationId: String,
    val role: AiMessageRole,
    val content: String,
    val linkedPendingActionId: String? = null,
    val createdAtEpochMillis: Long,
)

/**
 * Propuesta generada por el backend a partir del agente Gemini que requiere
 * aprobación explícita del usuario antes de ejecutarse en Firestore.
 */
data class PendingAction(
    val id: String,
    val ownerUid: String,
    val actionType: PendingActionType,
    val summary: String,
    val payloadJson: String,
    val payloadHash: String,
    val status: PendingActionStatus,
    val oneTimeToken: String,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val resolvedAtEpochMillis: Long? = null,
)

data class AuditLog(
    val id: String,
    val ownerUid: String,
    val actionId: String?,
    val eventType: String,
    val outcome: String,
    val summary: String,
    val createdAtEpochMillis: Long,
)
