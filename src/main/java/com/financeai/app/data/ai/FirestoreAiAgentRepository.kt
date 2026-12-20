package com.financeai.app.data.ai

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.data.firebase.FirebaseClients
import com.financeai.app.domain.ai.AiAgentRepository
import com.financeai.app.domain.ai.AiConversation
import com.financeai.app.domain.ai.AiMessage
import com.financeai.app.domain.ai.AiReplyResult
import com.financeai.app.domain.ai.AuditLog
import com.financeai.app.domain.ai.PendingAction
import com.financeai.app.domain.ai.PendingActionPolicy
import com.financeai.app.domain.ai.PendingActionResolution
import com.financeai.app.domain.ai.PendingActionStatus
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

interface AiFunctionsGateway {
    val isConfigured: Boolean
    suspend fun askAgent(conversationId: String?, message: String): AiReplyResult
    suspend fun resolveAction(
        actionId: String,
        approve: Boolean,
        expectedPayloadHash: String,
        oneTimeToken: String,
    ): PendingActionResolution
}

@Singleton
class FirebaseAiFunctionsGateway @Inject constructor(
    private val clientProvider: FirebaseClients,
) : AiFunctionsGateway {

    override val isConfigured: Boolean
        get() = clientProvider.isConfigured

    @Suppress("UNCHECKED_CAST")
    override suspend fun askAgent(conversationId: String?, message: String): AiReplyResult {
        val functions = requireNotNull(clientProvider.functionsOrNull()) {
            "Firebase Cloud Functions no está configurado."
        }
        val payload = hashMapOf<String, Any>(
            "message" to message.trim(),
        )
        if (!conversationId.isNullOrBlank()) {
            payload["conversationId"] = conversationId
        }

        val result = functions
            .getHttpsCallable("askFinanceAgent")
            .call(payload)
            .await()

        val map = (result.getData() as? Map<String, Any?>).orEmpty()
        val convId = map["conversationId"] as? String ?: ""
        val replyText = map["replyText"] as? String ?: "Consulta completada."
        val pendingList = (map["pendingActions"] as? List<Map<String, Any?>>).orEmpty()
        val actionIds = pendingList.mapNotNull { it["id"] as? String }
        return AiReplyResult(
            conversationId = convId,
            replyText = replyText,
            createdActionIds = actionIds,
        )
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun resolveAction(
        actionId: String,
        approve: Boolean,
        expectedPayloadHash: String,
        oneTimeToken: String,
    ): PendingActionResolution {
        val functions = requireNotNull(clientProvider.functionsOrNull()) {
            "Firebase Cloud Functions no está configurado."
        }
        val payload = hashMapOf(
            "actionId" to actionId,
            "decision" to if (approve) "approve" else "reject",
            "expectedPayloadHash" to expectedPayloadHash,
            "oneTimeToken" to oneTimeToken,
        )
        val result = functions
            .getHttpsCallable("resolvePendingAction")
            .call(payload)
            .await()

        val map = (result.getData() as? Map<String, Any?>).orEmpty()
        val statusWire = map["status"] as? String ?: PendingActionStatus.FAILED.wireValue
        val status = PendingActionStatus.entries.firstOrNull { it.wireValue == statusWire }
            ?: PendingActionStatus.FAILED
        val message = map["message"] as? String ?: "Operación procesada."
        return PendingActionResolution(status = status, message = message)
    }
}

@Singleton
class FirestoreAiAgentRepository @Inject constructor(
    private val clientProvider: FirebaseClients,
    private val functionsGateway: AiFunctionsGateway,
) : AiAgentRepository {

    override fun observeConversations(uid: String): Flow<List<AiConversation>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val reg = firestore.collection(FirestoreUserPaths.aiConversations(safeUid))
                .orderBy("updatedAtEpochMillis", Query.Direction.DESCENDING)
                .limit(25)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(AiConversationDto::class.java)?.copy(id = doc.id)?.toDomain()
                    }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    override fun observeMessages(uid: String, conversationId: String): Flow<List<AiMessage>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        if (conversationId.isBlank()) return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val reg = firestore.collection("${FirestoreUserPaths.aiConversations(safeUid)}/$conversationId/messages")
                .orderBy("createdAtEpochMillis", Query.Direction.ASCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(AiMessageDto::class.java)?.copy(id = doc.id)?.toDomain()
                    }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    override fun observePendingActions(uid: String): Flow<List<PendingAction>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val reg = firestore.collection(FirestoreUserPaths.pendingActions(safeUid))
                .orderBy("createdAtEpochMillis", Query.Direction.DESCENDING)
                .limit(30)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(PendingActionDto::class.java)?.copy(id = doc.id)?.toDomain()
                    }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    override fun observeAuditLogs(uid: String): Flow<List<AuditLog>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val reg = firestore.collection(FirestoreUserPaths.auditLogs(safeUid))
                .orderBy("createdAtEpochMillis", Query.Direction.DESCENDING)
                .limit(40)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(AuditLogDto::class.java)?.copy(id = doc.id)?.toDomain()
                    }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    override suspend fun sendMessage(
        uid: String,
        conversationId: String?,
        message: String,
    ): DomainResult<AiReplyResult> {
        if (!functionsGateway.isConfigured) {
            return DomainResult.Error(
                "Firebase Cloud Functions no está configurado. Añade android/app/google-services.json y despliega backend/functions.",
            )
        }
        val clean = message.trim()
        if (clean.isEmpty()) return DomainResult.Error("Escribe una consulta para el agente.")
        if (clean.length > 1500) return DomainResult.Error("El mensaje supera el máximo de 1500 caracteres.")

        return try {
            FirestoreUserPaths.requireValidUid(uid)
            val reply = functionsGateway.askAgent(conversationId, clean)
            DomainResult.Success(reply)
        } catch (ce: CancellationException) {
            throw ce
        } catch (fe: FirebaseFunctionsException) {
            DomainResult.Error(fe.message ?: "No se pudo consultar al agente Gemini.")
        } catch (ise: IllegalStateException) {
            DomainResult.Error(ise.message ?: "Error al comunicarse con el agente FINANCE AI.")
        } catch (_: Throwable) {
            DomainResult.Error("Error al comunicarse con el agente FINANCE AI.")
        }
    }

    override suspend fun resolvePendingAction(
        uid: String,
        action: PendingAction,
        approve: Boolean,
    ): DomainResult<PendingActionResolution> {
        if (!functionsGateway.isConfigured) {
            return DomainResult.Error("Firebase Cloud Functions no está configurado.")
        }
        PendingActionPolicy.validateCanResolve(
            action = action,
            currentUid = uid,
            nowEpochMillis = System.currentTimeMillis(),
        )?.let { return DomainResult.Error(it) }

        return try {
            val resolution = functionsGateway.resolveAction(
                actionId = action.id,
                approve = approve,
                expectedPayloadHash = action.payloadHash,
                oneTimeToken = action.oneTimeToken,
            )
            DomainResult.Success(resolution)
        } catch (ce: CancellationException) {
            throw ce
        } catch (fe: FirebaseFunctionsException) {
            DomainResult.Error(fe.message ?: "No se pudo verificar la autorización en el servidor.")
        } catch (ise: IllegalStateException) {
            DomainResult.Error(ise.message ?: "Error de conexión al procesar la autorización.")
        } catch (_: Throwable) {
            DomainResult.Error("Error de conexión al procesar la autorización.")
        }
    }
}
