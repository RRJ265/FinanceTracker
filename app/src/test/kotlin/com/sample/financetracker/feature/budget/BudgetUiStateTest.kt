package com.sample.financetracker.feature.budget

import com.sample.financetracker.domain.model.BudgetOverview
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.model.Transaction
import com.sample.financetracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class BudgetUiStateTest {
    private val october = YearMonth.of(2024, 10)
    private val today = LocalDate.of(2024, 10, 25)
    private var nextId = 1L

    private fun expense(rupees: Long, category: String, date: LocalDate) = Transaction(
        id = nextId++,
        type = TransactionType.EXPENSE,
        amountPaise = rupees * 100,
        category = category,
        note = "",
        dateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )

    private val overview = BudgetOverview(
        month = october,
        userName = "Priya",
        totalBudgetPaise = 50_000_00,
        thisMonth = listOf(
            expense(12_400, "Food", LocalDate.of(2024, 10, 3)),
            expense(9_200, "Shopping", LocalDate.of(2024, 10, 8)),
            expense(3_150, "Travel", LocalDate.of(2024, 10, 9)),
            expense(9_800, "Rent", LocalDate.of(2024, 10, 10)),
        ),
        lastMonth = listOf(
            expense(10_000, "Food", LocalDate.of(2024, 9, 3)),
            expense(9_500, "Shopping", LocalDate.of(2024, 9, 8)),
        ),
        limits = listOf(
            CategoryBudget("Food", 15_000_00),
            CategoryBudget("Shopping", 10_000_00),
            CategoryBudget("Travel", 6_000_00),
        ),
    )

    private val state = buildBudgetUiState(overview, today)

    @Test
    fun overviewFiguresAndPace() {
        assertEquals(34_550_00L, state.spentPaise)
        assertEquals(15_450_00L, state.remainingPaise)
        assertEquals(69, state.percentUsed)
        assertEquals(7, state.daysLeft)
        assertEquals(77, state.monthPacePercent)
        assertTrue(state.isUnderPace)
        assertEquals(2_207_00L, state.safeDailyPaise!! / 100 * 100)
    }

    @Test
    fun categoriesAreSortedByUsageWithStatuses() {
        assertEquals(listOf("Shopping", "Food", "Travel"), state.categories.map { it.category })
        assertEquals(listOf(BudgetStatus.Critical, BudgetStatus.Nearing, BudgetStatus.OnTrack), state.categories.map { it.status })
        assertEquals(listOf(92, 82, 52), state.categories.map { it.percentUsed })
    }

    @Test
    fun statusThresholds() {
        assertEquals(BudgetStatus.OnTrack, budgetStatus(0.74))
        assertEquals(BudgetStatus.Nearing, budgetStatus(0.75))
        assertEquals(BudgetStatus.Critical, budgetStatus(0.9))
        assertEquals(BudgetStatus.Over, budgetStatus(1.0))
    }

    @Test
    fun recommendationPicksBiggestIncreaseOverLastMonth() {
        assertEquals(Recommendation("Food", 24), state.recommendation)
    }

    @Test
    fun overBudgetClampsProgressAndHidesSafeAllowance() {
        val over = buildBudgetUiState(overview.copy(totalBudgetPaise = 20_000_00), today)
        assertEquals(1f, over.usedFraction, 0f)
        assertTrue(over.remainingPaise < 0)
        assertNull(over.safeDailyPaise)
        assertFalse(over.isUnderPace)
    }

    @Test
    fun pastMonthsHaveNoDaysLeft() {
        val past = buildBudgetUiState(overview.copy(month = YearMonth.of(2024, 9)), today)
        assertEquals(0, past.daysLeft)
        assertEquals(100, past.monthPacePercent)
        assertNull(past.safeDailyPaise)
    }
}
