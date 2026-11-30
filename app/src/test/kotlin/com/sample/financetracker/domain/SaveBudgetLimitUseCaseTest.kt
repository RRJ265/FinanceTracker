package com.sample.financetracker.domain

import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.domain.model.BudgetTarget
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.usecase.RemoveCategoryLimitUseCase
import com.sample.financetracker.testing.FakeBudgets
import com.sample.financetracker.testing.FakeSettings
import com.sample.financetracker.domain.usecase.SaveBudgetLimitUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveBudgetLimitUseCaseTest {
    private val budgets = FakeBudgets()
    private val settings = FakeSettings()
    private val useCase = SaveBudgetLimitUseCase(budgets, settings)

    @Test
    fun savesCategoryLimitAndReplacesExisting() = runTest {
        assertTrue(useCase(BudgetTarget.Category("Food"), 1_000_00).isSuccess)
        assertTrue(useCase(BudgetTarget.Category("Food"), 1_500_00).isSuccess)
        assertEquals(listOf(CategoryBudget("Food", 1_500_00)), budgets.limits.value)
    }

    @Test
    fun overallTargetUpdatesMonthlyBudget() = runTest {
        useCase(BudgetTarget.Overall, 80_000_00)
        assertEquals(80_000_00L, settings.budget.value)
    }

    @Test
    fun rejectsNonPositiveAmounts() = runTest {
        assertTrue(useCase(BudgetTarget.Overall, 0).exceptionOrNull() is AppError.Validation)
        assertTrue(budgets.limits.value.isEmpty())
    }

    @Test
    fun removeDeletesCategoryLimit() = runTest {
        useCase(BudgetTarget.Category("Food"), 1_000_00)
        assertTrue(RemoveCategoryLimitUseCase(budgets)("Food").isSuccess)
        assertTrue(budgets.limits.value.isEmpty())
    }
}
