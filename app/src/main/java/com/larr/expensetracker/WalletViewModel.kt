package  com.larr.expensetracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class WalletViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).movementDao()

    private fun <T> Flow<T>.asState(initial: T) =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val cash = dao.balance(Account.CASH).asState(0L)
    val momo = dao.balance(Account.MOMO).asState(0L)
    val recent = dao.getRecent().asState(emptyList())

    fun save(from: Account?, to: Account, amount: Long, fee: Long, note: String) {
        val movement = Movement(
            fromAccount = from,
            toAccount = to, amount = amount,
            fee = fee, note = note, date = LocalDate.now().toString()
        )
        viewModelScope.launch { dao.insert(movement) }
    }

    fun delete(movement: Movement) {
        viewModelScope.launch { dao.delete((movement)) }
    }
}