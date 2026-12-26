package com.chronoscroll.app.data.repository

import com.chronoscroll.app.data.dao.WidgetConfigDao
import com.chronoscroll.app.data.dao.WidgetTemplateDao
import com.chronoscroll.app.data.entity.toDomain
import com.chronoscroll.app.data.entity.toEntity
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WidgetRepository(
    private val widgetConfigDao: WidgetConfigDao,
    private val widgetTemplateDao: WidgetTemplateDao
) {
    fun observeWidgetConfigs(): Flow<List<WidgetConfig>> =
        widgetConfigDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllWidgetConfigsOnce(): List<WidgetConfig> =
        widgetConfigDao.getAllOnce().map { it.toDomain() }

    suspend fun getWidgetConfig(appWidgetId: Int): WidgetConfig? =
        widgetConfigDao.getByWidgetId(appWidgetId)?.toDomain()

    suspend fun saveWidgetConfig(config: WidgetConfig) =
        widgetConfigDao.upsert(config.copy(updatedAtEpochMillis = System.currentTimeMillis()).toEntity())

    suspend fun deleteWidgetConfig(appWidgetId: Int) =
        widgetConfigDao.deleteByWidgetId(appWidgetId)

    fun observeTemplates(): Flow<List<WidgetTemplate>> =
        widgetTemplateDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllTemplatesOnce(): List<WidgetTemplate> =
        widgetTemplateDao.getAllOnce().map { it.toDomain() }

    suspend fun saveTemplate(template: WidgetTemplate): Long =
        widgetTemplateDao.insert(template.toEntity())

    suspend fun deleteTemplate(id: Long) =
        widgetTemplateDao.deleteById(id)
}
