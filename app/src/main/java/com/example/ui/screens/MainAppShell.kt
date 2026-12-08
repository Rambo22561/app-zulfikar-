package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.SeedData
import com.example.data.local.TimetableSessionEntity
import com.example.domain.SchedulingEngine
import com.example.ui.theme.SsoTimetableTheme
import com.example.ui.viewmodel.ChatbotUiState
import com.example.ui.viewmodel.TimetableUiState
import com.example.ui.viewmodel.TimetableViewModel

const val ROUTE_TIMETABLE = "timetable"
const val ROUTE_INSIGHTS = "insights"
const val ROUTE_ASSISTANT = "assistant"

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    uiState: TimetableUiState,
    chatState: ChatbotUiState,
    viewModel: TimetableViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TIMETABLE
    val snackbarHostState = remember { SnackbarHostState() }

    var editingSession by remember { mutableStateOf<TimetableSessionEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showChatbotSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val navItems = listOf(
        NavItem(
            route = ROUTE_TIMETABLE,
            labelRes = R.string.nav_timetable,
            selectedIcon = Icons.Filled.CalendarToday,
            unselectedIcon = Icons.Outlined.CalendarToday
        ),
        NavItem(
            route = ROUTE_INSIGHTS,
            labelRes = R.string.nav_insights,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome,
            badgeCount = uiState.conflicts.size
        ),
        NavItem(
            route = ROUTE_ASSISTANT,
            labelRes = R.string.nav_assistant,
            selectedIcon = Icons.Filled.SmartToy,
            unselectedIcon = Icons.Outlined.SmartToy
        )
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                NavIconWithBadge(item = item, selected = selected)
                            },
                            label = { Text(stringResource(item.labelRes)) },
                            modifier = Modifier.testTag("nav_rail_${item.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Column {
                                Text(
                                    text = uiState.signedInFaculty?.name ?: stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.signedInFaculty?.let {
                                        "${it.department} • ${it.ssoBadgeId}"
                                    } ?: "Institutional SSO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.signOut() },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.action_sign_out)
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = { NavIconWithBadge(item = item, selected = selected) },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag("nav_bar_${item.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute != ROUTE_ASSISTANT) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (currentRoute == ROUTE_TIMETABLE) {
                                SmallFloatingActionButton(
                                    onClick = { showCreateSheet = true },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.testTag("fab_add_class")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.action_add_session)
                                    )
                                }
                            }
                            ExtendedFloatingActionButton(
                                onClick = { showChatbotSheet = true },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.SmartToy,
                                        contentDescription = "Open schedule chatbot"
                                    )
                                },
                                text = { Text("Ask Chatbot") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                                modifier = Modifier.testTag("fab_open_chatbot")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TIMETABLE
                    ) {
                        composable(ROUTE_TIMETABLE) {
                            TimetableScreen(
                                state = uiState,
                                onSelectDay = viewModel::selectDay,
                                onToggleMyClasses = viewModel::toggleMyClassesFilter,
                                onSelectSemester = viewModel::setActiveSemester,
                                onAutoOptimize = viewModel::autoOptimizeCurrentSemester,
                                onGenerateNextSemester = { viewModel.generateNextSemesterFromHistory("Spring 2027") },
                                onSessionClick = { editingSession = it },
                                onOpenInsights = { navigateTo(ROUTE_INSIGHTS) }
                            )
                        }
                        composable(ROUTE_INSIGHTS) {
                            InsightsAndResourcesScreen(
                                state = uiState,
                                onApplyRecommendation = viewModel::applyRecommendation,
                                onAutoOptimizeAll = viewModel::autoOptimizeCurrentSemester,
                                onSelectRoomCheckSlot = viewModel::setRoomCheckSlot
                            )
                        }
                        composable(ROUTE_ASSISTANT) {
                            UniversalChatbotScreen(
                                chatState = chatState,
                                isCloudAiConnected = uiState.isCloudAiConnected,
                                onSendQuery = viewModel::sendChatCommand,
                                onNavigateRoute = { target -> navigateTo(target) }
                            )
                        }
                    }

                    if (showCreateSheet || editingSession != null) {
                        SessionEditorSheet(
                            initialSession = editingSession,
                            activeSemester = uiState.activeSemester,
                            defaultFacultyId = uiState.signedInFaculty?.id ?: uiState.allFaculty.firstOrNull()?.id.orEmpty(),
                            allFaculty = uiState.allFaculty,
                            rooms = uiState.rooms,
                            existingSemesterSessions = uiState.semesterSessions,
                            onDismiss = {
                                showCreateSheet = false
                                editingSession = null
                            },
                            onSave = { updated ->
                                viewModel.saveSession(updated)
                                showCreateSheet = false
                                editingSession = null
                            },
                            onDelete = { target ->
                                viewModel.deleteSession(target)
                                showCreateSheet = false
                                editingSession = null
                            },
                            onToggleCancel = { target ->
                                viewModel.toggleCancelSession(target)
                                showCreateSheet = false
                                editingSession = null
                            }
                        )
                    }

                    if (showChatbotSheet) {
                        ChatbotBottomSheet(
                            chatState = chatState,
                            isCloudAiConnected = uiState.isCloudAiConnected,
                            activeSemester = uiState.activeSemester,
                            onDismiss = { showChatbotSheet = false },
                            onSendQuery = viewModel::sendChatCommand,
                            onNavigateRoute = { target -> navigateTo(target) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(item: NavItem, selected: Boolean) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.error) {
                    Text("${item.badgeCount}")
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(item.labelRes),
                modifier = Modifier.size(22.dp)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(item.labelRes),
            modifier = Modifier.size(22.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, showSystemUi = true, name = "Main Scaffold & Chatbot FAB")
@Composable
fun MainAppShellPreview() {
    val defaultSessions = SeedData.sessions.filter { it.semester == "Fall 2026" }
    val previewState = TimetableUiState(
        isLoading = false,
        signedInFaculty = SeedData.faculty.first(),
        allFaculty = SeedData.faculty,
        rooms = SeedData.rooms,
        allSessions = SeedData.sessions,
        semesterSessions = defaultSessions,
        conflicts = SchedulingEngine.detectConflicts(defaultSessions, SeedData.faculty, SeedData.rooms),
        totalScheduledHours = defaultSessions.sumOf { it.durationHours }
    )
    SsoTimetableTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = previewState.signedInFaculty?.name ?: "SSO Timetable",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${previewState.signedInFaculty?.department} • ${previewState.signedInFaculty?.ssoBadgeId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = true,
                        onClick = {},
                        icon = { Icon(Icons.Filled.CalendarToday, contentDescription = null) },
                        label = { Text("Timetable") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = {},
                        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                        label = { Text("Insights") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = {},
                        icon = { Icon(Icons.Outlined.SmartToy, contentDescription = null) },
                        label = { Text("Assistant") }
                    )
                }
            },
            floatingActionButton = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = {},
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Class")
                    }
                    ExtendedFloatingActionButton(
                        onClick = {},
                        icon = { Icon(Icons.Filled.SmartToy, contentDescription = null) },
                        text = { Text("Ask Chatbot") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                TimetableScreen(
                    state = previewState,
                    onSelectDay = {},
                    onToggleMyClasses = {},
                    onSelectSemester = {},
                    onAutoOptimize = {},
                    onGenerateNextSemester = {},
                    onSessionClick = {},
                    onOpenInsights = {}
                )
            }
        }
    }
}
