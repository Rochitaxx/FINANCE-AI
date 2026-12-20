package com.financeai.app.domain.savings

import com.financeai.app.core.model.Money

data class SavingsGoal(
    val id: String,
    val ownerUid: String,
    val name: String,
    val targetAmount: Money,
    val currentAmount: Money,
    val monthlyContributionEstimate: Money? = null,
    val targetDateEpochMillis: Long? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
) {
    val progressRatio: Float
        get() = if (targetAmount.minorUnits <= 0L) {
            0f
        } else {
            (currentAmount.minorUnits.toDouble() / targetAmount.minorUnits.toDouble())
                .coerceIn(0.0, 1.0)
                .toFloat()
        }

    val remainingAmount: Money
        get() = Money(
            minorUnits = (targetAmount.minorUnits - currentAmount.minorUnits).coerceAtLeast(0L),
            currency = targetAmount.currency,
        )
}
