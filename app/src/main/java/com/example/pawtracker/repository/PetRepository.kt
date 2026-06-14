package com.example.pawtracker.repository

import com.example.pawtracker.model.Pet
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class PetRepository {

    private val db = FirebaseFirestore.getInstance()

    suspend fun getAllPets(): List<Pet> {
        val result = db.collection("pets")
            .get()
            .await()

        return result.documents.map {
            Pet(
                id = it.id,
                name = it.getString("name") ?: "",
                type = it.getString("type") ?: "",
                gender = it.getString("gender") ?: "",
                birthDate = it.getString("birthDate") ?: "",
                weight = it.getString("weight") ?: "",
                height = it.getString("height") ?: "",
                imageUri = it.getString("imageUri") ?: ""
            )
        }
    }

    suspend fun addPet(petData: HashMap<String, Any>) {
        db.collection("pets")
            .add(petData)
            .await()
    }

    suspend fun updatePet(petId: String, petData: HashMap<String, Any>) {
        db.collection("pets")
            .document(petId)
            .set(petData)
            .await()
    }
}