package com.larr.expensetracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.larr.expensetracker.ui.components.labelRes
import com.larr.expensetracker.ui.theme.ExpenseTrackerTheme
import com.larr.expensetracker.ui.theme.colors
import kotlinx.coroutines.launch

@Composable
fun WalletScreen(modifier: Modifier = Modifier, vm: WalletViewModel = viewModel()) {
    val cash by vm.cash.collectAsStateWithLifecycle()
    val momo by vm.momo.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()

    WalletContent(
        momo = momo,
        cash = cash,
        recent = recent,
        onSave = vm::save,
        onDelete = vm::delete,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletContent(
    cash: Long,
    momo: Long,
    recent: List<Movement>,
    onSave: (from: Account?, to: Account, amount: Long, fee: Long, note: String) -> Unit,
    onDelete: (Movement) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var isTransfer by rememberSaveable { mutableStateOf(false) }
    var account by rememberSaveable { mutableStateOf(Account.CASH) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var feeText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var movementToDelete by remember { mutableStateOf<Movement?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val moneyAddedMessage = stringResource(R.string.home_money_added)
    val transferSavedMessage = stringResource(R.string.home_transfer_saved)

    val other = if (account == Account.CASH) Account.MOMO else Account.CASH
    val amount = amountText.toLongOrNull()
    val fee = if (isTransfer) feeText.toLongOrNull() ?: 0L else 0L
    val sourceBalance = if (account == Account.CASH) cash else momo
    val numberKeys = KeyboardOptions(keyboardType = KeyboardType.Number)

    fun openSheet(transfer: Boolean) {
        isTransfer = transfer
        amountText = ""
        feeText = ""
        note = ""
        showSheet = true
    }

    movementToDelete?.let { movement ->
        val from = movement.fromAccount
        val message = when {
            from == null -> stringResource(
                R.string.home_delete_add_message,
                formatMoney(movement.amount),
                stringResource(movement.toAccount.labelRes),
                formatDate(movement.date)
            )
            movement.fee > 0 -> stringResource(
                R.string.home_delete_transfer_message_fee,
                formatMoney(movement.amount),
                stringResource(from.labelRes),
                stringResource(movement.toAccount.labelRes),
                formatDate(movement.date),
                formatMoney(movement.fee)
            )
            else -> stringResource(
                R.string.home_delete_transfer_message,
                formatMoney(movement.amount),
                stringResource(from.labelRes),
                stringResource(movement.toAccount.labelRes),
                formatDate(movement.date)
            )
        }
        ConfirmDeleteDialog(
            title = stringResource(R.string.home_delete_movement_title),
            message = message,
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDelete(movement)
                movementToDelete = null
            },
            onDismiss = { movementToDelete = null }
        )
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(
                        if (isTransfer) R.string.home_transfer else R.string.home_add_money
                    ),
                    style = MaterialTheme.typography.headlineSmall
                )
                if (isTransfer) {
                    Text(
                        text = stringResource(
                            R.string.home_from_to,
                            stringResource(account.labelRes),
                            stringResource(other.labelRes)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.home_from_label),
                        style = MaterialTheme.typography.titleSmall
                    )
                    AccountSelector(
                        selected = account,
                        onSelect = { account = it },
                        balances = mapOf(Account.CASH to cash, Account.MOMO to momo)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.home_into, stringResource(account.labelRes)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AccountSelector(
                        selected = account,
                        onSelect = { account = it },
                        balances = mapOf(Account.CASH to cash, Account.MOMO to momo)
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.home_amount)) },
                    singleLine = true,
                    keyboardOptions = numberKeys,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isTransfer) {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.home_fee_optional)) },
                        singleLine = true,
                        keyboardOptions = numberKeys,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (amount != null && amount + fee > sourceBalance) {
                        Text(
                            text = stringResource(
                                R.string.home_balance_warning,
                                stringResource(account.labelRes),
                                formatMoney(sourceBalance)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.home_note_optional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    enabled = amount != null && amount > 0,
                    onClick = {
                        val value = amount ?: return@Button
                        if (isTransfer) {
                            onSave(account, other, value, fee, note.trim())
                        } else {
                            onSave(null, account, value, 0, note.trim())
                        }
                        val message = if (isTransfer) transferSavedMessage else moneyAddedMessage
                        amountText = ""
                        feeText = ""
                        note = ""
                        showSheet = false
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(
                            if (isTransfer) R.string.home_transfer else R.string.home_add_money
                        )
                    )
                }
            }
        }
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
            item(key = "summary") {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BalanceCard(
                        account = Account.CASH,
                        balance = cash,
                        modifier = Modifier.weight(1f)
                    )
                    BalanceCard(
                        account = Account.MOMO,
                        balance = momo,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_total),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        MoneyText(
                            amount = cash + momo,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (cash + momo < 0) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openSheet(false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.home_add_money))
                    }
                    FilledTonalButton(
                        onClick = { openSheet(true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.home_transfer))
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
                SectionHeader(title = stringResource(R.string.home_recent))
            }

            if (recent.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.home_empty_title),
                        message = stringResource(R.string.home_empty_message)
                    )
                }
            } else {
                items(items = recent, key = { it.id }) { movement ->
                    val from = movement.fromAccount
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (from == null) {
                                val colors = movement.toAccount.colors()
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(colors.accent, CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.home_added_to,
                                            stringResource(movement.toAccount.labelRes)
                                        ),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AccountTag(from)
                                    Text("→", style = MaterialTheme.typography.labelMedium)
                                    AccountTag(movement.toAccount)
                                }
                            }
                            val details = buildList {
                                add(formatDate(movement.date))
                                if (movement.fee > 0) {
                                    add(
                                        stringResource(
                                            R.string.home_movement_fee,
                                            formatMoney(movement.fee)
                                        )
                                    )
                                }
                                if (movement.note.isNotBlank()) add(movement.note)
                            }.joinToString(" · ")
                            Text(
                                text = details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val signedAmount = if (from == null) {
                            stringResource(
                                R.string.home_signed_in_amount,
                                formatMoney(movement.amount)
                            )
                        } else {
                            stringResource(
                                R.string.home_signed_out_amount,
                                formatMoney(movement.amount + movement.fee)
                            )
                        }
                        val amountColor = if (from == null) {
                            movement.toAccount.colors().accent
                        } else {
                            from.colors().accent
                        }
                        Text(
                            text = signedAmount,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = amountColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        IconButton(onClick = { movementToDelete = movement }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.home_delete_movement_cd),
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

@Composable
private fun BalanceCard(
    account: Account,
    balance: Long,
    modifier: Modifier = Modifier
) {
    val colors = account.colors()
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.container,
            contentColor = colors.onContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(colors.accent, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(account.labelRes),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = formatMoney(balance),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum"
                )
            )
            if (balance < 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_negative_balance_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private val previewRecentMovements = listOf(
    Movement(
        id = 1,
        fromAccount = null,
        toAccount = Account.CASH,
        amount = 50_000,
        fee = 0,
        note = "Salary",
        date = "2026-12-24"
    ),
    Movement(
        id = 2,
        fromAccount = Account.CASH,
        toAccount = Account.MOMO,
        amount = 10_000,
        fee = 500,
        note = "",
        date = "2026-12-23"
    )
)

@Preview(name = "Home light", showBackground = true)
@Composable
private fun HomeLightPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WalletContent(
                cash = 39_500,
                momo = 10_000,
                recent = previewRecentMovements,
                onSave = { _, _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}

@Preview(name = "Home dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WalletContent(
                cash = 39_500,
                momo = 10_000,
                recent = previewRecentMovements,
                onSave = { _, _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}

@Preview(name = "Home negative and empty", showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WalletContent(
                cash = -2_500,
                momo = 0,
                recent = emptyList(),
                onSave = { _, _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}

@Preview(name = "Home large font", showBackground = true, fontScale = 1.5f)
@Composable
private fun HomeLargeFontPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WalletContent(
                cash = 12_345_678,
                momo = 987_654,
                recent = previewRecentMovements,
                onSave = { _, _, _, _, _ -> },
                onDelete = {}
            )
        }
    }
}
