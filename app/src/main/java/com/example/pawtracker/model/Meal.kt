package com.example.pawtracker.model

data class Meal(
    val id: String = "",
    val petId: String = "",
    val mealType: String = "",
    val foodType: String = "",
    val amount: String = "",
    val date: String = "",
    val time: String = "",
    val note: String = ""
)