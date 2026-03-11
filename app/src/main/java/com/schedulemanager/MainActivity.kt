package com.schedulemanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.schedulemanager.data.model.ThemeMode
import com.schedulemanager.data.repository.PreferencesRepository
import com.schedulemanager.ui.calendar.CalendarScreen
import com.schedulemanager.ui.dashboard.DashboardScreen
import com.schedulemanager.ui.scheduleform.ScheduleFormScreen
import com.schedulemanager.ui.schedulelist.ScheduleListScreen
import com.schedulemanager.ui.settings.SettingsScreen
import com.schedulemanager.ui.theme.ScheduleManagerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var preferencesRepository: PreferencesRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by preferencesRepository.getThemeMode().collectAsState(initial = ThemeMode.SYSTEM)
            val systemInDarkTheme = isSystemInDarkTheme()
            
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemInDarkTheme
            }
            
            ScheduleManagerTheme(darkTheme = darkTheme) {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    
    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController = navController)
        }
    ) { innerPadding ->
        NavigationGraph(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
fun NavigationGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToScheduleForm = {
                    navController.navigate(Screen.ScheduleForm.route)
                }
            )
        }
        
        composable(Screen.Schedules.route) {
            ScheduleListScreen(
                onNavigateToScheduleForm = {
                    navController.navigate(Screen.ScheduleForm.route)
                }
            )
        }
        
        composable(Screen.Calendar.route) {
            CalendarScreen(
                onScheduleClick = { scheduleId ->
                    navController.navigate(Screen.ScheduleForm.createRoute(scheduleId))
                },
                onAddScheduleClick = {
                    navController.navigate(Screen.ScheduleForm.route)
                }
            )
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen()
        }
        
        composable(
            route = Screen.ScheduleForm.routeWithArgs,
            arguments = listOf(
                navArgument("scheduleId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern = "schedulemanager://schedule/{scheduleId}"
                }
            )
        ) { backStackEntry ->
            val scheduleId = backStackEntry.arguments?.getLong("scheduleId")
            ScheduleFormScreen(
                scheduleId = if (scheduleId == -1L) null else scheduleId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    
    // Only show bottom navigation for main screens, not for ScheduleForm
    val showBottomBar = currentDestination?.route in listOf(
        Screen.Dashboard.route,
        Screen.Schedules.route,
        Screen.Calendar.route,
        Screen.Settings.route
    )
    
    if (showBottomBar) {
        NavigationBar {
            bottomNavItems.forEach { screen ->
                NavigationBarItem(
                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                    label = { Text(screen.title) },
                    selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                    onClick = {
                        navController.navigate(screen.route) {
                            // Pop up to the start destination of the graph to
                            // avoid building up a large stack of destinations
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            // Avoid multiple copies of the same destination when
                            // reselecting the same item
                            launchSingleTop = true
                            // Restore state when reselecting a previously selected item
                            restoreState = true
                        }
                    }
                )
            }
        }
    }
}

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Filled.Dashboard)
    object Schedules : Screen("schedules", "Schedules", Icons.Filled.List)
    object Calendar : Screen("calendar", "Calendar", Icons.Filled.CalendarMonth)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings)
    
    object ScheduleForm : Screen("schedule_form", "Schedule Form", Icons.Filled.Dashboard) {
        const val routeWithArgs = "schedule_form?scheduleId={scheduleId}"
        fun createRoute(scheduleId: Long) = "schedule_form?scheduleId=$scheduleId"
    }
}

private val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Schedules,
    Screen.Calendar,
    Screen.Settings
)
