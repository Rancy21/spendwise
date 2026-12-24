package com.larr.expensetracker

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ItemTotal(val name: String, val unit: String, val quantity: Double, val total: Long)
data class CategoryTotal(val name: String, val total: Long)

@Dao
interface ReportDao {
    @Query("select coalesce(sum(total),0) from expenses where date between :from and :to")
    fun total(from: String, to: String): Flow<Long>

    @Query("select coalesce(sum(fee), 0) from movements where date between :from and :to")
    fun fees(from: String, to: String): Flow<Long>

    @Query(
        """
        select i.name as name, i.unit as unit,
            sum(e.quantity) as quantity, sum(e.total) as total
        from expenses e join items i on i.id = e.itemId
        where e.date between :from and :to
        group by i.id order by total desc
    """
    )
    fun byItem(from: String, to: String): Flow<List<ItemTotal>>

    @Query(
        """
        select coalesce(c.name, 'Uncategorized') as name, sum(e.total) as total
        from expenses e
        left join item_categories ic on ic.itemId = e.itemId
        left join categories c on c.id = ic.categoryId
        where e.date between :from and :to
        group by c.id order by total desc
    """
    )
    fun byCategory(from: String, to: String): Flow<List<CategoryTotal>>
}