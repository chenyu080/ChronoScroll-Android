package com.chronoscroll.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.chronoscroll.app.data.entity.MilestoneNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MilestoneNoteDao {

    @Query("SELECT * FROM milestone_notes WHERE timerId = :timerId ORDER BY createdAtEpochMillis DESC, id DESC")
    fun observeByTimerId(timerId: Long): Flow<List<MilestoneNoteEntity>>

    @Query("SELECT * FROM milestone_notes WHERE timerId = :timerId ORDER BY createdAtEpochMillis DESC, id DESC")
    suspend fun getByTimerIdOnce(timerId: Long): List<MilestoneNoteEntity>

    @Query("SELECT * FROM milestone_notes ORDER BY createdAtEpochMillis DESC, id DESC")
    suspend fun getAllOnce(): List<MilestoneNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MilestoneNoteEntity): Long

    @Update
    suspend fun update(entity: MilestoneNoteEntity)

    @Query("DELETE FROM milestone_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
