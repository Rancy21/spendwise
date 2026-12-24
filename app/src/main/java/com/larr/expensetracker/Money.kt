package com.larr.expensetracker

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "movements")
data class Movement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAccount: Account?,
    val toAccount: Account,
    val amount: Long,
    val fee: Long = 0,
    val note: String = "",
    val date: String
)

@Dao
interface MovementDao {
    @Insert
    suspend fun insert(movement: Movement)

    @Delete
    suspend fun delete(movement: Movement)

    @Query("select * from movements order by date desc, id desc limit 30")
    fun getRecent(): Flow<List<Movement>>

    @Query(
        """
        select
            (select coalesce(sum(amount), 0) from movements where toAccount = :account)
        -   (select coalesce(sum(amount + fee), 0) from movements where fromAccount = :account)
        -   (select coalesce(sum(total), 0) from expenses where account = :account)
    """
    )
    fun balance(account: Account): Flow<Long>
}