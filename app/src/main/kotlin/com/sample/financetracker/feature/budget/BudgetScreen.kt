package com.sample.financetracker.feature.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CrisisAlert
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sample.financetracker.core.designsystem.component.ErrorView
import com.sample.financetracker.core.designsystem.component.FinanceCard
import com.sample.financetracker.core.designsystem.component.FinanceFab
import com.sample.financetracker.core.designsystem.component.FinanceTopBar
import com.sample.financetracker.core.designsystem.component.LoadingView
import com.sample.financetracker.core.designsystem.component.categoryIcon
import com.sample.financetracker.core.designsystem.theme.DisplayLargeMobile
import com.sample.financetracker.core.designsystem.theme.Fixed
import com.sample.financetracker.core.util.cachedFormatter
import com.sample.financetracker.core.ui.CollectMessages
import com.sample.financetracker.core.util.formatRupeesTrimmed
import com.sample.financetracker.domain.model.BudgetTarget
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun BudgetScreen(snackbarHostState: SnackbarHostState, onOpenProfile: () -> Unit, viewModel: BudgetViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editTarget by remember { mutableStateOf<BudgetTarget?>(null) }
    CollectMessages(viewModel.messages, snackbarHostState)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FinanceTopBar("Budgets", state.userName, onOpenProfile)
            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(state.error.orEmpty(), viewModel::retry)
                else -> BudgetContent(
                    state = state,
                    onMonth = viewModel::selectMonth,
                    onEdit = { editTarget = it },
                )
            }
        }

        FinanceFab(
            onClick = { editTarget = BudgetTarget.Category(state.categories.firstOrNull()?.category ?: "Food") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    editTarget?.let { target ->
        BudgetEditSheet(
            state = state,
            initialTarget = target,
            viewModel = viewModel,
            onDismiss = { editTarget = null },
        )
    }
}

@Composable
private fun BudgetContent(state: BudgetUiState, onMonth: (YearMonth) -> Unit, onEdit: (BudgetTarget) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ActionRow(state, onMonth, onCreate = { onEdit(BudgetTarget.Category("Food")) }) }
        item { OverviewCard(state, onClick = { onEdit(BudgetTarget.Overall) }) }
        item { SectionHeader(state.categories.size) }
        if (state.categories.isEmpty()) {
            item { EmptyLimits() }
        }
        items(state.categories, key = { it.category }) { category ->
            CategoryCard(category, onClick = { onEdit(BudgetTarget.Category(category.category)) })
        }
        state.recommendation?.let { recommendation ->
            item(key = "recommendation-${recommendation.category}-${state.month}") {
                RecommendationCard(recommendation, onReview = { onEdit(BudgetTarget.Category(recommendation.category)) })
            }
        }
    }
}

@Composable
private fun ActionRow(state: BudgetUiState, onMonth: (YearMonth) -> Unit, onCreate: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val monthFormat = remember { cachedFormatter("MMMM yyyy") }
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box {
            Surface(onClick = { expanded = true }, shape = MaterialTheme.shapes.medium, color = scheme.surfaceContainer) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Text(state.month.format(monthFormat), style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Filled.ExpandMore, null, tint = scheme.outline, modifier = Modifier.size(18.dp))
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                state.monthOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.format(monthFormat)) },
                        onClick = {
                            onMonth(option)
                            expanded = false
                        },
                    )
                }
            }
        }
        Surface(onClick = onCreate, shape = MaterialTheme.shapes.medium, color = scheme.primaryContainer, contentColor = scheme.onPrimary) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.AddCircleOutline, null, modifier = Modifier.size(18.dp))
                Text("Create Budget", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun OverviewCard(state: BudgetUiState, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLow,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AccountBalanceWallet, null, tint = scheme.secondary, modifier = Modifier.size(18.dp))
                        Text("Total Monthly Budget", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                    Text(
                        formatRupeesTrimmed(state.totalBudgetPaise),
                        style = DisplayLargeMobile,
                        modifier = Modifier.padding(top = 4.dp),
                        maxLines = 1,
                    )
                }
                if (state.daysLeft > 0) {
                    Pill(
                        text = "${state.daysLeft} day${if (state.daysLeft == 1) "" else "s"} left",
                        icon = Icons.Outlined.HourglassTop,
                        background = Fixed.secondaryFixed,
                        content = Fixed.onSecondaryFixed,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val over = state.remainingPaise < 0
                FigureBox("Spent", formatRupeesTrimmed(state.spentPaise), "(${state.percentUsed}%)", null, Modifier.weight(1f))
                FigureBox(
                    label = if (over) "Over by" else "Remaining",
                    value = formatRupeesTrimmed(abs(state.remainingPaise)),
                    suffix = null,
                    valueColor = if (over) scheme.error else scheme.tertiary,
                    modifier = Modifier.weight(1f),
                    trailing = if (over) Icons.AutoMirrored.Outlined.TrendingDown else Icons.AutoMirrored.Outlined.TrendingUp,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProgressBar(state.usedFraction, scheme.primaryContainer, scheme.surfaceContainerHighest, height = 12.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Month pace: ${state.monthPacePercent}% passed", style = MaterialTheme.typography.labelSmall, color = scheme.outline)
                    Text(
                        if (state.isUnderPace) "Under monthly run-rate" else "Over monthly run-rate",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (state.isUnderPace) scheme.tertiary else scheme.error,
                    )
                }
            }

            SafeDailyPill(state)
        }
    }
}

