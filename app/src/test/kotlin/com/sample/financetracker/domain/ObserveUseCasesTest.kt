package com.sample.financetracker.domain

import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.TransactionType
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.usecase.ObserveBudgetOverviewUseCase
import com.sample.financetracker.domain.usecase.ObserveHomeSummaryUseCase
import com.sample.financetracker.domain.usecase.ObserveMonthTransactionsUseCase
import com.sample.financetracker.domain.usecase.ObserveProfileUseCase
import com.sample.financetracker.domain.usecase.ObserveThemeModeUseCase
import com.sample.financetracker.domain.usecase.ObserveUserNameUseCase
import com.sample.financetracker.testing.FakeBudgets
import com.sample.financetracker.testing.FakeSettings
import com.sample.financetracker.testing.FakeTransactionRepository
import com.sample.financetracker.testing.transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class ObserveUseCasesTest {
    private val thisMonth = YearMonth.now()
    private val lastMonth = thisMonth.minusMonths(1)
    private val repository = FakeTransactionRepository(
        listOf(
            transaction(1, TransactionType.INCOME, 1000, "Salary", date = lastMonth.atDay(5)),
            transaction(2, TransactionType.EXPENSE, 200, "Food", date = lastMonth.atDay(6)),
            transaction(3, TransactionType.EXPENSE, 300, "Rent", date = thisMonth.atDay(1)),
            transaction(4, TransactionType.EXPENSE, 50, "Travel", date = thisMonth.atDay(1)),
        ),
    )
    private val settings = FakeSettings().apply { budget.value = 90_000_00 }

    @Test
    fun monthTransactionsSplitsCurrentAndPrevious() = runTest {
        val data = ObserveMonthTransactionsUseCase(repository)(MutableStateFlow(thisMonth)).first()
        assertEquals(thisMonth, data.month)
        assertEquals(setOf(3L, 4L), data.current.map { it.id }.toSet())
        assertEquals(setOf(1L, 2L), data.previous.map { it.id }.toSet())
    }

    @Test
    fun monthTransactionsFollowsSelectedMonth() = runTest {
        val data = ObserveMonthTransactionsUseCase(repository)(MutableStateFlow(lastMonth)).first()
        assertEquals(setOf(1L, 2L), data.current.map { it.id }.toSet())
        assertEquals(emptyList<Long>(), data.previous.map { it.id })
    }

    @Test
    fun homeSummaryCombinesTransactionsBalancesAndPreferences() = runTest {
        val summary = ObserveHomeSummaryUseCase(repository, settings)(MutableStateFlow(thisMonth)).first()
        assertEquals("Priya", summary.userName)
        assertEquals(90_000_00L, summary.budgetLimitPaise)
        assertEquals(2, summary.thisMonth.size)
        assertEquals(2, summary.lastMonth.size)
        assertEquals((1000 - 200 - 300 - 50) * 100L, summary.balancePaise)
        assertEquals((1000 - 200) * 100L, summary.previousBalancePaise)
        assertEquals(4, summary.recent.size)
    }

    @Test
    fun budgetOverviewIncludesLimitsAndTotal() = runTest {
        val budgets = FakeBudgets().apply { limits.value = listOf(CategoryBudget("Food", 500_00)) }
        val overview = ObserveBudgetOverviewUseCase(repository, budgets, settings)(MutableStateFlow(thisMonth)).first()
        assertEquals(90_000_00L, overview.totalBudgetPaise)
        assertEquals(listOf(CategoryBudget("Food", 500_00)), overview.limits)
        assertEquals(2, overview.thisMonth.size)
        assertEquals(2, overview.lastMonth.size)
    }

    @Test
    fun preferenceObserversEmitCurrentValues() = runTest {
        settings.profileState.value = UserProfile("Asha", "a@b.co")
        settings.theme.value = ThemeMode.Dark
        assertEquals("Asha", ObserveUserNameUseCase(settings)().first())
        assertEquals(UserProfile("Asha", "a@b.co"), ObserveProfileUseCase(settings)().first())
        assertEquals(ThemeMode.Dark, ObserveThemeModeUseCase(settings)().first())
    }
}
