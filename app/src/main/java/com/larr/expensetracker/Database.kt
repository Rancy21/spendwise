package com.larr.expensetracker

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.Junction
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    "items",
    [Index(value = ["name"], unique = true)]
)
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val unit: String,
    val price: Long,
)

@Entity(
    tableName = "item_categories",
    primaryKeys = ["itemId", "categoryId"],
    foreignKeys = [
        ForeignKey(Item::class, ["id"], ["itemId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Category::class, ["id"], ["categoryId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("categoryId")]
)
data class ItemCategoryCrossRef(val itemId: Long, val categoryId: Long)

data class ItemWithCategories(
    @Embedded val item: Item,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            ItemCategoryCrossRef::class,
            parentColumn = "itemId",
            entityColumn = "categoryId"
        )
    )
    val categories: List<Category>
)

@Dao
abstract class ItemDao {
    @Transaction
    @Query("select * from items ORDER by id desc")
    abstract fun getAllWithCategories(): Flow<List<ItemWithCategories>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertItem(item: Item): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCrossRefs(refs: List<ItemCategoryCrossRef>)

    @Delete
    abstract suspend fun delete(item: Item)

    @Update
    abstract suspend fun update(item: Item)

    @Transaction
    open suspend fun insertItemWithCategories(item: Item, categoryIds: List<Long>): Boolean {
        val id = insertItem(item)
        if (id == -1L) return false
        insertCrossRefs(categoryIds.map { ItemCategoryCrossRef(id, it) })
        return true
    }

    @Query("select * from items order by name")
    abstract fun getAllItems(): Flow<List<Item>>
}

@Dao
interface CategoryDao {
    @Query("select * from categories order by name")
    fun getAll(): Flow<List<Category>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: Category): Long

    @Delete
    suspend fun delete(category: Category)
}

@Database(
    entities = [Item::class, Category::class, ItemCategoryCrossRef::class, Expense::class, Movement::class],
    version = 5, exportSchema = true,
    autoMigrations = [AutoMigration(from =4, to = 5)]
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun category(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun movementDao(): MovementDao
    abstract fun reportDao(): ReportDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expenses.db"
                ).build().also { INSTANCE = it }            }
    }
}

@Entity(
    "categories", [Index(value = ["name"], unique = true)]
)
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String
)

enum class Account(val label: String) {
    CASH("Cash"),
    MOMO("Mobile money")
}

@Entity
    (
    tableName = "expenses",
    foreignKeys = [ForeignKey(Item::class, ["id"], ["itemId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("itemId"), Index("date")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val quantity: Double,
    val unitPrice: Long, // price paid at the moment(snapshot)
    val total: Long,
    val account: Account,
    val date: String
)

data class ExpenseWithItem(
    @Embedded val expense: Expense,
    @Relation(parentColumn = "itemId", entityColumn = "id")
    val item: Item
)


@Dao
interface ExpenseDao
{
    @Insert suspend fun insert(expense: Expense): Long

    @Delete suspend fun delete(expense: Expense)

    @Transaction @Query("Select * from expenses order by date desc, id desc limit 50")
    fun getRecent():Flow<List<ExpenseWithItem>>
}


