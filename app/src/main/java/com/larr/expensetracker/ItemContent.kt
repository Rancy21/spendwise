package com.larr.expensetracker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.larr.expensetracker.ui.components.ConfirmDeleteDialog
import com.larr.expensetracker.ui.components.EmptyState
import com.larr.expensetracker.ui.components.formatMoney
import com.larr.expensetracker.ui.theme.ExpenseTrackerTheme
import kotlinx.coroutines.launch

private val units = listOf("kg", "litre", "piece")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsContent(
    items: List<ItemWithCategories>,
    categories: List<Category>,
    onAddItem: (name: String, unit: String, price: Long, categoryIds: List<Long>) -> Unit,
    onDeleteItem: (Item) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onAddCategory: (String) -> Unit,
    onUpdate: (Item) -> Unit,
    message: ItemMessage?,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showCategoriesSheet by rememberSaveable { mutableStateOf(false) }

    var name by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf("kg") }
    var selectedCategoryIdsRaw by rememberSaveable { mutableStateOf("") }
    var newCategory by rememberSaveable { mutableStateOf("") }

    var itemToDelete by remember { mutableStateOf<Item?>(null) }
    var itemToUpdateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    val itemToUpdate = items.firstOrNull { it.item.id == itemToUpdateId }?.item

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val itemSavedMessage = stringResource(R.string.items_saved)

    val snackbarMessage = when (val current = message) {
        is ItemMessage.HasExpenses -> stringResource(R.string.items_has_expenses, current.name)
        ItemMessage.DuplicateItem -> stringResource(R.string.items_duplicate_name)
        ItemMessage.DuplicateCategory -> stringResource(R.string.categories_duplicate)
        null -> null
    }
    LaunchedEffect(message) {
        if (snackbarMessage != null && message != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onMessageShown()
        }
    }

    val selectedCategoryIds = remember(selectedCategoryIdsRaw) {
        selectedCategoryIdsRaw.split(',')
            .mapNotNull { it.toLongOrNull() }
            .toSet()
    }

    val trimmedName = name.trim()
    val nameDuplicate = trimmedName.isNotEmpty() &&
        items.any { it.item.name.equals(trimmedName, ignoreCase = true) }
    val priceValue = price.toLongOrNull()
    val priceInvalid = price.isNotBlank() && (priceValue == null || priceValue <= 0)
    val canSaveItem = trimmedName.isNotEmpty() && priceValue != null &&
        priceValue > 0 && !nameDuplicate

    val trimmedNewCategory = newCategory.trim()
    val categoryDuplicate = trimmedNewCategory.isNotEmpty() &&
        categories.any { it.name.equals(trimmedNewCategory, ignoreCase = true) }

    val filteredItems = remember(items, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            items
        } else {
            items.filter { row ->
                row.item.name.contains(q, ignoreCase = true) ||
                    row.categories.any { it.name.contains(q, ignoreCase = true) }
            }
        }
    }

    itemToDelete?.let { item ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.items_delete_title),
            message = stringResource(R.string.items_delete_message, item.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteItem(item)
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }

    categoryToDelete?.let { cat ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.categories_delete_title),
            message = stringResource(R.string.categories_delete_message, cat.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteCategory(cat)
                categoryToDelete = null
            },
            onDismiss = { categoryToDelete = null }
        )
    }

    itemToUpdate?.let { item ->
        var updatePriceField by rememberSaveable(item.id) { mutableStateOf(item.price.toString()) }
        val newPrice = updatePriceField.toLongOrNull()
        val updateInvalid = newPrice == null || newPrice <= 0
        val unchanged = newPrice == item.price
        AlertDialog(
            onDismissRequest = { itemToUpdateId = null },
            title = { Text(stringResource(R.string.items_update_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.items_update_message, item.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = updatePriceField,
                        onValueChange = { updatePriceField = it.filter(Char::isDigit) },
                        label = {
                            Text(stringResource(R.string.items_update_label, item.unit))
                        },
                        singleLine = true,
                        isError = updateInvalid && updatePriceField.isNotBlank(),
                        supportingText = {
                            if (updateInvalid && updatePriceField.isNotBlank()) {
                                Text(stringResource(R.string.items_price_invalid))
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !updateInvalid && !unchanged,
                    onClick = {
                        val value = newPrice ?: return@TextButton
                        onUpdate(item.copy(price = value))
                        itemToUpdateId = null
                    }
                ) {
                    Text(stringResource(R.string.action_update))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToUpdateId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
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
                    text = stringResource(R.string.items_add_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.items_name)) },
                    singleLine = true,
                    isError = nameDuplicate,
                    supportingText = {
                        if (nameDuplicate) {
                            Text(stringResource(R.string.items_duplicate_name))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.items_price)) },
                    singleLine = true,
                    isError = priceInvalid,
                    supportingText = {
                        if (priceInvalid) {
                            Text(stringResource(R.string.items_price_invalid))
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.items_unit),
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    units.forEach { candidate ->
                        FilterChip(
                            selected = unit == candidate,
                            onClick = { unit = candidate },
                            label = { Text(candidate) }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.items_categories),
                    style = MaterialTheme.typography.titleSmall
                )
                if (categories.isEmpty()) {
                    Text(
                        text = stringResource(R.string.items_categories_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = cat.id in selectedCategoryIds,
                                onClick = {
                                    val updated = if (cat.id in selectedCategoryIds) {
                                        selectedCategoryIds - cat.id
                                    } else {
                                        selectedCategoryIds + cat.id
                                    }
                                    selectedCategoryIdsRaw = updated.joinToString(",")
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
                Button(
                    enabled = canSaveItem,
                    onClick = {
                        val value = priceValue ?: return@Button
                        val validIds = selectedCategoryIds.filter { id ->
                            categories.any { it.id == id }
                        }
                        onAddItem(trimmedName, unit, value, validIds)
                        name = ""
                        price = ""
                        selectedCategoryIdsRaw = ""
                        showAddSheet = false
                        scope.launch { snackbarHostState.showSnackbar(itemSavedMessage) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.items_save))
                }
            }
        }
    }

    if (showCategoriesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCategoriesSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.categories_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                if (categories.isEmpty()) {
                    Text(
                        text = stringResource(R.string.categories_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    categories.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { categoryToDelete = cat }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(
                                        R.string.categories_delete_content_description,
                                        cat.name
                                    ),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCategory,
                        onValueChange = { newCategory = it },
                        label = { Text(stringResource(R.string.categories_add_label)) },
                        singleLine = true,
                        isError = categoryDuplicate,
                        supportingText = {
                            if (categoryDuplicate) {
                                Text(stringResource(R.string.categories_duplicate))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = trimmedNewCategory.isNotEmpty() && !categoryDuplicate,
                        onClick = {
                            if (trimmedNewCategory.isNotEmpty() && !categoryDuplicate) {
                                onAddCategory(trimmedNewCategory)
                                newCategory = ""
                            }
                        }
                    ) {
                        Text(stringResource(R.string.categories_add))
                    }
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
                bottom = 96.dp
            )
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.items_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showCategoriesSheet = true }) {
                        Text(stringResource(R.string.items_manage_categories))
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.items_search)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }

            if (items.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.items_empty_title),
                        message = stringResource(R.string.items_empty_message)
                    )
                }
            } else if (filteredItems.isEmpty()) {
                item(key = "no-results") {
                    EmptyState(
                        title = stringResource(R.string.items_no_results_title),
                        message = stringResource(R.string.items_no_results_message)
                    )
                }
            } else {
                items(items = filteredItems, key = { it.item.id }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { itemToUpdateId = row.item.id }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (row.categories.isNotEmpty()) {
                                Text(
                                    text = row.categories.joinToString { it.name },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.items_price_row,
                                formatMoney(row.item.price),
                                row.item.unit
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        IconButton(onClick = { itemToDelete = row.item }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.items_delete_cd),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.items_add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 80.dp)
        )
    }
}

private val previewCategories = listOf(
    Category(id = 1, name = "Dairy"),
    Category(id = 2, name = "Groceries")
)
private val previewItems = listOf(
    ItemWithCategories(
        item = Item(id = 1, name = "Milk", unit = "litre", price = 1_500),
        categories = listOf(previewCategories[0])
    ),
    ItemWithCategories(
        item = Item(id = 2, name = "Assorted vegetables from the market", unit = "kg", price = 125_000),
        categories = previewCategories
    )
)

@Preview(name = "Items light", showBackground = true)
@Composable
private fun ItemsLightPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ItemsContent(
                items = previewItems,
                categories = previewCategories,
                onAddItem = { _, _, _, _ -> },
                onDeleteItem = {},
                onDeleteCategory = {},
                onAddCategory = {},
                onUpdate = {},
                message = null,
                onMessageShown = {}
            )
        }
    }
}

@Preview(name = "Items dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ItemsDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ItemsContent(
                items = previewItems,
                categories = previewCategories,
                onAddItem = { _, _, _, _ -> },
                onDeleteItem = {},
                onDeleteCategory = {},
                onAddCategory = {},
                onUpdate = {},
                message = null,
                onMessageShown = {}
            )
        }
    }
}

@Preview(name = "Items empty", showBackground = true)
@Composable
private fun ItemsEmptyPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ItemsContent(
                items = emptyList(),
                categories = emptyList(),
                onAddItem = { _, _, _, _ -> },
                onDeleteItem = {},
                onDeleteCategory = {},
                onAddCategory = {},
                onUpdate = {},
                message = null,
                onMessageShown = {}
            )
        }
    }
}

@Preview(name = "Items large font", showBackground = true, fontScale = 1.5f)
@Composable
private fun ItemsLargeFontPreview() {
    ExpenseTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ItemsContent(
                items = previewItems,
                categories = previewCategories,
                onAddItem = { _, _, _, _ -> },
                onDeleteItem = {},
                onDeleteCategory = {},
                onAddCategory = {},
                onUpdate = {},
                message = null,
                onMessageShown = {}
            )
        }
    }
}
