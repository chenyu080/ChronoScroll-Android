package com.chronoscroll.app.ui.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.ui.components.ConfirmDeleteDialog
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ArchiveUiState(
    val items: List<Pair<TimerEvent, Category?>> = emptyList()
)

class ArchiveViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<ArchiveUiState> = combine(
        container.timerRepository.observeArchivedTimers(),
        container.categoryRepository.observeCategories()
    ) { archived, categories ->
        val map = categories.associateBy { it.id }
        ArchiveUiState(
            items = archived.map { timer -> timer to timer.categoryId?.let { map[it] } }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ArchiveUiState()
    )

    fun restore(timer: TimerEvent) {
        viewModelScope.launch {
            container.timerRepository.setArchived(timer.id, false)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun deletePermanently(timer: TimerEvent) {
        viewModelScope.launch {
            container.timerRepository.deleteTimer(timer.id)
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ArchiveViewModel(container) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<TimerEvent?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                title = { Text("历史归档", style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { innerPadding ->
        if (state.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Archive,
                        contentDescription = null,
                        tint = ChronoTheme.colors.mutedText,
                        modifier = Modifier.size(36.dp)
                    )
                    Text("暂无归档记录", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "归档后的计时事件会暂存于此，可随时恢复或永久删除。",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChronoTheme.colors.mutedText
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.items, key = { (timer, _) -> timer.id }) { (timer, category) ->
                    StationeryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = timer.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = buildString {
                                        append(if (timer.type == TimerType.COUNTDOWN) "倒计时" else "正计时")
                                        category?.let { append(" · ${it.name}") }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChronoTheme.colors.mutedText
                                )
                            }

                            Text(
                                text = "事件日期：${DateFormatters.formatChineseDate(timer.targetDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                            timer.archivedAtEpochMillis?.let { ts ->
                                Text(
                                    text = "归档于：${DateFormatters.formatDateTime(ts)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChronoTheme.colors.mutedText
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { deleteTarget = timer }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = ChronoTheme.colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = " 永久删除",
                                        color = ChronoTheme.colors.accent
                                    )
                                }
                                OutlinedButton(onClick = { viewModel.restore(timer) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(" 恢复")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "永久删除归档事件",
            message = "确定要永久删除「${target.title}」吗？关联的里程碑与笔记也会一并清除。",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deletePermanently(target)
                deleteTarget = null
            }
        )
    }
}
