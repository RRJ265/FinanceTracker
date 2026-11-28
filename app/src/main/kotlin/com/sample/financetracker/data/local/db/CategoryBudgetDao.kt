package com.sample.financetracker.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryBudgetDao {
    @Query("SELECT * FROM category_budgets ORDER BY category")
    fun observeAll(): Flow<List<CategoryBudgetEntity>>

    @Upsert
    suspend fun upsert(budget: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets WHERE category = :category")
    suspend fun delete(category: String)
}
