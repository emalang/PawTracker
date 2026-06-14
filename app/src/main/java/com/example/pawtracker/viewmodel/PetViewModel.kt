package com.example.pawtracker.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawtracker.model.Pet
import com.example.pawtracker.repository.PetRepository
import kotlinx.coroutines.launch
import android.net.Uri

class PetViewModel : ViewModel() {

    private val repository = PetRepository()

    var pets by mutableStateOf<List<Pet>>(emptyList())
        private set

    var selectedPet by mutableStateOf<Pet?>(null)
        private set

    var petId by mutableStateOf("")
        private set

    var name by mutableStateOf("")
    var type by mutableStateOf("")
    var gender by mutableStateOf("")
    var birthDate by mutableStateOf("")
    var weight by mutableStateOf("")
    var height by mutableStateOf("")

    var isLoading by mutableStateOf(false)
        private set
    var imageUri by mutableStateOf<Uri?>(null)

    fun loadPets() {
        viewModelScope.launch {
            isLoading = true

            pets = repository.getAllPets()

            if (selectedPet == null && pets.isNotEmpty()) {
                selectPet(pets.first())
            }

            isLoading = false
        }
    }

    fun selectPet(pet: Pet) {
        selectedPet = pet
        petId = pet.id
        name = pet.name
        type = pet.type
        gender = pet.gender
        birthDate = pet.birthDate
        weight = pet.weight
        height = pet.height
        imageUri = if (pet.imageUri.isNotEmpty()) Uri.parse(pet.imageUri) else null
    }

    fun clearPetForm() {
        selectedPet = null
        petId = ""
        name = ""
        type = ""
        gender = ""
        birthDate = ""
        weight = ""
        height = ""
        imageUri = null
    }

    fun savePet() {
        viewModelScope.launch {
            val petData = hashMapOf<String, Any>(
                "name" to name,
                "type" to type,
                "gender" to gender,
                "birthDate" to birthDate,
                "weight" to weight,
                "height" to height,
                "imageUri" to (imageUri?.toString() ?: "")
            )

            if (petId.isEmpty()) {
                repository.addPet(petData)
            } else {
                repository.updatePet(petId, petData)
            }

            loadPets()
        }
    }
}