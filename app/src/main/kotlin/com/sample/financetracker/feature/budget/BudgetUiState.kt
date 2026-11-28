package com.sample.financetracker.feature.budget

import com.sample.financetracker.core.util.percentChange
import com.sample.financetracker.domain.model.BudgetOverview
import com.sample.financetracker.domain.model.Transaction
import com.sample.financetracker.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

enum class BudgetStatus { OnTrack, Nearing, Critical, Over }

data class CategoryBudgetUi(
    val category: String,
    val spentPaise: Long,
    val limitPaise: Long,
    val percentUsed: Int,
    val fraction: Float,
    val status: BudgetStatus,
)

data class Recommendation(val category: String, val percentHigher: Int)

data class BudgetUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val userName: String = "",
    val month: YearMonth = YearMonth.now(),
    val monthOptions: List<YearMonth> = emptyList(),
    val totalBudgetPaise: Long = 0,
    val spentPaise: Long = 0,
    val remainingPaise: Long = 0,
    val percentUsed: Int = 0,
    val usedFraction: Float = 0f,
    val daysLeft: Int = 0,
    val monthPacePercent: Int = 0,
    val isUnderPace: Boolean = true,
    val safeDailyPaise: Long? = null,
    val categories: List<CategoryBudgetUi> = emptyList(),
    val recommendation: Recommendation? = null,
)

private const val NEARING_THRESHOLD = 0.75
private const val CRITICAL_THRESHOLD = 0.9
private const val MONTH_OPTION_COUNT = 12

fun budgetStatus(used: Double): BudgetStatus = when {
    used >= 1.0 -> BudgetStatus.Over
    used >= CRITICAL_THRESHOLD -> BudgetStatus.Critical
    used >= NEARING_THRESHOLD -> BudgetStatus.Nearing
    else -> BudgetStatus.OnTrack
}

fun buildBudgetUiState(overview: BudgetOverview, today: LocalDate = LocalDate.now()): BudgetUiState {
    fun List<Transaction>.expenses() = filter { it.type == TransactionType.EXPENSE }
    fun List<Transaction>.byCategory() = expenses().groupBy { it.category }.mapValues { (_, v) -> v.sumOf { it.amountPaise } }

    val month = overview.month
    val spentByCategory = overview.thisMonth.byCategory()
    val lastByCategory = overview.lastMonth.byCategory()
    val spent = spentByCategory.values.sum()
    val total = overview.totalBudgetPaise
    val used = if (total > 0) spent.toDouble() / total else 0.0

    val length = month.lengthOfMonth()
    val currentMonth = YearMonth.from(today)
    val daysLeft = when {
        month < currentMonth -> 0
        month > currentMonth -> length
        else -> length - today.dayOfMonth + 1
    }
    val pace = (length - daysLeft).toDouble() / length
    val remaining = total - spent

    val categories = overview.limits.map { limit ->
        val categorySpent = spentByCategory[limit.category] ?: 0L
        val fraction = categorySpent.toDouble() / limit.limitPaise
        CategoryBudgetUi(
            category = limit.category,
            spentPaise = categorySpent,
            limitPaise = limit.limitPaise,
            percentUsed = (fraction * 100).toInt(),
            fraction = fraction.toFloat().coerceIn(0f, 1f),
            status = budgetStatus(fraction),
        )
    }.sortedWith(compareByDescending<CategoryBudgetUi> { it.percentUsed }.thenBy { it.category })

    val recommendation = categories
        .mapNotNull { ui ->
            percentChange(ui.spentPaise, lastByCategory[ui.category] ?: 0L)
                ?.takeIf { it >= 1.0 }
                ?.let { Recommendation(ui.category, it.toInt()) }
        }
        .maxByOrNull { it.percentHigher }

    return BudgetUiState(
        isLoading = false,
        userName = overview.userName,
        month = month,
        monthOptions = (0 until MONTH_OPTION_COUNT).map { currentMonth.minusMonths(it.toLong()) },
        totalBudgetPaise = total,
        spentPaise = spent,
        remainingPaise = remaining,
        percentUsed = (used * 100).toInt(),
        usedFraction = used.toFloat().coerceIn(0f, 1f),
        daysLeft = daysLeft,
        monthPacePercent = (pace * 100).toInt(),
        isUnderPace = used <= pace,
        safeDailyPaise = if (daysLeft > 0 && remaining > 0) remaining / daysLeft else null,
        categories = categories,
        recommendation = recommendation,
    )
}
