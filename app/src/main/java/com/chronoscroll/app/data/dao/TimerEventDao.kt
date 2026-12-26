package com.chronoscroll.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.chronoscroll.app.data.entity.TimerEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerEventDao {

    @Query("SELECT * FROM timer_events WHERE isArchived = 0 ORDER BY manualOrder ASC, createdAtEpochMillis ASC")
    fun observeActiveTimers(): Flow<List<TimerEventEntity>>

    @Query("SELECT * FROM timer_events WHERE isArchived = 1 ORDER BY archivedAtEpochMillis DESC, updatedAtEpochMillis DESC")
    fun observeArchivedTimers(): Flow<List<TimerEventEntity>>

    @Query("SELECT * FROM timer_events WHERE id = :id LIMIT 1")
    fun observeTimerById(id: Long): Flow<TimerEventEntity?>

    @Query("SELECT * FROM timer_events ORDER BY manualOrder ASC, createdAtEpochMillis ASC")
    suspend fun getAllTimersOnce(): List<TimerEventEntity>

    @Query("SELECT * FROM timer_events WHERE isArchived = 0 ORDER BY manualOrder ASC, createdAtEpochMillis ASC")
    suspend fun getActiveTimersOnce(): List<TimerEventEntity>

    @Query("SELECT * FROM timer_events WHERE id = :id LIMIT 1")
    suspend fun getTimerByIdOnce(id: Long): TimerEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TimerEventEntity): Long

    @Update
    suspend fun update(entity: TimerEventEntity)

    @Query("DELETE FROM timer_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM timer_events")
    suspend fun deleteAll()

    @Query("UPDATE timer_events SET isPinned = :isPinned, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updatePinStatus(id: Long, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE timer_events SET isArchived = :isArchived, archivedAtEpochMillis = :archivedAt, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateArchiveStatus(
        id: Long,
        isArchived: Boolean,
        archivedAt: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE timer_events SET preferredUnit = :unit, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updatePreferredUnit(id: Long, unit: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE timer_events SET manualOrder = :order, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateManualOrder(id: Long, order: Int, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun updateManualOrders(orders: List<Pair<Long, Int>>) {
        val now = System.currentTimeMillis()
        orders.forEach { (id, order) ->
            updateManualOrder(id, order, now)
        }
    }
}
