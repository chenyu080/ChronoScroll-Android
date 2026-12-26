package com.chronoscroll.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.chronoscroll.app.data.entity.MilestoneEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MilestoneDao {

    @Query("SELECT * FROM milestones WHERE timerId = :timerId ORDER BY targetDateIso ASC, sortOrder ASC, id ASC")
    fun observeByTimerId(timerId: Long): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE timerId = :timerId ORDER BY targetDateIso ASC, sortOrder ASC, id ASC")
    suspend fun getByTimerIdOnce(timerId: Long): List<MilestoneEntity>

    @Query("SELECT * FROM milestones ORDER BY targetDateIso ASC, sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MilestoneEntity): Long

    @Update
    suspend fun update(entity: MilestoneEntity)

    @Query("UPDATE milestones SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun toggleCompleted(id: Long, isCompleted: Boolean)

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteById(id: Long)
}
