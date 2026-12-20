package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.config.BrandConfig
import com.example.core.LocationHelper
import com.example.data.model.AiTaskState
import com.example.data.model.DoctorEntry
import com.example.data.model.EmergencyRequest
import com.example.data.model.Hospital
import com.example.data.model.PricedServiceEntry
import com.example.data.model.RoomInventoryEntry
import com.example.data.model.UiState
import com.example.ui.components.Emergency112Banner
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun EmergencyAndAdminScreen(
    initialTab: Int,
    currentUserId: String,
    hospitalsState: UiState<List<Hospital>>,
    emergenciesState: UiState<List<EmergencyRequest>>,
    emergencyAiState: AiTaskState<String>,
    onLocationAcquired: (Double, Double) -> Unit,
    onSubmitEmergency: (String, String, String, Boolean, List<Hospital>) -> Unit,
    onSimulateEmergencyDecision: (String, String, Hospital?, String) -> Unit,
    onSaveHospital: (Hospital, Boolean) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty()
    val emergencies = (emergenciesState as? UiState.Success)?.data.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Emergency & Hospital Admin",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
        )
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Emergency 112") },
                icon = { Icon(Icons.Filled.Emergency, null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Hospital Admin") },
                icon = { Icon(Icons.Filled.AdminPanelSettings, null, modifier = Modifier.size(18.dp)) }
            )
        }
        if (selectedTab == 0) {
            EmergencyTab(hospitals, emergencies, emergencyAiState, onLocationAcquired, onSubmitEmergency, onSimulateEmergencyDecision)
        } else {
            HospitalAdminTab(currentUserId, hospitals, onSaveHospital)
        }
    }
}

