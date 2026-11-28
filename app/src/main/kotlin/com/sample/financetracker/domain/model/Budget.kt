package com.sample.financetracker.domain.model

import java.time.YearMonth

data class CategoryBudget(val category: String, val limitPaise: Long)

sealed interface BudgetTarget {
    data object Overall : BudgetTarget
    data class Category(val name: String) : BudgetTarget
}

data class BudgetOverview(
    val month: YearMonth,
    val userName: String,
    val totalBudgetPaise: Long,
    val thisMonth: List<Transaction>,
    val lastMonth: List<Transaction>,
    val limits: List<CategoryBudget>,
)
