package com.financeai.app.domain.transactions

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeTransactions(uid: String): Flow<List<Transaction>>
    suspend fun getTransactionById(uid: String, transactionId: String): Transaction?
    suspend fun createTransaction(uid: String, transaction: Transaction): DomainResult<Unit>
    suspend fun updateTransaction(uid: String, previous: Transaction, updated: Transaction): DomainResult<Unit>
    suspend fun deleteTransaction(uid: String, transaction: Transaction): DomainResult<Unit>
}

enum class DateRangeFilter(val label: String) {
    ALL("Todo"),
    TODAY("Hoy"),
    LAST_7_DAYS("7 días"),
    THIS_MONTH("Este mes"),
}

data class TransactionFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: String? = null,
    val accountId: String? = null,
    val dateRange: DateRangeFilter = DateRangeFilter.ALL,
)

data class FinancialPeriodTotals(
    val totalIncome: Money,
    val totalExpense: Money,
    val netSavings: Money,
    val expenseByCategoryMinorUnits: Map<String, Long>,
)

object TransactionValidator {
    fun validateDescription(description: String): String? {
        val trimmed = description.trim()
        return when {
            trimmed.isEmpty() -> "Introduce una descripción."
            trimmed.length > 200 -> "La descripción no puede superar 200 caracteres."
            else -> null
        }
    }

    fun validateTransaction(transaction: Transaction): String? {
        if (transaction.amount.minorUnits <= 0L) {
            return "El importe debe ser mayor que cero."
        }
        validateDescription(transaction.description)?.let { return it }
        if (transaction.categoryId.isBlank()) return "Selecciona una categoría."
        if (transaction.accountId.isBlank()) return "Selecciona una cuenta."
        return null
    }
}

/**
 * Cálculos financieros deterministas en unidades menores enteras (sin coma flotante ni estimación IA).
 */
object TransactionCalculator {

    fun calculateTotals(
        transactions: List<Transaction>,
        currency: CurrencyCode,
    ): FinancialPeriodTotals {
        var incomeMinor = 0L
        var expenseMinor = 0L
        val byCategory = mutableMapOf<String, Long>()

        for (tx in transactions) {
            if (tx.currency != currency) continue
            when (tx.type) {
                TransactionType.INCOME -> {
                    incomeMinor = Math.addExact(incomeMinor, tx.amount.minorUnits)
                }
                TransactionType.EXPENSE -> {
                    expenseMinor = Math.addExact(expenseMinor, tx.amount.minorUnits)
                    val current = byCategory[tx.categoryName] ?: 0L
                    byCategory[tx.categoryName] = Math.addExact(current, tx.amount.minorUnits)
                }
            }
        }

        val netMinor = Math.subtractExact(incomeMinor, expenseMinor)
        return FinancialPeriodTotals(
            totalIncome = Money(incomeMinor, currency),
            totalExpense = Money(expenseMinor, currency),
            netSavings = Money(netMinor, currency),
            expenseByCategoryMinorUnits = byCategory,
        )
    }

    /**
     * Impacto firmado de un movimiento sobre el saldo de su cuenta en unidades menores.
     */
    fun signedAccountDelta(type: TransactionType, minorUnits: Long): Long = when (type) {
        TransactionType.INCOME -> minorUnits
        TransactionType.EXPENSE -> -minorUnits
    }
}

object TransactionFilterUseCase {
    fun apply(
        transactions: List<Transaction>,
        filter: TransactionFilter,
        nowEpochMillis: Long,
        startOfTodayEpochMillis: Long,
        startOfMonthEpochMillis: Long,
    ): List<Transaction> {
        val cleanQuery = filter.query.trim().lowercase()
        val sevenDaysAgo = nowEpochMillis - 7L * 24L * 60L * 60L * 1000L

        return transactions.filter { tx ->
            val matchesType = filter.type == null || tx.type == filter.type
            val matchesCategory = filter.categoryId == null || tx.categoryId == filter.categoryId
            val matchesAccount = filter.accountId == null || tx.accountId == filter.accountId
            val matchesDate = when (filter.dateRange) {
                DateRangeFilter.ALL -> true
                DateRangeFilter.TODAY -> tx.dateEpochMillis >= startOfTodayEpochMillis
                DateRangeFilter.LAST_7_DAYS -> tx.dateEpochMillis >= sevenDaysAgo
                DateRangeFilter.THIS_MONTH -> tx.dateEpochMillis >= startOfMonthEpochMillis
            }
            val matchesQuery = cleanQuery.isEmpty() ||
                tx.description.lowercase().contains(cleanQuery) ||
                tx.categoryName.lowercase().contains(cleanQuery) ||
                tx.accountName.lowercase().contains(cleanQuery)

            matchesType && matchesCategory && matchesAccount && matchesDate && matchesQuery
        }.sortedByDescending { it.dateEpochMillis }
    }
}
