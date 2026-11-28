package com.sample.financetracker.domain.usecase

import com.sample.financetracker.core.util.endMillis
import com.sample.financetracker.core.util.startMillis
import com.sample.financetracker.domain.model.BudgetOverview
import com.sample.financetracker.domain.repository.BudgetRepository
import com.sample.financetracker.domain.repository.SettingsRepository
import com.sample.financetracker.domain.repository.TransactionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import java.time.YearMonth
import javax.inject.Inject

class ObserveBudgetOverviewUseCase @Inject constructor(
    private val transactions: TransactionRepository,
    private val budgets: BudgetRepository,
    private val settings: SettingsRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(month: Flow<YearMonth>): Flow<BudgetOverview> = month.flatMapLatest { selected ->
        val previous = selected.minusMonths(1)
        val months = combine(
            transactions.observeBetween(selected.startMillis(), selected.endMillis()),
            transactions.observeBetween(previous.startMillis(), previous.endMillis()),
            ::Pair,
        )
        val preferences = combine(settings.userName, settings.monthlyBudgetPaise, ::Pair)

        combine(months, budgets.observeCategoryBudgets(), preferences) { (thisMonth, lastMonth), limits, (name, total) ->
            BudgetOverview(
                month = selected,
                userName = name,
                totalBudgetPaise = total,
                thisMonth = thisMonth,
                lastMonth = lastMonth,
                limits = limits,
            )
        }
    }
}
