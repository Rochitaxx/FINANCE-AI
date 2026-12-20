package com.financeai.app.data.savings

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.savings.SavingsGoal

data class SavingsGoalDto(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val targetMinorUnits: Long = 0L,
    val currentMinorUnits: Long = 0L,
    val monthlyEstimateMinorUnits: Long? = null,
    val currency: String = CurrencyCode.DEFAULT.code,
    val targetDateEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    fun toDomain(): SavingsGoal {
        val parsedCurrency = CurrencyCode.fromCode(currency)
        return SavingsGoal(
            id = id,
            ownerUid = ownerUid,
            name = name,
            targetAmount = Money(targetMinorUnits, parsedCurrency),
            currentAmount = Money(currentMinorUnits, parsedCurrency),
            monthlyContributionEstimate = monthlyEstimateMinorUnits?.let {
                Money(it, parsedCurrency)
            },
            targetDateEpochMillis = targetDateEpochMillis,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }

    companion object {
        fun fromDomain(goal: SavingsGoal): SavingsGoalDto = SavingsGoalDto(
            id = goal.id,
            ownerUid = goal.ownerUid,
            name = goal.name.trim(),
            targetMinorUnits = goal.targetAmount.minorUnits,
            currentMinorUnits = goal.currentAmount.minorUnits,
            monthlyEstimateMinorUnits = goal.monthlyContributionEstimate?.minorUnits,
            currency = goal.targetAmount.currency.code,
            targetDateEpochMillis = goal.targetDateEpochMillis,
            createdAtEpochMillis = goal.createdAtEpochMillis,
            updatedAtEpochMillis = goal.updatedAtEpochMillis,
        )
    }
}
