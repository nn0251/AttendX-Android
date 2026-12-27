package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.account.AccountBackupScreen
import com.example.ui.screens.bunk.BunkCalculatorScreen
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.exams.ExamsScreen
import com.example.ui.screens.holidays.HolidaysVacationsScreen
import com.example.ui.screens.more.MoreScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.stats.StatisticsScreen
import com.example.ui.screens.subjects.SubjectDetailScreen
import com.example.ui.screens.subjects.SubjectsScreen
import com.example.ui.screens.timetable.TimetableScreen
import kotlinx.coroutines.flow.collectLatest

enum class PrimaryTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    CALENDAR("Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TIMETABLE("Timetable", Icons.Filled.Schedule, Icons.Outlined.Schedule),
    SUBJECTS("Subjects", Icons.Filled.School, Icons.Outlined.School)
}

enum class AppScreen {
    HOME,
    CALENDAR,
    TIMETABLE,
    SUBJECTS,
    MORE,
    STATISTICS,
    PLANNER,
    EXAMS,
    HOLIDAYS,
    ACCOUNT,
    SETTINGS,
    SUBJECT_DETAIL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: AttendanceViewModel
) {
    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var previousScreenBeforeDetail by remember { mutableStateOf(AppScreen.SUBJECTS) }
    var detailSubjectId by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.uiMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val goBack: () -> Unit = {
        currentScreen = when (currentScreen) {
            AppScreen.STATISTICS,
            AppScreen.PLANNER,
            AppScreen.EXAMS,
            AppScreen.HOLIDAYS,
            AppScreen.ACCOUNT,
            AppScreen.SETTINGS -> AppScreen.MORE
            AppScreen.SUBJECT_DETAIL -> previousScreenBeforeDetail
            AppScreen.MORE,
            AppScreen.CALENDAR,
            AppScreen.TIMETABLE,
            AppScreen.SUBJECTS -> AppScreen.HOME
            AppScreen.HOME -> AppScreen.HOME
        }
    }

    if (currentScreen != AppScreen.HOME) {
        BackHandler(onBack = goBack)
    }

    val openSubjectDetail: (Long) -> Unit = { subjectId ->
        previousScreenBeforeDetail = currentScreen
        detailSubjectId = subjectId
        currentScreen = AppScreen.SUBJECT_DETAIL
    }

    val isPrimaryScreen = currentScreen in listOf(
        AppScreen.HOME,
        AppScreen.CALENDAR,
        AppScreen.TIMETABLE,
        AppScreen.SUBJECTS
    )

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentScreen) {
                            AppScreen.HOME -> "AttendX"
                            AppScreen.CALENDAR -> "Calendar"
                            AppScreen.TIMETABLE -> "Timetable"
                            AppScreen.SUBJECTS -> "Subjects"
                            AppScreen.MORE -> "More"
                            AppScreen.STATISTICS -> "Statistics"
                            AppScreen.PLANNER -> "Attendance Planner"
                            AppScreen.EXAMS -> "Examinations"
                            AppScreen.HOLIDAYS -> "Holidays & Vacations"
                            AppScreen.ACCOUNT -> "Account & Backup"
                            AppScreen.SETTINGS -> "Settings"
                            AppScreen.SUBJECT_DETAIL -> "Subject Details"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    if (!isPrimaryScreen) {
                        IconButton(
                            onClick = goBack,
                            modifier = Modifier.testTag("top_app_bar_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (isPrimaryScreen) {
                        IconButton(
                            onClick = { currentScreen = AppScreen.MORE },
                            modifier = Modifier.testTag("top_app_bar_more_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = "More tools and settings"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isPrimaryScreen && !isImeVisible,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(180)) { it / 2 }
            ) {
                FloatingBottomNavBar(
                    currentScreen = currentScreen,
                    onSelectTab = { tab -> currentScreen = AppScreen.valueOf(tab.name) }
                )
            }
        }
    ) { innerPadding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()

        when (currentScreen) {
            AppScreen.HOME -> DashboardScreen(
                viewModel = viewModel,
                onNavigateToTimetable = { currentScreen = AppScreen.TIMETABLE },
                onNavigateToSubjects = { currentScreen = AppScreen.SUBJECTS },
                onNavigateToExams = { currentScreen = AppScreen.EXAMS },
                onOpenSubjectDetail = openSubjectDetail,
                modifier = modifier
            )
            AppScreen.CALENDAR -> CalendarScreen(
                viewModel = viewModel,
                onNavigateToHolidays = { currentScreen = AppScreen.HOLIDAYS },
                onNavigateToExams = { currentScreen = AppScreen.EXAMS },
                modifier = modifier
            )
            AppScreen.TIMETABLE -> TimetableScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.SUBJECTS -> SubjectsScreen(
                viewModel = viewModel,
                onOpenSubjectDetail = openSubjectDetail,
                modifier = modifier
            )
            AppScreen.MORE -> MoreScreen(
                viewModel = viewModel,
                onOpenStatistics = { currentScreen = AppScreen.STATISTICS },
                onOpenPlanner = { currentScreen = AppScreen.PLANNER },
                onOpenExams = { currentScreen = AppScreen.EXAMS },
                onOpenHolidays = { currentScreen = AppScreen.HOLIDAYS },
                onOpenAccount = { currentScreen = AppScreen.ACCOUNT },
                onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                modifier = modifier
            )
            AppScreen.STATISTICS -> StatisticsScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.PLANNER -> BunkCalculatorScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.EXAMS -> ExamsScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.HOLIDAYS -> HolidaysVacationsScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.ACCOUNT -> AccountBackupScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.SETTINGS -> SettingsScreen(
                viewModel = viewModel,
                modifier = modifier
            )
            AppScreen.SUBJECT_DETAIL -> {
                val id = detailSubjectId
                if (id != null) {
                    SubjectDetailScreen(
                        subjectId = id,
                        viewModel = viewModel,
                        onDeleted = { currentScreen = previousScreenBeforeDetail },
                        modifier = modifier
                    )
                } else {
                    SubjectsScreen(
                        viewModel = viewModel,
                        onOpenSubjectDetail = openSubjectDetail,
                        modifier = modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomNavBar(
    currentScreen: AppScreen,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("bottom_nav_bar")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                PrimaryTab.entries.forEach { tab ->
                    val screen = AppScreen.valueOf(tab.name)
                    val isSelected = currentScreen == screen
                    FloatingNavItem(
                        tab = tab,
                        isSelected = isSelected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    tab: PrimaryTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indicatorColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 180),
        label = "navIndicatorColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "navContentColor"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(indicatorColor)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("nav_item_${tab.name.lowercase()}")
    ) {
        Icon(
            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.title,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.title,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
