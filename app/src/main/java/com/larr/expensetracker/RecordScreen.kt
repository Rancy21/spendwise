package com.larr.expensetracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

@Composable
fun RecordScreen(modifier: Modifier = Modifier, vm: RecordViewModel = viewModel()) {
    val items by vm.items.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val cash by vm.cash.collectAsStateWithLifecycle()
    val momo by vm.momo.collectAsStateWithLifecycle()


    RecordContent(
        allItems = items,
        recent = recent,
        onSave = vm::addExpense,
        onDelete = vm::deleteExpense,
        cash = cash,
        momo = momo,
        modifier = modifier
    )
}

enum class Date(val label: String) {
    TODAY(LocalDate.now().toString()),
    YESTERDAY(LocalDate.now().minusDays(1).toString())
}

private fun Double.clean(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

@Composable
fun RecordContent(
    allItems: List<Item>,
    recent: List<ExpenseWithItem>,
    onSave: (item: Item, quantity: Double, account: Account, date: String) -> Unit,
    onDelete: (Expense) -> Unit,
    momo: Long,
    cash: Long,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var quantityText by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf(Account.CASH) }
    var date by rememberSaveable { mutableStateOf(Date.TODAY.label) }

    val selected = allItems.find { it.id == selectedItemId }
    val quantity = quantityText.replace(",", ".").toDoubleOrNull()
    val total = if (selected != null && quantity != null) {
        (selected.price * quantity).roundToLong()
    } else null
    val matches = allItems.filter { it.name.contains(query.trim(), ignoreCase = true) }
    var expenseToDelete by remember { mutableStateOf<ExpenseWithItem?>(null) }
    var pickADate by remember { mutableStateOf(false) }
    var dateIsPicked by remember { mutableStateOf(false) }


    expenseToDelete?.let { exp ->
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text("Delete Expense") },
            text = { Text("Delete expense\"${exp.item.name}: ${exp.expense.quantity.clean()} ${exp.item.unit} - " + "${exp.expense.account.label} - ${exp.expense.date}\" ?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(exp.expense)
                    expenseToDelete = null
                })
                { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (pickADate) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { pickADate = false },
            confirmButton = {
                TextButton(onClick = {
                    val formattedDate = formatSelectedDate(datePickerState.selectedDateMillis)
                    date = formattedDate
                    dateIsPicked = true
                    pickADate = false
                })
                { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pickADate = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }


    LazyColumn(modifier = modifier.padding(horizontal = 16.dp)) {
        item {
            Text("Record expense", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search item") },
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                matches.forEach { match ->
                    FilterChip(
                        selected = match.id == selectedItemId,
                        onClick = { selectedItemId = match.id },
                        label = { Text(match.name) }
                    )
                }
            }

            if (selected != null) {
                Text(
                    "${selected.name}: ${selected.price} / ${selected.unit}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { text ->
                        quantityText = text.filter { c -> c.isDigit() || c == '.' || c == ',' }
                    },
                    label = { Text("Quantity (${selected.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    if (total != null) "Total: $total" else "Total: -",
                    style = MaterialTheme.typography.titleMedium
                )

                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    )
                    {
                        Text("Date:", style = MaterialTheme.typography.titleMedium)
                        Date.entries.forEach { dt ->
                            FilterChip(
                                selected = date == dt.label,
                                onClick = {
                                    date = dt.label
                                    dateIsPicked = false
                                },
                                label = { Text(if (dt.label == Date.TODAY.label) "Today" else "Yesterday") }
                            )
                        }
                        if (dateIsPicked) {
                            FilterChip(
                                selected = true,
                                onClick = { pickADate = true },
                                label = { Text(date) }
                            )
                        } else {
                            IconButton(onClick = { pickADate = true })
                            {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Pick a Date"
                                )
                            }

                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Account.entries.forEach { a ->
                        FilterChip(
                            selected = account == a,
                            onClick = { account = a },
                            label = { Text(a.label) }
                        )
                    }
                    val available = if (account == Account.CASH) cash else momo
                    if (total != null && total > available) {
                        Text(
                            "This more than your ${account.label} balance",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Button(
                    enabled = quantity != null && quantity > 0,
                    onClick = {
                        if (quantity != null && quantity > 0) {
                            onSave(selected, quantity, account, date)
                            quantityText = ""
                            selectedItemId = null
                            query = ""
                        }
                    }
                ) { Text("Save expense") }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text("Recent", style = MaterialTheme.typography.titleMedium)
        }

        items(items = recent, key = { it.expense.id }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = modifier.weight(1f))
                {
                    Text(row.item.name)
                    Text(
                        "${row.expense.quantity.clean()} ${row.item.unit} - " + "${row.expense.account.label} - ${row.expense.date}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = { expenseToDelete = row })
                {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete expense",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

        }
    }
}

fun formatSelectedDate(selectedDateMillis: Long?): String {
    if (selectedDateMillis == null) return ""

    // 1. Convert UTC milliseconds to a LocalDate
    val localDate: LocalDate = Instant.ofEpochMilli(selectedDateMillis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()

    // 2. Format into a String (default ISO format is "YYYY-MM-DD", e.g., "2026-12-22")
    return localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
}