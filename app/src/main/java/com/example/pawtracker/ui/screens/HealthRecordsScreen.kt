package com.example.pawtracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.pawtracker.model.HealthRecord
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawtracker.viewmodel.HealthViewModel
import com.example.pawtracker.viewmodel.PetViewModel
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.pawtracker.NotificationScheduler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthRecordsScreen(navController: NavController,petViewModel: PetViewModel) {



    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    val healthViewModel: HealthViewModel = viewModel()
    val records = healthViewModel.records
    val isLoading = healthViewModel.isLoading

    val selectedPetId = petViewModel.selectedPet?.id ?: ""
    val selectedPetName = petViewModel.selectedPet?.name ?: "Nema odabranog ljubimca"

    var showDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var editingRecordId by remember { mutableStateOf<String?>(null) }

    var category by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val datePickerState = rememberDatePickerState()
    val timePickerState = rememberTimePickerState(is24Hour = true)

    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    @SuppressLint("ServiceCast")
    fun showHealthNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )

            if (permission != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        val notification = NotificationCompat.Builder(context, "pawtracker_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("PawTracker veterinar")
            .setContentText("Zdravstveni zapis je spremljen kao podsjetnik.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        manager.notify(2, notification)
    }

    fun clearForm() {
        editingRecordId = null
        category = ""
        title = ""
        selectedDate = ""
        selectedTime = ""
        note = ""
    }

    LaunchedEffect(Unit) {
        if (selectedPetId.isNotEmpty()) {
            healthViewModel.loadRecords(selectedPetId)
        }
        val petsResult = db.collection("pets")
            .limit(1)
            .get()
            .await()

        if (!petsResult.isEmpty) {
            val pet = petsResult.documents[0]
            petViewModel.selectedPet?.id
            petViewModel.selectedPet?.name
        }
        healthViewModel.loadRecords(selectedPetId)


    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    clearForm()
                    showDialog = true
                }
            ) {
                Text("+")
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "🩺 Zdravlje",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Zapisi za: $selectedPetName",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                CircularProgressIndicator()
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(records) { record ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = 4.dp
                            )
                        ){
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = record.category,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("Naziv: ${record.title}")
                                Text("Termin: ${record.date} u ${record.time}")

                                if (record.note.isNotEmpty()) {
                                    Text("Bilješka: ${record.note}")
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            editingRecordId = record.id
                                            category = record.category
                                            title = record.title
                                            selectedDate = record.date
                                            selectedTime = record.time
                                            note = record.note
                                            showDialog = true
                                        }
                                    ) {
                                        Text("Uredi")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            healthViewModel.deleteRecord(record.id, selectedPetId)
                                        }
                                    ) {
                                        Text("Obriši")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text(
                    if (editingRecordId == null)
                        "Dodaj zdravstveni zapis"
                    else
                        "Uredi zdravstveni zapis"
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Kategorija") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Naziv") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (selectedDate.isEmpty())
                                "Odaberi datum"
                            else
                                "Datum: $selectedDate"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (selectedTime.isEmpty())
                                "Odaberi vrijeme"
                            else
                                "Vrijeme: $selectedTime"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Bilješka") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        healthViewModel.saveRecord(
                            editingRecordId = editingRecordId,
                            petId = selectedPetId,
                            category = category,
                            title = title,
                            date = selectedDate,
                            time = selectedTime,
                            note = note
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val permission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            )

                            if (permission != PackageManager.PERMISSION_GRANTED) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@TextButton
                            }
                        }
                        NotificationScheduler.scheduleNotification(
                            context = context,
                            date = selectedDate,
                            time = selectedTime,
                            title = "PawTracker veterinar",
                            message = "Podsjetnik: $category - $title."
                        )

                        clearForm()
                        showDialog = false
                    }
                ) {
                    Text("Spremi")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        clearForm()
                    }
                ) {
                    Text("Odustani")
                }
            }
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis

                        if (millis != null) {
                            val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                            selectedDate = formatter.format(Date(millis))
                        }

                        showDatePicker = false
                    }
                ) {
                    Text("Odaberi")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                    }
                ) {
                    Text("Odustani")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = {
                showTimePicker = false
            },
            title = {
                Text("Odaberi vrijeme")
            },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val hour = timePickerState.hour.toString().padStart(2, '0')
                        val minute = timePickerState.minute.toString().padStart(2, '0')

                        selectedTime = "$hour:$minute"
                        showTimePicker = false
                    }
                ) {
                    Text("Odaberi")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTimePicker = false
                    }
                ) {
                    Text("Odustani")
                }
            }
        )
    }
}