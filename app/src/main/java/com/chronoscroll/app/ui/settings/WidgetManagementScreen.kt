package com.chronoscroll.app.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetTemplate
import com.chronoscroll.app.ui.components.SectionLabel
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.widget.config.WidgetConfigActivity
import com.chronoscroll.app.widget.receiver.Board4x2WidgetReceiver
import com.chronoscroll.app.widget.receiver.Focus2x2WidgetReceiver
import com.chronoscroll.app.widget.receiver.Ruler4x1WidgetReceiver
import com.chronoscroll.app.widget.receiver.Strip2x1WidgetReceiver
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class WidgetManagementUiState(
    val configs: List<WidgetConfig> = emptyList(),
    val templates: List<WidgetTemplate> = emptyList(),
    val timerTitles: Map<Long, String> = emptyMap()
)

class WidgetManagementViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<WidgetManagementUiState> = combine(
        container.widgetRepository.observeWidgetConfigs(),
        container.widgetRepository.observeTemplates(),
        container.timerRepository.observeActiveTimers()
    ) { configs, templates, timers ->
        WidgetManagementUiState(
            configs = configs,
            templates = templates,
            timerTitles = timers.associate { it.id to it.title }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WidgetManagementUiState()
    )

    init {
        pruneStaleWidgetInstances()
    }

    private fun pruneStaleWidgetInstances() {
        viewModelScope.launch {
            val ctx = container.appContext
            val awm = AppWidgetManager.getInstance(ctx)
            val activeIds = buildSet {
                listOf(
                    Strip2x1WidgetReceiver::class.java,
                    Focus2x2WidgetReceiver::class.java,
                    Ruler4x1WidgetReceiver::class.java,
                    Board4x2WidgetReceiver::class.java
                ).forEach { cls ->
                    awm.getAppWidgetIds(ComponentName(ctx, cls)).forEach { add(it) }
                }
            }
            val stored = container.widgetRepository.getAllWidgetConfigsOnce()
            var pruned = false
            stored.forEach { cfg ->
                if (cfg.appWidgetId !in activeIds) {
                    container.widgetRepository.deleteWidgetConfig(cfg.appWidgetId)
                    container.imageStorage.deleteWidgetCache(cfg.appWidgetId)
                    pruned = true
                }
            }
            if (pruned) {
                container.cleanupOrphanedBackgrounds()
            }
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch {
            container.widgetRepository.deleteTemplate(id)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WidgetManagementViewModel(container) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetManagementScreen(
    viewModel: WidgetManagementViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                title = { Text("桌面小组件管理", style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("已添加的小组件实例")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    if (state.configs.isEmpty()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("暂未配置桌面小组件", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "返回系统桌面长按空白处添加「时间卷轴」小组件（2×1 极简长条、2×2 单事件聚焦、4×1 时间标尺、4×2 多事件看板），添加后可在此集中编辑。",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                        }
                    } else {
                        state.configs.forEachIndexed { idx, cfg ->
                            val sizeLabel = when (cfg.sizeType) {
                                WidgetSizeType.STRIP_2X1 -> "极简长条 2×1"
                                WidgetSizeType.FOCUS_2X2 -> "单事件聚焦 2×2"
                                WidgetSizeType.RULER_4X1 -> "时间标尺 4×1"
                                WidgetSizeType.BOARD_4X2 -> "多事件看板 4×2"
                            }
                            val boundName = if (cfg.sizeType == WidgetSizeType.BOARD_4X2) {
                                cfg.boardSource.displayName
                            } else {
                                when {
                                    cfg.timerId == null -> "自动置顶事件"
                                    state.timerTitles[cfg.timerId] != null -> state.timerTitles[cfg.timerId]!!
                                    else -> "原事件已删除（点此重新绑定）"
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, cfg.appWidgetId)
                                            putExtra(WidgetConfigActivity.EXTRA_WIDGET_SIZE_TYPE, cfg.sizeType.name)
                                        }
                                        context.startActivity(intent)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Widgets,
                                        contentDescription = null,
                                        tint = ChronoTheme.colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text("$sizeLabel · ${cfg.preset.displayName}", style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = "绑定：$boundName（ID ${cfg.appWidgetId}）",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ChronoTheme.colors.mutedText
                                        )
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = "重新配置", tint = ChronoTheme.colors.mutedText)
                            }
                            if (idx < state.configs.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("我的自定义模板")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    if (state.templates.isEmpty()) {
                        Text(
                            text = "尚未保存自定义样式模板。配置小组件时点击「存为我的模板」即可跨组件一键复用。",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.mutedText,
                            modifier = Modifier.padding(18.dp)
                        )
                    } else {
                        state.templates.forEachIndexed { idx, tpl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(tpl.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "${tpl.preset.displayName} · 不透明度 ${(tpl.bgOpacity * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChronoTheme.colors.mutedText
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteTemplate(tpl.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "删除模板",
                                        tint = ChronoTheme.colors.mutedText
                                    )
                                }
                            }
                            if (idx < state.templates.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
