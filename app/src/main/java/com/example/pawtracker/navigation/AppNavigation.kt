package com.example.pawtracker.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.example.pawtracker.ui.screens.*
import com.example.pawtracker.viewmodel.PetViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val petViewModel: PetViewModel = viewModel()

    val bottomItems = listOf(
        Screen.Home,
        Screen.Nutrition,
        Screen.HealthRecords,
        Screen.StepCounter
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val currentRoute =
                    navController.currentBackStackEntryAsState().value?.destination?.route

                bottomItems.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(
                                when (screen) {
                                    Screen.Home -> "🏠"
                                    Screen.Nutrition -> "🍖"
                                    Screen.HealthRecords -> "🩺"
                                    Screen.StepCounter -> "🚶"
                                    else -> ""
                                }
                            )
                        },
                        label = {
                            Text(
                                when (screen) {
                                    Screen.Home -> "Home"
                                    Screen.Nutrition -> "Obroci"
                                    Screen.HealthRecords -> "Zdravlje"
                                    Screen.StepCounter -> "Šetnja"
                                    else -> ""
                                }
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(navController, petViewModel)
            }

            composable(Screen.PetProfile.route) {
                PetProfileScreen(navController, petViewModel)
            }

            composable(Screen.Nutrition.route) {
                NutritionScreen(navController, petViewModel)
            }

            composable(Screen.HealthRecords.route) {
                HealthRecordsScreen(navController, petViewModel)
            }

            composable(Screen.StepCounter.route) {
                StepCounterScreen(navController, petViewModel)
            }
        }
    }
}