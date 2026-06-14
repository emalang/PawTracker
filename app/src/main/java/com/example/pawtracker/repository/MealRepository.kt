package com.example.pawtracker.repository

import com.example.pawtracker.model.Meal
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class MealRepository {

    private val db = FirebaseFirestore.getInstance()

    suspend fun getMealsForPet(petId: String): List<Meal> {
        val result = db.collection("meals")
            .whereEqualTo("petId", petId)
            .get()
            .await()

        return result.documents.map {
            Meal(
                id = it.id,
                petId = it.getString("petId") ?: "",
                mealType = it.getString("mealType") ?: "",
                foodType = it.getString("foodType") ?: "",
                amount = it.getString("amount") ?: "",
                date = it.getString("date") ?: "",
                time = it.getString("time") ?: "",
                note = it.getString("note") ?: ""
            )
        }
    }

    suspend fun addMeal(mealData: HashMap<String, Any>) {
        db.collection("meals")
            .add(mealData)
            .await()
    }

    suspend fun updateMeal(mealId: String, mealData: HashMap<String, Any>) {
        db.collection("meals")
            .document(mealId)
            .set(mealData)
            .await()
    }

    suspend fun deleteMeal(mealId: String) {
        db.collection("meals")
            .document(mealId)
            .delete()
            .await()
    }
}