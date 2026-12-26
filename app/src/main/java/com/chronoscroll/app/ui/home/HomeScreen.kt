package com.chronoscroll.app.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.HomeTab
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerModuleType
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.ViewDensity
import com.chronoscroll.app.domain.sorter.TimerWithCalculation
import com.chronoscroll.app.ui.background.ContrastUtils
import com.chronoscroll.app.ui.background.GlobalBackgroundCanvas
import com.chronoscroll.app.ui.background.TimerCardBackgroundBackdrop
import com.chronoscroll.app.ui.background.hasActiveGlobalPhoto
import com.chronoscroll.app.ui.components.AddCategoryDialog
import com.chronoscroll.app.ui.components.ChronoRulerProgressBar
import com.chronoscroll.app.ui.components.ConfirmDeleteDialog
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.components.rememberLiveClockState
import com.chronoscroll.app.ui.theme.ChronoCardShape
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.DarkInkSurface
import com.chronoscroll.app.ui.theme.TabularNumericFeature
import com.chronoscroll.app.ui.theme.WarmOffWhite
import kotlinx.coroutines.launch
import java.util.Collections

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateTimer: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onEditTimer: (Long) -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Live device-clock & date-change rollover listener
    rememberLiveClockState(
        hasActivePreciseTimers = uiState.hasActivePreciseTimers,
        onClockRefresh = { viewModel.refreshClock(it) }
    )

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { HomeTab.entries.size })
    val scope = rememberCoroutineScope()

    var showSortMenu by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<TimerEvent?>(null) }
    var deleteTarget by remember { mutableStateOf<TimerEvent?>(null) }

    val prefs = uiState.preferences
    val isDarkTheme = ChronoTheme.colors.isDark
    val globalPhotoActive = hasActiveGlobalPhoto(prefs)
    val isCustomSolidGlobal = prefs.globalBgMode == GlobalBackgroundMode.SOLID_COLOR &&
        (prefs.globalBgColorArgb and 0x00FFFFFFL) != 0x00FAF9F6L
    val chromeFgColor = if (isCustomSolidGlobal) {
        Color(ContrastUtils.autoContrastForegroundArgb(prefs.globalBgColorArgb))
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val chromeMutedColor = if (isCustomSolidGlobal) {
        chromeFgColor.copy(alpha = 0.68f)
    } else {
        ChronoTheme.colors.mutedText
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Tier 1 (Bottom Layer): Fixed Global Background Canvas beneath HorizontalPager
        GlobalBackgroundCanvas(
            preferences = prefs,
            isDarkTheme = isDarkTheme,
            modifier = Modifier.fillMaxSize()
        )
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = chromeFgColor,
                        actionIconContentColor = chromeFgColor
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(ChronoTheme.colors.accent, CircleShape)
                            )
                            Text(
                                text = "时间卷轴",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleViewDensity() }) {
                            Icon(
                                imageVector = if (uiState.viewDensity == ViewDensity.COMFORTABLE_CARD) {
                                    Icons.Outlined.ViewAgenda
                                } else {
                                    Icons.Outlined.ViewStream
                                },
                                contentDescription = if (uiState.viewDensity == ViewDensity.COMFORTABLE_CARD) {
                                    "切换为紧凑列表"
                                } else {
                                    "切换为宽松卡片"
                                }
                            )
                        }

                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = "排序方式",
                                    tint = if (uiState.sortMode == SortMode.MANUAL_DRAG) {
                                        ChronoTheme.colors.accent
                                    } else {
                                        chromeFgColor
                                    }
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = ChronoTheme.colors.paperSurface
                            ) {
                                SortModeOption(
                                    label = "智能默认",
                                    selected = uiState.sortMode == SortMode.SMART_DEFAULT,
                                    onClick = {
                                        viewModel.setSortMode(SortMode.SMART_DEFAULT)
                                        showSortMenu = false
                                    }
                                )
                                SortModeOption(
                                    label = "手动拖拽排序",
                                    selected = uiState.sortMode == SortMode.MANUAL_DRAG,
                                    onClick = {
                                        viewModel.setSortMode(SortMode.MANUAL_DRAG)
                                        showSortMenu = false
                                    }
                                )
                                SortModeOption(
                                    label = "按创建时间",
                                    selected = uiState.sortMode == SortMode.CREATED_TIME,
                                    onClick = {
                                        viewModel.setSortMode(SortMode.CREATED_TIME)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }

                        IconButton(onClick = onOpenArchive) {
                            Icon(
                                imageVector = Icons.Outlined.Archive,
                                contentDescription = "历史归档"
                            )
                        }

                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "设置"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onCreateTimer,
                    containerColor = ChronoTheme.colors.accent,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "新建计时",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // 3-Tab bar synced with HorizontalPager
                val tabLabels = listOf("全部", "倒计时", "正计时")
                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    indicator = { tabPositions ->
                        if (pagerState.currentPage < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                height = 2.dp,
                                color = ChronoTheme.colors.accent
                            )
                        }
                    },
                    divider = {
                        HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                    }
                ) {
                    tabLabels.forEachIndexed { index, title ->
                        val selected = pagerState.currentPage == index
                        Tab(
                            selected = selected,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (selected) {
                                        chromeFgColor
                                    } else {
                                        chromeMutedColor
                                    }
                                )
                            }
                        )
                    }
                }

                // Category filter chips row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "cat_all") {
                        StationeryFilterChip(
                            label = "全部分类",
                            selected = uiState.selectedCategoryId == null,
                            onClick = { viewModel.selectCategory(null) }
                        )
                    }
                    items(uiState.categories, key = { "cat_${it.id}" }) { category ->
                        StationeryFilterChip(
                            label = category.name,
                            selected = uiState.selectedCategoryId == category.id,
                            onClick = {
                                val next = if (uiState.selectedCategoryId == category.id) null else category.id
                                viewModel.selectCategory(next)
                            }
                        )
                    }
                    item(key = "cat_add") {
                        StationeryFilterChip(
                            label = "添加",
                            selected = false,
                            onClick = { showAddCategoryDialog = true },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }

                if (uiState.sortMode == SortMode.MANUAL_DRAG) {
                    Text(
                        text = "按住卡片右侧拖拽手柄即可上下调整顺序",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChronoTheme.colors.accent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val tab = HomeTab.entries[page]
                    val tabItems = uiState.itemsForTab(tab)
                    TimerListPage(
                        tab = tab,
                        items = tabItems,
                        density = uiState.viewDensity,
                        isDragSortEnabled = uiState.sortMode == SortMode.MANUAL_DRAG,
                        globalPhotoActive = globalPhotoActive,
                        homeCardOpacity = prefs.homeCardOpacity,
                        showPerTimerBgOnHome = prefs.showPerTimerBgOnHome,
                        isDarkTheme = isDarkTheme,
                        onOpenDetail = onOpenDetail,
                        onCycleUnit = { viewModel.cycleUnit(it) },
                        onOpenQuickActions = { actionTarget = it },
                        onCreateTimer = onCreateTimer,
                        onReorder = { orderedIds -> viewModel.reorderTimers(orderedIds) }
                    )
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { name ->
                viewModel.addCategory(name)
                showAddCategoryDialog = false
            }
        )
    }

    actionTarget?.let { target ->
        TimerQuickActionSheet(
            timer = target,
            onDismiss = { actionTarget = null },
            onTogglePin = {
                viewModel.togglePin(target)
                actionTarget = null
            },
            onEdit = {
                actionTarget = null
                onEditTimer(target.id)
            },
            onArchive = {
                viewModel.archiveTimer(target)
                actionTarget = null
            },
            onDelete = {
                actionTarget = null
                deleteTarget = target
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "删除计时事件",
            message = "确定要永久删除「${target.title}」及其关联的里程碑和节点笔记吗？此操作无法撤销。",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteTimer(target)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun SortModeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = ChronoTheme.colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Spacer(modifier = Modifier.size(18.dp))
            }
        },
        onClick = onClick
    )
}

