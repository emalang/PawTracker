package com.example.pawtracker.model

data class Walk(
    val id: String = "",
    val petId: String = "",
    val duration: Long = 0,
    val steps: Int = 0,
    val date: String = ""
)