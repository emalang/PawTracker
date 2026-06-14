package com.example.pawtracker.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawtracker.model.Meal
import com.example.pawtracker.repository.MealRepository
import kotlinx.coroutines.launch

class MealViewModel : ViewModel() {

    private val repository = MealRepository()

    var meals by mutableStateOf<List<Meal>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    fun loadMeals(petId: String) {
        viewModelScope.launch {
            isLoading = true
            meals = repository.getMealsForPet(petId)
            isLoading = false
        }
    }

    fun saveMeal(
        editingMealId: String?,
        petId: String,
        mealType: String,
        foodType: String,
        amount: String,
        date: String,
        time: String,
        note: String
    ) {
        viewModelScope.launch {
            val mealData = hashMapOf<String, Any>(
                "petId" to petId,
                "mealType" to mealType,
                "foodType" to foodType,
                "amount" to amount,
                "date" to date,
                "time" to time,
                "note" to note,
                "completed" to false,
                "timestamp" to System.currentTimeMillis()
            )

            if (editingMealId == null) {
                repository.addMeal(mealData)
            } else {
                repository.updateMeal(editingMealId, mealData)
            }

            loadMeals(petId)
        }
    }

    fun deleteMeal(mealId: String, petId: String) {
        viewModelScope.launch {
            repository.deleteMeal(mealId)
            loadMeals(petId)
        }
    }
}