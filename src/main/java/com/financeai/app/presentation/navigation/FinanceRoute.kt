package com.financeai.app.presentation.navigation

import com.financeai.app.domain.transactions.TransactionType
import kotlinx.serialization.Serializable

/**
 * Rutas tipadas para Navigation Compose.
 */
sealed interface FinanceRoute {
    @Serializable data object Splash : FinanceRoute
    @Serializable data object Login : FinanceRoute
    @Serializable data object Register : FinanceRoute
    @Serializable data object ForgotPassword : FinanceRoute

    // Cinco apartados principales de la barra inferior
    @Serializable data object Dashboard : FinanceRoute
    @Serializable data object Transactions : FinanceRoute
    @Serializable data object Analytics : FinanceRoute
    @Serializable data object Savings : FinanceRoute
    @Serializable data object AiAgent : FinanceRoute

    // Pantallas secundarias
    @Serializable data class TransactionForm(
        val typeWireValue: String = TransactionType.EXPENSE.wireValue,
        val transactionId: String? = null,
    ) : FinanceRoute
    @Serializable data object Categories : FinanceRoute
    @Serializable data object Accounts : FinanceRoute
    @Serializable data object Budgets : FinanceRoute
    @Serializable data object PendingActionApproval : FinanceRoute
    @Serializable data object Profile : FinanceRoute
    @Serializable data object Settings : FinanceRoute
}
