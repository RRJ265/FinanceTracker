package com.sample.financetracker.feature.transaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sample.financetracker.core.designsystem.component.FinanceCard
import com.sample.financetracker.core.designsystem.component.PrimaryButton
import com.sample.financetracker.core.designsystem.component.categoryIcon
import com.sample.financetracker.core.designsystem.theme.DisplayLargeMobile
import com.sample.financetracker.core.designsystem.theme.Fixed
import com.sample.financetracker.core.util.cachedFormatter
import com.sample.financetracker.core.util.formatRupeesTrimmed
import com.sample.financetracker.core.util.parsePaise
import com.sample.financetracker.domain.model.Categories
import com.sample.financetracker.domain.model.Transaction
import com.sample.financetracker.domain.model.TransactionType
import com.sample.financetracker.domain.usecase.MAX_NOTE_LENGTH
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AmountPattern = Regex("""\d{0,9}(\.\d{0,2})?""")
private const val CATEGORY_COLUMNS = 4

@Composable
fun AddTransactionScreen(
    initialType: TransactionType,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.clearError()
        viewModel.saved.collect { onSaved() }
    }

    var type by rememberSaveable { mutableStateOf(initialType) }
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(categoriesFor(initialType).first()) }
    var note by rememberSaveable { mutableStateOf("") }
    var epochDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val amountPaise = parsePaise(amount)
    val date = LocalDate.ofEpochDay(epochDay)
    val time = remember { LocalTime.now() }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        AddTopBar(onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            TypeToggle(type) {
                type = it
                category = categoriesFor(it).first()
            }
            AmountCard(
                amount = amount,
                ready = amountPaise != null,
                onAmountChange = { if (AmountPattern.matches(it)) amount = it },
                onQuickAdd = { amount = addToAmount(amount, it) },
            )
            CategoryGrid(categoriesFor(type), category) { category = it }
            DetailsCard(
                note = note,
                onNoteChange = { if (it.length <= MAX_NOTE_LENGTH) note = it },
                date = date,
                time = time,
                onDateChange = { epochDay = it.toEpochDay() },
            )
            state.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
        Box(modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp).navigationBarsPadding()) {
            PrimaryButton(
                text = when {
                    state.isSaving -> "Saving…"
                    amountPaise != null -> "Save ${if (type == TransactionType.EXPENSE) "Expense" else "Income"} • ${formatRupeesTrimmed(amountPaise)}"
                    else -> "Enter an amount"
                },
                enabled = amountPaise != null && !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    viewModel.save(
                        Transaction(
                            type = type,
                            amountPaise = amountPaise ?: return@PrimaryButton,
                            category = category,
                            note = note.trim(),
                            dateMillis = date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                        ),
                    )
                },
            )
        }
    }
}

private fun categoriesFor(type: TransactionType) =
    if (type == TransactionType.EXPENSE) Categories.expense else Categories.income

@Composable
private fun AddTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text("Add Transaction", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun TypeToggle(selected: TransactionType, onSelect: (TransactionType) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(scheme.surfaceContainer).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ToggleOption("Expense", Icons.AutoMirrored.Filled.TrendingDown, selected == TransactionType.EXPENSE, Modifier.weight(1f)) {
            onSelect(TransactionType.EXPENSE)
        }
        ToggleOption("Income", Icons.AutoMirrored.Filled.TrendingUp, selected == TransactionType.INCOME, Modifier.weight(1f)) {
            onSelect(TransactionType.INCOME)
        }
    }
}

@Composable
private fun ToggleOption(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AmountCard(amount: String, ready: Boolean, onAmountChange: (String) -> Unit, onQuickAdd: (Long) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    FinanceCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("AMOUNT ENTRY", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            if (ready) {
                Row(
                    modifier = Modifier.clip(CircleShape).background(Fixed.tertiaryFixed).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(scheme.tertiary))
                    Text("Ready to log", style = MaterialTheme.typography.labelSmall, color = Fixed.onTertiaryFixed)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("₹", style = DisplayLargeMobile, color = scheme.outline)
            BasicTextField(
                value = amount,
                onValueChange = onAmountChange,
                modifier = Modifier.focusRequester(focusRequester).padding(start = 4.dp),
                textStyle = DisplayLargeMobile.copy(color = scheme.onSurface, textAlign = TextAlign.Start),
                singleLine = true,
                cursorBrush = SolidColor(scheme.primaryContainer),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                decorationBox = { inner ->
                    Box {
                        if (amount.isEmpty()) Text("0", style = DisplayLargeMobile, color = scheme.outlineVariant)
                        inner()
                    }
                },
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            QuickAmountsRupees.forEach { rupees ->
                Surface(
                    onClick = { onQuickAdd(rupees) },
                    shape = CircleShape,
                    color = scheme.surfaceContainer,
                    contentColor = scheme.primary,
                ) {
                    Text(
                        "+${formatRupeesTrimmed(rupees * 100)}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGrid(categories: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Select Category", style = MaterialTheme.typography.titleLarge)
        categories.chunked(CATEGORY_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { name ->
                    CategoryTile(name, name == selected, Modifier.weight(1f)) { onSelect(name) }
                }
                repeat(CATEGORY_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CategoryTile(name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primaryContainer else scheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box {
                Box(
                    modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.medium)
                        .background(if (selected) Fixed.primaryFixed else scheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        categoryIcon(name),
                        contentDescription = null,
                        tint = if (selected) scheme.primaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = scheme.onPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailsCard(
    note: String,
    onNoteChange: (String) -> Unit,
    date: LocalDate,
    time: LocalTime,
    onDateChange: (LocalDate) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showPicker by remember { mutableStateOf(false) }
    FinanceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FieldRow(icon = Icons.Outlined.EditNote, label = "Description") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = note,
                        onValueChange = onNoteChange,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                        singleLine = true,
                        cursorBrush = SolidColor(scheme.primaryContainer),
                        decorationBox = { inner ->
                            Box {
                                if (note.isEmpty()) Text("Add a note (optional)", style = MaterialTheme.typography.bodyLarge, color = scheme.outline)
                                inner()
                            }
                        },
                    )
                    if (note.isNotEmpty()) {
                        Icon(
                            Icons.Outlined.Cancel,
                            contentDescription = "Clear description",
                            tint = scheme.outline,
                            modifier = Modifier.size(22.dp).clip(CircleShape).clickable { onNoteChange("") },
                        )
                    }
                }
            }
            FieldRow(
                icon = Icons.Outlined.CalendarMonth,
                label = "Date & Time",
                modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { showPicker = true },
            ) {
                Text(formatDateTime(date, time), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    if (showPicker) {
        val todayUtc = remember { LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onDateChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun FieldRow(icon: ImageVector, label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(scheme.surfaceContainer).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            content()
        }
    }
}

private fun formatDateTime(date: LocalDate, time: LocalTime): String {
    val today = LocalDate.now()
    val day = when (date) {
        today -> "Today, "
        today.minusDays(1) -> "Yesterday, "
        else -> ""
    } + date.format(cachedFormatter("d MMM yyyy"))
    return "$day • ${time.format(cachedFormatter("h:mm a"))}"
}
