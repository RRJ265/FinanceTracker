package com.sample.financetracker.data.repository

import com.sample.financetracker.core.common.IoDispatcher
import com.sample.financetracker.core.common.guardedOn
import com.sample.financetracker.core.common.runGuarded
import com.sample.financetracker.data.local.db.CategoryBudgetDao
import com.sample.financetracker.data.local.db.CategoryBudgetEntity
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.repository.BudgetRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val dao: CategoryBudgetDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) : BudgetRepository {
    override fun observeCategoryBudgets(): Flow<List<CategoryBudget>> =
        dao.observeAll().map { rows -> rows.map { CategoryBudget(it.category, it.limitPaise) } }.guardedOn(io)

    override suspend fun setCategoryLimit(budget: CategoryBudget) =
        io.runGuarded { dao.upsert(CategoryBudgetEntity(budget.category, budget.limitPaise)) }

    override suspend fun removeCategoryLimit(category: String) = io.runGuarded { dao.delete(category) }
}
