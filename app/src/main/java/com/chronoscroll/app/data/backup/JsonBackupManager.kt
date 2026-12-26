package com.chronoscroll.app.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.entity.toDomain
import com.chronoscroll.app.data.entity.toEntity
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.Milestone
import com.chronoscroll.app.domain.model.MilestoneNote
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.ThemeMode
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.ViewDensity
import com.chronoscroll.app.domain.model.WidgetTemplate
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

data class BackupImportSummary(
    val addedTimers: Int,
    val skippedTimers: Int,
    val addedTemplates: Int,
    val skippedTemplates: Int
)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val colorArgb: Long,
    val isDefault: Boolean,
    val sortOrder: Int
)

@Serializable
data class BackupTimer(
    val id: Long,
    val title: String,
    val type: String,
    val targetDateIso: String,
    val startDateIso: String? = null,
    val hasTimePrecision: Boolean = false,
    val targetEpochMillis: Long? = null,
    val includeStartDay: Boolean = false,
    val expirationRule: String,
    val categoryId: Long? = null,
    val isPinned: Boolean = false,
    val manualOrder: Int = 0,
    val isArchived: Boolean = false,
    val archivedAtEpochMillis: Long? = null,
    val preferredUnit: String,
    val enabledModulesJson: String = "[]",
    val backgroundMode: String,
    val bgSolidColorArgb: Long? = null,
    val bgScrimOpacity: Float = 0.35f,
    val bgBlurRadius: Float = 0f,
    val recurrenceType: String,
    val customIntervalDays: Int = 0,
    val useLunar: Boolean = false,
    val lunarMonth: Int? = null,
    val lunarDay: Int? = null,
    val isLunarLeapMonth: Boolean = false,
    val notifyOnDay: Boolean = false,
    val advanceNotifyDaysJson: String = "[]",
    val notifyHundredDayMilestone: Boolean = false,
    val notifyAnniversary: Boolean = false,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    val createdAtDateIso: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Serializable
data class BackupMilestone(
    val id: Long,
    val timerId: Long,
    val title: String,
    val targetDateIso: String,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val createdAtEpochMillis: Long
)

@Serializable
data class BackupNote(
    val id: Long,
    val timerId: Long,
    val content: String,
    val progressStampLabel: String,
    val createdAtEpochMillis: Long
)

@Serializable
data class BackupTemplate(
    val id: Long,
    val name: String,
    val sizeType: String,
    val preset: String,
    val bgSource: String,
    val bgSolidColorArgb: Long,
    val bgOpacity: Float,
    val bgScrimOpacity: Float,
    val bgBlurRadius: Float,
    val cornerStyle: String,
    val showBorder: Boolean,
    val textAlign: String,
    val fontScale: Float,
    val textColorMode: String,
    val customTextColorArgb: Long,
    val enableDropShadow: Boolean,
    val unitMode: String,
    val showTargetDate: Boolean,
    val showCategoryTag: Boolean,
    val showMiniProgressBar: Boolean,
    val tapAction: String,
    val createdAtEpochMillis: Long
)

@Serializable
data class BackupPreferences(
    val themeMode: String,
    val dynamicColorEnabled: Boolean,
    val defaultIncludeStartDay: Boolean,
    val viewDensity: String,
    val sortMode: String,
    val globalBgMode: String,
    val globalBgColorArgb: Long,
    val globalBgScrimOpacity: Float,
    val globalBgBlurRadius: Float,
    val homeCardOpacity: Float,
    val showPerTimerBgOnHome: Boolean
)

@Serializable
data class ChronoScrollBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val preferences: BackupPreferences,
    val categories: List<BackupCategory>,
    val timers: List<BackupTimer>,
    val milestones: List<BackupMilestone>,
    val notes: List<BackupNote>,
    val widgetTemplates: List<BackupTemplate>
)

/**
 * Pure Kotlin serialization + SAF import/export manager for 时间卷轴.
 * Custom photo binaries remain strictly local in v1 and are excluded from the JSON payload.
 */
object JsonBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encodeToJson(payload: ChronoScrollBackupPayload): String =
        json.encodeToString(payload)

    fun decodeFromJson(raw: String): ChronoScrollBackupPayload =
        json.decodeFromString(raw)

    fun buildPayload(
        prefs: UserPreferences,
        categories: List<Category>,
        timers: List<TimerEvent>,
        milestones: List<Milestone>,
        notes: List<MilestoneNote>,
        templates: List<WidgetTemplate>
    ): ChronoScrollBackupPayload = ChronoScrollBackupPayload(
        preferences = BackupPreferences(
            themeMode = prefs.themeMode.name,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            defaultIncludeStartDay = prefs.defaultIncludeStartDay,
            viewDensity = prefs.viewDensity.name,
            sortMode = prefs.sortMode.name,
            globalBgMode = if (prefs.globalBgMode == GlobalBackgroundMode.PHOTO) GlobalBackgroundMode.SOLID_COLOR.name else prefs.globalBgMode.name,
            globalBgColorArgb = prefs.globalBgColorArgb,
            globalBgScrimOpacity = prefs.globalBgScrimOpacity,
            globalBgBlurRadius = prefs.globalBgBlurRadius,
            homeCardOpacity = prefs.homeCardOpacity,
            showPerTimerBgOnHome = prefs.showPerTimerBgOnHome
        ),
        categories = categories.map {
            BackupCategory(it.id, it.name, it.colorArgb, it.isDefault, it.sortOrder)
        },
        timers = timers.map { t ->
            val e = t.toEntity()
            BackupTimer(
                id = e.id,
                title = e.title,
                type = e.type,
                targetDateIso = e.targetDateIso,
                startDateIso = e.startDateIso,
                hasTimePrecision = e.hasTimePrecision,
                targetEpochMillis = e.targetEpochMillis,
                includeStartDay = e.includeStartDay,
                expirationRule = e.expirationRule,
                categoryId = e.categoryId,
                isPinned = e.isPinned,
                manualOrder = e.manualOrder,
                isArchived = e.isArchived,
                archivedAtEpochMillis = e.archivedAtEpochMillis,
                preferredUnit = e.preferredUnit,
                enabledModulesJson = e.enabledModulesJson,
                backgroundMode = if (e.backgroundMode == BackgroundMode.PHOTO.name) BackgroundMode.FOLLOW_GLOBAL.name else e.backgroundMode,
                bgSolidColorArgb = e.bgSolidColorArgb,
                bgScrimOpacity = e.bgScrimOpacity,
                bgBlurRadius = e.bgBlurRadius,
                recurrenceType = e.recurrenceType,
                customIntervalDays = e.customIntervalDays,
                useLunar = e.useLunar,
                lunarMonth = e.lunarMonth,
                lunarDay = e.lunarDay,
                isLunarLeapMonth = e.isLunarLeapMonth,
                notifyOnDay = e.notifyOnDay,
                advanceNotifyDaysJson = e.advanceNotifyDaysJson,
                notifyHundredDayMilestone = e.notifyHundredDayMilestone,
                notifyAnniversary = e.notifyAnniversary,
                notifyHour = e.notifyHour,
                notifyMinute = e.notifyMinute,
                createdAtDateIso = e.createdAtDateIso,
                createdAtEpochMillis = e.createdAtEpochMillis,
                updatedAtEpochMillis = e.updatedAtEpochMillis
            )
        },
        milestones = milestones.map { m ->
            val e = m.toEntity()
            BackupMilestone(e.id, e.timerId, e.title, e.targetDateIso, e.isCompleted, e.sortOrder, e.createdAtEpochMillis)
        },
        notes = notes.map { n ->
            val e = n.toEntity()
            BackupNote(e.id, e.timerId, e.content, e.progressStampLabel, e.createdAtEpochMillis)
        },
        widgetTemplates = templates.map { tpl ->
            val e = tpl.toEntity()
            BackupTemplate(
                e.id, e.name, e.sizeType, e.preset, e.bgSource, e.bgSolidColorArgb,
                e.bgOpacity, e.bgScrimOpacity, e.bgBlurRadius, e.cornerStyle, e.showBorder,
                e.textAlign, e.fontScale, e.textColorMode, e.customTextColorArgb, e.enableDropShadow,
                e.unitMode, e.showTargetDate, e.showCategoryTag, e.showMiniProgressBar, e.tapAction,
                e.createdAtEpochMillis
            )
        }
    )

    private fun tryDeleteDocument(resolver: android.content.ContentResolver, uri: Uri): Boolean {
        val docDeleted = runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
        if (docDeleted) return true
        return runCatching { resolver.delete(uri, null, null) > 0 }.getOrDefault(false)
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        container: AppContainer
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val prefs = container.preferencesDataStore.preferencesFlow.first()
            val categories = container.categoryRepository.getAllCategoriesOnce()
            val timers = container.timerRepository.getAllTimersOnce()
            val milestones = container.timerRepository.getAllMilestonesOnce()
            val notes = container.timerRepository.getAllNotesOnce()
            val templates = container.widgetRepository.getAllTemplatesOnce()

            val payload = buildPayload(prefs, categories, timers, milestones, notes, templates)
            val bytes = encodeToJson(payload).toByteArray(Charsets.UTF_8)
            val resolver = context.contentResolver

            var written = false
            val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: runCatching { resolver.openOutputStream(uri, "w") }.getOrNull()
            if (stream != null) {
                stream.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                written = true
            } else {
                val pfd = resolver.openFileDescriptor(uri, "rw")
                if (pfd != null) {
                    pfd.use { descriptor ->
                        FileOutputStream(descriptor.fileDescriptor).use { out ->
                            out.write(bytes)
                            out.flush()
                        }
                    }
                    written = true
                }
            }

            if (!written) {
                tryDeleteDocument(resolver, uri)
                error("无法打开导出文件")
            }
            Result.success(timers.size)
        } catch (e: SecurityException) {
            val cleaned = tryDeleteDocument(context.contentResolver, uri)
            val msg = if (cleaned) {
                "当前目录拒绝写入权限（部分系统「下载」快捷入口受限），请改选「内部存储 → Documents」保存"
            } else {
                "当前目录拒绝写入权限（系统可能残留 0 B 空文件，请勿用于导入；请改选「内部存储 → Documents」保存）"
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            tryDeleteDocument(context.contentResolver, uri)
            Result.failure(e)
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        container: AppContainer
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            } ?: error("无法读取备份文件")

            if (raw.isBlank()) {
                error("该备份文件为空（0 字节），无法导入，请选择有效的 JSON 备份文件")
            }

            val payload = decodeFromJson(raw)

            // Restore categories first and map old IDs -> restored IDs
            val existingCats = container.categoryRepository.getAllCategoriesOnce().associateBy { it.name }.toMutableMap()
            val catIdMap = mutableMapOf<Long, Long>()
            payload.categories.forEach { cat ->
                val existing = existingCats[cat.name]
                if (existing != null) {
                    catIdMap[cat.id] = existing.id
                } else {
                    val insertedId = container.categoryRepository.insertCategory(
                        Category(
                            name = cat.name,
                            colorArgb = cat.colorArgb,
                            isDefault = cat.isDefault,
                            sortOrder = cat.sortOrder
                        )
                    )
                    catIdMap[cat.id] = insertedId
                    existingCats[cat.name] = Category(insertedId, cat.name, cat.colorArgb, cat.isDefault, cat.sortOrder)
                }
            }

            // Load existing data once for deduplicated merge
            val existingTimers = container.timerRepository.getAllTimersOnce()
            val timerByExactKey = existingTimers.associateBy {
                "${it.title}|${it.type.name}|${it.targetDate}|${it.createdAtEpochMillis}"
            }.toMutableMap()
            val timerByLooseKey = existingTimers.associateBy {
                "${it.title}|${it.type.name}|${it.targetDate}"
            }.toMutableMap()

            val existingMilestoneKeys = container.timerRepository.getAllMilestonesOnce()
                .map { "${it.timerId}|${it.title}|${it.targetDate}" }
                .toMutableSet()
            val existingNoteKeys = container.timerRepository.getAllNotesOnce()
                .map { "${it.timerId}|${it.content}|${it.createdAtEpochMillis}" }
                .toMutableSet()
            val existingTemplateNames = container.widgetRepository.getAllTemplatesOnce()
                .map { it.name.trim() }
                .toMutableSet()

            // Restore timers & map old IDs -> existing or newly inserted IDs
            val timerIdMap = mutableMapOf<Long, Long>()
            var addedTimers = 0
            var skippedTimers = 0
            payload.timers.forEach { bt ->
                val exactKey = "${bt.title}|${bt.type}|${bt.targetDateIso}|${bt.createdAtEpochMillis}"
                val looseKey = "${bt.title}|${bt.type}|${bt.targetDateIso}"
                val existing = timerByExactKey[exactKey] ?: timerByLooseKey[looseKey]
                if (existing != null) {
                    timerIdMap[bt.id] = existing.id
                    skippedTimers++
                } else {
                    val entity = com.chronoscroll.app.data.entity.TimerEventEntity(
                        id = 0,
                        title = bt.title,
                        type = bt.type,
                        targetDateIso = bt.targetDateIso,
                        startDateIso = bt.startDateIso,
                        hasTimePrecision = bt.hasTimePrecision,
                        targetEpochMillis = bt.targetEpochMillis,
                        includeStartDay = bt.includeStartDay,
                        expirationRule = bt.expirationRule,
                        categoryId = bt.categoryId?.let { catIdMap[it] },
                        isPinned = bt.isPinned,
                        manualOrder = bt.manualOrder,
                        isArchived = bt.isArchived,
                        archivedAtEpochMillis = bt.archivedAtEpochMillis,
                        preferredUnit = bt.preferredUnit,
                        enabledModulesJson = bt.enabledModulesJson,
                        backgroundMode = bt.backgroundMode,
                        bgSolidColorArgb = bt.bgSolidColorArgb,
                        bgPhotoPath = null, // local photo binaries are not bundled in JSON v1
                        bgScrimOpacity = bt.bgScrimOpacity,
                        bgBlurRadius = bt.bgBlurRadius,
                        recurrenceType = bt.recurrenceType,
                        customIntervalDays = bt.customIntervalDays,
                        useLunar = bt.useLunar,
                        lunarMonth = bt.lunarMonth,
                        lunarDay = bt.lunarDay,
                        isLunarLeapMonth = bt.isLunarLeapMonth,
                        notifyOnDay = bt.notifyOnDay,
                        advanceNotifyDaysJson = bt.advanceNotifyDaysJson,
                        notifyHundredDayMilestone = bt.notifyHundredDayMilestone,
                        notifyAnniversary = bt.notifyAnniversary,
                        notifyHour = bt.notifyHour,
                        notifyMinute = bt.notifyMinute,
                        createdAtDateIso = bt.createdAtDateIso,
                        createdAtEpochMillis = bt.createdAtEpochMillis,
                        updatedAtEpochMillis = bt.updatedAtEpochMillis
                    )
                    val domain = entity.toDomain()
                    val newTimerId = container.timerRepository.insertTimer(domain)
                    val savedDomain = domain.copy(id = newTimerId)
                    timerIdMap[bt.id] = newTimerId
                    timerByExactKey[exactKey] = savedDomain
                    timerByLooseKey[looseKey] = savedDomain
                    addedTimers++
                }
            }

            payload.milestones.forEach { bm ->
                val mappedTimerId = timerIdMap[bm.timerId] ?: return@forEach
                val key = "$mappedTimerId|${bm.title}|${bm.targetDateIso}"
                if (existingMilestoneKeys.add(key)) {
                    container.timerRepository.insertMilestone(
                        com.chronoscroll.app.data.entity.MilestoneEntity(
                            id = 0,
                            timerId = mappedTimerId,
                            title = bm.title,
                            targetDateIso = bm.targetDateIso,
                            isCompleted = bm.isCompleted,
                            sortOrder = bm.sortOrder,
                            createdAtEpochMillis = bm.createdAtEpochMillis
                        ).toDomain()
                    )
                }
            }

            payload.notes.forEach { bn ->
                val mappedTimerId = timerIdMap[bn.timerId] ?: return@forEach
                val key = "$mappedTimerId|${bn.content}|${bn.createdAtEpochMillis}"
                if (existingNoteKeys.add(key)) {
                    container.timerRepository.insertNote(
                        com.chronoscroll.app.data.entity.MilestoneNoteEntity(
                            id = 0,
                            timerId = mappedTimerId,
                            content = bn.content,
                            progressStampLabel = bn.progressStampLabel,
                            createdAtEpochMillis = bn.createdAtEpochMillis
                        ).toDomain()
                    )
                }
            }

            var addedTemplates = 0
            var skippedTemplates = 0
            payload.widgetTemplates.forEach { tpl ->
                val normalizedName = tpl.name.trim()
                if (normalizedName in existingTemplateNames) {
                    skippedTemplates++
                } else {
                    container.widgetRepository.saveTemplate(
                        com.chronoscroll.app.data.entity.WidgetTemplateEntity(
                            id = 0,
                            name = tpl.name,
                            sizeType = tpl.sizeType,
                            preset = tpl.preset,
                            bgSource = tpl.bgSource,
                            bgSolidColorArgb = tpl.bgSolidColorArgb,
                            bgPhotoPath = null,
                            bgOpacity = tpl.bgOpacity,
                            bgScrimOpacity = tpl.bgScrimOpacity,
                            bgBlurRadius = tpl.bgBlurRadius,
                            cornerStyle = tpl.cornerStyle,
                            showBorder = tpl.showBorder,
                            textAlign = tpl.textAlign,
                            fontScale = tpl.fontScale,
                            textColorMode = tpl.textColorMode,
                            customTextColorArgb = tpl.customTextColorArgb,
                            enableDropShadow = tpl.enableDropShadow,
                            unitMode = tpl.unitMode,
                            showTargetDate = tpl.showTargetDate,
                            showCategoryTag = tpl.showCategoryTag,
                            showMiniProgressBar = tpl.showMiniProgressBar,
                            tapAction = tpl.tapAction,
                            createdAtEpochMillis = tpl.createdAtEpochMillis
                        ).toDomain()
                    )
                    existingTemplateNames.add(normalizedName)
                    addedTemplates++
                }
            }

            val bp = payload.preferences
            val currentPrefs = container.preferencesDataStore.preferencesFlow.first()
            val safeImagePath = currentPrefs.globalBgImagePath?.takeIf { File(it).exists() }
            container.preferencesDataStore.replaceAll(
                UserPreferences(
                    themeMode = ThemeMode.entries.firstOrNull { it.name == bp.themeMode } ?: ThemeMode.LIGHT,
                    dynamicColorEnabled = bp.dynamicColorEnabled,
                    defaultIncludeStartDay = bp.defaultIncludeStartDay,
                    viewDensity = ViewDensity.entries.firstOrNull { it.name == bp.viewDensity } ?: ViewDensity.COMFORTABLE_CARD,
                    sortMode = SortMode.entries.firstOrNull { it.name == bp.sortMode } ?: SortMode.SMART_DEFAULT,
                    globalBgMode = if (safeImagePath != null && bp.globalBgMode == GlobalBackgroundMode.PHOTO.name) {
                        GlobalBackgroundMode.PHOTO
                    } else {
                        GlobalBackgroundMode.SOLID_COLOR
                    },
                    globalBgColorArgb = bp.globalBgColorArgb,
                    globalBgImagePath = safeImagePath,
                    globalBgScrimOpacity = bp.globalBgScrimOpacity,
                    globalBgBlurRadius = bp.globalBgBlurRadius,
                    homeCardOpacity = bp.homeCardOpacity,
                    showPerTimerBgOnHome = bp.showPerTimerBgOnHome
                )
            )

            WidgetUpdateHelper.refreshAllWidgets(context)
            BackupImportSummary(
                addedTimers = addedTimers,
                skippedTimers = skippedTimers,
                addedTemplates = addedTemplates,
                skippedTemplates = skippedTemplates
            )
        }
    }
}
