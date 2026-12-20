package com.financeai.app.domain.analytics

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionType
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

enum class AnalyticsTimeframe(val label: String, val monthsCount: Int) {
    THREE_MONTHS("3 meses", 3),
    SIX_MONTHS("6 meses", 6),
    TWELVE_MONTHS("12 meses", 12),
}

data class MonthlyEvolutionPoint(
    val monthKey: String,
    val shortLabel: String,
    val income: Money,
    val expense: Money,
    val netSavings: Money,
)

data class CategorySpendStat(
    val categoryId: String,
    val categoryName: String,
    val amount: Money,
    val percentage: Float,
    val transactionCount: Int,
)

data class TrendSummary(
    val currentMonthExpense: Money,
    val previousMonthExpense: Money,
    val expenseDeltaPercent: Float?,
    val savingsRatePercent: Float?,
)

data class AnalyticsReport(
    val currency: CurrencyCode,
    val periodIncome: Money,
    val periodExpense: Money,
    val periodNetSavings: Money,
    val monthlyEvolution: List<MonthlyEvolutionPoint>,
    val expenseDistribution: List<CategorySpendStat>,
    val trendSummary: TrendSummary,
)

/**
 * Motor determinista de analítica financiera sobre importes exactos en unidades menores enteras.
 */
object FinancialAnalyticsCalculator {

    private val spanishLocale = Locale.forLanguageTag("es-ES")

    fun buildReport(
        transactions: List<Transaction>,
        currency: CurrencyCode,
        timeframe: AnalyticsTimeframe,
        currentMonth: YearMonth = YearMonth.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): AnalyticsReport {
        val monthWindow = (timeframe.monthsCount - 1 downTo 0).map { offset ->
            currentMonth.minusMonths(offset.toLong())
        }
        val windowSet = monthWindow.toSet()

        val incomeByMonth = mutableMapOf<YearMonth, Long>()
        val expenseByMonth = mutableMapOf<YearMonth, Long>()
        val categoryTotals = mutableMapOf<String, Pair<String, Long>>()
        val categoryCounts = mutableMapOf<String, Int>()

        var totalPeriodIncome = 0L
        var totalPeriodExpense = 0L

        for (tx in transactions) {
            if (tx.currency != currency) continue
            val txMonth = Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zoneId).let {
                YearMonth.of(it.year, it.month)
            }
            if (txMonth !in windowSet) continue

            when (tx.type) {
                TransactionType.INCOME -> {
                    totalPeriodIncome = Math.addExact(totalPeriodIncome, tx.amount.minorUnits)
                    incomeByMonth[txMonth] = Math.addExact(
                        incomeByMonth[txMonth] ?: 0L,
                        tx.amount.minorUnits,
                    )
                }
                TransactionType.EXPENSE -> {
                    totalPeriodExpense = Math.addExact(totalPeriodExpense, tx.amount.minorUnits)
                    expenseByMonth[txMonth] = Math.addExact(
                        expenseByMonth[txMonth] ?: 0L,
                        tx.amount.minorUnits,
                    )
                    val prev = categoryTotals[tx.categoryId]
                    val nextAmount = Math.addExact(prev?.second ?: 0L, tx.amount.minorUnits)
                    categoryTotals[tx.categoryId] = tx.categoryName to nextAmount
                    categoryCounts[tx.categoryId] = (categoryCounts[tx.categoryId] ?: 0) + 1
                }
            }
        }

        val evolution = monthWindow.map { ym ->
            val inc = incomeByMonth[ym] ?: 0L
            val exp = expenseByMonth[ym] ?: 0L
            val net = Math.subtractExact(inc, exp)
            val label = ym.month.getDisplayName(TextStyle.SHORT, spanishLocale)
                .replace(".", "")
                .replaceFirstChar { it.uppercase(spanishLocale) }
            MonthlyEvolutionPoint(
                monthKey = ym.toString(),
                shortLabel = label,
                income = Money(inc, currency),
                expense = Money(exp, currency),
                netSavings = Money(net, currency),
            )
        }

        val distribution = categoryTotals.entries
            .map { (catId, pair) ->
                val (name, minor) = pair
                val pct = if (totalPeriodExpense > 0L) {
                    ((minor.toDouble() / totalPeriodExpense.toDouble()) * 100.0).toFloat()
                } else 0f
                CategorySpendStat(
                    categoryId = catId,
                    categoryName = name,
                    amount = Money(minor, currency),
                    percentage = pct,
                    transactionCount = categoryCounts[catId] ?: 0,
                )
            }
            .sortedByDescending { it.amount.minorUnits }

        val currentExpMinor = expenseByMonth[currentMonth] ?: 0L
        val previousMonth = currentMonth.minusMonths(1)
        val previousExpMinor = transactions
            .filter { it.currency == currency && it.type == TransactionType.EXPENSE }
            .filter {
                val ym = Instant.ofEpochMilli(it.dateEpochMillis).atZone(zoneId)
                YearMonth.of(ym.year, ym.month) == previousMonth
            }
            .fold(0L) { acc, tx -> Math.addExact(acc, tx.amount.minorUnits) }

        val deltaPercent = if (previousExpMinor > 0L) {
            (((currentExpMinor - previousExpMinor).toDouble() / previousExpMinor.toDouble()) * 100.0).toFloat()
        } else null

        val periodNetMinor = Math.subtractExact(totalPeriodIncome, totalPeriodExpense)
        val savingsRate = if (totalPeriodIncome > 0L) {
            ((periodNetMinor.toDouble() / totalPeriodIncome.toDouble()) * 100.0).toFloat()
        } else null

        return AnalyticsReport(
            currency = currency,
            periodIncome = Money(totalPeriodIncome, currency),
            periodExpense = Money(totalPeriodExpense, currency),
            periodNetSavings = Money(periodNetMinor, currency),
            monthlyEvolution = evolution,
            expenseDistribution = distribution,
            trendSummary = TrendSummary(
                currentMonthExpense = Money(currentExpMinor, currency),
                previousMonthExpense = Money(previousExpMinor, currency),
                expenseDeltaPercent = deltaPercent,
                savingsRatePercent = savingsRate,
            ),
        )
    }
}
