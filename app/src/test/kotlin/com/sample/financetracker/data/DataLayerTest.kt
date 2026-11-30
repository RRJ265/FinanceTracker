@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.sample.financetracker.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.data.local.datastore.DEFAULT_MONTHLY_BUDGET_PAISE
import com.sample.financetracker.data.local.datastore.DEFAULT_USER_NAME
import com.sample.financetracker.data.local.datastore.UserPreferencesDataSource
import com.sample.financetracker.data.local.db.CategoryBudgetDao
import com.sample.financetracker.data.local.db.CategoryBudgetEntity
import com.sample.financetracker.data.local.db.TransactionDao
import com.sample.financetracker.data.local.db.TransactionEntity
import com.sample.financetracker.data.mapper.toDomain
import com.sample.financetracker.data.mapper.toEntity
import com.sample.financetracker.data.repository.BudgetRepositoryImpl
import com.sample.financetracker.data.repository.SettingsRepositoryImpl
import com.sample.financetracker.data.repository.TransactionRepositoryImpl
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.TransactionType
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.testing.transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

private class FakeTransactionDao : TransactionDao {
    val rows = MutableStateFlow<List<TransactionEntity>>(emptyList())
    var failure: Throwable? = null

    override fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>> =
        rows.map { list -> list.filter { it.dateMillis in startMillis until endMillis } }

    override fun observeRecent(limit: Int): Flow<List<TransactionEntity>> = rows.map { it.takeLast(limit) }

    override fun observeNetBalanceBefore(endMillis: Long): Flow<Long> = rows.map { list ->
        list.filter { it.dateMillis < endMillis }.sumOf { if (it.type == TransactionType.INCOME) it.amountPaise else -it.amountPaise }
    }

    override suspend fun insert(transaction: TransactionEntity) {
        failure?.let { throw it }
        rows.value = rows.value + transaction
    }

    override suspend fun delete(transaction: TransactionEntity) {
        failure?.let { throw it }
        rows.value = rows.value - transaction
    }
}

private class FakeCategoryBudgetDao : CategoryBudgetDao {
    val rows = MutableStateFlow<List<CategoryBudgetEntity>>(emptyList())

    override fun observeAll(): Flow<List<CategoryBudgetEntity>> = rows

    override suspend fun upsert(budget: CategoryBudgetEntity) {
        rows.value = rows.value.filterNot { it.category == budget.category } + budget
    }

    override suspend fun delete(category: String) {
        rows.value = rows.value.filterNot { it.category == category }
    }
}

class TransactionMapperTest {
    @Test
    fun roundTripsThroughEntity() {
        val original = transaction(id = 9, type = TransactionType.INCOME, rupees = 250, category = "Salary", note = "pay")
        assertEquals(original, original.toEntity().toDomain())
    }
}

class TransactionRepositoryImplTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dao = FakeTransactionDao()
    private val repository = TransactionRepositoryImpl(dao, dispatcher)

    @Test
    fun addStoresEntityAndStreamsItBack() = runTest(dispatcher) {
        val item = transaction(id = 1, rupees = 40)
        repository.add(item)
        assertEquals(listOf(item), repository.observeBetween(0, Long.MAX_VALUE).first())
        assertEquals(listOf(item), repository.observeRecent(5).first())
    }

    @Test
    fun deleteRemovesTransaction() = runTest(dispatcher) {
        val item = transaction(id = 1)
        repository.add(item)
        repository.delete(item)
        assertTrue(repository.observeRecent(5).first().isEmpty())
    }

    @Test
    fun netBalanceAddsIncomeAndSubtractsExpense() = runTest(dispatcher) {
        repository.add(transaction(id = 1, type = TransactionType.INCOME, rupees = 500))
        repository.add(transaction(id = 2, rupees = 120))
        assertEquals(380_00L, repository.observeNetBalanceBefore(Long.MAX_VALUE).first())
    }

    @Test
    fun storageFailuresSurfaceAsAppErrors() = runTest(dispatcher) {
        dao.failure = IOException("disk full")
        val failure = runCatching { repository.add(transaction()) }.exceptionOrNull()
        assertTrue(failure is AppError.Storage)
    }
}

class BudgetRepositoryImplTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dao = FakeCategoryBudgetDao()
    private val repository = BudgetRepositoryImpl(dao, dispatcher)

    @Test
    fun setReplacesExistingLimit() = runTest(dispatcher) {
        repository.setCategoryLimit(CategoryBudget("Food", 100))
        repository.setCategoryLimit(CategoryBudget("Food", 250))
        assertEquals(listOf(CategoryBudget("Food", 250)), repository.observeCategoryBudgets().first())
    }

    @Test
    fun removeDeletesLimit() = runTest(dispatcher) {
        repository.setCategoryLimit(CategoryBudget("Food", 100))
        repository.removeCategoryLimit("Food")
        assertTrue(repository.observeCategoryBudgets().first().isEmpty())
    }
}

class SettingsRepositoryImplTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(dispatcher: kotlinx.coroutines.test.TestDispatcher): SettingsRepositoryImpl {
        val store = PreferenceDataStoreFactory.create(
            scope = kotlinx.coroutines.CoroutineScope(dispatcher),
            produceFile = { File(folder.root, "prefs.preferences_pb") },
        )
        return SettingsRepositoryImpl(UserPreferencesDataSource(store))
    }

    @Test
    fun exposesDefaultsBeforeAnythingIsSaved() = runTest(UnconfinedTestDispatcher()) {
        val repo = repository(UnconfinedTestDispatcher(testScheduler))
        assertEquals(DEFAULT_USER_NAME, repo.userName.first())
        assertEquals(UserProfile(DEFAULT_USER_NAME, ""), repo.profile.first())
        assertEquals(ThemeMode.System, repo.themeMode.first())
        assertEquals(DEFAULT_MONTHLY_BUDGET_PAISE, repo.monthlyBudgetPaise.first())
    }

    @Test
    fun persistsProfileThemeAndBudget() = runTest(UnconfinedTestDispatcher()) {
        val repo = repository(UnconfinedTestDispatcher(testScheduler))
        repo.setProfile(UserProfile("Asha Rao", "asha@example.com"))
        repo.setThemeMode(ThemeMode.Dark)
        repo.setMonthlyBudget(75_000_00)
        assertEquals(UserProfile("Asha Rao", "asha@example.com"), repo.profile.first())
        assertEquals("Asha Rao", repo.userName.first())
        assertEquals(ThemeMode.Dark, repo.themeMode.first())
        assertEquals(75_000_00L, repo.monthlyBudgetPaise.first())
    }
}
