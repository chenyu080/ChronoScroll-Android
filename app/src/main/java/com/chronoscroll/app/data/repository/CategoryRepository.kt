package com.chronoscroll.app.data.repository

import com.chronoscroll.app.data.dao.CategoryDao
import com.chronoscroll.app.data.entity.toDomain
import com.chronoscroll.app.data.entity.toEntity
import com.chronoscroll.app.domain.model.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepository(
    private val categoryDao: CategoryDao
) {
    fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllCategoriesOnce(): List<Category> =
        categoryDao.getAllOnce().map { it.toDomain() }

    suspend fun insertCategory(category: Category): Long =
        categoryDao.insert(category.toEntity())

    suspend fun deleteCategory(id: Long) =
        categoryDao.deleteById(id)
}