@Composable
private fun TimerListPage(
    tab: HomeTab,
    items: List<TimerWithCalculation>,
    density: ViewDensity,
    isDragSortEnabled: Boolean,
    globalPhotoActive: Boolean,
    homeCardOpacity: Float,
    showPerTimerBgOnHome: Boolean,
    isDarkTheme: Boolean,
    onOpenDetail: (Long) -> Unit,
    onCycleUnit: (TimerEvent) -> Unit,
    onOpenQuickActions: (TimerEvent) -> Unit,
    onCreateTimer: () -> Unit,
    onReorder: (List<Long>) -> Unit
) {
    if (items.isEmpty()) {
        EmptyTimerState(tab = tab, onCreateTimer = onCreateTimer)
        return
    }

    val listState = rememberLazyListState()
    val localItems = remember { mutableStateListOf<TimerWithCalculation>() }
    var draggingItemId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(items, draggingItemId) {
        if (draggingItemId == null) {
            localItems.clear()
            localItems.addAll(items)
        }
    }

    val spacing = if (density == ViewDensity.COMFORTABLE_CARD) 12.dp else 8.dp

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        itemsIndexed(
            items = localItems,
            key = { _, item -> item.timer.id }
        ) { index, item ->
            val isDragging = draggingItemId == item.timer.id
            val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp, label = "drag_elev")

            TimerCard(
                item = item,
                density = density,
                isDragSortEnabled = isDragSortEnabled,
                isDragging = isDragging,
                globalPhotoActive = globalPhotoActive,
                homeCardOpacity = homeCardOpacity,
                showPerTimerBgOnHome = showPerTimerBgOnHome,
                isDarkTheme = isDarkTheme,
                modifier = Modifier
                    .zIndex(if (isDragging) 10f else 0f)
                    .graphicsLayer {
                        if (isDragging) {
                            translationY = dragOffsetY
                            scaleX = 1.015f
                            scaleY = 1.015f
                            shadowElevation = elevation.toPx()
                        }
                    },
                onClick = { onOpenDetail(item.timer.id) },
                onLongClick = { onOpenQuickActions(item.timer) },
                onCycleUnit = { onCycleUnit(item.timer) },
                onMoreClick = { onOpenQuickActions(item.timer) },
                dragHandleModifier = if (isDragSortEnabled) {
                    Modifier.pointerInput(item.timer.id) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                draggingItemId = item.timer.id
                                dragOffsetY = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY += dragAmount
                                val currentIdx = localItems.indexOfFirst { it.timer.id == item.timer.id }
                                if (currentIdx == -1) return@detectVerticalDragGestures

                                val currentInfo = listState.layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.key == item.timer.id }
                                    ?: return@detectVerticalDragGestures
                                val center = currentInfo.offset + dragOffsetY + currentInfo.size / 2f

                                val targetInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                    info.key != item.timer.id &&
                                        center >= info.offset &&
                                        center <= info.offset + info.size
                                }
                                if (targetInfo != null) {
                                    val targetIdx = localItems.indexOfFirst { it.timer.id == targetInfo.key }
                                    if (targetIdx != -1 &&
                                        targetIdx != currentIdx &&
                                        localItems[currentIdx].timer.isPinned == localItems[targetIdx].timer.isPinned
                                    ) {
                                        val delta = targetInfo.offset - currentInfo.offset
                                        Collections.swap(localItems, currentIdx, targetIdx)
                                        dragOffsetY -= delta
                                    }
                                }
                            },
                            onDragEnd = {
                                val orderedIds = localItems.map { it.timer.id }
                                draggingItemId = null
                                dragOffsetY = 0f
                                onReorder(orderedIds)
                            },
                            onDragCancel = {
                                draggingItemId = null
                                dragOffsetY = 0f
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
        }
    }
}

