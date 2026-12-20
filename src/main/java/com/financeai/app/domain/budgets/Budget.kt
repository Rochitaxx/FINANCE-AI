package com.financeai.app.domain.budgets

import com.financeai.app.core.model.Money

enum class BudgetPeriod(val label: String) {
    MONTHLY("Mensual"),
    WEEKLY("Semanal"),
}

data class Budget(
    val id: String,
    val ownerUid: String,
    val categoryId: String,
    val categoryName: String,
    val limitAmount: Money,
    val spentAmount: Money,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val monthKey: String, // Formato YYYY-MM
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
) {
    val progressRatio: Float
        get() = if (limitAmount.minorUnits <= 0L) {
            0f
        } else {
            (spentAmount.minorUnits.toDouble() / limitAmount.minorUnits.toDouble()).toFloat()
        }
}
