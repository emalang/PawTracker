package com.example.pawtracker.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.example.pawtracker.model.WalkStats
import com.example.pawtracker.viewmodel.PetViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StepCounterScreen(
    navController: NavController,
    petViewModel: PetViewModel
) {
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    val selectedPetId = petViewModel.selectedPet?.id ?: ""

    var steps by remember { mutableStateOf(0) }
    var initialSteps by remember { mutableStateOf<Float?>(null) }
    var isWalking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    var weeklyStats by remember { mutableStateOf<List<WalkStats>>(emptyList()) }
    var todayTotalSteps by remember { mutableStateOf(0) }

    val stepGoal = 5000
    val progress = (todayTotalSteps.toFloat() / stepGoal).coerceIn(0f, 1f)

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    val stepSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    }

    suspend fun loadWeeklyStats() {
        if (selectedPetId.isEmpty()) return

        val result = db.collection("walks")
            .whereEqualTo("petId", selectedPetId)
            .get()
            .await()

        val formatter = SimpleDateFormat("EEE", Locale("hr", "HR"))
        val days = mutableListOf<WalkStats>()

        for (i in 0..6) {
            val dayCalendar = Calendar.getInstance()
            dayCalendar.add(Calendar.DAY_OF_YEAR, -6 + i)
            dayCalendar.set(Calendar.HOUR_OF_DAY, 0)
            dayCalendar.set(Calendar.MINUTE, 0)
            dayCalendar.set(Calendar.SECOND, 0)
            dayCalendar.set(Calendar.MILLISECOND, 0)

            val dayStart = dayCalendar.timeInMillis

            val dayEndCalendar = dayCalendar.clone() as Calendar
            dayEndCalendar.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = dayEndCalendar.timeInMillis

            val daySteps = result.documents
                .filter {
                    val timestamp = it.getLong("timestamp") ?: 0L
                    timestamp >= dayStart && timestamp < dayEnd
                }
                .sumOf {
                    (it.getLong("steps") ?: 0L).toInt()
                }

            val dayName = formatter.format(dayCalendar.time)

            days.add(
                WalkStats(
                    day = dayName,
                    steps = daySteps
                )
            )
        }

        weeklyStats = days
        todayTotalSteps = days.lastOrNull()?.steps ?: 0
    }

    LaunchedEffect(selectedPetId) {
        loadWeeklyStats()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        message = if (granted) {
            "Dozvola odobrena."
        } else {
            "Dozvola za brojanje koraka nije odobrena."
        }
    }

    val listener = remember {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return

                val totalSteps = event.values[0]

                if (isWalking) {
                    if (initialSteps == null) {
                        initialSteps = totalSteps
                    }

                    steps = (totalSteps - (initialSteps ?: totalSteps)).toInt()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
    }

    DisposableEffect(isWalking) {
        if (isWalking && stepSensor != null) {
            sensorManager.registerListener(
                listener,
                stepSensor,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "🚶 Šetnja",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = petViewModel.selectedPet?.name ?: "Nema odabranog ljubimca",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 4.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$steps",
                    style = MaterialTheme.typography.displayLarge
                )

                Text("koraka u trenutnoj šetnji")

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val permission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACTIVITY_RECOGNITION
                            )

                            if (permission != PackageManager.PERMISSION_GRANTED) {
                                permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                return@Button
                            }
                        }

                        isWalking = true
                        steps = 0
                        initialSteps = null
                        message = "Šetnja je započela."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Započni šetnju")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        isWalking = false

                        scope.launch {
                            val walk = hashMapOf(
                                "petId" to selectedPetId,
                                "steps" to steps,
                                "timestamp" to System.currentTimeMillis()
                            )

                            db.collection("walks")
                                .add(walk)
                                .await()

                            message = "Šetnja je spremljena."
                            loadWeeklyStats()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zaustavi i spremi šetnju")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    text = "🎯 Današnji cilj",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "$todayTotalSteps / $stepGoal koraka",
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    text = "📊 Statistika zadnjih 7 dana",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                val maxSteps = weeklyStats.maxOfOrNull { it.steps } ?: 1

                weeklyStats.forEach { stat ->
                    WalkStatRow(
                        day = stat.day,
                        steps = stat.steps,
                        maxSteps = maxSteps
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (stepSensor == null) {
            Text("Ovaj uređaj nema senzor za brojanje koraka.")
        }

        if (message.isNotEmpty()) {
            Text(message)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun WalkStatRow(
    day: String,
    steps: Int,
    maxSteps: Int
) {
    val progress = if (maxSteps == 0) {
        0f
    } else {
        steps.toFloat() / maxSteps.toFloat()
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(day.uppercase())
            Text("$steps koraka")
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        )
    }
}