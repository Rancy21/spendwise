package com.larr.expensetracker

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.larr.expensetracker.ui.components.EmptyState
import com.larr.expensetracker.ui.components.MoneyText
import com.larr.expensetracker.ui.components.SectionHeader
import com.larr.expensetracker.ui.components.formatQuantity
import com.larr.expensetracker.ui.components.formatReportRange
import com.larr.expensetracker.ui.theme.ExpenseTrackerTheme
import kotlin.math.roundToInt

@Composable
fun ReportScreen(modifier: Modifier = Modifier, vm: ReportViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    ReportContent(
        state = state,
        onPeriod = vm::setPeriod,
        onMove = vm::move,
        modifier = modifier
    )
}

@Composable
fun ReportContent(
    state: ReportState,
    onPeriod: (Period) -> Unit,
    onMove: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val loading = state.from.isBlank()
    val hasData = state.items.isNotEmpty() ||
        state.categories.isNotEmpty() ||
        state.total > 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 24.dp
        )
    ) {
        item(key = "header") {
            Text(
                text = stringResource(R.string.reports_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.period == Period.WEEK,
                    onClick = { onPeriod(Period.WEEK) },
                    label = { Text(stringResource(R.string.reports_weekly)) }
                )
                FilterChip(
                    selected = state.period == Period.MONTH,
                    onClick = { onPeriod(Period.MONTH) },
                    label = { Text(stringResource(R.string.reports_monthly)) }
                )
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onMove(-1) }) {
                    Text(stringResource(R.string.reports_previous))
                }
                TextButton(enabled = state.offset < 0, onClick = { onMove(1) }) {
                    Text(stringResource(R.string.reports_next))
                }
            }

            if (loading) {
                Row(
                    modifier = Modifier.padding(top = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(R.string.reports_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = formatReportRange(state.from, state.to, state.period),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.reports_spent),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amount = state.total,
                            style = MaterialTheme.typography.displaySmall,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.reports_fees),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            MoneyText(
                                amount = state.fees,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }

                if (!hasData) {
                    EmptyState(
                        title = stringResource(R.string.reports_empty_title),
                        message = stringResource(R.string.reports_empty_message)
                    )
                } else {
                    SectionHeader(
                        title = stringResource(R.string.reports_by_item),
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }

        if (!loading && hasData) {
            items(items = state.items) { row ->
                ReportRow(
                    label = stringResource(
                        R.string.reports_item_row,
                        row.name,
                        formatQuantity(row.quantity),
                        row.unit
                    ),
                    amount = row.total
                )
            }

            item(key = "category-header") {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    SectionHeader(title = stringResource(R.string.reports_by_category))
                    Text(
                        text = stringResource(R.string.reports_category_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    )
                }
            }

            items(items = state.categories) { cat ->
                val share = if (state.total > 0) cat.total.toFloat() / state.total else 0f
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    ReportRow(
                        label = stringResource(
                            R.string.reports_category_row,
                            cat.name,
                            (share * 100).roundToInt()
                        ),
                        amount = cat.total
                    )
                    SharedTotalProgressBar(
                        share = share,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        MoneyText(
            amount = amount,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
fun SharedTotalProgressBar(share: Float, modifier: Modifier = Modifier) {
    val animatedProgress by animateFloatAsState(
        targetValue = share.coerceIn(0f, 1f),
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "ProgressAnimation"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier.fillMaxWidth()
    )
}

private val previewState = ReportState(
    period = Period.WEEK,
    offset = 0,
    from = "2026-12-21",
    to = "2026-12-27",
    total = 13_500,
    fees = 250,
    items = listOf(
        ItemTotal(name = "Milk", unit = "litre", quantity = 3.5, total = 5_250),
        ItemTotal(name = "Bananas", unit = "kg", quantity = 1.5, total = 3_000),
        ItemTotal(name = "Bread", unit = "piece", quantity = 2.0, total = 5_250)
    ),
    categories = listOf(
        CategoryTotal(name = "Dairy", total = 5_250),
        CategoryTotal(name = "Groceries", total = 12_000)
    )
)

@Preview(name = "Reports light", showBackground = true)
@Composable
private fun ReportsLightPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ReportContent(
                state = previewState,
                onPeriod = {},
                onMove = {}
            )
        }
    }
}

@Preview(name = "Reports dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReportsDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ReportContent(
                state = previewState,
                onPeriod = {},
                onMove = {}
            )
        }
    }
}

@Preview(name = "Reports empty", showBackground = true)
@Composable
private fun ReportsEmptyPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ReportContent(
                state = ReportState(from = "2026-12-21", to = "2026-12-27"),
                onPeriod = {},
                onMove = {}
            )
        }
    }
}

@Preview(name = "Reports loading", showBackground = true)
@Composable
private fun ReportsLoadingPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ReportContent(
                state = ReportState(),
                onPeriod = {},
                onMove = {}
            )
        }
    }
}

@Preview(name = "Reports large font", showBackground = true, fontScale = 1.5f)
@Composable
private fun ReportsLargeFontPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ReportContent(
                state = previewState.copy(
                    total = 1_234_567_890,
                    fees = 25_000,
                    period = Period.MONTH,
                    from = "2026-12-01",
                    to = "2026-12-31"
                ),
                onPeriod = {},
                onMove = {}
            )
        }
    }
}
