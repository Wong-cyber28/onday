package app.onday.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.onday.R

@Composable
fun OndayApp() {
    OndayTheme {
        val nav = rememberNavController()
        val backStack by nav.currentBackStackEntryAsState()
        val route = backStack?.destination?.route.orEmpty()
        val showBar = !route.startsWith("edit")
        val tab = when {
            route.startsWith("charts") -> "charts"
            route.startsWith("reports") -> "reports"
            route.startsWith("profile") -> "profile"
            else -> "home"
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (showBar) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
            bottomBar = {
                if (showBar) {
                    NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                            NavigationBarItem(
                                selected = tab == "home",
                                onClick = { nav.openTab("home") },
                                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_home)) },
                            )
                            NavigationBarItem(
                                selected = tab == "charts",
                                onClick = { nav.openTab("charts") },
                                icon = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_charts)) },
                            )
                            NavigationBarItem(
                                selected = false,
                                onClick = { nav.navigate("edit/new") },
                                icon = {
                                    FloatingActionButton(
                                        onClick = { nav.navigate("edit/new") },
                                        modifier = Modifier.size(48.dp),
                                        containerColor = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add))
                                    }
                                },
                                label = { Text("") },
                            )
                            NavigationBarItem(
                                selected = tab == "reports",
                                onClick = { nav.openTab("reports") },
                                icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_reports)) },
                            )
                            NavigationBarItem(
                                selected = tab == "profile",
                                onClick = { nav.openTab("profile") },
                                icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_profile)) },
                            )
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                composable("home") { HomeScreen(onOpen = { id -> nav.navigate("edit/$id") }) }
                composable("charts") { ChartsScreen() }
                composable("reports") { ReportsScreen() }
                composable("profile") { SettingsScreen() }
                composable("edit/{id}") { entry ->
                    val id = entry.arguments?.getString("id")
                    EditEntryScreen(
                        entryId = if (id == null || id == "new") null else id,
                        onDone = { nav.popBackStack() },
                    )
                }
            }
        }
    }
}

private fun androidx.navigation.NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
