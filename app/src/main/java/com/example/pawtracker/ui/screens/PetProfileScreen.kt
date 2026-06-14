package com.example.pawtracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pawtracker.viewmodel.PetViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetProfileScreen(navController: NavController,petViewModel: PetViewModel) {

    val isLoading = petViewModel.isLoading
    var expanded by remember { mutableStateOf(false) }

    var message by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        petViewModel.imageUri = uri
    }

    LaunchedEffect(Unit) {
        petViewModel.loadPets()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Button(
            onClick = {
                navController.popBackStack()
            },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text("Natrag")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "🐶 Moj ljubimac",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (petViewModel.imageUri != null) {
                    AsyncImage(
                        model = petViewModel.imageUri,
                        contentDescription = "Slika ljubimca",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Text(
                        text = "🐾",
                        style = MaterialTheme.typography.displayLarge
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (petViewModel.name.isNotEmpty()) petViewModel.name else "Novi ljubimac",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = if (petViewModel.type.isNotEmpty()) petViewModel.type else "Unesite podatke o ljubimcu",
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        imagePicker.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📷 Odaberi sliku")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = {
                expanded = !expanded
            }
        ) {
            OutlinedTextField(
                value = petViewModel.selectedPet?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Odaberi ljubimca") },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {
                petViewModel.pets.forEach { pet ->
                    DropdownMenuItem(
                        text = {
                            Text("${pet.name} (${pet.type})")
                        },
                        onClick = {
                            petViewModel.selectPet(pet)
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                petViewModel.clearPetForm()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("➕ Novi ljubimac")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else{

            OutlinedTextField(
                value = petViewModel.name,
                onValueChange = {
                    petViewModel.name = it
                },
                label = { Text("Ime ljubimca") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = petViewModel.type,
                onValueChange = {
                    petViewModel.type = it
                },
                label = { Text("Vrsta") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = petViewModel.gender,
                onValueChange = {
                    petViewModel.gender = it
                },
                label = { Text("Spol") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = petViewModel.birthDate,
                onValueChange = {
                    petViewModel.birthDate = it
                },
                label = { Text("Datum rođenja") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = petViewModel.weight,
                onValueChange = {
                    petViewModel.weight = it
                },
                label = { Text("Težina (kg)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = petViewModel.height,
                onValueChange = {
                    petViewModel.height = it
                },
                label = { Text("Visina (cm)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    petViewModel.savePet()
                    message = "Podaci su spremljeni."
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Spremi promjene")
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (message.isNotEmpty()) {
                Text(message)
            }
        }
    }
}



