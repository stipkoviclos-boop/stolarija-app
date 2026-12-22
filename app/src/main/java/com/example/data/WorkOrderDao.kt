package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkOrderDao {
    @Transaction
    @Query("SELECT * FROM work_orders ORDER BY updatedAtMillis DESC, id DESC")
    fun observeAllOrdersWithPositions(): Flow<List<WorkOrderWithPositions>>

    @Transaction
    @Query("SELECT * FROM work_orders WHERE id = :orderId")
    fun observeOrderWithPositions(orderId: Long): Flow<WorkOrderWithPositions?>

    @Query("SELECT orderNumber FROM work_orders")
    suspend fun getAllOrderNumbers(): List<String>

    @Query("SELECT COUNT(*) FROM work_orders")
    suspend fun getOrderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: WorkOrderEntity): Long

    @Update
    suspend fun updateOrder(order: WorkOrderEntity)

    @Query("DELETE FROM work_orders WHERE id = :orderId")
    suspend fun deleteOrderById(orderId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosition(position: JoineryPositionEntity): Long

    @Update
    suspend fun updatePosition(position: JoineryPositionEntity)

    @Query("DELETE FROM joinery_positions WHERE id = :positionId")
    suspend fun deletePositionById(positionId: Long)

    @Query("UPDATE work_orders SET updatedAtMillis = :timestamp WHERE id = :orderId")
    suspend fun touchOrder(orderId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT photoPath FROM joinery_positions WHERE workOrderId = :orderId AND photoPath IS NOT NULL")
    suspend fun getPhotoPathsForOrder(orderId: Long): List<String>
}
