package com.chronoscroll.app.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.chronoscroll.app.data.dao.CategoryDao
import com.chronoscroll.app.data.entity.CategoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object DatabaseSeedCallback {

    val DEFAULT_CATEGORIES: List<CategoryEntity> = listOf(
        CategoryEntity(name = "学习", colorArgb = 0xFF152033L, isDefault = true, sortOrder = 0),
        CategoryEntity(name = "工作", colorArgb = 0xFF2B4C7EL, isDefault = true, sortOrder = 1),
        CategoryEntity(name = "生活", colorArgb = 0xFFF24423L, isDefault = true, sortOrder = 2),
        CategoryEntity(name = "习惯", colorArgb = 0xFF3E6B5BL, isDefault = true, sortOrder = 3)
    )

    fun createCallback(
        provider: () -> ChronoScrollDatabase,
        scope: CoroutineScope
    ): RoomDatabase.Callback = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            scope.launch(Dispatchers.IO) {
                ensureDefaultCategories(provider().categoryDao())
            }
        }
    }

    suspend fun ensureDefaultCategories(categoryDao: CategoryDao) {
        if (categoryDao.count() == 0) {
            categoryDao.insertAllIgnore(DEFAULT_CATEGORIES)
        }
    }
}
