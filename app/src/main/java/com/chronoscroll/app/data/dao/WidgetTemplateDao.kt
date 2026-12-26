package com.chronoscroll.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chronoscroll.app.data.entity.WidgetTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WidgetTemplateDao {

    @Query("SELECT * FROM widget_templates ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<WidgetTemplateEntity>>

    @Query("SELECT * FROM widget_templates ORDER BY createdAtEpochMillis DESC")
    suspend fun getAllOnce(): List<WidgetTemplateEntity>

    @Query("SELECT * FROM widget_templates WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WidgetTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WidgetTemplateEntity): Long

    @Query("DELETE FROM widget_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}
