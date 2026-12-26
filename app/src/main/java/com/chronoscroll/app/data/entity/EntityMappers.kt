package com.chronoscroll.app.data.entity

import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.ExpirationRule
import com.chronoscroll.app.domain.model.Milestone
import com.chronoscroll.app.domain.model.MilestoneNote
import com.chronoscroll.app.domain.model.RecurrenceConfig
import com.chronoscroll.app.domain.model.RecurrenceType
import com.chronoscroll.app.domain.model.ReminderConfig
import com.chronoscroll.app.domain.model.TimeUnitFormat
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerModuleType
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.WidgetBgSource
import com.chronoscroll.app.domain.model.WidgetBoardSource
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetCornerStyle
import com.chronoscroll.app.domain.model.WidgetPresetType
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetTapAction
import com.chronoscroll.app.domain.model.WidgetTemplate
import com.chronoscroll.app.domain.model.WidgetTextAlign
import com.chronoscroll.app.domain.model.WidgetTextColorMode
import com.chronoscroll.app.domain.model.WidgetUnitMode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val mapperJson = Json { ignoreUnknownKeys = true }

private inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: fallback

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    colorArgb = colorArgb,
    isDefault = isDefault,
    sortOrder = sortOrder
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    colorArgb = colorArgb,
    isDefault = isDefault,
    sortOrder = sortOrder
)

