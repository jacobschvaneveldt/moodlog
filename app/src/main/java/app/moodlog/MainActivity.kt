package app.moodlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.moodlog.ui.MoodViewModel
import app.moodlog.ui.history.HistoryScreen
import app.moodlog.ui.insights.InsightsScreen
import app.moodlog.ui.log.LogScreen
import app.moodlog.ui.settings.SettingsScreen
import app.moodlog.ui.theme.MoodLogTheme
import app.moodlog.ui.update.UpdateDialog
import app.moodlog.update.Updater

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val container = (application as MoodLogApp).container
        val repository = container.repository
        setContent {
            MoodLogTheme {
                val vm: MoodViewModel = viewModel(factory = MoodViewModel.factory(repository))
                MoodLogNav(vm, container.updater)
                UpdateDialog(container.updater)
            }
        }
    }
}

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Log("log", "Log", Icons.Filled.AddCircle),
    History("history", "History", Icons.AutoMirrored.Filled.List),
    Insights("insights", "Insights", Icons.Filled.Insights),
    Settings("settings", "Settings", Icons.Filled.Settings),
}

@Composable
private fun MoodLogNav(vm: MoodViewModel, updater: Updater) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = current?.hierarchy?.any { it.route?.substringBefore('?') == tab.route } == true,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = Tab.Log.route, modifier = Modifier.padding(padding)) {
            composable(Tab.Log.route) {
                LogScreen(vm, entryId = null, onDone = null)
            }
            composable(
                "edit/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                LogScreen(vm, entryId = entry.arguments?.getString("id"), onDone = { nav.popBackStack() })
            }
            composable(Tab.History.route) {
                HistoryScreen(vm, onEdit = { nav.navigate("edit/$it") })
            }
            composable(Tab.Insights.route) { InsightsScreen(vm) }
            composable(Tab.Settings.route) { SettingsScreen(vm, updater) }
        }
    }
}
