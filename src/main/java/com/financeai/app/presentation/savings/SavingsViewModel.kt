package com.financeai.app.presentation.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.savings.SavingsGoal
import com.financeai.app.domain.savings.SavingsGoalRepository
import com.financeai.app.domain.savings.SavingsGoalValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SavingsUiState(
    val isAuthenticated: Boolean = false,
    val currency: CurrencyCode = CurrencyCode.DEFAULT,
    val goals: List<SavingsGoal> = emptyList(),
    val totalSaved: Money = Money.zero(CurrencyCode.DEFAULT),
    val totalTarget: Money = Money.zero(CurrencyCode.DEFAULT),
    val completedCount: Int = 0,
    val isGoalDialogOpen: Boolean = false,
    val editingGoal: SavingsGoal? = null,
    val nameInput: String = "",
    val targetInput: String = "",
    val initialSavedInput: String = "0,00",
    val monthlyEstimateInput: String = "",
    val goalFormError: String? = null,
    val contributionGoal: SavingsGoal? = null,
    val contributionInput: String = "",
    val contributionError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

private data class SavingsDraft(
    val isGoalDialogOpen: Boolean = false,
    val editingGoal: SavingsGoal? = null,
    val nameInput: String = "",
    val targetInput: String = "",
    val initialSavedInput: String = "0,00",
    val monthlyEstimateInput: String = "",
    val goalFormError: String? = null,
    val contributionGoal: SavingsGoal? = null,
    val contributionInput: String = "",
    val contributionError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SavingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val savingsGoalRepository: SavingsGoalRepository,
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(SavingsDraft())

    private val goalsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            savingsGoalRepository.observeSavingsGoals(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<SavingsUiState> = combine(
        authRepository.sessionState,
        goalsFlow,
        preferencesRepository.preferences,
        draft,
    ) { session, goals, prefs, editor ->
        val savedMinor = goals
            .filter { it.currentAmount.currency == prefs.currency }
            .fold(0L) { acc, g -> Math.addExact(acc, g.currentAmount.minorUnits) }
        val targetMinor = goals
            .filter { it.targetAmount.currency == prefs.currency }
            .fold(0L) { acc, g -> Math.addExact(acc, g.targetAmount.minorUnits) }
        val completed = goals.count { it.currentAmount.minorUnits >= it.targetAmount.minorUnits }

        SavingsUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            currency = prefs.currency,
            goals = goals,
            totalSaved = Money(savedMinor, prefs.currency),
            totalTarget = Money(targetMinor, prefs.currency),
            completedCount = completed,
            isGoalDialogOpen = editor.isGoalDialogOpen,
            editingGoal = editor.editingGoal,
            nameInput = editor.nameInput,
            targetInput = editor.targetInput,
            initialSavedInput = editor.initialSavedInput,
            monthlyEstimateInput = editor.monthlyEstimateInput,
            goalFormError = editor.goalFormError,
            contributionGoal = editor.contributionGoal,
            contributionInput = editor.contributionInput,
            contributionError = editor.contributionError,
            feedbackMessage = editor.feedbackMessage,
            isSaving = editor.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavingsUiState(),
    )

    fun openCreateDialog() {
        draft.value = SavingsDraft(isGoalDialogOpen = true, initialSavedInput = "0,00")
    }

    fun openEditDialog(goal: SavingsGoal) {
        val clean = { money: Money ->
            MoneyFormatter.format(money)
                .replace(money.currency.symbol, "")
                .replace(".", "")
                .trim()
        }
        draft.value = SavingsDraft(
            isGoalDialogOpen = true,
            editingGoal = goal,
            nameInput = goal.name,
            targetInput = clean(goal.targetAmount),
            initialSavedInput = clean(goal.currentAmount),
            monthlyEstimateInput = goal.monthlyContributionEstimate?.let(clean).orEmpty(),
        )
    }

    fun dismissGoalDialog() {
        draft.update { it.copy(isGoalDialogOpen = false, goalFormError = null) }
    }

    fun onNameChange(value: String) {
        draft.update { it.copy(nameInput = value, goalFormError = null) }
    }

    fun onTargetChange(value: String) {
        draft.update { it.copy(targetInput = value, goalFormError = null) }
    }

    fun onInitialSavedChange(value: String) {
        draft.update { it.copy(initialSavedInput = value, goalFormError = null) }
    }

    fun onMonthlyEstimateChange(value: String) {
        draft.update { it.copy(monthlyEstimateInput = value, goalFormError = null) }
    }

    fun saveGoal() {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        val state = uiState.value
        val currency = state.editingGoal?.targetAmount?.currency ?: state.currency

        val targetMoney = MoneyFormatter.parseInput(state.targetInput, currency)
        val currentMoney = MoneyFormatter.parseInput(
            rawInput = state.initialSavedInput.ifBlank { "0" },
            currency = currency,
            allowZero = true,
        )
        val monthlyMoney = if (state.monthlyEstimateInput.isBlank()) {
            null
        } else {
            MoneyFormatter.parseInput(state.monthlyEstimateInput, currency)
                ?: run {
                    draft.update { it.copy(goalFormError = "Aportación mensual estimada inválida.") }
                    return
                }
        }

        if (targetMoney == null || currentMoney == null) {
            draft.update { it.copy(goalFormError = "Revisa las cantidades introducidas.") }
            return
        }

        val editing = state.editingGoal
        val goal = SavingsGoal(
            id = editing?.id.orEmpty(),
            ownerUid = session.user.uid,
            name = state.nameInput.trim(),
            targetAmount = targetMoney,
            currentAmount = currentMoney,
            monthlyContributionEstimate = monthlyMoney,
            createdAtEpochMillis = editing?.createdAtEpochMillis ?: 0L,
            updatedAtEpochMillis = 0L,
        )
        SavingsGoalValidator.validateGoal(goal)?.let { err ->
            draft.update { it.copy(goalFormError = err) }
            return
        }

        viewModelScope.launch {
            draft.update { it.copy(isSaving = true) }
            when (val res = savingsGoalRepository.saveSavingsGoal(session.user.uid, goal)) {
                is DomainResult.Success -> {
                    draft.value = SavingsDraft(feedbackMessage = "Objetivo de ahorro guardado.")
                }
                is DomainResult.Error -> {
                    draft.update { it.copy(isSaving = false, goalFormError = res.message) }
                }
            }
        }
    }

    fun openContributionDialog(goal: SavingsGoal) {
        draft.update {
            it.copy(
                contributionGoal = goal,
                contributionInput = "",
                contributionError = null,
                feedbackMessage = null,
            )
        }
    }

    fun dismissContributionDialog() {
        draft.update { it.copy(contributionGoal = null, contributionError = null) }
    }

    fun onContributionChange(value: String) {
        draft.update { it.copy(contributionInput = value, contributionError = null) }
    }

    fun submitContribution() {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        val goal = draft.value.contributionGoal ?: return
        val parsed = MoneyFormatter.parseInput(
            rawInput = draft.value.contributionInput,
            currency = goal.targetAmount.currency,
        )
        if (parsed == null) {
            draft.update { it.copy(contributionError = "Introduce una aportación válida mayor que cero.") }
            return
        }

        viewModelScope.launch {
            draft.update { it.copy(isSaving = true) }
            when (val res = savingsGoalRepository.addContribution(session.user.uid, goal.id, parsed)) {
                is DomainResult.Success -> {
                    draft.value = SavingsDraft(
                        feedbackMessage = "Aportación de ${MoneyFormatter.format(parsed)} registrada en ${goal.name}.",
                    )
                }
                is DomainResult.Error -> {
                    draft.update { it.copy(isSaving = false, contributionError = res.message) }
                }
            }
        }
    }

    fun deleteGoal(goalId: String) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        viewModelScope.launch {
            when (val res = savingsGoalRepository.deleteSavingsGoal(session.user.uid, goalId)) {
                is DomainResult.Success -> draft.update { it.copy(feedbackMessage = "Objetivo eliminado.") }
                is DomainResult.Error -> draft.update { it.copy(feedbackMessage = res.message) }
            }
        }
    }
}
