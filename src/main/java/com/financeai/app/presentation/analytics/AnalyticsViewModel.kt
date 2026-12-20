package com.financeai.app.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.analytics.AnalyticsReport
import com.financeai.app.domain.analytics.AnalyticsTimeframe
import com.financeai.app.domain.analytics.FinancialAnalyticsCalculator
import com.financeai.app.domain.analytics.TrendSummary
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.transactions.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AnalyticsUiState(
    val isAuthenticated: Boolean = false,
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.SIX_MONTHS,
    val report: AnalyticsReport = AnalyticsReport(
        currency = CurrencyCode.DEFAULT,
        periodIncome = Money.zero(CurrencyCode.DEFAULT),
        periodExpense = Money.zero(CurrencyCode.DEFAULT),
        periodNetSavings = Money.zero(CurrencyCode.DEFAULT),
        monthlyEvolution = emptyList(),
        expenseDistribution = emptyList(),
        trendSummary = TrendSummary(
            currentMonthExpense = Money.zero(CurrencyCode.DEFAULT),
            previousMonthExpense = Money.zero(CurrencyCode.DEFAULT),
            expenseDeltaPercent = null,
            savingsRatePercent = null,
        ),
    ),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val transactionRepository: TransactionRepository,
    preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val timeframeFlow = MutableStateFlow(AnalyticsTimeframe.SIX_MONTHS)

    private val transactionsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            transactionRepository.observeTransactions(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        authRepository.sessionState,
        transactionsFlow,
        preferencesRepository.preferences,
        timeframeFlow,
    ) { session, transactions, prefs, timeframe ->
        val report = FinancialAnalyticsCalculator.buildReport(
            transactions = transactions,
            currency = prefs.currency,
            timeframe = timeframe,
        )
        AnalyticsUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            timeframe = timeframe,
            report = report,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState(),
    )

    fun onTimeframeSelected(timeframe: AnalyticsTimeframe) {
        timeframeFlow.value = timeframe
    }
}
