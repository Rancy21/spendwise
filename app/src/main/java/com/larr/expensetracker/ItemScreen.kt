package com.larr.expensetracker

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch


@Composable
fun ItemScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val categoryDao = remember { db.category() }
    val itemDao = remember { db.itemDao() }
    val itemList by remember { itemDao.getAllWithCategories() }.collectAsState(initial = emptyList())
    val categories by remember { categoryDao.getAll() }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var selectedCategoryIds by remember { mutableStateOf(setOf<Long>()) }
    var newCategory by remember { mutableStateOf("") }

    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }

    var isNameFieldFocused by remember { mutableStateOf(false) }
    var wasNameFieldFocused by remember { mutableStateOf(false) }

    var itemToDelete by remember { mutableStateOf<Item?>(null) }
    var itemToUpdate by remember { mutableStateOf<Item?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    fun itemExist(name: String, itemList: List<ItemWithCategories>): Boolean {
        return itemList.any { it.item.name.equals(name.trim(), ignoreCase = true) }
    }

    val itemError: String? = if (wasNameFieldFocused && !isNameFieldFocused) {
        when {
            name.isBlank() -> "Item Name is required"
            itemExist(name, itemList) -> "An item with this name already exist"
            else -> null
        }
    } else null

    itemToUpdate?.let { item ->
        Dialog(onDismissRequest = { itemToUpdate = null }
        ) {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = modifier.padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    var updatePriceField by remember { mutableStateOf(item.price.toString()) }
                    Text(
                        text = "Update ${item.name} Price",
                        fontWeight = FontWeight.Bold,
                        fontSize = 4.em
                    )
                    OutlinedTextField(
                        value = updatePriceField,
                        onValueChange = { updatePriceField = it.filter(Char::isDigit) },
                        label = { Text("Price per unit (${item.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    )
                    {
                        Button(onClick = {
                            val newPrice = updatePriceField.toLongOrNull()
                            if (newPrice != null && newPrice != item.price) {
                                val updatedItem = item.copy(price = newPrice)
                                scope.launch { itemDao.update(updatedItem) }
                                itemToUpdate = null
                            }
                        }) {
                            Text("Update")
                        }
                        Button(onClick = { itemToUpdate = null })
                        {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete item") },
            text = { Text("Remove item \"${item.name}\" From database?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { itemDao.delete(item) }
                    itemToDelete = null
                })
                { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { Text("Cancel") }
            }
        )
    }
    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete Category") },
            text = { Text("Delete Category \"${cat.name}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { categoryDao.delete(cat) }
                    categoryToDelete = null
                })
                {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") }
            }
        )

    }



    Column(modifier = modifier.padding(16.dp)) {
        Text("Add item", style = MaterialTheme.typography.titleLarge)


        OutlinedTextField(
            value = name, onValueChange = { text ->
                name = text
            },

            label = { Text("Name") },
            isError = itemError != null,
            supportingText = {
                itemError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (state.isFocused) {
                        isNameFieldFocused = true
                        wasNameFieldFocused = true
                    } else {
                        isNameFieldFocused = false
                    }
                }
        )

        OutlinedTextField(
            value = price,
            onValueChange = { price = it.filter(Char::isDigit) },
            label = { Text("Price per unit") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("kg", "litre", "piece").forEach { u ->
                FilterChip(
                    selected = unit == u, onClick = { unit = u },
                    label = { Text(u) }
                )
            }
        }

        Text("Categories", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp))
        {
            categories.forEach { cat ->
                Row() {
                    FilterChip(
                        selected = cat.id in selectedCategoryIds,
                        onClick = {
                            selectedCategoryIds =
                                if (cat.id in selectedCategoryIds) selectedCategoryIds - cat.id
                                else selectedCategoryIds + cat.id
                        },
                        label = {
                            Text(cat.name)
                            IconButton(
                                onClick = { categoryToDelete = cat }
                            )
                            {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Delete cat",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically)
        {
            OutlinedTextField(
                value = newCategory,
                onValueChange = { newCategory = it },
                label = { Text("New Category") },
                modifier = modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    val n = newCategory.trim()
                    if (n.isNotBlank()) {
                        val cat = Category(name = n)
                        scope.launch { categoryDao.insert(cat) }
                        newCategory = ""
                    }
                }
            )
            {
                Text("Add")
            }
        }

        Button(
            onClick = {
                val p = price.toLongOrNull()
                val cleanName = name.trim()
                if (cleanName.isNotBlank() && p != null && p > 0 && !itemExist(
                        cleanName,
                        itemList
                    )
                ) {
                    val newItem = Item(name = name.trim(), unit = unit, price = p)
                    val ids = selectedCategoryIds.toList()
                    scope.launch { itemDao.insertItemWithCategories(newItem, ids) }
                    name = ""
                    price = ""
                    selectedCategoryIds = emptySet()
                    wasNameFieldFocused = false
                }
            }
        ) {
            Text("Save item")
        }


        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        LazyColumn {
            items(items = itemList, key = { it.item.id })
            { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable(enabled = true) { itemToUpdate = row.item },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column(modifier = modifier.weight(1f))
                    {
                        Text(row.item.name)
                        if (row.categories.isNotEmpty()) {
                            Text(
                                row.categories.joinToString { it.name },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${row.item.price} / ${row.item.unit}")
                        IconButton(
                            onClick = { itemToDelete = row.item }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

            }
        }
    }
}