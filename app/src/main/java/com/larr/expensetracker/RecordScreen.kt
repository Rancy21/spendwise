package com.larr.expensetracker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.larr.expensetracker.ui.components.AccountSelector
import com.larr.expensetracker.ui.components.AccountTag
import com.larr.expensetracker.ui.components.ConfirmDeleteDialog
import com.larr.expensetracker.ui.components.EmptyState
import com.larr.expensetracker.ui.components.MoneyText
import com.larr.expensetracker.ui.components.SectionHeader
import com.larr.expensetracker.ui.components.formatDate
import com.larr.expensetracker.ui.components.formatMoney
import com.larr.expensetracker.ui.components.formatQuantity
import com.larr.expensetracker.ui.components.labelRes
import com.larr.expensetracker.ui.theme.ExpenseTrackerTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToLong

@Composable
fun RecordScreen(modifier: Modifier = Modifier, vm: RecordViewModel = viewModel()) {
    val items by vm.items.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val cash by vm.cash.collectAsStateWithLifecycle()
    val momo by vm.momo.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()

    RecordContent(
        allItems = items,
        recent = recent,
        cash = cash,
        momo = momo,
        saved = saved,
        onSave = vm::addExpense,
        onDelete = vm::deleteExpense,
        onSavedShown = vm::savedShown,
        modifier = modifier
    )
}

enum class DateChoice { TODAY, YESTERDAY, PICKED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordContent(
    allItems: List<Item>,
    recent: List<ExpenseWithItem>,
    cash: Long,
    momo: Long,
    onSave: (item: Item, quantity: Double, account: Account, date: String) -> Unit,
    onDelete: (Expense) -> Unit,
    modifier: Modifier = Modifier,
    saved: Boolean = false,
    onSavedShown: () -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var quantityText by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf(Account.CASH) }
    var dateChoice by rememberSaveable { mutableStateOf(DateChoice.TODAY) }
    var pickedDate by rememberSaveable { mutableStateOf<String?>(null) }
    var pickADate by remember { mutableStateOf(false) }
    var expenseToDelete by remember { mutableStateOf<ExpenseWithItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.record_saved)
    LaunchedEffect(saved) {
        if (saved) {
            onSavedShown()
            scope.launch { snackbarHostState.showSnackbar(savedMessage) }
        }
    }

    val selected = allItems.find { it.id == selectedItemId }
    val quantity = quantityText.replace(',', '.').toDoubleOrNull()
    val total = if (selected != null && quantity != null && quantity > 0) {
        (selected.price * quantity).roundToLong()
    } else {
        null
    }
    val matches = remember(allItems, query) {
        val trimmed = query.trim()
        allItems
            .filter { it.name.contains(trimmed, ignoreCase = true) }
            .take(6)
    }

