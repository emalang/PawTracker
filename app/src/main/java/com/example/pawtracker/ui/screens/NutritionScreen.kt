package com.example.pawtracker.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pawtracker.NotificationScheduler
import com.example.pawtracker.model.Meal
import com.example.pawtracker.viewmodel.MealViewModel
import com.example.pawtracker.viewmodel.PetViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(navController: NavController,petViewModel: PetViewModel) {

    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val mealViewModel: MealViewModel = viewModel()
    val meals = mealViewModel.meals
    val isLoading = mealViewModel.isLoading

    @SuppressLint("ServiceCast")
    fun showMealNotification() {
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
            .setContentTitle("PawTracker podsjetnik")
            .setContentText("Obrok je spremljen kao podsjetnik.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1, notification)
    }

    var showDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var editingMealId by remember { mutableStateOf<String?>(null) }

    var mealType by remember { mutableStateOf("") }
    var foodType by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val datePickerState = rememberDatePickerState()
    val timePickerState = rememberTimePickerState(is24Hour = true)

    val selectedPetId = petViewModel.selectedPet?.id ?: ""
    val selectedPetName = petViewModel.selectedPet?.name ?: "Nema odabranog ljubimca"

    fun clearForm() {
        editingMealId = null
        mealType = ""
        foodType = ""
        amount = ""
        selectedDate = ""
        selectedTime = ""
        note = ""
    }

    LaunchedEffect(selectedPetId) {
        if (selectedPetId.isNotEmpty()) {
            mealViewModel.loadMeals(selectedPetId)
        }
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
                text = "🍖 Obroci",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Obroci za: $selectedPetName",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(16.dp))


            if (isLoading) {
                CircularProgressIndicator()
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(meals) { meal ->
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
                                    text = meal.mealType,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("Hrana: ${meal.foodType}")
                                Text("Količina: ${meal.amount}")
                                Text("Vrijeme: ${meal.date} u ${meal.time}")

                                if (meal.note.isNotEmpty()) {
                                    Text("Bilješka: ${meal.note}")
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            editingMealId = meal.id
                                            mealType = meal.mealType
                                            foodType = meal.foodType
                                            amount = meal.amount
                                            selectedDate = meal.date
                                            selectedTime = meal.time
                                            note = meal.note
                                            showDialog = true
                                        }
                                    ) {
                                        Text("Uredi")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            mealViewModel.deleteMeal(meal.id, selectedPetId)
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
                    if (editingMealId == null)
                        "Dodaj obrok"
                    else
                        "Uredi obrok"
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = mealType,
                        onValueChange = { mealType = it },
                        label = { Text("Vrsta obroka") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = foodType,
                        onValueChange = { foodType = it },
                        label = { Text("Vrsta hrane") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Količina") },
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
                        mealViewModel.saveMeal(
                            editingMealId = editingMealId,
                            petId = selectedPetId,
                            mealType = mealType,
                            foodType = foodType,
                            amount = amount,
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
                            title = "PawTracker obrok",
                            message = "Vrijeme je za obrok: $mealType."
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