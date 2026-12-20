package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.model.PatientProfile
import com.example.data.model.UiState
import com.example.data.repository.AiHealthcareRepository
import com.example.data.repository.HealthcareRepository
import com.example.ui.screens.AiAssistantAndReportsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CareToolsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmergencyAndAdminScreen
import com.example.ui.screens.HospitalsScreen
import com.example.ui.theme.CareNavTheme
import com.example.ui.viewmodel.HealthcareViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CareNavTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HealthcareViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HealthcareViewModel(
                    repository = HealthcareRepository(db),
                    aiRepository = AiHealthcareRepository(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail
                )
            }
        }
    )

    val hospitalsState by viewModel.hospitalsState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val appointmentsState by viewModel.appointmentsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val billsState by viewModel.billsState.collectAsStateWithLifecycle()
    val insuranceState by viewModel.insuranceState.collectAsStateWithLifecycle()
    val emergenciesState by viewModel.emergenciesState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val compareIds by viewModel.compareIds.collectAsStateWithLifecycle()
    val preselectedHospital by viewModel.selectedHospitalForTools.collectAsStateWithLifecycle()
    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val reportAiState by viewModel.reportAiState.collectAsStateWithLifecycle()
    val schemeAiState by viewModel.schemeAiState.collectAsStateWithLifecycle()
    val emergencyAiState by viewModel.emergencyAiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var aiInitialTab by remember { mutableIntStateOf(0) }
    var toolsInitialTab by remember { mutableIntStateOf(0) }
    var emergencyInitialTab by remember { mutableIntStateOf(0) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (currentTab != 0) {
        BackHandler { currentTab = 0 }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(if (currentTab == 0) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(if (currentTab == 1) Icons.Filled.LocalHospital else Icons.Outlined.LocalHospital, contentDescription = "Hospitals") },
                    label = { Text("Hospitals") },
                    modifier = Modifier.testTag("nav_hospitals")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(if (currentTab == 2) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome, contentDescription = "AI Hub") },
                    label = { Text("AI Hub") },
                    modifier = Modifier.testTag("nav_ai")
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(if (currentTab == 3) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong, contentDescription = "Costs") },
                    label = { Text("Care") },
                    modifier = Modifier.testTag("nav_care")
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { currentTab = 4 },
                    icon = { Icon(if (currentTab == 4) Icons.Filled.Emergency else Icons.Outlined.Emergency, contentDescription = "Emergency") },
                    label = { Text("ER/Admin") },
                    modifier = Modifier.testTag("nav_er_admin")
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentTab) {
                0 -> DashboardScreen(
                    profileState = profileState,
                    hospitalsState = hospitalsState,
                    appointmentsState = appointmentsState,
                    reportsState = reportsState,
                    billsState = billsState,
                    insuranceState = insuranceState,
                    onNavigateHospitals = { currentTab = 1 },
                    onNavigateAi = { tab -> aiInitialTab = tab; currentTab = 2 },
                    onNavigateCareTools = { tab -> toolsInitialTab = tab; currentTab = 3 },
                    onNavigateEmergencyAdmin = { tab -> emergencyInitialTab = tab; currentTab = 4 },
                    onOpenProfile = { showProfileDialog = true },
                    onSignOut = { signOutUser(credentialManager, scope) }
                )
                1 -> HospitalsScreen(
                    hospitalsState = hospitalsState,
                    compareIds = compareIds,
                    distanceKmProvider = viewModel::distanceToHospitalKm,
                    onToggleCompare = viewModel::toggleCompare,
                    onClearCompare = viewModel::clearCompare,
                    onEstimateWithHospital = { h ->
                        viewModel.selectHospitalForTools(h)
                        toolsInitialTab = 0
                        currentTab = 3
                    },
                    onBookWithHospital = { h ->
                        viewModel.selectHospitalForTools(h)
                        toolsInitialTab = 2
                        currentTab = 3
                    }
                )
                2 -> AiAssistantAndReportsScreen(
                    initialTab = aiInitialTab,
                    hospitalsState = hospitalsState,
                    chatMessagesState = chatMessagesState,
                    chatAiState = chatAiState,
                    reportsState = reportsState,
                    reportAiState = reportAiState,
                    onSendChat = viewModel::sendChatMessage,
                    onAnalyzeReport = viewModel::analyzeReport
                )
                3 -> CareToolsScreen(
                    initialTab = toolsInitialTab,
                    preselectedHospital = preselectedHospital,
                    hospitalsState = hospitalsState,
                    appointmentsState = appointmentsState,
                    billsState = billsState,
                    insuranceState = insuranceState,
                    schemeAiState = schemeAiState,
                    onSaveEstimate = viewModel::saveCostEstimateAsBill,
                    onUpdateBillActuals = viewModel::updateBillActuals,
                    onBookAppointment = viewModel::bookAppointment,
                    onCancelAppointment = viewModel::cancelAppointment,
                    onSavePolicy = viewModel::saveInsurancePolicy,
                    onDeletePolicy = viewModel::deleteInsurancePolicy,
                    onAskSchemeAi = viewModel::askAiAboutSchemes
                )
                4 -> EmergencyAndAdminScreen(
                    initialTab = emergencyInitialTab,
                    currentUserId = currentUserId,
                    hospitalsState = hospitalsState,
                    emergenciesState = emergenciesState,
                    emergencyAiState = emergencyAiState,
                    onLocationAcquired = viewModel::updateUserLocation,
                    onSubmitEmergency = viewModel::submitEmergency,
                    onSimulateEmergencyDecision = viewModel::simulateHospitalEmergencyDecision,
                    onSaveHospital = viewModel::saveHospitalAdmin
                )
            }
        }
    }

    if (showProfileDialog) {
        val current = (profileState as? UiState.Success)?.data ?: PatientProfile(
            userId = currentUserId,
            displayName = userDisplayName.ifBlank { "Patient" },
            email = userEmail
        )
        var name by remember(current) { mutableStateOf(current.displayName) }
        var city by remember(current) { mutableStateOf(current.city) }
        var age by remember(current) { mutableStateOf(if (current.ageYears > 0) "${current.ageYears}" else "") }
        var bloodGroup by remember(current) { mutableStateOf(current.bloodGroup) }
        var allergies by remember(current) { mutableStateOf(current.allergies) }
        var conditions by remember(current) { mutableStateOf(current.chronicConditions) }
        var consent by remember(current) { mutableStateOf(current.consentMedicalData) }
        var lang by remember(current) { mutableStateOf(current.preferredLanguage) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Patient Profile & Consent", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = age, onValueChange = { age = it.filter(Char::isDigit).take(3) }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text("Blood Group (e.g. O+)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies (optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { Text("Chronic Conditions (optional)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = lang == "en", onClick = { lang = "en" }, label = { Text("English") })
                        FilterChip(selected = lang == "hi", onClick = { lang = "hi" }, label = { Text("हिन्दी") })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Consent to store medical info", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = consent, onCheckedChange = { consent = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveProfile(
                        current.copy(
                            displayName = name,
                            city = city,
                            ageYears = age.toLongOrNull() ?: 0L,
                            bloodGroup = bloodGroup,
                            allergies = allergies,
                            chronicConditions = conditions,
                            consentMedicalData = consent,
                            preferredLanguage = lang
                        )
                    )
                    showProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text("Close") }
            }
        )
    }
}
