package com.financeai.app.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.categories.Category
import com.financeai.app.domain.categories.CategoryRepository
import com.financeai.app.domain.transactions.DateRangeFilter
import com.financeai.app.domain.transactions.FinancialPeriodTotals
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionCalculator
import com.financeai.app.domain.transactions.TransactionFilter
import com.financeai.app.domain.transactions.TransactionFilterUseCase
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
import java.util.Calendar
import javax.inject.Inject

data class TransactionsUiState(
    val isAuthenticated: Boolean = false,
    val filter: TransactionFilter = TransactionFilter(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val totals: FinancialPeriodTotals = FinancialPeriodTotals(
        totalIncome = Money.zero(CurrencyCode.DEFAULT),
        totalExpense = Money.zero(CurrencyCode.DEFAULT),
        netSavings = Money.zero(CurrencyCode.DEFAULT),
        expenseByCategoryMinorUnits = emptyMap(),
    ),
    val pendingDelete: Transaction? = null,
    val feedbackMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TransactionFilter())
    private val pendingDeleteFlow = MutableStateFlow<Transaction?>(null)
    private val feedbackFlow = MutableStateFlow<String?>(null)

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

    val uiState: StateFlow<TransactionsUiState> = combine(
        authRepository.sessionState,
        transactionsFlow,
        categoriesFlow,
        preferencesRepository.preferences,
        combine(filterFlow, pendingDeleteFlow, feedbackFlow) { f, del, fb -> Triple(f, del, fb) },
    ) { session, rawTransactions, categories, prefs, uiExtras ->
        val (filter, pendingDelete, feedback) = uiExtras
        val now = System.currentTimeMillis()
        val filtered = TransactionFilterUseCase.apply(
            transactions = rawTransactions,
            filter = filter,
            nowEpochMillis = now,
            startOfTodayEpochMillis = startOfTodayMillis(now),
            startOfMonthEpochMillis = startOfMonthMillis(now),
        )
        val totals = TransactionCalculator.calculateTotals(filtered, prefs.currency)

        TransactionsUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            filter = filter,
            categories = categories,
            transactions = filtered,
            totals = totals,
            pendingDelete = pendingDelete,
            feedbackMessage = feedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState(),
    )

    fun onQueryChange(query: String) {
        filterFlow.update { it.copy(query = query) }
    }

    fun onTypeFilterSelected(type: TransactionType?) {
        filterFlow.update { it.copy(type = type) }
    }

    fun onDateRangeSelected(range: DateRangeFilter) {
        filterFlow.update { it.copy(dateRange = range) }
    }

    fun onCategoryFilterSelected(categoryId: String?) {
        filterFlow.update { it.copy(categoryId = categoryId) }
    }

    fun requestDelete(transaction: Transaction) {
        pendingDeleteFlow.value = transaction
    }

    fun cancelDelete() {
        pendingDeleteFlow.value = null
    }

    fun confirmDelete() {
        val tx = pendingDeleteFlow.value ?: return
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        pendingDeleteFlow.value = null
        viewModelScope.launch {
            when (val res = transactionRepository.deleteTransaction(session.user.uid, tx)) {
                is DomainResult.Success -> feedbackFlow.value = "Movimiento eliminado y saldo actualizado."
                is DomainResult.Error -> feedbackFlow.value = res.message
            }
        }
    }

    private fun startOfTodayMillis(now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun startOfMonthMillis(now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
