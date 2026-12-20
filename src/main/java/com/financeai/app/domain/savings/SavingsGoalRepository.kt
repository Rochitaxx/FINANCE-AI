package com.financeai.app.domain.savings

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.Money
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

interface SavingsGoalRepository {
    fun observeSavingsGoals(uid: String): Flow<List<SavingsGoal>>
    suspend fun saveSavingsGoal(uid: String, goal: SavingsGoal): DomainResult<Unit>
    suspend fun addContribution(uid: String, goalId: String, contribution: Money): DomainResult<Unit>
    suspend fun deleteSavingsGoal(uid: String, goalId: String): DomainResult<Unit>
}

sealed interface SavingsCompletionEstimate {
    data object Completed : SavingsCompletionEstimate
    data object MissingMonthlyEstimate : SavingsCompletionEstimate
    data class Projected(
        val monthsRemaining: Long,
        val estimatedDate: LocalDate,
    ) : SavingsCompletionEstimate
}

object SavingsGoalValidator {
    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Introduce un nombre para el objetivo."
            trimmed.length > 60 -> "El nombre no puede superar 60 caracteres."
            else -> null
        }
    }

    fun validateGoal(goal: SavingsGoal): String? {
        validateName(goal.name)?.let { return it }
        if (goal.targetAmount.minorUnits <= 0L) {
            return "La cantidad objetivo debe ser mayor que cero."
        }
        if (goal.currentAmount.minorUnits < 0L) {
            return "El importe ahorrado no puede ser negativo."
        }
        val monthly = goal.monthlyContributionEstimate
        if (monthly != null && monthly.minorUnits <= 0L) {
            return "La aportación mensual estimada debe ser mayor que cero."
        }
        return null
    }

    fun validateContribution(contribution: Money): String? =
        if (contribution.minorUnits <= 0L) {
            "La aportación debe ser mayor que cero."
        } else null
}

/**
 * Calcula de forma determinista el progreso y la fecha estimada de cumplimiento.
 */
object SavingsProjectionCalculator {

    fun estimateCompletion(
        goal: SavingsGoal,
        referenceDate: LocalDate = LocalDate.now(ZoneId.systemDefault()),
    ): SavingsCompletionEstimate {
        if (goal.currentAmount.minorUnits >= goal.targetAmount.minorUnits) {
            return SavingsCompletionEstimate.Completed
        }
        val monthly = goal.monthlyContributionEstimate
            ?.takeIf { it.currency == goal.targetAmount.currency && it.minorUnits > 0L }
            ?: return SavingsCompletionEstimate.MissingMonthlyEstimate

        val remaining = goal.remainingAmount.minorUnits
        val step = monthly.minorUnits
        // División entera exacta redondeando hacia arriba: ceil(remaining / step)
        val monthsRemaining = (remaining + step - 1L) / step
        val estimatedDate = referenceDate.plusMonths(monthsRemaining)
        return SavingsCompletionEstimate.Projected(
            monthsRemaining = monthsRemaining,
            estimatedDate = estimatedDate,
        )
    }
}