    if (pickADate) {
        val today = LocalDate.now()
        val todayUtc = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = pickedDate?.let {
                LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            },
            selectableDates = remember(todayUtc, today.year) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                        utcTimeMillis <= todayUtc

                    override fun isSelectableYear(year: Int): Boolean = year <= today.year
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { pickADate = false },
            confirmButton = {
                TextButton(
                    enabled = datePickerState.selectedDateMillis != null,
                    onClick = {
                        val millis = datePickerState.selectedDateMillis ?: return@TextButton
                        pickedDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toString()
                        dateChoice = DateChoice.PICKED
                        pickADate = false
                    }
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickADate = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    expenseToDelete?.let { row ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.record_delete_title),
            message = stringResource(
                R.string.record_delete_message,
                row.item.name,
                formatQuantity(row.expense.quantity),
                row.item.unit,
                stringResource(row.expense.account.labelRes),
                formatDate(row.expense.date),
                formatMoney(row.expense.total)
            ),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDelete(row.expense)
                expenseToDelete = null
            },
            onDismiss = { expenseToDelete = null }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 24.dp
            )
        ) {
            item(key = "form") {
                Text(
                    text = stringResource(R.string.record_title),
                    style = MaterialTheme.typography.headlineSmall
                )

                if (allItems.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.record_no_items_title),
                        message = stringResource(R.string.record_no_items_message)
                    )
                } else if (selected == null) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.record_search)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    if (matches.isEmpty()) {
                        Text(
                            text = stringResource(R.string.record_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            matches.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            selectedItemId = item.id
                                            query = ""
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.record_price_per_unit,
                                                formatMoney(item.price),
                                                item.unit
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.record_price_per_unit,
                                        formatMoney(selected.price),
                                        selected.unit
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                selectedItemId = null
                                query = ""
                            }) {
                                Text(stringResource(R.string.record_change_item))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { text ->
                            quantityText = text.filter { c -> c.isDigit() || c == '.' || c == ',' }
                        },
                        label = {
                            Text(stringResource(R.string.record_quantity_label, selected.unit))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )

                    Text(
                        text = stringResource(R.string.record_date),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        FilterChip(
                            selected = dateChoice == DateChoice.TODAY,
                            onClick = { dateChoice = DateChoice.TODAY },
                            label = { Text(stringResource(R.string.record_today)) }
                        )
                        FilterChip(
                            selected = dateChoice == DateChoice.YESTERDAY,
                            onClick = { dateChoice = DateChoice.YESTERDAY },
                            label = { Text(stringResource(R.string.record_yesterday)) }
                        )
                        FilterChip(
                            selected = dateChoice == DateChoice.PICKED,
                            onClick = { pickADate = true },
                            label = {
                                val label = pickedDate?.let { formatDate(it) }
                                    ?: stringResource(R.string.record_pick_date)
                                Text(label)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null
                                )
                            }
                        )
                    }

                    Text(
                        text = stringResource(R.string.record_account),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    AccountSelector(
                        selected = account,
                        onSelect = { account = it },
                        balances = mapOf(Account.CASH to cash, Account.MOMO to momo),
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    val available = if (account == Account.CASH) cash else momo
                    if (total != null && total > available) {
                        Text(
                            text = stringResource(
                                R.string.record_balance_warning,
                                stringResource(account.labelRes),
                                formatMoney(available)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.record_total),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (total != null) {
                                MoneyText(
                                    amount = total,
                                    style = MaterialTheme.typography.headlineSmall,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Start
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.record_total_empty),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                        }
                        Button(
                            enabled = total != null,
                            onClick = {
                                val item = selected ?: return@Button
                                val qty = quantity ?: return@Button
                                val today = LocalDate.now()
                                val dateIso = when (dateChoice) {
                                    DateChoice.TODAY -> today.toString()
                                    DateChoice.YESTERDAY -> today.minusDays(1).toString()
                                    DateChoice.PICKED -> pickedDate ?: today.toString()
                                }
                                onSave(item, qty, account, dateIso)
                                quantityText = ""
                                selectedItemId = null
                                query = ""
                                dateChoice = DateChoice.TODAY
                                pickedDate = null
                            }
                        ) {
                            Text(stringResource(R.string.record_save))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                SectionHeader(title = stringResource(R.string.record_recent))
            }

            if (recent.isEmpty()) {
                item(key = "empty-recent") {
                    EmptyState(
                        title = stringResource(R.string.record_empty_title),
                        message = stringResource(R.string.record_empty_message)
                    )
                }
            } else {
                items(items = recent, key = { it.expense.id }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AccountTag(row.expense.account)
                                Text(
                                    text = "· " + stringResource(
                                        R.string.record_row_details,
                                        formatQuantity(row.expense.quantity),
                                        row.item.unit,
                                        formatDate(row.expense.date)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        MoneyText(
                            amount = row.expense.total,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        IconButton(onClick = { expenseToDelete = row }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.record_delete_cd),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(16.dp)
        )
    }
}

private val previewItem = Item(id = 1, name = "Milk", unit = "litre", price = 1500)
private val previewExpense = Expense(
    id = 1,
    itemId = 1,
    quantity = 1.5,
    unitPrice = 1500,
    total = 2250,
    account = Account.CASH,
    date = "2026-12-24"
)
private val previewRecent = listOf(ExpenseWithItem(previewExpense, previewItem))

@Preview(name = "Record light", showBackground = true)
@Composable
private fun RecordLightPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            RecordContent(
                allItems = listOf(previewItem),
                recent = previewRecent,
                cash = 45_000,
                momo = 12_000,
                onSave = { _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}

@Preview(name = "Record dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RecordDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            RecordContent(
                allItems = listOf(previewItem),
                recent = previewRecent,
                cash = 45_000,
                momo = 12_000,
                onSave = { _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}

@Preview(name = "Record empty", showBackground = true)
@Composable
private fun RecordEmptyPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            RecordContent(
                allItems = emptyList(),
                recent = emptyList(),
                cash = 0,
                momo = 0,
                onSave = { _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}

@Preview(name = "Record large font", showBackground = true, fontScale = 1.5f)
@Composable
private fun RecordLargeFontPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            RecordContent(
                allItems = listOf(
                    previewItem,
                    Item(id = 2, name = "Assorted vegetables from the market", unit = "kg", price = 125_000)
                ),
                recent = previewRecent,
                cash = 12_345_678,
                momo = -500,
                onSave = { _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}
