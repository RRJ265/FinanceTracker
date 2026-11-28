package com.sample.financetracker.domain

import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.domain.model.BudgetTarget
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.repository.BudgetRepository
import com.sample.financetracker.domain.repository.SettingsRepository
import com.sample.financetracker.domain.usecase.RemoveCategoryLimitUseCase
import com.sample.financetracker.domain.usecase.SaveBudgetLimitUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeBudgets : BudgetRepository {
    val limits = MutableStateFlow<List<CategoryBudget>>(emptyList())
    override fun observeCategoryBudgets(): Flow<List<CategoryBudget>> = limits
    override suspend fun setCategoryLimit(budget: CategoryBudget) {
        limits.value = limits.value.filterNot { it.category == budget.category } + budget
    }
    override suspend fun removeCategoryLimit(category: String) {
        limits.value = limits.value.filterNot { it.category == category }
    }
}

class FakeSettings : SettingsRepository {
    val budget = MutableStateFlow(5_000_000L)
    override val userName: Flow<String> = MutableStateFlow("Priya")
    val profileState = MutableStateFlow(UserProfile("Priya", ""))
    val theme = MutableStateFlow(ThemeMode.System)
    override val profile: Flow<UserProfile> = profileState
    override val themeMode: Flow<ThemeMode> = theme
    override suspend fun setProfile(profile: UserProfile) {
        profileState.value = profile
    }
    override suspend fun setThemeMode(mode: ThemeMode) {
        theme.value = mode
    }
    override val monthlyBudgetPaise: Flow<Long> = budget
    override suspend fun setMonthlyBudget(paise: Long) {
        budget.value = paise
    }
}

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
