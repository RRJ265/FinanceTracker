package com.sample.financetracker.feature.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sample.financetracker.core.designsystem.component.FinanceChip
import com.sample.financetracker.core.designsystem.component.FinanceTextField
import com.sample.financetracker.core.designsystem.component.PrimaryButton
import com.sample.financetracker.core.designsystem.component.TonalButton
import com.sample.financetracker.core.designsystem.theme.SheetShape
import com.sample.financetracker.core.util.formatPaiseForInput
import com.sample.financetracker.core.util.parsePaise
import com.sample.financetracker.domain.model.BudgetTarget
import com.sample.financetracker.domain.model.Categories

private const val OVERALL = "Overall"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetEditSheet(
    state: BudgetUiState,
    initialTarget: BudgetTarget,
    viewModel: BudgetViewModel,
    onDismiss: () -> Unit,
) {
    val editState by viewModel.editState.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(targetName(initialTarget)) }
    val target = if (selected == OVERALL) BudgetTarget.Overall else BudgetTarget.Category(selected)
    val existing = when (target) {
        BudgetTarget.Overall -> state.totalBudgetPaise.takeIf { it > 0 }
        is BudgetTarget.Category -> state.categories.firstOrNull { it.category == target.name }?.limitPaise
    }
    var amount by rememberSaveable { mutableStateOf(existing?.let(::formatPaiseForInput).orEmpty()) }
    val amountPattern = remember { Regex("""\d{0,9}(\.\d{0,2})?""") }

    LaunchedEffect(viewModel) {
        viewModel.clearEditError()
        viewModel.saved.collect { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = SheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Set budget", style = MaterialTheme.typography.headlineSmall)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (listOf(OVERALL) + Categories.expense).forEach { name ->
                    FinanceChip(
                        label = if (name == OVERALL) "Monthly total" else name,
                        selected = selected == name,
                        onClick = {
                            selected = name
                            val current = if (name == OVERALL) {
                                state.totalBudgetPaise.takeIf { it > 0 }
                            } else {
                                state.categories.firstOrNull { it.category == name }?.limitPaise
                            }
                            amount = current?.let(::formatPaiseForInput).orEmpty()
                            viewModel.clearEditError()
                        },
                    )
                }
            }

            FinanceTextField(
                value = amount,
                onValueChange = { input -> if (amountPattern.matches(input)) amount = input },
                label = if (target == BudgetTarget.Overall) "Monthly budget" else "Monthly limit",
                modifier = Modifier.fillMaxWidth(),
                isCurrency = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            editState.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            PrimaryButton(
                text = if (editState.isSaving) "Saving…" else "Save",
                enabled = parsePaise(amount) != null && !editState.isSaving,
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.save(target, parsePaise(amount)) },
            )

            if (target is BudgetTarget.Category && existing != null) {
                TonalButton(
                    text = "Remove limit",
                    enabled = !editState.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.remove(target.name) },
                )
            }
        }
    }
}

private fun targetName(target: BudgetTarget) = when (target) {
    BudgetTarget.Overall -> OVERALL
    is BudgetTarget.Category -> target.name
}
