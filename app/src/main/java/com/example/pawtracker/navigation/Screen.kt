package com.example.pawtracker.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object PetProfile : Screen("pet_profile")
    object Nutrition : Screen("nutrition")
    object HealthRecords : Screen("health_records")
    object StepCounter : Screen("step_counter")
}