@Composable
private fun SafeDailyPill(state: BudgetUiState) {
    val scheme = MaterialTheme.colorScheme
    val exceeded = state.remainingPaise <= 0 && state.totalBudgetPaise > 0
    if (state.safeDailyPaise == null && !exceeded) return
    val background = if (exceeded) scheme.errorContainer else Fixed.tertiaryFixed
    val content = if (exceeded) scheme.onErrorContainer else Fixed.onTertiaryFixed
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (exceeded) Icons.Outlined.ErrorOutline else Icons.Outlined.Verified, null, tint = content, modifier = Modifier.size(18.dp))
            Text(
                if (exceeded) "Monthly budget exceeded" else "Safe daily spend allowance",
                style = MaterialTheme.typography.labelMedium,
                color = content,
            )
        }
        state.safeDailyPaise?.let {
            Text(
                "${formatRupeesTrimmed(it)}/day",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = content,
            )
        }
    }
}

@Composable
private fun FigureBox(
    label: String,
    value: String,
    suffix: String?,
    valueColor: Color?,
    modifier: Modifier,
    trailing: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.clip(MaterialTheme.shapes.medium).background(scheme.surfaceContainerLowest).padding(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor ?: scheme.onSurface,
                maxLines = 1,
            )
            suffix?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = scheme.outline) }
            trailing?.let { Icon(it, null, tint = valueColor ?: scheme.onSurface, modifier = Modifier.size(14.dp).padding(bottom = 2.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Category Limits", style = MaterialTheme.typography.headlineSmall)
        Text("$count tracked", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun EmptyLimits() {
    FinanceCard(modifier = Modifier.fillMaxWidth()) {
        Text("No category limits yet", style = MaterialTheme.typography.titleMedium)
        Text(
            "Tap Create Budget to cap spending on a category such as Food or Shopping.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun CategoryCard(item: CategoryBudgetUi, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val critical = item.status == BudgetStatus.Critical || item.status == BudgetStatus.Over
    val (chipBackground, chipContent, barColor) = when (item.status) {
        BudgetStatus.OnTrack -> Triple(Fixed.tertiaryFixed, Fixed.onTertiaryFixed, scheme.tertiary)
        BudgetStatus.Nearing -> Triple(scheme.surfaceContainerHigh, scheme.onSecondaryContainer, scheme.secondary)
        BudgetStatus.Critical, BudgetStatus.Over -> Triple(scheme.errorContainer, scheme.onErrorContainer, scheme.error)
    }
    val (label, icon) = when (item.status) {
        BudgetStatus.OnTrack -> "On track (${item.percentUsed}%)" to Icons.Outlined.CheckCircle
        BudgetStatus.Nearing -> "Nearing limit (${item.percentUsed}%)" to Icons.Outlined.Warning
        BudgetStatus.Critical -> "${item.percentUsed}% used!" to Icons.Outlined.CrisisAlert
        BudgetStatus.Over -> "Over limit (${item.percentUsed}%)" to Icons.Outlined.ErrorOutline
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (critical) scheme.errorContainer else scheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        categoryIcon(item.category),
                        null,
                        tint = if (critical) scheme.onErrorContainer else scheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.category, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        buildAnnotatedString {
                            append(formatRupeesTrimmed(item.spentPaise))
                            withStyle(SpanStyle(color = scheme.outline)) { append(" of ${formatRupeesTrimmed(item.limitPaise)}") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Pill(label, icon, chipBackground, chipContent)
            }
            ProgressBar(item.fraction, barColor, scheme.surfaceContainer, height = 8.dp)
        }
    }
}

@Composable
private fun RecommendationCard(recommendation: Recommendation, onReview: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var dismissed by rememberSaveable(recommendation.category) { mutableStateOf(false) }
    if (dismissed) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(scheme.surfaceContainerLow)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(MaterialTheme.shapes.medium).background(Fixed.secondaryFixed),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Lightbulb, null, tint = scheme.secondary, modifier = Modifier.size(22.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Smart Recommendation", style = MaterialTheme.typography.titleMedium)
            Text(
                buildAnnotatedString {
                    append("Your ${recommendation.category} spend is ")
                    withStyle(SpanStyle(color = scheme.error, fontWeight = FontWeight.Medium)) {
                        append("${recommendation.percentHigher}% higher")
                    }
                    append(" than last month. Consider reviewing its limit to protect your safe daily allowance.")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Review limit",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onReview),
                )
                Text(
                    "Dismiss",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.outline,
                    modifier = Modifier.clip(CircleShape).clickable { dismissed = true },
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String, icon: ImageVector, background: Color, content: Color) {
    Row(
        modifier = Modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
    }
}

@Composable
private fun ProgressBar(fraction: Float, color: Color, track: Color, height: Dp) {
    Box(
        modifier = Modifier.fillMaxWidth().height(height).clip(CircleShape).background(track).padding(if (height > 10.dp) 2.dp else 0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(color),
        )
    }
}
