package com.sample.financetracker.domain.repository

import com.sample.financetracker.domain.model.CategoryBudget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeCategoryBudgets(): Flow<List<CategoryBudget>>

    suspend fun setCategoryLimit(budget: CategoryBudget)

    suspend fun removeCategoryLimit(category: String)
}