@Composable
private fun EmergencyTab(
    hospitals: List<Hospital>,
    emergencies: List<EmergencyRequest>,
    aiState: AiTaskState<String>,
    onLocationAcquired: (Double, Double) -> Unit,
    onSubmit: (String, String, String, Boolean, List<Hospital>) -> Unit,
    onSimulateDecision: (String, String, Hospital?, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var specialty by remember { mutableStateOf("Emergency Medicine") }
    var city by remember { mutableStateOf("Jaipur") }
    var description by remember { mutableStateOf("") }
    var shareLocation by remember { mutableStateOf(false) }
    var locationNote by remember { mutableStateOf("Location not shared yet") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            scope.launch {
                val loc = LocationHelper.getLastKnownLocation(context)
                if (loc != null) {
                    onLocationAcquired(loc.latitude, loc.longitude)
                    shareLocation = true
                    locationNote = "GPS attached (${String.format("%.3f", loc.latitude)}, ${String.format("%.3f", loc.longitude)})"
                } else {
                    shareLocation = true
                    locationNote = "Permission granted; approximate city will be used"
                }
            }
        } else {
            shareLocation = false
            locationNote = "Location permission denied; enter city manually"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Emergency112Banner() }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = AmberContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    BrandConfig.DEMO_DISCLOSURE,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberWarning,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Request Connected Emergency Desk", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Patient contact details remain hidden until a hospital explicitly accepts.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Emergency Medicine", "Cardiology", "Neurology", "Orthopedics", "Pediatrics").forEach { sp ->
                            FilterChip(selected = specialty == sp, onClick = { specialty = sp }, label = { Text(sp) })
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrandConfig.SUPPORTED_CITIES.drop(1).forEach { c ->
                            FilterChip(selected = city == c, onClick = { city = c }, label = { Text(c) })
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Brief situation description") },
                        placeholder = { Text("e.g., Sudden breathlessness / trauma injury") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("emergency_description_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share Location (Consent)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(locationNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }) {
                            Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (shareLocation) "Shared" else "Grant")
                        }
                    }

                    Button(
                        onClick = {
                            onSubmit(specialty, description.ifBlank { "Urgent $specialty assistance" }, city, shareLocation, hospitals)
                            description = ""
                        },
                        enabled = aiState !is AiTaskState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_emergency_button")
                    ) {
                        if (aiState is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onError, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Emergency, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Alert Demo Hospitals & Get AI Ranking")
                        }
                    }
                }
            }
        }

        if (emergencies.isNotEmpty()) {
            item { Text("Active & Past Emergency Requests", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(emergencies, key = { it.id }) { req ->
                val matchingHosp = hospitals.firstOrNull { it.emergencyAvailable && it.city.equals(req.city, true) }
                    ?: hospitals.firstOrNull { it.emergencyAvailable }
                Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${req.specialty} • ${req.city}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                req.status.uppercase(),
                                if (req.status == "accepted") MaterialTheme.colorScheme.tertiaryContainer else AmberContainer,
                                if (req.status == "accepted") MaterialTheme.colorScheme.onTertiaryContainer else AmberWarning
                            )
                        }
                        Text(req.description, style = MaterialTheme.typography.bodyMedium)
                        if (req.aiGuidance.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                                Text(req.aiGuidance, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                            }
                        }
                        if (req.status == "accepted" || req.status == "en_route") {
                            Text(
                                "Accepted by (Demo): ${req.acceptedHospitalName}\nBed: ${req.acceptedBedType} • Contact: ${req.acceptedHospitalPhone}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        } else if (req.status == "searching" && matchingHosp != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSimulateDecision(req.id, "accepted", matchingHosp, "Emergency Bed") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Simulate Hospital Accept") }
                                OutlinedButton(
                                    onClick = { onSimulateDecision(req.id, "cancelled", null, "") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HospitalAdminTab(
    currentUserId: String,
    hospitals: List<Hospital>,
    onSaveHospital: (Hospital, Boolean) -> Unit
) {
    val ownedHospitals = remember(hospitals, currentUserId) {
        hospitals.filter { it.ownerUid == currentUserId }
    }
    var editingExisting by remember { mutableStateOf<Hospital?>(null) }

    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Indore") }
    var state by remember { mutableStateOf("Madhya Pradesh") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+91 ") }
    var emergencyAvailable by remember { mutableStateOf(true) }
    var opdMin by remember { mutableStateOf("350") }
    var opdMax by remember { mutableStateOf("750") }
    var wardPrice by remember { mutableStateOf("950") }
    var privatePrice by remember { mutableStateOf("2800") }
    var icuPrice by remember { mutableStateOf("6200") }
    var totalBeds by remember { mutableStateOf("100") }
    var openBeds by remember { mutableStateOf("18") }
    var effectiveDate by remember { mutableStateOf("2026-12-20") }
    var doctorName by remember { mutableStateOf("Dr. Rahul Deshmukh") }
    var doctorSpec by remember { mutableStateOf("General Medicine") }
    var diagName by remember { mutableStateOf("CBC (Complete Blood Count)") }
    var diagPrice by remember { mutableStateOf("300") }
    var treatmentName by remember { mutableStateOf("Fever Observation Package") }
    var treatmentPrice by remember { mutableStateOf("4500") }
    var pmjayEnabled by remember { mutableStateOf(true) }

    fun loadIntoForm(h: Hospital) {
        editingExisting = h
        name = h.name
        city = h.city
        state = h.state
        address = h.address
        phone = h.phone
        emergencyAvailable = h.emergencyAvailable
        opdMin = "${h.consultationFeeMin}"
        opdMax = "${h.consultationFeeMax}"
        wardPrice = "${h.generalWardPrice}"
        privatePrice = "${h.privateRoomPrice}"
        icuPrice = "${h.icuPrice}"
        totalBeds = "${h.totalBeds}"
        openBeds = "${h.availableBeds}"
        effectiveDate = h.priceEffectiveDate.ifBlank { "2026-12-20" }
        pmjayEnabled = h.governmentSchemes.any { it.contains("PM-JAY", true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AddBusiness, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (editingExisting == null) "Register New Hospital" else "Editing: ${editingExisting!!.name}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Prices, rooms & schedules published here immediately appear to patients with verification metadata.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Hospital Name") }, modifier = Modifier.fillMaxWidth().testTag("admin_hospital_name_input"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Reception Phone") }, modifier = Modifier.fillMaxWidth())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("24x7 Emergency Ward Available", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = emergencyAvailable, onCheckedChange = { emergencyAvailable = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PM-JAY / Ayushman Empaneled", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = pmjayEnabled, onCheckedChange = { pmjayEnabled = it })
                    }

                    HorizontalDivider()
                    Text("Published Pricing & Beds (INR)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = opdMin, onValueChange = { opdMin = it.filter(Char::isDigit) }, label = { Text("OPD Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = opdMax, onValueChange = { opdMax = it.filter(Char::isDigit) }, label = { Text("OPD Max") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = wardPrice, onValueChange = { wardPrice = it.filter(Char::isDigit) }, label = { Text("Ward/Day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = privatePrice, onValueChange = { privatePrice = it.filter(Char::isDigit) }, label = { Text("Private/Day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = icuPrice, onValueChange = { icuPrice = it.filter(Char::isDigit) }, label = { Text("ICU/Day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = totalBeds, onValueChange = { totalBeds = it.filter(Char::isDigit) }, label = { Text("Total Beds") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = openBeds, onValueChange = { openBeds = it.filter(Char::isDigit) }, label = { Text("Open Beds") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = effectiveDate, onValueChange = { effectiveDate = it }, label = { Text("Eff. Date") }, modifier = Modifier.weight(1.2f))
                    }

                    if (editingExisting == null) {
                        HorizontalDivider()
                        Text("Starter Doctor / Lab / Package", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = doctorName, onValueChange = { doctorName = it }, label = { Text("Doctor") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = doctorSpec, onValueChange = { doctorSpec = it }, label = { Text("Specialty") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = diagName, onValueChange = { diagName = it }, label = { Text("Lab Test") }, modifier = Modifier.weight(1.4f))
                            OutlinedTextField(value = diagPrice, onValueChange = { diagPrice = it.filter(Char::isDigit) }, label = { Text("Fee ₹") }, modifier = Modifier.weight(0.8f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = treatmentName, onValueChange = { treatmentName = it }, label = { Text("Package") }, modifier = Modifier.weight(1.4f))
                            OutlinedTextField(value = treatmentPrice, onValueChange = { treatmentPrice = it.filter(Char::isDigit) }, label = { Text("Fee ₹") }, modifier = Modifier.weight(0.8f))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (editingExisting != null) {
                            OutlinedButton(
                                onClick = { editingExisting = null; name = ""; address = "" },
                                modifier = Modifier.weight(1f)
                            ) { Text("New Mode") }
                        }
                        Button(
                            onClick = {
                                val existing = editingExisting
                                val oMin = opdMin.toLongOrNull() ?: 350L
                                val wP = wardPrice.toLongOrNull() ?: 950L
                                val pP = privatePrice.toLongOrNull() ?: 2800L
                                val iP = icuPrice.toLongOrNull() ?: 6200L
                                val tB = totalBeds.toLongOrNull() ?: 100L
                                val oB = (openBeds.toLongOrNull() ?: 18L).coerceAtMost(tB)
                                val schemes = if (pmjayEnabled) listOf("PM-JAY / Ayushman Bharat") else emptyList()

                                val updated = if (existing != null) {
                                    existing.copy(
                                        name = name.ifBlank { existing.name },
                                        city = city.ifBlank { existing.city },
                                        state = state.ifBlank { existing.state },
                                        address = address.ifBlank { existing.address },
                                        phone = phone.ifBlank { existing.phone },
                                        emergencyAvailable = emergencyAvailable,
                                        consultationFeeMin = oMin,
                                        consultationFeeMax = opdMax.toLongOrNull() ?: oMin,
                                        generalWardPrice = wP,
                                        privateRoomPrice = pP,
                                        icuPrice = iP,
                                        totalBeds = tB,
                                        availableBeds = oB,
                                        priceEffectiveDate = effectiveDate,
                                        governmentSchemes = (existing.governmentSchemes.filterNot { it.contains("PM-JAY", true) } + schemes).distinct(),
                                        verifiedStatus = "verified",
                                        simulatedDemo = false
                                    )
                                } else {
                                    Hospital(
                                        ownerUid = currentUserId,
                                        name = name.ifBlank { "Community Health Centre" },
                                        city = city.ifBlank { "Indore" },
                                        state = state.ifBlank { "Madhya Pradesh" },
                                        address = address.ifBlank { "$city Main Road" },
                                        phone = phone.ifBlank { "+91 9800000000" },
                                        latitude = 23.2599,
                                        longitude = 77.4126,
                                        specialties = listOf(doctorSpec, "General Medicine", "Emergency Medicine").distinct(),
                                        facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Pathology", "X-Ray"),
                                        emergencyAvailable = emergencyAvailable,
                                        verifiedStatus = "verified",
                                        simulatedDemo = false,
                                        hasVerifiedRating = false,
                                        consultationFeeMin = oMin,
                                        consultationFeeMax = opdMax.toLongOrNull() ?: oMin,
                                        generalWardPrice = wP,
                                        privateRoomPrice = pP,
                                        icuPrice = iP,
                                        totalBeds = tB,
                                        availableBeds = oB,
                                        priceEffectiveDate = effectiveDate,
                                        acceptedInsurance = listOf("Star Health", "Care Health"),
                                        governmentSchemes = schemes,
                                        doctors = listOf(DoctorEntry(doctorName, doctorSpec, "MBBS, MD", oMin, "Mon-Sat • 10 AM - 3 PM", true)),
                                        diagnostics = listOf(PricedServiceEntry(diagName, "Pathology", diagPrice.toLongOrNull() ?: 300L, effectiveDate, "verified")),
                                        treatments = listOf(PricedServiceEntry(treatmentName, "General Care", treatmentPrice.toLongOrNull() ?: 4500L, effectiveDate, "verified")),
                                        rooms = listOf(
                                            RoomInventoryEntry("General Ward", wP, (tB * 0.5).toLong(), (oB * 0.5).toLong(), false, false, true),
                                            RoomInventoryEntry("Single Private Room", pP, (tB * 0.35).toLong(), (oB * 0.35).toLong(), true, true, true),
                                            RoomInventoryEntry("ICU", iP, (tB * 0.15).toLong(), (oB * 0.15).toLong(), true, false, true)
                                        )
                                    )
                                }
                                onSaveHospital(updated, existing == null)
                                editingExisting = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.4f).height(50.dp).testTag("admin_save_hospital_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (editingExisting == null) "Publish Hospital" else "Update Hospital")
                        }
                    }
                }
            }
        }

        item {
            Text("Hospitals You Manage (${ownedHospitals.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        items(ownedHospitals, key = { it.id }) { h ->
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${h.city}, ${h.state} • Beds: ${h.availableBeds}/${h.totalBeds}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        VerificationBadge(h.verifiedStatus, h.simulatedDemo)
                    }
                    Text(
                        "OPD ${formatInr(h.consultationFeeMin)} • Ward ${formatInr(h.generalWardPrice)} • ICU ${formatInr(h.icuPrice)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                    )
                    OutlinedButton(onClick = { loadIntoForm(h) }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.MedicalServices, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Pricing & Beds")
                    }
                }
            }
        }
    }
}
