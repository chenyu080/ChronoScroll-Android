package com.chronoscroll.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.chronoscroll.app.data.dao.CategoryDao
import com.chronoscroll.app.data.dao.MilestoneDao
import com.chronoscroll.app.data.dao.MilestoneNoteDao
import com.chronoscroll.app.data.dao.TimerEventDao
import com.chronoscroll.app.data.dao.WidgetConfigDao
import com.chronoscroll.app.data.dao.WidgetTemplateDao
import com.chronoscroll.app.data.entity.CategoryEntity
import com.chronoscroll.app.data.entity.MilestoneEntity
import com.chronoscroll.app.data.entity.MilestoneNoteEntity
import com.chronoscroll.app.data.entity.TimerEventEntity
import com.chronoscroll.app.data.entity.WidgetConfigEntity
import com.chronoscroll.app.data.entity.WidgetTemplateEntity

@Database(
    entities = [
        TimerEventEntity::class,
        MilestoneEntity::class,
        MilestoneNoteEntity::class,
        CategoryEntity::class,
        WidgetConfigEntity::class,
        WidgetTemplateEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class ChronoScrollDatabase : RoomDatabase() {
    abstract fun timerEventDao(): TimerEventDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun milestoneNoteDao(): MilestoneNoteDao
    abstract fun categoryDao(): CategoryDao
    abstract fun widgetConfigDao(): WidgetConfigDao
    abstract fun widgetTemplateDao(): WidgetTemplateDao

    companion object {
        const val DATABASE_NAME = "chronoscroll.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE widget_templates ADD COLUMN bgPhotoPath TEXT")
            }
        }
    }
}
