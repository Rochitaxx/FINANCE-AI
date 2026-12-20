package com.financeai.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.accounts.AccountRepository
import com.financeai.app.domain.ai.AiAgentRepository
import com.financeai.app.domain.ai.PendingActionStatus
import com.financeai.app.domain.analytics.AnalyticsTimeframe
import com.financeai.app.domain.analytics.FinancialAnalyticsCalculator
import com.financeai.app.domain.analytics.MonthlyEvolutionPoint
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.budgets.BudgetProgressCalculator
import com.financeai.app.domain.budgets.BudgetRepository
import com.financeai.app.domain.budgets.BudgetStatus
import com.financeai.app.domain.transactions.DateRangeFilter
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionCalculator
import com.financeai.app.domain.transactions.TransactionFilter
import com.financeai.app.domain.transactions.TransactionFilterUseCase
import com.financeai.app.domain.transactions.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import java.util.Calendar
import javax.inject.Inject

data class DashboardUiState(
    val isAuthenticated: Boolean = false,
    val currency: CurrencyCode = CurrencyCode.DEFAULT,
    val totalBalance: Money = Money.zero(CurrencyCode.DEFAULT),
    val monthlyIncome: Money = Money.zero(CurrencyCode.DEFAULT),
    val monthlyExpense: Money = Money.zero(CurrencyCode.DEFAULT),
    val monthlyNetSavings: Money = Money.zero(CurrencyCode.DEFAULT),
    val evolutionPoints: List<MonthlyEvolutionPoint> = emptyList(),
    val alertBudgetsCount: Int = 0,
    val pendingAiActionsCount: Int = 0,
    val recentTransactions: List<Transaction> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository,
    private val aiAgentRepository: AiAgentRepository,
    preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val accountsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            accountRepository.observeAccounts(session.user.uid)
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

    private val budgetsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            budgetRepository.observeBudgets(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    private val pendingAiFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            aiAgentRepository.observePendingActions(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        authRepository.sessionState,
        accountsFlow,
        transactionsFlow,
        combine(budgetsFlow, pendingAiFlow) { b, p -> b to p },
        preferencesRepository.preferences,
    ) { session, accounts, transactions, budgetsAndActions, prefs ->
        val (budgets, aiActions) = budgetsAndActions
        val pendingCount = aiActions.count { it.status == PendingActionStatus.PENDING }
        val currency = prefs.currency
        val totalBalanceMinor = accounts
            .filter { it.currency == currency }
            .fold(0L) { acc, item -> Math.addExact(acc, item.balance.minorUnits) }

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthTransactions = TransactionFilterUseCase.apply(
            transactions = transactions,
            filter = TransactionFilter(dateRange = DateRangeFilter.THIS_MONTH),
            nowEpochMillis = now,
            startOfTodayEpochMillis = now,
            startOfMonthEpochMillis = cal.timeInMillis,
        )
        val monthlyTotals = TransactionCalculator.calculateTotals(monthTransactions, currency)
        val analyticsReport = FinancialAnalyticsCalculator.buildReport(
            transactions = transactions,
            currency = currency,
            timeframe = AnalyticsTimeframe.SIX_MONTHS,
        )

        val currentMonthKey = YearMonth.now().toString()
        val evaluatedBudgets = BudgetProgressCalculator.evaluate(
            budgets = budgets.filter { it.monthKey == currentMonthKey },
            transactions = transactions,
        )
        val alertCount = evaluatedBudgets.count {
            BudgetProgressCalculator.statusOf(it) != BudgetStatus.ON_TRACK
        }

        DashboardUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            currency = currency,
            totalBalance = Money(totalBalanceMinor, currency),
            monthlyIncome = monthlyTotals.totalIncome,
            monthlyExpense = monthlyTotals.totalExpense,
            monthlyNetSavings = monthlyTotals.netSavings,
            evolutionPoints = analyticsReport.monthlyEvolution,
            alertBudgetsCount = alertCount,
            pendingAiActionsCount = pendingCount,
            recentTransactions = transactions.sortedByDescending { it.dateEpochMillis }.take(5),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )
}
