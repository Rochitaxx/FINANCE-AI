package com.financeai.app.data.budgets

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.budgets.Budget
import com.financeai.app.domain.budgets.BudgetPeriod

data class BudgetDto(
    val id: String = "",
    val ownerUid: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val limitMinorUnits: Long = 0L,
    val currency: String = CurrencyCode.DEFAULT.code,
    val period: String = BudgetPeriod.MONTHLY.name,
    val monthKey: String = "",
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    fun toDomain(): Budget {
        val parsedCurrency = CurrencyCode.fromCode(currency)
        val parsedPeriod = BudgetPeriod.entries.firstOrNull { it.name == period } ?: BudgetPeriod.MONTHLY
        return Budget(
            id = id,
            ownerUid = ownerUid,
            categoryId = categoryId,
            categoryName = categoryName,
            limitAmount = Money(limitMinorUnits, parsedCurrency),
            spentAmount = Money.zero(parsedCurrency),
            period = parsedPeriod,
            monthKey = monthKey,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }

    companion object {
        fun fromDomain(budget: Budget): BudgetDto = BudgetDto(
            id = budget.id,
            ownerUid = budget.ownerUid,
            categoryId = budget.categoryId,
            categoryName = budget.categoryName,
            limitMinorUnits = budget.limitAmount.minorUnits,
            currency = budget.limitAmount.currency.code,
            period = budget.period.name,
            monthKey = budget.monthKey,
            createdAtEpochMillis = budget.createdAtEpochMillis,
            updatedAtEpochMillis = budget.updatedAtEpochMillis,
        )
    }
}
