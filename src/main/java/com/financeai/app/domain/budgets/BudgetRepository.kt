package com.financeai.app.domain.budgets

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.Money
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionType
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

enum class BudgetStatus(val label: String) {
    ON_TRACK("En límite"),
    WARNING("Cerca del límite"),
    EXCEEDED("Excedido"),
}

interface BudgetRepository {
    fun observeBudgets(uid: String): Flow<List<Budget>>
    suspend fun saveBudget(uid: String, budget: Budget): DomainResult<Unit>
    suspend fun deleteBudget(uid: String, budgetId: String): DomainResult<Unit>
}

object BudgetValidator {
    private val monthKeyRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")

    fun validate(
        budget: Budget,
        existingBudgets: List<Budget>,
    ): String? {
        if (budget.categoryId.isBlank()) return "Selecciona una categoría de gasto."
        if (budget.limitAmount.minorUnits <= 0L) return "El límite debe ser mayor que cero."
        if (!monthKeyRegex.matches(budget.monthKey)) return "Mes de presupuesto inválido."

        val duplicate = existingBudgets.any {
            it.id != budget.id &&
                it.categoryId == budget.categoryId &&
                it.monthKey == budget.monthKey
        }
        if (duplicate) {
            return "Ya existe un presupuesto para esa categoría en ese mes."
        }
        return null
    }
}

/**
 * Calcula de forma determinista el gasto real consumido de cada presupuesto mensual.
 */
object BudgetProgressCalculator {

    fun evaluate(
        budgets: List<Budget>,
        transactions: List<Transaction>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<Budget> {
        val spentIndex = mutableMapOf<Triple<String, String, String>, Long>()

        for (tx in transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            val ym = Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zoneId).let {
                YearMonth.of(it.year, it.month).toString()
            }
            val key = Triple(tx.categoryId, tx.currency.code, ym)
            spentIndex[key] = Math.addExact(
                spentIndex[key] ?: 0L,
                tx.amount.minorUnits,
            )
        }

        return budgets.map { budget ->
            val key = Triple(budget.categoryId, budget.limitAmount.currency.code, budget.monthKey)
            val matchingSpentMinor = spentIndex[key] ?: 0L
            budget.copy(
                spentAmount = Money(matchingSpentMinor, budget.limitAmount.currency),
            )
        }
    }

    fun statusOf(budget: Budget): BudgetStatus = when {
        budget.spentAmount.minorUnits > budget.limitAmount.minorUnits -> BudgetStatus.EXCEEDED
        budget.progressRatio >= 0.80f -> BudgetStatus.WARNING
        else -> BudgetStatus.ON_TRACK
    }
}
