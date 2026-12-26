package com.chronoscroll.app

import android.content.Context
import androidx.room.Room
import com.chronoscroll.app.data.datastore.UserPreferencesDataStore
import com.chronoscroll.app.data.db.ChronoScrollDatabase
import com.chronoscroll.app.data.db.DatabaseSeedCallback
import com.chronoscroll.app.data.repository.CategoryRepository
import com.chronoscroll.app.data.repository.TimerRepository
import com.chronoscroll.app.data.repository.WidgetRepository
import com.chronoscroll.app.data.storage.BackgroundImageStorage
import com.chronoscroll.app.domain.calculator.LongTermTimeCalculator
import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.sorter.TimerSorter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ChronoScrollDatabase
        private set

    init {
        database = Room.databaseBuilder(
            appContext,
            ChronoScrollDatabase::class.java,
            ChronoScrollDatabase.DATABASE_NAME
        )
            .addMigrations(ChronoScrollDatabase.MIGRATION_1_2)
            .addCallback(DatabaseSeedCallback.createCallback({ database }, applicationScope))
            .build()

        // Ensure defaults exist even if database was recreated or opened empty
        applicationScope.launch {
            DatabaseSeedCallback.ensureDefaultCategories(database.categoryDao())
        }
    }

    val preferencesDataStore = UserPreferencesDataStore(appContext)
    val imageStorage = BackgroundImageStorage(appContext)

    val timerRepository = TimerRepository(
        timerEventDao = database.timerEventDao(),
        milestoneDao = database.milestoneDao(),
        milestoneNoteDao = database.milestoneNoteDao()
    )
    val categoryRepository = CategoryRepository(database.categoryDao())
    val widgetRepository = WidgetRepository(
        widgetConfigDao = database.widgetConfigDao(),
        widgetTemplateDao = database.widgetTemplateDao()
    )

    val timeCalculator = LongTermTimeCalculator()
    val lunarCalendar = ChineseLunarCalendar
    val timerSorter = TimerSorter

    /**
     * Removes any image file in `filesDir/backgrounds/` not currently referenced by
     * global preferences, any timer event, or any widget config.
     */
    suspend fun cleanupOrphanedBackgrounds() {
        val prefs = preferencesDataStore.preferencesFlow.first()
        val timers = timerRepository.getAllTimersOnce()
        val widgets = widgetRepository.getAllWidgetConfigsOnce()
        val templates = widgetRepository.getAllTemplatesOnce()
        val referenced = buildSet {
            prefs.globalBgImagePath?.takeIf { it.isNotBlank() }?.let(::add)
            timers.forEach { t -> t.background.photoPath?.takeIf { it.isNotBlank() }?.let(::add) }
            widgets.forEach { w -> w.bgPhotoPath?.takeIf { it.isNotBlank() }?.let(::add) }
            templates.forEach { tpl -> tpl.bgPhotoPath?.takeIf { it.isNotBlank() }?.let(::add) }
        }
        imageStorage.cleanupOrphanedBackgrounds(referenced)
    }
}
