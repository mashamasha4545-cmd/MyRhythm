package com.example.myrhythm

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MyRhythmApp(
    viewModel: RhythmViewModel,
    authViewModel: AuthViewModel )  {
    RhythmTheme {
        val snackbar = remember { SnackbarHostState() }
        val message = viewModel.message
        LaunchedEffect(message) {
            if (message != null) {
                snackbar.showSnackbar(message)
                if (viewModel.message == message) viewModel.message = null
            }
        }
        BackHandler(enabled = viewModel.screen != "home" || viewModel.openedWorkout != null) {
            when {
                viewModel.openedWorkout != null -> viewModel.openedWorkout = null
                viewModel.screen == "create" -> viewModel.navigate("plan")
                else -> viewModel.navigate("home")
            }
        }
        Scaffold(containerColor = RhythmBackground,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar(containerColor = androidx.compose.ui.graphics.Color.White) {
                    val selected = if (viewModel.screen == "create") "plan" else viewModel.screen
                    listOf(
                        "home" to "Главная",
                        "plan" to "План",
                        "journal" to "Журнал",
                        "calendar" to "Календарь",
                        "profile" to "Профиль"
                    )
                        .forEach { (key, title) ->
                            NavigationBarItem(selected = selected == key,
                                onClick = { viewModel.navigate(key) },
                                icon = { RhythmIcon(key, if (selected == key) RhythmPurple else RhythmMuted) },
                                label = { Text(title, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = RhythmLilac))
                        }
                }
            }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).imePadding()) {
                when {
                    viewModel.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    viewModel.loadError -> Column(Modifier.align(Alignment.Center).padding(24.dp)) {
                        Text("Не удалось загрузить сохранённые данные.")
                        SecondaryButton("Повторить загрузку", viewModel::load)
                    }
                    else -> when (viewModel.screen) {
                        "plan" -> PlanScreen(viewModel)
                        "create" -> CreatePlanScreen(viewModel)
                        "journal" -> JournalScreen(viewModel)
                        "calendar" -> CalendarScreen(viewModel)
                        "profile" -> ProfileScreen(authViewModel)
                        else -> HomeScreen(viewModel)
                    }
                }
                if (viewModel.busy) {
                    // A modal layer prevents duplicate saves and changes during the disk transaction.
                    androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
                        Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
                            Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                CircularProgressIndicator(Modifier.size(24.dp))
                                Text("Сохраняем…")
                            }
                        }
                    }
                }
            }
        }
    }
}
