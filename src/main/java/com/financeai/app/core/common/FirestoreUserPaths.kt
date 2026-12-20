package com.financeai.app.core.common

/**
 * Constructor estricto de rutas Firestore aisladas por usuario (`users/{uid}/...`).
 */
object FirestoreUserPaths {

    private val validUidRegex = Regex("^[A-Za-z0-9_-]{3,128}$")

    fun requireValidUid(uid: String): String {
        val trimmed = uid.trim()
        require(validUidRegex.matches(trimmed)) {
            "UID de usuario inválido para construir rutas privadas."
        }
        return trimmed
    }

    fun userDoc(uid: String): String = "users/${requireValidUid(uid)}"
    fun accounts(uid: String): String = "${userDoc(uid)}/accounts"
    fun transactions(uid: String): String = "${userDoc(uid)}/transactions"
    fun categories(uid: String): String = "${userDoc(uid)}/categories"
    fun budgets(uid: String): String = "${userDoc(uid)}/budgets"
    fun savingsGoals(uid: String): String = "${userDoc(uid)}/savingsGoals"
    fun aiConversations(uid: String): String = "${userDoc(uid)}/aiConversations"
    fun pendingActions(uid: String): String = "${userDoc(uid)}/pendingActions"
    fun auditLogs(uid: String): String = "${userDoc(uid)}/auditLogs"
}
