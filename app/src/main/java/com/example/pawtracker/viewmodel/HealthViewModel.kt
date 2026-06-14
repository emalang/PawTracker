package com.example.pawtracker.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawtracker.model.HealthRecord
import com.example.pawtracker.repository.HealthRepository
import kotlinx.coroutines.launch

class HealthViewModel : ViewModel() {

    private val repository = HealthRepository()

    var records by mutableStateOf<List<HealthRecord>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    fun loadRecords(petId: String) {
        viewModelScope.launch {
            isLoading = true
            records = repository.getRecordsForPet(petId)
            isLoading = false
        }
    }

    fun saveRecord(
        editingRecordId: String?,
        petId: String,
        category: String,
        title: String,
        date: String,
        time: String,
        note: String
    ) {
        viewModelScope.launch {
            val recordData = hashMapOf<String, Any>(
                "petId" to petId,
                "category" to category,
                "title" to title,
                "date" to date,
                "time" to time,
                "note" to note,
                "completed" to false,
                "timestamp" to System.currentTimeMillis()
            )

            if (editingRecordId == null) {
                repository.addRecord(recordData)
            } else {
                repository.updateRecord(editingRecordId, recordData)
            }

            loadRecords(petId)
        }
    }

    fun deleteRecord(recordId: String, petId: String) {
        viewModelScope.launch {
            repository.deleteRecord(recordId)
            loadRecords(petId)
        }
    }
}