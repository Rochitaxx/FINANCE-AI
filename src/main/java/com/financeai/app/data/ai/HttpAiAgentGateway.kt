package com.financeai.app.data.ai

import com.financeai.app.BuildConfig
import com.financeai.app.data.firebase.FirebaseClients
import com.financeai.app.domain.ai.AiReplyResult
import com.financeai.app.domain.ai.PendingActionResolution
import com.financeai.app.domain.ai.PendingActionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AskAgentHttpRequest(
    val message: String,
    val conversationId: String? = null,
)

@Serializable
data class PendingActionRefHttp(
    val id: String = "",
)

@Serializable
data class AskAgentHttpResponse(
    val conversationId: String = "",
    val replyText: String = "",
    val pendingActions: List<PendingActionRefHttp> = emptyList(),
)

@Serializable
data class ResolveActionHttpRequest(
    val actionId: String,
    val decision: String,
    val expectedPayloadHash: String,
    val oneTimeToken: String,
)

@Serializable
data class ResolveActionHttpResponse(
    val status: String = PendingActionStatus.FAILED.wireValue,
    val message: String = "",
)

@Serializable
data class HttpErrorBody(
    val error: String = "",
)

/**
 * Codificación JSON y normalización de URL para el backend HTTP gratuito (Vercel/Render).
 */
object AiHttpCodec {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun normalizeBaseUrl(rawUrl: String): String =
        rawUrl.trim().trimEnd('/')

    fun endpointUrl(baseUrl: String, path: String): String {
        val cleanBase = normalizeBaseUrl(baseUrl)
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$cleanBase$cleanPath"
    }

    fun encodeAskRequest(conversationId: String?, message: String): String =
        json.encodeToString(
            AskAgentHttpRequest(
                message = message.trim(),
                conversationId = conversationId?.takeIf { it.isNotBlank() },
            ),
        )

    fun decodeAskResponse(raw: String): AiReplyResult {
        val parsed = json.decodeFromString<AskAgentHttpResponse>(raw)
        return AiReplyResult(
            conversationId = parsed.conversationId,
            replyText = parsed.replyText.ifBlank { "Consulta completada." },
            createdActionIds = parsed.pendingActions.mapNotNull { it.id.takeIf(String::isNotBlank) },
        )
    }

    fun encodeResolveRequest(
        actionId: String,
        approve: Boolean,
        expectedPayloadHash: String,
        oneTimeToken: String,
    ): String = json.encodeToString(
        ResolveActionHttpRequest(
            actionId = actionId,
            decision = if (approve) "approve" else "reject",
            expectedPayloadHash = expectedPayloadHash,
            oneTimeToken = oneTimeToken,
        ),
    )

    fun decodeResolveResponse(raw: String): PendingActionResolution {
        val parsed = json.decodeFromString<ResolveActionHttpResponse>(raw)
        val status = PendingActionStatus.entries.firstOrNull { it.wireValue == parsed.status }
            ?: PendingActionStatus.FAILED
        return PendingActionResolution(
            status = status,
            message = parsed.message.ifBlank { "Operación procesada." },
        )
    }

    fun decodeErrorMessage(raw: String, fallback: String): String =
        runCatching {
            json.decodeFromString<HttpErrorBody>(raw).error.takeIf { it.isNotBlank() }
        }.getOrNull() ?: fallback
}

/**
 * Gateway híbrido:
 * - Si `BuildConfig.AI_BACKEND_BASE_URL` está configurado (ej. Vercel Hobby gratuito sin tarjeta),
 *   envía las peticiones por HTTPS con `Authorization: Bearer <Firebase ID Token>`.
 * - Si está vacío, delega en `FirebaseAiFunctionsGateway` (Emulator Suite / Cloud Functions).
 */
@Singleton
class HybridAiFunctionsGateway @Inject constructor(
    private val clientProvider: FirebaseClients,
    private val firebaseFunctionsFallback: FirebaseAiFunctionsGateway,
) : AiFunctionsGateway {

    private val baseUrl: String
        get() = AiHttpCodec.normalizeBaseUrl(BuildConfig.AI_BACKEND_BASE_URL)

    private val useHttpBackend: Boolean
        get() = baseUrl.startsWith("https://") || (BuildConfig.DEBUG && baseUrl.startsWith("http://"))

    override val isConfigured: Boolean
        get() = clientProvider.isConfigured && (useHttpBackend || firebaseFunctionsFallback.isConfigured)

    override suspend fun askAgent(conversationId: String?, message: String): AiReplyResult {
        if (!useHttpBackend) {
            return firebaseFunctionsFallback.askAgent(conversationId, message)
        }
        val body = AiHttpCodec.encodeAskRequest(conversationId, message)
        val raw = postJsonAuthorized("/api/askFinanceAgent", body)
        return AiHttpCodec.decodeAskResponse(raw)
    }

    override suspend fun resolveAction(
        actionId: String,
        approve: Boolean,
        expectedPayloadHash: String,
        oneTimeToken: String,
    ): PendingActionResolution {
        if (!useHttpBackend) {
            return firebaseFunctionsFallback.resolveAction(
                actionId = actionId,
                approve = approve,
                expectedPayloadHash = expectedPayloadHash,
                oneTimeToken = oneTimeToken,
            )
        }
        val body = AiHttpCodec.encodeResolveRequest(
            actionId = actionId,
            approve = approve,
            expectedPayloadHash = expectedPayloadHash,
            oneTimeToken = oneTimeToken,
        )
        val raw = postJsonAuthorized("/api/resolvePendingAction", body)
        return AiHttpCodec.decodeResolveResponse(raw)
    }

    private suspend fun postJsonAuthorized(path: String, jsonBody: String): String {
        val user = clientProvider.authOrNull()?.currentUser
            ?: throw IllegalStateException("Debes iniciar sesión para usar el agente IA.")

        val firstToken = user.getIdToken(false).await().token
            ?: throw IllegalStateException("No se pudo verificar la sesión del usuario.")

        val (statusCode, responseText) = executePost(path, jsonBody, firstToken)
        if (statusCode == 401) {
            // Reintenta una sola vez forzando refresco del Firebase ID Token
            val refreshedToken = user.getIdToken(true).await().token
                ?: throw IllegalStateException("Sesión expirada. Cierra sesión e inicia de nuevo.")
            val (retryStatus, retryBody) = executePost(path, jsonBody, refreshedToken)
            return unwrapResponse(retryStatus, retryBody)
        }
        return unwrapResponse(statusCode, responseText)
    }

    private suspend fun executePost(
        path: String,
        jsonBody: String,
        idToken: String,
    ): Pair<Int, String> {
        val url = URL(AiHttpCodec.endpointUrl(baseUrl, path))
        return withContext(Dispatchers.IO) {
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 35_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
            }

            try {
                connection.outputStream.use { stream ->
                    stream.write(jsonBody.toByteArray(Charsets.UTF_8))
                }
                val statusCode = connection.responseCode
                val responseStream = if (statusCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val responseText = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                statusCode to responseText
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun unwrapResponse(statusCode: Int, responseText: String): String {
        if (statusCode !in 200..299) {
            val fallback = when (statusCode) {
                401 -> "Sesión no válida. Cierra sesión e inicia de nuevo."
                429 -> "Demasiadas consultas seguidas. Espera unos segundos."
                else -> "No se pudo completar la petición con el servidor del agente ($statusCode)."
            }
            throw IllegalStateException(AiHttpCodec.decodeErrorMessage(responseText, fallback))
        }
        return responseText
    }
}
