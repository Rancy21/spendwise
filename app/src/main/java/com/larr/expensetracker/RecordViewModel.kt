package com.larr.expensetracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class RecordViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)

    val items: StateFlow<List<Item>> = db.itemDao().getAllItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recent: StateFlow<List<ExpenseWithItem>> = db.expenseDao().getRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cash: StateFlow<Long> = db.movementDao().balance(Account.CASH)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val momo: StateFlow<Long> = db.movementDao().balance(Account.MOMO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved

    fun addExpense(item: Item, quantity: Double, account: Account, date: String) {
        val expense = Expense(
            itemId = item.id,
            quantity = quantity,
            unitPrice = item.price,
            total = (item.price * quantity).roundToLong(),
            account = account,
            date = date
        )
        viewModelScope.launch {
            db.expenseDao().insert(expense)
            _saved.value = true
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch { db.expenseDao().delete(expense) }
    }

    fun savedShown() {
        _saved.value = false
    }
}