/**
 * Strict Anti-Clutter Card (at most 3 visual focal points):
 * 1. Title + category/pin badge
 * 2. Large tabular hero counter with semantic prefix (tap to cycle unit in place)
 * 3. Subtle visual cue: thin ChronoRulerProgressBar if enabled, else concise date hint
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimerCard(
    item: TimerWithCalculation,
    density: ViewDensity,
    isDragSortEnabled: Boolean,
    isDragging: Boolean,
    globalPhotoActive: Boolean,
    homeCardOpacity: Float,
    showPerTimerBgOnHome: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCycleUnit: () -> Unit,
    onMoreClick: () -> Unit
) {
    val timer = item.timer
    val calc = item.calculation
    val isEnded = calc.isEnded
    val cardAlpha = if (isEnded) 0.58f else 1.0f

    // 3-Tier Visual Hierarchy:
    // - Top Layer: Per-timer override cards (when enabled) render 100% opaque with 1.5.dp isolation border
    // - Middle Layer: Default-following cards render semi-transparent paper surface over global photos
    val hasPerTimerOverride = showPerTimerBgOnHome && timer.background.mode != BackgroundMode.FOLLOW_GLOBAL
    val customPalette = when {
        hasPerTimerOverride && timer.background.mode == BackgroundMode.PHOTO ->
            ContrastUtils.resolveSurfacePaletteForPhoto(
                photoPath = timer.background.photoPath,
                scrimOpacity = timer.background.scrimOpacity
            )
        hasPerTimerOverride && timer.background.mode == BackgroundMode.SOLID_COLOR ->
            ContrastUtils.resolveSurfacePaletteForSolid(timer.background.solidColorArgb ?: 0xFFFAF9F6L)
        else -> null
    }

    val cardBgColor = when {
        hasPerTimerOverride -> Color.Transparent // drawn 100% opaque by TimerCardBackgroundBackdrop
        globalPhotoActive -> (if (isDarkTheme) DarkInkSurface else WarmOffWhite).copy(alpha = homeCardOpacity)
        else -> ChronoTheme.colors.paperSurface
    }

    val borderColor = when {
        isDragging -> ChronoTheme.colors.accent
        hasPerTimerOverride -> customPalette?.border ?: ChronoTheme.colors.hairline
        else -> ChronoTheme.colors.hairline
    }
    val borderWidth = if (isDragging || hasPerTimerOverride) 1.5.dp else 1.dp
    val cardElevation = if (hasPerTimerOverride && globalPhotoActive && !isDragging) 2.dp else 0.dp

    val titleColor = customPalette?.primaryText ?: MaterialTheme.colorScheme.onSurface
    val mutedColor = customPalette?.secondaryText ?: ChronoTheme.colors.mutedText
    val chipBgColor = customPalette?.chipContainer ?: MaterialTheme.colorScheme.surfaceVariant
    val heroText = calc.unitDisplay(timer.preferredUnit)
    val accentForCard = when {
        isEnded -> mutedColor
        customPalette != null && calc.effectiveType == TimerType.COUNTDOWN -> customPalette.accent
        customPalette != null -> customPalette.primaryText
        calc.effectiveType == TimerType.COUNTDOWN -> ChronoTheme.colors.accent
        else -> MaterialTheme.colorScheme.primary
    }

    val showProgressCue = TimerModuleType.PROGRESS_BAR in timer.enabledModules && calc.progressPercent != null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = ChronoCardShape,
        color = cardBgColor,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = cardElevation
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (hasPerTimerOverride) {
                TimerCardBackgroundBackdrop(
                    background = timer.background,
                    modifier = Modifier.matchParentSize()
                )
            }

            if (density == ViewDensity.COMFORTABLE_CARD) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Focal Point 1: Title + Category / Pin badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (timer.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "已置顶",
                                    tint = customPalette?.accent ?: ChronoTheme.colors.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = timer.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            item.details.category?.let { category ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = chipBgColor
                                ) {
                                    Text(
                                        text = category.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (isDragSortEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.DragHandle,
                                contentDescription = "拖拽排序",
                                tint = mutedColor,
                                modifier = dragHandleModifier
                                    .padding(start = 8.dp)
                                    .size(24.dp)
                            )
                        } else {
                            IconButton(
                                onClick = onMoreClick,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "更多操作",
                                    tint = mutedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Focal Point 2: Hero time counter with semantic prefix (tap in-place to cycle unit)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCycleUnit),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (calc.prefixLabel.isNotEmpty()) {
                            Text(
                                text = calc.prefixLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = mutedColor,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        val heroDisplay = DateFormatters.formatHeroDisplayText(heroText)
                        val comfortableFontSize = when {
                            heroText.length <= 8 -> 36.sp
                            heroText.length <= 13 -> 28.sp
                            else -> 22.sp
                        }
                        val comfortableLineHeight = when {
                            heroText.length <= 8 -> 42.sp
                            heroText.length <= 13 -> 34.sp
                            else -> 28.sp
                        }
                        Text(
                            text = heroDisplay,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = comfortableFontSize,
                                lineHeight = comfortableLineHeight,
                                fontFeatureSettings = TabularNumericFeature,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = accentForCard,
                            maxLines = 2
                        )
                    }

                    // Focal Point 3: Thin ruler progress bar OR concise date line
                    if (showProgressCue) {
                        val pct = (calc.progressPercent ?: 0.0).toFloat() / 100f
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ChronoRulerProgressBar(
                                progress = pct,
                                accentColor = accentForCard,
                                trackColor = if (customPalette != null) mutedColor.copy(alpha = 0.35f) else ChronoTheme.colors.hairline,
                                tickColor = mutedColor.copy(alpha = 0.45f),
                                height = 14.dp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = DateFormatters.formatShortDate(timer.targetDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mutedColor
                                )
                                Text(
                                    text = calc.progressFormatted.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mutedColor
                                )
                            }
                        }
                    } else {
                        val suffix = if (calc.isAutoConverted) " · 已自动转为正计时" else ""
                        val dateLabel = if (timer.hasTimePrecision && timer.targetEpochMillis != null) {
                            DateFormatters.formatDateTime(timer.targetEpochMillis)
                        } else {
                            DateFormatters.formatShortDate(timer.targetDate)
                        }
                        Text(
                            text = "$dateLabel$suffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor
                        )
                    }
                }
            } else {
                // Compact list row density
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (timer.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "已置顶",
                                    tint = customPalette?.accent ?: ChronoTheme.colors.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = timer.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            item.details.category?.let { category ->
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedColor
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.clickable(onClick = onCycleUnit),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (calc.prefixLabel.isNotEmpty()) {
                                    Text(
                                        text = calc.prefixLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedColor
                                    )
                                }
                                val compactFontSize = when {
                                    heroText.length >= 14 -> 16.sp
                                    heroText.length >= 10 -> 18.sp
                                    else -> 20.sp
                                }
                                Text(
                                    text = DateFormatters.formatHeroDisplayText(heroText),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = compactFontSize,
                                        fontFeatureSettings = TabularNumericFeature
                                    ),
                                    color = accentForCard,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (isDragSortEnabled) {
                                Icon(
                                    imageVector = Icons.Outlined.DragHandle,
                                    contentDescription = "拖拽排序",
                                    tint = mutedColor,
                                    modifier = dragHandleModifier
                                        .padding(start = 4.dp)
                                        .size(22.dp)
                                )
                            }
                        }
                    }

                    if (showProgressCue) {
                        ChronoRulerProgressBar(
                            progress = (calc.progressPercent ?: 0.0).toFloat() / 100f,
                            accentColor = accentForCard,
                            trackColor = if (customPalette != null) mutedColor.copy(alpha = 0.35f) else ChronoTheme.colors.hairline,
                            tickColor = mutedColor.copy(alpha = 0.45f),
                            height = 10.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTimerState(
    tab: HomeTab,
    onCreateTimer: () -> Unit
) {
    val (title, subtitle) = when (tab) {
        HomeTab.ALL -> "卷轴尚空" to "点击右下角「+」，记录第一个重要时刻"
        HomeTab.COUNTDOWN -> "暂无倒计时" to "添加未来目标、考试或旅行日期"
        HomeTab.COUNTUP -> "暂无正计时" to "记录习惯坚持、纪念日或新的开始"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        StationeryCard(
            onClick = onCreateTimer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(ChronoTheme.colors.accent, CircleShape)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChronoTheme.colors.mutedText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimerQuickActionSheet(
    timer: TimerEvent,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ChronoTheme.colors.paperSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = timer.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

            SheetActionItem(
                label = if (timer.isPinned) "取消置顶" else "置顶到顶部",
                icon = Icons.Outlined.PushPin,
                onClick = onTogglePin
            )
            SheetActionItem(
                label = "编辑事件",
                icon = Icons.Outlined.Edit,
                onClick = onEdit
            )
            SheetActionItem(
                label = "移入历史归档",
                icon = Icons.Outlined.Archive,
                onClick = onArchive
            )
            SheetActionItem(
                label = "永久删除",
                icon = Icons.Outlined.DeleteOutline,
                tint = ChronoTheme.colors.accent,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun SheetActionItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(text = label, color = tint, style = MaterialTheme.typography.bodyLarge)
        },
        leadingContent = {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}
