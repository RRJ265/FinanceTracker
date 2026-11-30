package com.sample.financetracker.feature.transaction

import com.sample.financetracker.core.util.formatPaiseForInput
import com.sample.financetracker.core.util.parsePaise

private const val MAX_ENTRY_PAISE = 999_999_999_00L

val QuickAmountsRupees = listOf(100L, 500L, 1_000L, 2_000L)

fun addToAmount(current: String, rupees: Long): String {
    val total = (parsePaise(current) ?: 0L) + rupees * 100
    return formatPaiseForInput(total.coerceAtMost(MAX_ENTRY_PAISE))
}
