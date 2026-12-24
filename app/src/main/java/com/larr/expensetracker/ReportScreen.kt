package com.larr.expensetracker

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@Composable
fun ReportScreen(modifier: Modifier = Modifier, vm: ReportViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    ReportContent(state, vm::setPeriod, vm::move, modifier)
}

@Composable
fun ReportContent(
    state: ReportSate,
    onPeriod: (Period) -> Unit,
    onMove: (Long) -> Unit,
    modifier: Modifier
) {
    LazyColumn(modifier.padding(horizontal = 16.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.period == Period.WEEK,
                    onClick = { onPeriod(Period.WEEK) },
                    label = { Text("Weekly") })
                FilterChip(
                    state.period == Period.MONTH,
                    onClick = { onPeriod(Period.MONTH) },
                    label = { Text("Monthly") })
            }
            Row {
                TextButton(onClick = { onMove(-1) }) { Text("‹ Previous") }
                TextButton(enabled = state.offset < 0, onClick = { onMove(1) }) { Text("Next ›") }
            }
            Text("${state.from} to ${state.to}")
            Text("Spent: ${state.total}", style = MaterialTheme.typography.headlineMedium)
            Text("Transfer fees: ${state.fees}")
            Text(
                "By item", style = MaterialTheme.typography.titleMedium,
                modifier = modifier.padding(top = 16.dp)
            )
        }

        items(items = state.items) { row ->
            val qty = BigDecimal.valueOf(row.quantity)
                .setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            ReportRow("${row.name} ($qty ${row.unit})", row.total, modifier)
        }
        item {
            Text(
                "By category",
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.padding(top = 16.dp)
            )
        }
        items(items = state.categories) { cat ->
            val share = if (state.total > 0) cat.total.toFloat() / state.total else 0f
            ReportRow("${cat.name} (${(share * 100).roundToInt()}%)", cat.total, modifier)
            SharedTotalProgressBar(share)
        }
    }
}

@Composable
private fun ReportRow(label: String, amount: Long, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    )
    {
        Text(label)
        Text("$amount")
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
        modifier.fillMaxWidth()
    )
}