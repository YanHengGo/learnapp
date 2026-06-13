package com.learn.app.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.learn.app.core.model.Child
import com.learn.app.feature.daily.DailyScreen
import com.learn.app.feature.summary.SummaryScreen
import com.learn.app.feature.tasks.TasksScreen
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    childId: String,
    onBack: () -> Unit,
    onChildSwitch: (newChildId: String) -> Unit,
    onLoggedOut: () -> Unit,
    onPrivacyPolicy: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val innerNavController = rememberNavController()
    val today = LocalDate.now().toString()

    val currentRoute = innerNavController.currentBackStackEntryAsState().value?.destination?.route
    val isAtStartDestination = currentRoute?.startsWith("daily") == true

    BackHandler(enabled = isAtStartDestination) {
        onBack()
    }

    val selectedTab = when {
        currentRoute?.startsWith("tasks") == true -> HomeTab.TASKS
        currentRoute?.startsWith("summary") == true -> HomeTab.SUMMARY
        else -> HomeTab.DAILY
    }

    HomeContent(
        uiState = uiState,
        childId = childId,
        selectedTab = selectedTab,
        activeTaskCount = uiState.activeTaskCount,
        onShowSwitcher = viewModel::onShowSwitcher,
        onShowLogoutConfirm = viewModel::onShowLogoutConfirm,
        onTabDailyClick = {
            viewModel.onTabSelected(HomeTab.DAILY)
            innerNavController.navigateToTab("daily/$childId")
        },
        onTabTasksClick = {
            viewModel.onTabSelected(HomeTab.TASKS)
            innerNavController.navigateToTab("tasks/$childId")
        },
        onTabSummaryClick = {
            viewModel.onTabSelected(HomeTab.SUMMARY)
            innerNavController.navigateToTab("summary/$childId")
        },
        onDismissSwitcher = viewModel::onDismissSwitcher,
        onChildSelect = { newChildId ->
            viewModel.onDismissSwitcher()
            onChildSwitch(newChildId)
        },
        onDismissLogoutConfirm = viewModel::onDismissLogoutConfirm,
        onLogout = { viewModel.onLogout(onLoggedOut) },
        onPrivacyPolicy = onPrivacyPolicy,
        onErrorDismiss = viewModel::onErrorDismiss,
    ) { paddingValues ->
        NavHost(
            navController = innerNavController,
            startDestination = "daily/$childId",
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            composable("daily/{childId}") {
                DailyScreen(
                    childId = childId,
                    date = today,
                    onBack = onBack,
                )
            }
            composable("tasks/{childId}") {
                TasksScreen(
                    childId = childId,
                    onBack = onBack,
                )
            }
            composable("summary/{childId}") {
                SummaryScreen(
                    childId = childId,
                    onBack = onBack,
                    onDaySelected = { date ->
                        innerNavController.navigate("daily_detail/$childId/$date")
                    },
                )
            }
            composable("daily_detail/{childId}/{date}") { backStackEntry ->
                val date = backStackEntry.arguments?.getString("date") ?: today
                DailyScreen(
                    childId = childId,
                    date = date,
                    onBack = { innerNavController.popBackStack() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(
    uiState: HomeUiState,
    childId: String,
    selectedTab: HomeTab,
    activeTaskCount: Int = 0,
    onShowSwitcher: () -> Unit,
    onShowLogoutConfirm: () -> Unit,
    onTabDailyClick: () -> Unit,
    onTabTasksClick: () -> Unit,
    onTabSummaryClick: () -> Unit,
    onDismissSwitcher: () -> Unit,
    onChildSelect: (String) -> Unit,
    onDismissLogoutConfirm: () -> Unit,
    onLogout: () -> Unit,
    onPrivacyPolicy: () -> Unit = {},
    onErrorDismiss: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onErrorDismiss()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    TextButton(onClick = onShowSwitcher) {
                        Text(text = uiState.selectedChildName.ifBlank { "..." })
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "子どもを切り替え")
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onShowLogoutConfirm,
                        modifier = Modifier.testTag("logoutButton"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "ログアウト")
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "メニュー")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("プライバシーポリシー") },
                            onClick = {
                                menuExpanded = false
                                onPrivacyPolicy()
                            },
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                val dailySelected = selectedTab == HomeTab.DAILY
                val tasksSelected = selectedTab == HomeTab.TASKS
                val summarySelected = selectedTab == HomeTab.SUMMARY

                val dailyTint by animateColorAsState(
                    if (dailySelected) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                    animationSpec = tween(300), label = "dailyTint",
                )
                val tasksTint by animateColorAsState(
                    if (tasksSelected) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                    animationSpec = tween(300), label = "tasksTint",
                )
                val summaryTint by animateColorAsState(
                    if (summarySelected) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                    animationSpec = tween(300), label = "summaryTint",
                )

                NavigationBarItem(
                    selected = dailySelected,
                    onClick = onTabDailyClick,
                    icon = {
                        Icon(
                            imageVector = if (dailySelected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = dailyTint,
                        )
                    },
                    label = { Text("日々") },
                )
                NavigationBarItem(
                    selected = tasksSelected,
                    onClick = onTabTasksClick,
                    icon = {
                        BadgedBox(
                            badge = {
                                if (activeTaskCount > 0) {
                                    Badge { Text(activeTaskCount.toString()) }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (tasksSelected) Icons.Filled.Assignment else Icons.Outlined.Assignment,
                                contentDescription = null,
                                tint = tasksTint,
                            )
                        }
                    },
                    label = { Text("タスク") },
                )
                NavigationBarItem(
                    selected = summarySelected,
                    onClick = onTabSummaryClick,
                    icon = {
                        Icon(
                            imageVector = if (summarySelected) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                            contentDescription = null,
                            tint = summaryTint,
                        )
                    },
                    label = { Text("集計") },
                )
            }
        },
    ) { paddingValues ->
        content(paddingValues)
    }

    if (uiState.showSwitcher) {
        ChildSwitcherDialog(
            children = uiState.children,
            currentChildId = childId,
            onSelect = onChildSelect,
            onDismiss = onDismissSwitcher,
        )
    }

    if (uiState.showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = onDismissLogoutConfirm,
            title = { Text("ログアウト") },
            text = { Text("ログアウトしますか？") },
            confirmButton = {
                TextButton(onClick = onLogout) {
                    Text("ログアウト")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissLogoutConfirm) {
                    Text("キャンセル")
                }
            },
        )
    }
}

private fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun ChildSwitcherDialog(
    children: List<Child>,
    currentChildId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("子どもを切り替え") },
        text = {
            LazyColumn {
                items(children.size) { index ->
                    val child = children[index]
                    TextButton(
                        onClick = { onSelect(child.id) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = child.id != currentChildId,
                    ) {
                        Text(
                            text = if (child.id == currentChildId) "✓ ${child.name}" else child.name,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        },
    )
}
