package com.financeai.app.presentation.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.budgets.Budget
import com.financeai.app.domain.budgets.BudgetPeriod
import com.financeai.app.domain.budgets.BudgetProgressCalculator
import com.financeai.app.domain.budgets.BudgetRepository
import com.financeai.app.domain.budgets.BudgetValidator
import com.financeai.app.domain.categories.Category
import com.financeai.app.domain.categories.CategoryRepository
import com.financeai.app.domain.transactions.TransactionRepository
import com.financeai.app.domain.transactions.TransactionType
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
import java.time.YearMonth
import javax.inject.Inject

data class BudgetsUiState(
    val isAuthenticated: Boolean = false,
    val selectedMonth: YearMonth = YearMonth.now(),
    val currency: CurrencyCode = CurrencyCode.DEFAULT,
    val budgets: List<Budget> = emptyList(),
    val totalLimit: Money = Money.zero(CurrencyCode.DEFAULT),
    val totalSpent: Money = Money.zero(CurrencyCode.DEFAULT),
    val expenseCategories: List<Category> = emptyList(),
    val isDialogOpen: Boolean = false,
    val editingBudget: Budget? = null,
    val selectedCategoryId: String = "",
    val limitInput: String = "",
    val formError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

private data class BudgetDraft(
    val selectedMonth: YearMonth = YearMonth.now(),
    val isDialogOpen: Boolean = false,
    val editingBudget: Budget? = null,
    val selectedCategoryId: String = "",
    val limitInput: String = "",
    val formError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val budgetRepository: BudgetRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(BudgetDraft())

    private val budgetsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            budgetRepository.observeBudgets(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    private val transactionsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            transactionRepository.observeTransactions(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    private val categoriesFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            categoryRepository.observeCategories(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<BudgetsUiState> = combine(
        authRepository.sessionState,
        budgetsFlow,
        transactionsFlow,
        categoriesFlow,
        combine(preferencesRepository.preferences, draft) { p, d -> p to d },
    ) { session, rawBudgets, transactions, categories, prefsAndDraft ->
        val (prefs, editor) = prefsAndDraft
        val monthKey = editor.selectedMonth.toString()
        val monthBudgets = rawBudgets.filter { it.monthKey == monthKey }
        val evaluated = BudgetProgressCalculator.evaluate(monthBudgets, transactions)
        val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }
        val resolvedCatId = if (expenseCats.any { it.id == editor.selectedCategoryId }) {
            editor.selectedCategoryId
        } else {
            expenseCats.firstOrNull()?.id.orEmpty()
        }

        val totalLimitMinor = evaluated
            .filter { it.limitAmount.currency == prefs.currency }
            .fold(0L) { acc, b -> Math.addExact(acc, b.limitAmount.minorUnits) }
        val totalSpentMinor = evaluated
            .filter { it.spentAmount.currency == prefs.currency }
            .fold(0L) { acc, b -> Math.addExact(acc, b.spentAmount.minorUnits) }

        BudgetsUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            selectedMonth = editor.selectedMonth,
            currency = prefs.currency,
            budgets = evaluated,
            totalLimit = Money(totalLimitMinor, prefs.currency),
            totalSpent = Money(totalSpentMinor, prefs.currency),
            expenseCategories = expenseCats,
            isDialogOpen = editor.isDialogOpen,
            editingBudget = editor.editingBudget,
            selectedCategoryId = resolvedCatId,
            limitInput = editor.limitInput,
            formError = editor.formError,
            feedbackMessage = editor.feedbackMessage,
            isSaving = editor.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetsUiState(),
    )

    fun previousMonth() {
        draft.update { it.copy(selectedMonth = it.selectedMonth.minusMonths(1)) }
    }

    fun nextMonth() {
        draft.update { it.copy(selectedMonth = it.selectedMonth.plusMonths(1)) }
    }

    fun openCreateDialog() {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated
        if (session != null) {
            viewModelScope.launch { categoryRepository.ensureDefaultCategories(session.user.uid) }
        }
        draft.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = null,
                limitInput = "",
                formError = null,
                feedbackMessage = null,
            )
        }
    }

    fun openEditDialog(budget: Budget) {
        val text = MoneyFormatter.format(budget.limitAmount)
            .replace(budget.limitAmount.currency.symbol, "")
            .replace(".", "")
            .trim()
        draft.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = budget,
                selectedCategoryId = budget.categoryId,
                limitInput = text,
                formError = null,
            )
        }
    }

    fun dismissDialog() {
        draft.update { it.copy(isDialogOpen = false, formError = null) }
    }

    fun onCategorySelected(categoryId: String) {
        draft.update { it.copy(selectedCategoryId = categoryId, formError = null) }
    }

    fun onLimitChange(value: String) {
        draft.update { it.copy(limitInput = value, formError = null) }
    }

    fun saveBudget() {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        val state = uiState.value
        val parsed = MoneyFormatter.parseInput(state.limitInput, state.currency)
        if (parsed == null) {
            draft.update { it.copy(formError = "Introduce un límite mensual válido mayor que cero.") }
            return
        }
        val category = state.expenseCategories.firstOrNull { it.id == state.selectedCategoryId }
        if (category == null) {
            draft.update { it.copy(formError = "Selecciona una categoría de gasto.") }
            return
        }

        val editing = state.editingBudget
        val candidate = Budget(
            id = editing?.id.orEmpty(),
            ownerUid = session.user.uid,
            categoryId = category.id,
            categoryName = category.name,
            limitAmount = parsed,
            spentAmount = Money.zero(state.currency),
            period = BudgetPeriod.MONTHLY,
            monthKey = state.selectedMonth.toString(),
            createdAtEpochMillis = editing?.createdAtEpochMillis ?: 0L,
            updatedAtEpochMillis = 0L,
        )
        val validationError = BudgetValidator.validate(candidate, state.budgets)
        if (validationError != null) {
            draft.update { it.copy(formError = validationError) }
            return
        }

        viewModelScope.launch {
            draft.update { it.copy(isSaving = true) }
            when (val res = budgetRepository.saveBudget(session.user.uid, candidate)) {
                is DomainResult.Success -> {
                    draft.update {
                        it.copy(
                            isDialogOpen = false,
                            isSaving = false,
                            limitInput = "",
                            feedbackMessage = "Presupuesto guardado.",
                        )
                    }
                }
                is DomainResult.Error -> {
                    draft.update { it.copy(isSaving = false, formError = res.message) }
                }
            }
        }
    }

    fun deleteBudget(budgetId: String) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        viewModelScope.launch {
            when (val res = budgetRepository.deleteBudget(session.user.uid, budgetId)) {
                is DomainResult.Success -> draft.update { it.copy(feedbackMessage = "Presupuesto eliminado.") }
                is DomainResult.Error -> draft.update { it.copy(feedbackMessage = res.message) }
            }
        }
    }
}
