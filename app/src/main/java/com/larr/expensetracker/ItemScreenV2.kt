package com.larr.expensetracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ItemScreenV2(modifier: Modifier = Modifier, vm: ItemsViewModel = viewModel())
{
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    ItemsContent(
        items = items,
        categories = categories,
        onAddItem = vm::addItem,
        onDeleteItem = vm::deleteItem,
        onDeleteCategory = vm::deleteCategory,
        onAddCategory=vm::addCategory,
        onUpdate = vm::updateItem,
        onMessageShown = vm::messageShown,
        message = message,
        modifier=modifier
    )
}