package com.example.pawtracker.repository

import com.example.pawtracker.model.HealthRecord
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class HealthRepository {

    private val db = FirebaseFirestore.getInstance()

    suspend fun getRecordsForPet(petId: String): List<HealthRecord> {
        val result = db.collection("healthRecords")
            .whereEqualTo("petId", petId)
            .get()
            .await()

        return result.documents.map {
            HealthRecord(
                id = it.id,
                petId = it.getString("petId") ?: "",
                category = it.getString("category") ?: "",
                title = it.getString("title") ?: "",
                date = it.getString("date") ?: "",
                time = it.getString("time") ?: "",
                note = it.getString("note") ?: ""
            )
        }
    }

    suspend fun addRecord(recordData: HashMap<String, Any>) {
        db.collection("healthRecords")
            .add(recordData)
            .await()
    }

    suspend fun updateRecord(recordId: String, recordData: HashMap<String, Any>) {
        db.collection("healthRecords")
            .document(recordId)
            .set(recordData)
            .await()
    }

    suspend fun deleteRecord(recordId: String) {
        db.collection("healthRecords")
            .document(recordId)
            .delete()
            .await()
    }
}