package com.chronoscroll.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.ui.archive.ArchiveScreen
import com.chronoscroll.app.ui.archive.ArchiveViewModel
import com.chronoscroll.app.ui.background.GlobalBackgroundScreen
import com.chronoscroll.app.ui.background.GlobalBackgroundViewModel
import com.chronoscroll.app.ui.detail.TimerDetailScreen
import com.chronoscroll.app.ui.detail.TimerDetailViewModel
import com.chronoscroll.app.ui.editor.TimerEditorScreen
import com.chronoscroll.app.ui.editor.TimerEditorViewModel
import com.chronoscroll.app.ui.home.HomeScreen
import com.chronoscroll.app.ui.home.HomeViewModel
import com.chronoscroll.app.ui.settings.SettingsScreen
import com.chronoscroll.app.ui.settings.SettingsViewModel
import com.chronoscroll.app.ui.settings.WidgetManagementScreen
import com.chronoscroll.app.ui.settings.WidgetManagementViewModel

object ChronoRoutes {
    const val HOME = "home"
    const val EDITOR = "editor?timerId={timerId}"
    const val DETAIL = "detail/{timerId}"
    const val ARCHIVE = "archive"
    const val SETTINGS = "settings"
    const val GLOBAL_BACKGROUND = "global_background"
    const val WIDGET_MANAGEMENT = "widget_management"

    fun editor(timerId: Long? = null): String =
        if (timerId != null) "editor?timerId=$timerId" else "editor"

    fun detail(timerId: Long): String = "detail/$timerId"
}

@Composable
fun ChronoScrollNavHost(
    container: AppContainer,
    pendingOpenRequest: Pair<Long, Long>? = null,
    onPendingTimerHandled: () -> Unit = {},
    onIsHomeRouteChange: (Boolean) -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(currentRoute) {
        onIsHomeRouteChange(currentRoute == null || currentRoute == ChronoRoutes.HOME)
    }

    LaunchedEffect(pendingOpenRequest) {
        val timerId = pendingOpenRequest?.first
        if (timerId != null && timerId > 0L) {
            navController.navigate(ChronoRoutes.detail(timerId)) {
                popUpTo(ChronoRoutes.HOME) { inclusive = false }
            }
            onPendingTimerHandled()
        }
    }

    NavHost(
        navController = navController,
        startDestination = ChronoRoutes.HOME
    ) {
        composable(ChronoRoutes.HOME) {
            val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container))
            HomeScreen(
                viewModel = vm,
                onCreateTimer = { navController.navigate(ChronoRoutes.editor()) },
                onOpenDetail = { id -> navController.navigate(ChronoRoutes.detail(id)) },
                onEditTimer = { id -> navController.navigate(ChronoRoutes.editor(id)) },
                onOpenArchive = { navController.navigate(ChronoRoutes.ARCHIVE) },
                onOpenSettings = { navController.navigate(ChronoRoutes.SETTINGS) }
            )
        }

        composable(
            route = ChronoRoutes.EDITOR,
            arguments = listOf(
                navArgument("timerId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { entry ->
            val rawId = entry.arguments?.getLong("timerId") ?: -1L
            val editingId = rawId.takeIf { it > 0L }
            val vm: TimerEditorViewModel = viewModel(
                factory = TimerEditorViewModel.Factory(container, editingId)
            )
            TimerEditorScreen(
                viewModel = vm,
                onClose = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(
            route = ChronoRoutes.DETAIL,
            arguments = listOf(navArgument("timerId") { type = NavType.LongType })
        ) { entry ->
            val timerId = entry.arguments?.getLong("timerId") ?: return@composable
            val vm: TimerDetailViewModel = viewModel(
                key = "timer_detail_$timerId",
                factory = TimerDetailViewModel.Factory(container, timerId)
            )
            TimerDetailScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(ChronoRoutes.editor(id)) }
            )
        }

        composable(ChronoRoutes.ARCHIVE) {
            val vm: ArchiveViewModel = viewModel(factory = ArchiveViewModel.Factory(container))
            ArchiveScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ChronoRoutes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))
            SettingsScreen(
                viewModel = vm,
                container = container,
                onBack = { navController.popBackStack() },
                onOpenGlobalBackground = { navController.navigate(ChronoRoutes.GLOBAL_BACKGROUND) },
                onOpenWidgetManagement = { navController.navigate(ChronoRoutes.WIDGET_MANAGEMENT) }
            )
        }

        composable(ChronoRoutes.GLOBAL_BACKGROUND) {
            val vm: GlobalBackgroundViewModel = viewModel(
                factory = GlobalBackgroundViewModel.Factory(container)
            )
            GlobalBackgroundScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ChronoRoutes.WIDGET_MANAGEMENT) {
            val vm: WidgetManagementViewModel = viewModel(
                factory = WidgetManagementViewModel.Factory(container)
            )
            WidgetManagementScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
