package app.onday.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun OndayApp() {
    OndayTheme {
        val nav = rememberNavController()
        NavHost(navController = nav, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    onAdd = { nav.navigate("edit/new") },
                    onOpen = { id -> nav.navigate("edit/$id") },
                    onSettings = { nav.navigate("settings") },
                )
            }
            composable("edit/{id}") { entry ->
                val id = entry.arguments?.getString("id")
                EditEntryScreen(
                    entryId = if (id == null || id == "new") null else id,
                    onDone = { nav.popBackStack() },
                )
            }
            composable("settings") {
                SettingsScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}