fun TimerEventEntity.toDomain(): TimerEvent {
    val modules: Set<TimerModuleType> = runCatching {
        mapperJson.decodeFromString<List<String>>(enabledModulesJson)
            .mapNotNull { raw -> TimerModuleType.entries.firstOrNull { it.name == raw } }
            .toSet()
    }.getOrDefault(emptySet())

    val advanceDays: List<Int> = runCatching {
        mapperJson.decodeFromString<List<Int>>(advanceNotifyDaysJson)
    }.getOrDefault(emptyList())

    return TimerEvent(
        id = id,
        title = title,
        type = safeEnumValueOf(type, TimerType.COUNTDOWN),
        targetDate = LocalDate.parse(targetDateIso),
        startDate = startDateIso?.let { LocalDate.parse(it) },
        hasTimePrecision = hasTimePrecision,
        targetEpochMillis = targetEpochMillis,
        includeStartDay = includeStartDay,
        expirationRule = safeEnumValueOf(expirationRule, ExpirationRule.STOP_AT_ZERO),
        categoryId = categoryId,
        isPinned = isPinned,
        manualOrder = manualOrder,
        isArchived = isArchived,
        archivedAtEpochMillis = archivedAtEpochMillis,
        preferredUnit = safeEnumValueOf(preferredUnit, TimeUnitFormat.TOTAL_DAYS),
        enabledModules = modules,
        background = TimerBackgroundConfig(
            mode = safeEnumValueOf(backgroundMode, BackgroundMode.FOLLOW_GLOBAL),
            solidColorArgb = bgSolidColorArgb,
            photoPath = bgPhotoPath,
            scrimOpacity = bgScrimOpacity,
            blurRadius = bgBlurRadius
        ),
        recurrence = RecurrenceConfig(
            type = safeEnumValueOf(recurrenceType, RecurrenceType.NONE),
            customIntervalDays = customIntervalDays,
            useLunar = useLunar,
            lunarMonth = lunarMonth,
            lunarDay = lunarDay,
            isLunarLeapMonth = isLunarLeapMonth
        ),
        reminder = ReminderConfig(
            notifyOnDay = notifyOnDay,
            advanceNotifyDays = advanceDays,
            notifyHundredDayMilestone = notifyHundredDayMilestone,
            notifyAnniversary = notifyAnniversary,
            notifyHour = notifyHour,
            notifyMinute = notifyMinute
        ),
        createdAtDate = LocalDate.parse(createdAtDateIso),
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun TimerEvent.toEntity(): TimerEventEntity = TimerEventEntity(
    id = id,
    title = title,
    type = type.name,
    targetDateIso = targetDate.toString(),
    startDateIso = startDate?.toString(),
    hasTimePrecision = hasTimePrecision,
    targetEpochMillis = targetEpochMillis,
    includeStartDay = includeStartDay,
    expirationRule = expirationRule.name,
    categoryId = categoryId,
    isPinned = isPinned,
    manualOrder = manualOrder,
    isArchived = isArchived,
    archivedAtEpochMillis = archivedAtEpochMillis,
    preferredUnit = preferredUnit.name,
    enabledModulesJson = mapperJson.encodeToString(enabledModules.map { it.name }),
    backgroundMode = background.mode.name,
    bgSolidColorArgb = background.solidColorArgb,
    bgPhotoPath = background.photoPath,
    bgScrimOpacity = background.scrimOpacity,
    bgBlurRadius = background.blurRadius,
    recurrenceType = recurrence.type.name,
    customIntervalDays = recurrence.customIntervalDays,
    useLunar = recurrence.useLunar,
    lunarMonth = recurrence.lunarMonth,
    lunarDay = recurrence.lunarDay,
    isLunarLeapMonth = recurrence.isLunarLeapMonth,
    notifyOnDay = reminder.notifyOnDay,
    advanceNotifyDaysJson = mapperJson.encodeToString(reminder.advanceNotifyDays),
    notifyHundredDayMilestone = reminder.notifyHundredDayMilestone,
    notifyAnniversary = reminder.notifyAnniversary,
    notifyHour = reminder.notifyHour,
    notifyMinute = reminder.notifyMinute,
    createdAtDateIso = createdAtDate.toString(),
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

fun MilestoneEntity.toDomain(): Milestone = Milestone(
    id = id,
    timerId = timerId,
    title = title,
    targetDate = LocalDate.parse(targetDateIso),
    isCompleted = isCompleted,
    sortOrder = sortOrder,
    createdAtEpochMillis = createdAtEpochMillis
)

fun Milestone.toEntity(): MilestoneEntity = MilestoneEntity(
    id = id,
    timerId = timerId,
    title = title,
    targetDateIso = targetDate.toString(),
    isCompleted = isCompleted,
    sortOrder = sortOrder,
    createdAtEpochMillis = createdAtEpochMillis
)

fun MilestoneNoteEntity.toDomain(): MilestoneNote = MilestoneNote(
    id = id,
    timerId = timerId,
    content = content,
    progressStampLabel = progressStampLabel,
    createdAtEpochMillis = createdAtEpochMillis
)

fun MilestoneNote.toEntity(): MilestoneNoteEntity = MilestoneNoteEntity(
    id = id,
    timerId = timerId,
    content = content,
    progressStampLabel = progressStampLabel,
    createdAtEpochMillis = createdAtEpochMillis
)

fun WidgetConfigEntity.toDomain(): WidgetConfig {
    val selectedIds: List<Long> = runCatching {
        mapperJson.decodeFromString<List<Long>>(boardSelectedTimerIdsJson)
    }.getOrDefault(emptyList())

    return WidgetConfig(
        appWidgetId = appWidgetId,
        sizeType = safeEnumValueOf(sizeType, WidgetSizeType.FOCUS_2X2),
        preset = safeEnumValueOf(preset, WidgetPresetType.PAPER_MINIMAL),
        timerId = timerId,
        boardSource = safeEnumValueOf(boardSource, WidgetBoardSource.ALL_PINNED),
        boardCategoryId = boardCategoryId,
        boardSelectedTimerIds = selectedIds,
        bgSource = safeEnumValueOf(bgSource, WidgetBgSource.FOLLOW_EVENT),
        bgSolidColorArgb = bgSolidColorArgb,
        bgPhotoPath = bgPhotoPath,
        bgOpacity = bgOpacity,
        bgScrimOpacity = bgScrimOpacity,
        bgBlurRadius = bgBlurRadius,
        cornerStyle = safeEnumValueOf(cornerStyle, WidgetCornerStyle.SYSTEM_ROUND),
        showBorder = showBorder,
        textAlign = safeEnumValueOf(textAlign, WidgetTextAlign.START),
        fontScale = fontScale,
        textColorMode = safeEnumValueOf(textColorMode, WidgetTextColorMode.AUTO_CONTRAST),
        customTextColorArgb = customTextColorArgb,
        enableDropShadow = enableDropShadow,
        unitMode = safeEnumValueOf(unitMode, WidgetUnitMode.FOLLOW_APP),
        showTargetDate = showTargetDate,
        showCategoryTag = showCategoryTag,
        showMiniProgressBar = showMiniProgressBar,
        tapAction = safeEnumValueOf(tapAction, WidgetTapAction.OPEN_DETAIL),
        cachedBgPath = cachedBgPath,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun WidgetConfig.toEntity(): WidgetConfigEntity = WidgetConfigEntity(
    appWidgetId = appWidgetId,
    sizeType = sizeType.name,
    preset = preset.name,
    timerId = timerId,
    boardSource = boardSource.name,
    boardCategoryId = boardCategoryId,
    boardSelectedTimerIdsJson = mapperJson.encodeToString(boardSelectedTimerIds),
    bgSource = bgSource.name,
    bgSolidColorArgb = bgSolidColorArgb,
    bgPhotoPath = bgPhotoPath,
    bgOpacity = bgOpacity,
    bgScrimOpacity = bgScrimOpacity,
    bgBlurRadius = bgBlurRadius,
    cornerStyle = cornerStyle.name,
    showBorder = showBorder,
    textAlign = textAlign.name,
    fontScale = fontScale,
    textColorMode = textColorMode.name,
    customTextColorArgb = customTextColorArgb,
    enableDropShadow = enableDropShadow,
    unitMode = unitMode.name,
    showTargetDate = showTargetDate,
    showCategoryTag = showCategoryTag,
    showMiniProgressBar = showMiniProgressBar,
    tapAction = tapAction.name,
    cachedBgPath = cachedBgPath,
    updatedAtEpochMillis = updatedAtEpochMillis
)

fun WidgetTemplateEntity.toDomain(): WidgetTemplate = WidgetTemplate(
    id = id,
    name = name,
    sizeType = safeEnumValueOf(sizeType, WidgetSizeType.FOCUS_2X2),
    preset = safeEnumValueOf(preset, WidgetPresetType.PAPER_MINIMAL),
    bgSource = safeEnumValueOf(bgSource, WidgetBgSource.FOLLOW_EVENT),
    bgSolidColorArgb = bgSolidColorArgb,
    bgPhotoPath = bgPhotoPath,
    bgOpacity = bgOpacity,
    bgScrimOpacity = bgScrimOpacity,
    bgBlurRadius = bgBlurRadius,
    cornerStyle = safeEnumValueOf(cornerStyle, WidgetCornerStyle.SYSTEM_ROUND),
    showBorder = showBorder,
    textAlign = safeEnumValueOf(textAlign, WidgetTextAlign.START),
    fontScale = fontScale,
    textColorMode = safeEnumValueOf(textColorMode, WidgetTextColorMode.AUTO_CONTRAST),
    customTextColorArgb = customTextColorArgb,
    enableDropShadow = enableDropShadow,
    unitMode = safeEnumValueOf(unitMode, WidgetUnitMode.FOLLOW_APP),
    showTargetDate = showTargetDate,
    showCategoryTag = showCategoryTag,
    showMiniProgressBar = showMiniProgressBar,
    tapAction = safeEnumValueOf(tapAction, WidgetTapAction.OPEN_DETAIL),
    createdAtEpochMillis = createdAtEpochMillis
)

fun WidgetTemplate.toEntity(): WidgetTemplateEntity = WidgetTemplateEntity(
    id = id,
    name = name,
    sizeType = sizeType.name,
    preset = preset.name,
    bgSource = bgSource.name,
    bgSolidColorArgb = bgSolidColorArgb,
    bgPhotoPath = bgPhotoPath,
    bgOpacity = bgOpacity,
    bgScrimOpacity = bgScrimOpacity,
    bgBlurRadius = bgBlurRadius,
    cornerStyle = cornerStyle.name,
    showBorder = showBorder,
    textAlign = textAlign.name,
    fontScale = fontScale,
    textColorMode = textColorMode.name,
    customTextColorArgb = customTextColorArgb,
    enableDropShadow = enableDropShadow,
    unitMode = unitMode.name,
    showTargetDate = showTargetDate,
    showCategoryTag = showCategoryTag,
    showMiniProgressBar = showMiniProgressBar,
    tapAction = tapAction.name,
    createdAtEpochMillis = createdAtEpochMillis
)
