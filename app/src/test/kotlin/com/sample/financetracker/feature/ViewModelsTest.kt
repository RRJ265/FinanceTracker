@file:OptIn(ExperimentalCoroutinesApi::class)

package com.sample.financetracker.feature

import com.sample.financetracker.MainViewModel
import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.domain.model.BudgetTarget
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.TransactionType
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.usecase.AddTransactionUseCase
import com.sample.financetracker.domain.usecase.DeleteTransactionUseCase
import com.sample.financetracker.domain.usecase.ObserveBudgetOverviewUseCase
import com.sample.financetracker.domain.usecase.ObserveHomeSummaryUseCase
import com.sample.financetracker.domain.usecase.ObserveMonthTransactionsUseCase
import com.sample.financetracker.domain.usecase.ObserveProfileUseCase
import com.sample.financetracker.domain.usecase.ObserveThemeModeUseCase
import com.sample.financetracker.domain.usecase.ObserveUserNameUseCase
import com.sample.financetracker.domain.usecase.RemoveCategoryLimitUseCase
import com.sample.financetracker.domain.usecase.SaveBudgetLimitUseCase
import com.sample.financetracker.domain.usecase.SaveProfileUseCase
import com.sample.financetracker.domain.usecase.SetThemeModeUseCase
import com.sample.financetracker.feature.budget.BudgetViewModel
import com.sample.financetracker.feature.home.HomeViewModel
import com.sample.financetracker.feature.ledger.LedgerFilter
import com.sample.financetracker.feature.ledger.LedgerViewModel
import com.sample.financetracker.feature.profile.ProfileViewModel
import com.sample.financetracker.feature.transaction.AddTransactionViewModel
import com.sample.financetracker.testing.FakeBudgets
import com.sample.financetracker.testing.FakeSettings
import com.sample.financetracker.testing.FakeTransactionRepository
import com.sample.financetracker.testing.MainDispatcherRule
import com.sample.financetracker.testing.transaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.YearMonth

class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeTransactionRepository(
        listOf(
            transaction(1, TransactionType.INCOME, 1000, "Salary"),
            transaction(2, TransactionType.EXPENSE, 250, "Food"),
        ),
    )

    private fun viewModel() = HomeViewModel(ObserveHomeSummaryUseCase(repository, FakeSettings()), main.dispatcher)

    @Test
    fun exposesSummaryForCurrentMonth() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Priya", state.userName)
        assertEquals(1000_00L, state.incomePaise)
        assertEquals(250_00L, state.expensePaise)
        assertEquals(2, state.recent.size)
    }

    @Test
    fun selectingAnEmptyMonthClearsTotals() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        vm.selectMonth(YearMonth.now().minusMonths(3))
        assertEquals(0L, vm.uiState.value.expensePaise)
    }

    @Test
    fun surfacesErrorsAndRecoversOnRetry() = runTest {
        repository.observeFailure = IOException("db")
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        assertNotNull(vm.uiState.value.error)
        repository.observeFailure = null
        vm.retry()
        assertNull(vm.uiState.value.error)
        assertEquals(250_00L, vm.uiState.value.expensePaise)
    }
}

class LedgerViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeTransactionRepository(
        listOf(
            transaction(1, TransactionType.INCOME, 1000, "Salary", "Pay"),
            transaction(2, TransactionType.EXPENSE, 250, "Food", "Lunch"),
            transaction(3, TransactionType.EXPENSE, 90, "Travel", "Cab"),
        ),
    )

    private fun viewModel() = LedgerViewModel(
        ObserveMonthTransactionsUseCase(repository),
        ObserveUserNameUseCase(FakeSettings()),
        AddTransactionUseCase(repository),
        DeleteTransactionUseCase(repository),
        main.dispatcher,
    )

    private fun LedgerViewModel.count() = uiState.value.groups.sumOf { it.items.size }

    @Test
    fun listsCurrentMonthTransactions() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        assertEquals(3, vm.count())
    }

    @Test
    fun filtersByTypeCategoryAndSearch() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        vm.setFilter(LedgerFilter.Expense)
        assertEquals(2, vm.count())
        vm.setCategory("Food")
        assertEquals(1, vm.count())
        vm.setCategory(null)
        vm.setSearch("cab")
        assertEquals(1, vm.count())
    }

    @Test
    fun deleteEmitsUndoMessageThatRestoresTransaction() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        val item = repository.store.value.first { it.id == 2L }
        vm.delete(item)
        val message = vm.messages.first()
        assertEquals("Undo", message.actionLabel)
        assertEquals(2, vm.count())
        message.onAction()
        assertEquals(3, vm.count())
    }

    @Test
    fun deleteFailureEmitsErrorMessage() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        repository.failure = IOException("db")
        vm.delete(repository.store.value.first())
        val message = vm.messages.first()
        assertNull(message.actionLabel)
        assertTrue(message.text.isNotBlank())
    }

    @Test
    fun surfacesLoadErrors() = runTest {
        repository.observeFailure = IOException("db")
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        assertNotNull(vm.uiState.value.error)
    }
}

class BudgetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeTransactionRepository(listOf(transaction(1, rupees = 400, category = "Food")))
    private val budgets = FakeBudgets()
    private val settings = FakeSettings()

    private fun viewModel() = BudgetViewModel(
        ObserveBudgetOverviewUseCase(repository, budgets, settings),
        SaveBudgetLimitUseCase(budgets, settings),
        RemoveCategoryLimitUseCase(budgets),
        main.dispatcher,
    )

    @Test
    fun savingCategoryLimitUpdatesStateAndNotifiesSaved() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        var saved = 0
        vm.saved.onEach { saved++ }.launchIn(backgroundScope + main.dispatcher)
        vm.save(BudgetTarget.Category("Food"), 1_000_00)
        assertEquals(1, saved)
        val food = vm.uiState.value.categories.single { it.category == "Food" }
        assertEquals(1_000_00L, food.limitPaise)
        assertEquals(40, food.percentUsed)
    }

    @Test
    fun savingOverallBudgetUpdatesTotal() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        vm.save(BudgetTarget.Overall, 20_000_00)
        assertEquals(20_000_00L, vm.uiState.value.totalBudgetPaise)
    }

    @Test
    fun invalidAmountIsReportedWithoutSaving() = runTest {
        val vm = viewModel()
        vm.save(BudgetTarget.Overall, null)
        assertEquals("Enter a valid amount.", vm.editState.value.error)
        vm.save(BudgetTarget.Overall, 0)
        assertNotNull(vm.editState.value.error)
        assertEquals(5_000_000L, settings.budget.value)
        vm.clearEditError()
        assertNull(vm.editState.value.error)
    }

    @Test
    fun storageFailureLeavesFriendlyError() = runTest {
        val vm = viewModel()
        budgets.failure = IOException("db")
        vm.save(BudgetTarget.Category("Food"), 100_00)
        assertFalse(vm.editState.value.isSaving)
        assertEquals(AppError.Storage(IOException()).message, vm.editState.value.error)
    }

    @Test
    fun removeDeletesLimitAndEmitsMessage() = runTest {
        budgets.limits.value = listOf(CategoryBudget("Food", 500_00))
        val vm = viewModel()
        vm.remove("Food")
        assertTrue(budgets.limits.value.isEmpty())
        assertEquals("Food limit removed", vm.messages.first().text)
    }

    @Test
    fun surfacesLoadErrorsAndRetry() = runTest {
        repository.observeFailure = IOException("db")
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        assertNotNull(vm.uiState.value.error)
        repository.observeFailure = null
        vm.retry()
        assertNull(vm.uiState.value.error)
    }
}

class ProfileViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val settings = FakeSettings()

    private fun viewModel() = ProfileViewModel(
        ObserveProfileUseCase(settings),
        ObserveThemeModeUseCase(settings),
        SaveProfileUseCase(settings),
        SetThemeModeUseCase(settings),
    )

    @Test
    fun exposesProfileAndTheme() = runTest {
        settings.profileState.value = UserProfile("Asha", "asha@example.com")
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        val state = vm.uiState.value
        assertEquals("Asha", state.name)
        assertEquals("asha@example.com", state.email)
        assertEquals(ThemeMode.System, state.themeMode)
    }

    @Test
    fun selectingThemeIsPersistedAndReflected() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        vm.selectTheme(ThemeMode.Dark)
        assertEquals(ThemeMode.Dark, settings.theme.value)
        assertEquals(ThemeMode.Dark, vm.uiState.value.themeMode)
    }

    @Test
    fun themeFailureEmitsMessage() = runTest {
        val vm = viewModel()
        settings.failure = IOException("disk")
        vm.selectTheme(ThemeMode.Light)
        assertTrue(vm.messages.first().text.isNotBlank())
    }

    @Test
    fun savingProfileUpdatesStateAndNotifies() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope + main.dispatcher)
        var saved = 0
        vm.saved.onEach { saved++ }.launchIn(backgroundScope + main.dispatcher)
        vm.save("Asha Rao", "asha@example.com")
        assertEquals(1, saved)
        assertEquals("Asha Rao", vm.uiState.value.name)
        assertEquals("Profile updated", vm.messages.first().text)
    }

    @Test
    fun invalidProfileShowsValidationError() = runTest {
        val vm = viewModel()
        vm.save("Asha", "nope")
        assertEquals("Enter a valid email address.", vm.editState.value.error)
        assertFalse(vm.editState.value.isSaving)
        vm.clearEditError()
        assertNull(vm.editState.value.error)
    }
}

class AddTransactionViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeTransactionRepository()

    private fun viewModel() = AddTransactionViewModel(AddTransactionUseCase(repository))

    @Test
    fun savesTransactionAndSignalsCompletion() = runTest {
        val vm = viewModel()
        var saved = 0
        vm.saved.onEach { saved++ }.launchIn(backgroundScope + main.dispatcher)
        vm.save(transaction(rupees = 120))
        assertEquals(1, saved)
        assertEquals(1, repository.added.size)
        assertFalse(vm.uiState.value.isSaving)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun validationErrorsAreShownAndNothingIsStored() = runTest {
        val vm = viewModel()
        vm.save(transaction(rupees = 0))
        assertEquals("Enter an amount greater than zero.", vm.uiState.value.error)
        assertTrue(repository.added.isEmpty())
        vm.clearError()
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun storageFailuresShowFriendlyMessage() = runTest {
        repository.failure = IOException("db")
        val vm = viewModel()
        vm.save(transaction())
        assertEquals(AppError.Storage(IOException()).message, vm.uiState.value.error)
    }
}

class MainViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun followsThemePreference() = runTest {
        val settings = FakeSettings()
        val vm = MainViewModel(ObserveThemeModeUseCase(settings))
        vm.themeMode.launchIn(backgroundScope + main.dispatcher)
        assertEquals(ThemeMode.System, vm.themeMode.value)
        settings.theme.value = ThemeMode.Dark
        assertEquals(ThemeMode.Dark, vm.themeMode.value)
    }
}
