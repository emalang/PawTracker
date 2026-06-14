package com.example.pawtracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.pawtracker.navigation.Screen
import com.example.pawtracker.viewmodel.PetViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import coil.compose.AsyncImage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HomeScreen(navController: NavController,petViewModel: PetViewModel) {

    var petName by remember { mutableStateOf("Nema ljubimca") }
    var petType by remember { mutableStateOf("") }

    val selectedPet = petViewModel.selectedPet
    val selectedPetId = selectedPet?.id ?: ""

    var mealInfo by remember { mutableStateOf("Nema nadolazećih obroka") }
    var healthInfo by remember { mutableStateOf("Nema nadolazećih zdravstvenih zapisa") }

    var mealId by remember { mutableStateOf("") }
    var healthId by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }
    var todaySteps by remember { mutableStateOf(0) }

    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    suspend fun loadDashboard() {
        try {
            isLoading = true

            if (selectedPet == null) {
                petName = "Nema odabranog ljubimca"
                petType = ""
                isLoading = false
                return
            }

            petName = selectedPet.name
            petType = selectedPet.type
            val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            val now = System.currentTimeMillis()


            val mealsResult = db.collection("meals")
                .whereEqualTo("petId", selectedPetId)
                .whereEqualTo("completed", false)
                .get()
                .await()

            val nextMeal = mealsResult.documents
                .filter { doc ->
                    val date = doc.getString("date") ?: ""
                    val time = doc.getString("time") ?: ""
                    val millis = formatter.parse("$date $time")?.time ?: 0L
                    millis >= now
                }
                .minByOrNull { doc ->
                    val date = doc.getString("date") ?: ""
                    val time = doc.getString("time") ?: ""
                    formatter.parse("$date $time")?.time ?: Long.MAX_VALUE
                }

            if (nextMeal != null) {
                val mealType = nextMeal.getString("mealType") ?: ""
                val foodType = nextMeal.getString("foodType") ?: ""
                val amount = nextMeal.getString("amount") ?: ""
                val date = nextMeal.getString("date") ?: ""
                val time = nextMeal.getString("time") ?: ""

                mealId = nextMeal.id
                mealInfo = "$mealType - $foodType, $amount\n$date u $time"
            } else {
                mealId = ""
                mealInfo = "🎉 Nema nadolazećih obroka"
            }

            val healthResult = db.collection("healthRecords")
                .whereEqualTo("petId", selectedPetId)
                .whereEqualTo("completed", false)
                .get()
                .await()

            val nextHealth = healthResult.documents
                .filter { doc ->
                    val date = doc.getString("date") ?: ""
                    val time = doc.getString("time") ?: ""
                    val millis = formatter.parse("$date $time")?.time ?: 0L
                    millis >= now
                }
                .minByOrNull { doc ->
                    val date = doc.getString("date") ?: ""
                    val time = doc.getString("time") ?: ""
                    formatter.parse("$date $time")?.time ?: Long.MAX_VALUE
                }

            if (nextHealth != null) {
                val category = nextHealth.getString("category") ?: ""
                val title = nextHealth.getString("title") ?: ""
                val date = nextHealth.getString("date") ?: ""
                val time = nextHealth.getString("time") ?: ""

                healthId = nextHealth.id
                healthInfo = "$category - $title\n$date u $time"
            } else {
                healthId = ""
                healthInfo = "✅ Nema nadolazećih zdravstvenih obaveza"
            }

            val startOfDay = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis

            val walksResult = db.collection("walks")
                .whereEqualTo("petId", selectedPetId)
                .get()
                .await()

            todaySteps = walksResult.documents
                .filter {
                    (it.getLong("timestamp") ?: 0L) >= startOfDay
                }
                .sumOf {
                    (it.getLong("steps") ?: 0L).toInt()
                }
            isLoading = false

        } catch (e: Exception) {
            petName = "Greška pri dohvaćanju"
            petType = ""
            mealInfo = "Greška pri dohvaćanju obroka"
            healthInfo = "Greška pri dohvaćanju zdravstvenih zapisa"
            mealId = ""
            healthId = ""
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        petViewModel.loadPets()
    }

    LaunchedEffect(selectedPetId) {
        if (selectedPetId.isNotEmpty()) {
            loadDashboard()
        } else {
            isLoading = false
            petName = "Nema odabranog ljubimca"
            petType = ""
            mealInfo = "Nema nadolazećih obroka"
            healthInfo = "Nema nadolazećih zdravstvenih zapisa"
            todaySteps = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "🐾 PawTracker",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = "Pregled današnjih aktivnosti i podsjetnika",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 4.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    if (petViewModel.imageUri != null) {
                        AsyncImage(
                            model = petViewModel.imageUri,
                            contentDescription = "Slika ljubimca",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(100.dp)
                                .clip(CircleShape)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (petViewModel.imageUri != null) {
                        AsyncImage(
                            model = petViewModel.imageUri,
                            contentDescription = "Slika ljubimca",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Text(
                        text = petName,
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Text(
                        text = petType,
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Kako je danas $petName? 🐾",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            navController.navigate(Screen.PetProfile.route)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Uredi profil")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                SmallDashboardCard(
                    modifier = Modifier.weight(1f),
                    title = "🍖 Obrok",
                    text = mealInfo,
                    onClick = {
                        navController.navigate(Screen.Nutrition.route)
                    }
                )

                SmallDashboardCard(
                    modifier = Modifier.weight(1f),
                    title = "🩺 Zdravlje",
                    text = healthInfo,
                    onClick = {
                        navController.navigate(Screen.HealthRecords.route)
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            val goal = 5000

            val progress =
                (todaySteps.toFloat() / goal)
                    .coerceIn(0f, 1f)

            Card(

                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 4.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = "🚶 Današnja šetnja",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "$todaySteps",
                        style = MaterialTheme.typography.displaySmall
                    )

                    Text(
                        text = "koraka danas",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "$todaySteps / $goal koraka",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Button(
                        onClick = {
                            navController.navigate(Screen.StepCounter.route)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Otvori šetnju")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SmallDashboardCard(
    modifier: Modifier = Modifier,
    title: String,
    text: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Otvori")
            }
        }
    }
}