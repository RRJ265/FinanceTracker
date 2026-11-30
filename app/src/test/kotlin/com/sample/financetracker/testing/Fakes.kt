package com.sample.financetracker.testing

import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.Transaction
import com.sample.financetracker.domain.model.TransactionType
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.repository.BudgetRepository
import com.sample.financetracker.domain.repository.SettingsRepository
import com.sample.financetracker.domain.repository.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

fun transaction(
    id: Long = 0,
    type: TransactionType = TransactionType.EXPENSE,
    rupees: Long = 100,
    category: String = "Food",
    note: String = "",
    date: LocalDate = LocalDate.now(),
) = Transaction(
    id = id,
    type = type,
    amountPaise = rupees * 100,
    category = category,
    note = note,
    dateMillis = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
)

class FakeTransactionRepository(
    initial: List<Transaction> = emptyList(),
    var failure: Throwable? = null,
) : TransactionRepository {
    val store = MutableStateFlow(initial)
    val added = mutableListOf<Transaction>()
    val deleted = mutableListOf<Transaction>()
    var observeFailure: Throwable? = null

    private fun <T> Flow<T>.failing(): Flow<T> = map { observeFailure?.let { error -> throw error } ?: it }

    override fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        store.map { list -> list.filter { it.dateMillis in startMillis until endMillis }.sortedByDescending { it.dateMillis } }.failing()

    override fun observeRecent(limit: Int): Flow<List<Transaction>> =
        store.map { list -> list.sortedByDescending { it.dateMillis }.take(limit) }.failing()

    override fun observeNetBalanceBefore(endMillis: Long): Flow<Long> = store.map { list ->
        list.filter { it.dateMillis < endMillis }.sumOf { if (it.type == TransactionType.INCOME) it.amountPaise else -it.amountPaise }
    }.failing()

    override suspend fun add(transaction: Transaction) {
        failure?.let { throw it }
        added += transaction
        store.value = store.value + transaction
    }

    override suspend fun delete(transaction: Transaction) {
        failure?.let { throw it }
        deleted += transaction
        store.value = store.value - transaction
    }
}

class FakeBudgets : BudgetRepository {
    val limits = MutableStateFlow<List<CategoryBudget>>(emptyList())
    var failure: Throwable? = null

    override fun observeCategoryBudgets(): Flow<List<CategoryBudget>> = limits

    override suspend fun setCategoryLimit(budget: CategoryBudget) {
        failure?.let { throw it }
        limits.value = limits.value.filterNot { it.category == budget.category } + budget
    }

    override suspend fun removeCategoryLimit(category: String) {
        failure?.let { throw it }
        limits.value = limits.value.filterNot { it.category == category }
    }
}

class FakeSettings : SettingsRepository {
    val budget = MutableStateFlow(5_000_000L)
    val profileState = MutableStateFlow(UserProfile("Priya", ""))
    val theme = MutableStateFlow(ThemeMode.System)
    var failure: Throwable? = null

    override val userName: Flow<String> = profileState.map { it.name }
    override val profile: Flow<UserProfile> = profileState
    override val themeMode: Flow<ThemeMode> = theme
    override val monthlyBudgetPaise: Flow<Long> = budget

    override suspend fun setMonthlyBudget(paise: Long) {
        failure?.let { throw it }
        budget.value = paise
    }

    override suspend fun setProfile(profile: UserProfile) {
        failure?.let { throw it }
        profileState.value = profile
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        failure?.let { throw it }
        theme.value = mode
    }
}
