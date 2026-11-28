package com.sample.financetracker.domain.usecase

import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.core.common.suspendRunCatching
import com.sample.financetracker.domain.model.BudgetTarget
import com.sample.financetracker.domain.model.CategoryBudget
import com.sample.financetracker.domain.repository.BudgetRepository
import com.sample.financetracker.domain.repository.SettingsRepository
import javax.inject.Inject

class SaveBudgetLimitUseCase @Inject constructor(
    private val budgets: BudgetRepository,
    private val settings: SettingsRepository,
) {
    suspend operator fun invoke(target: BudgetTarget, limitPaise: Long): Result<Unit> = suspendRunCatching {
        if (limitPaise <= 0) throw AppError.Validation("Enter a limit greater than zero.")
        if (limitPaise > MAX_AMOUNT_PAISE) throw AppError.Validation("That amount is too large.")
        when (target) {
            BudgetTarget.Overall -> settings.setMonthlyBudget(limitPaise)
            is BudgetTarget.Category -> budgets.setCategoryLimit(CategoryBudget(target.name, limitPaise))
        }
    }
}

class RemoveCategoryLimitUseCase @Inject constructor(
    private val budgets: BudgetRepository,
) {
    suspend operator fun invoke(category: String): Result<Unit> =
        suspendRunCatching { budgets.removeCategoryLimit(category) }
}
