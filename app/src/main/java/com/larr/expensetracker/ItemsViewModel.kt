package com.larr.expensetracker

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ItemsViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val itemDao = db.itemDao()
    private val categoryDao = db.category()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message


    val items: StateFlow<List<ItemWithCategories>> = itemDao.getAllWithCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<Category>> = categoryDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addItem(name: String, unit: String, price: Long, categoryIds: List<Long>) {
        viewModelScope.launch {
            itemDao.insertItemWithCategories(
                Item(name = name, unit = unit, price = price), categoryIds
            )
        }
    }

    fun deleteItem(item: Item) {
        viewModelScope.launch {
            try {
                itemDao.delete(item)
            } catch (e: SQLiteConstraintException) {
                _message.value = "\"${item.name}\" has recorded expenses, so it can't be deleted."
            }
        }

    }

    fun updateItem(item: Item) {
        viewModelScope.launch {
            itemDao.update(item)
        }
    }

    fun addCategory(name: String) {
        viewModelScope.launch {
            categoryDao.insert(
                Category(name = name)
            )
        }
    }

    fun deleteCategory(cat: Category) {
        viewModelScope.launch {
            categoryDao.delete(cat)
        }
    }

    fun messageShown() {
        _message.value = null
    }
}