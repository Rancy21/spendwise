package com.larr.expensetracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun WalletScreen(modifier: Modifier = Modifier, vm: WalletViewModel = viewModel()) {
    val cash by vm.cash.collectAsStateWithLifecycle()
    val momo by vm.momo.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()

    WalletContent(
        momo = momo, cash = cash, recent = recent,
        onSave = vm::save,
        onDelete = vm::delete,
        modifier = modifier
    )
}

@Composable
fun WalletContent(
    cash: Long,
    momo: Long,
    recent: List<Movement>,
    onSave: (from: Account?, to: Account, amount: Long, fee: Long, note: String) -> Unit,
    onDelete: (Movement) -> Unit,
    modifier: Modifier
) {
    var isTransfer by rememberSaveable { mutableStateOf(false) }
    var account by rememberSaveable { mutableStateOf(Account.CASH) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var feeText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    val other = if (account == Account.CASH) Account.MOMO else Account.CASH
    val amount = amountText.toLongOrNull()
    val numberKeys = KeyboardOptions(keyboardType = KeyboardType.Number)

    LazyColumn(modifier = modifier.padding(horizontal = 16.dp)) {
        item {
            Card(modifier.fillMaxWidth()) {
                Column(modifier.fillMaxWidth()) {
                    Text("Cash: $cash", style = MaterialTheme.typography.titleLarge)
                    Text("Mobile money: $momo", style = MaterialTheme.typography.titleLarge)
                    Text("Total: ${momo + cash}")

                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!isTransfer, { isTransfer = false }, { Text("Add money") })
                FilterChip(isTransfer, { isTransfer = true }, { Text("Transfer") })
            }
            Text(if (isTransfer) "From(goes to the other one)" else "Into")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Account.entries.forEach { a ->
                    FilterChip(account == a, { account = a }, { Text(a.label) })
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter(Char::isDigit) },
                label = { Text("Amount") },
                keyboardOptions = numberKeys,
                modifier = modifier.fillMaxWidth()
            )

            if (isTransfer) {
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter(Char::isDigit) },
                    label = { Text("Fee (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = modifier.fillMaxWidth()
            )
            Button(
                enabled = amount != null && amount > 0,
                onClick = {
                    if (amount != null && amount > 0) {
                        if (isTransfer) {
                            onSave(account, other, amount, feeText.toLongOrNull() ?: 0, note.trim())
                        } else {
                            onSave(null, account, amount, 0, note.trim())
                        }
                        amountText = ""
                        feeText = ""
                        note = ""
                    }
                }
            ) { Text("Save") }
            HorizontalDivider(modifier.padding(vertical = 12.dp))
        }
        items(items = recent, key = { it.id }) { m ->
            Row(verticalAlignment = Alignment.CenterVertically)
            {
                Column(modifier.weight(1f)) {
                    val title = m.fromAccount
                        ?.let { "${it.label} -> ${m.toAccount.label}" }
                        ?: "Into ${m.toAccount.label}"
                    Text(title)
                    Text("${m.date} ${m.note}", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("${m.amount}")
            IconButton(onClick = { onDelete(m) }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete movement",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

    }
}