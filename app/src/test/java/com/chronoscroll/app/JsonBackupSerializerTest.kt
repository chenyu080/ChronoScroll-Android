package com.chronoscroll.app

import com.chronoscroll.app.data.backup.JsonBackupManager
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.Milestone
import com.chronoscroll.app.domain.model.MilestoneNote
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerModuleType
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.widget.renderer.WidgetPresets
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class JsonBackupSerializerTest {

    @Test
    fun backupPayload_roundTripsAllEntitiesCleanly() {
        val prefs = UserPreferences(defaultIncludeStartDay = true, homeCardOpacity = 0.82f)
        val categories = listOf(Category(id = 1, name = "学习", isDefault = true))
        val timers = listOf(
            TimerEvent(
                id = 10,
                title = "备考",
                type = TimerType.COUNTDOWN,
                targetDate = LocalDate.of(2026, 12, 20),
                categoryId = 1L,
                enabledModules = setOf(TimerModuleType.PROGRESS_BAR, TimerModuleType.MILESTONES)
            )
        )
        val milestones = listOf(
            Milestone(id = 100, timerId = 10, title = "一轮复习", targetDate = LocalDate.of(2026, 9, 1))
        )
        val notes = listOf(
            MilestoneNote(id = 200, timerId = 10, content = "开局顺利", progressStampLabel = "还剩 180 天")
        )
        val templates = listOf(
            WidgetPresets.toTemplate(
                WidgetConfig(appWidgetId = 1, sizeType = WidgetSizeType.RULER_4X1),
                name = "我的标尺"
            )
        )

        val payload = JsonBackupManager.buildPayload(prefs, categories, timers, milestones, notes, templates)
        val json = JsonBackupManager.encodeToJson(payload)
        val decoded = JsonBackupManager.decodeFromJson(json)

        assertEquals(1, decoded.schemaVersion)
        assertEquals(true, decoded.preferences.defaultIncludeStartDay)
        assertEquals(0.82f, decoded.preferences.homeCardOpacity, 0.001f)
        assertEquals(listOf("学习"), decoded.categories.map { it.name })
        assertEquals(listOf("备考"), decoded.timers.map { it.title })
        assertEquals(listOf("一轮复习"), decoded.milestones.map { it.title })
        assertEquals(listOf("开局顺利"), decoded.notes.map { it.content })
        assertEquals(listOf("我的标尺"), decoded.widgetTemplates.map { it.name })
    }
}
