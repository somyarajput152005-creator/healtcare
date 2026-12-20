package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.BrandConfig
import com.example.data.model.Hospital
import com.example.data.model.UiState
import com.example.ui.components.ComparisonBarRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveHospitalMapCard
import com.example.ui.components.PriceMetricPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HospitalsScreen(
    hospitalsState: UiState<List<Hospital>>,
    compareIds: Set<String>,
    distanceKmProvider: (Hospital) -> Double?,
    onToggleCompare: (String) -> Unit,
    onClearCompare: () -> Unit,
    onEstimateWithHospital: (Hospital) -> Unit,
    onBookWithHospital: (Hospital) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("All Cities") }
    var selectedSpecialty by remember { mutableStateOf("All") }
    var emergencyOnly by remember { mutableStateOf(false) }
    var pmjayOnly by remember { mutableStateOf(false) }
    var sortByPriceAsc by remember { mutableStateOf(true) }
    var showMap by remember { mutableStateOf(false) }

    var detailHospital by remember { mutableStateOf<Hospital?>(null) }
    var showCompareSheet by remember { mutableStateOf(false) }

    val allHospitals = (hospitalsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allHospitals, searchQuery, selectedCity, selectedSpecialty, emergencyOnly, pmjayOnly, sortByPriceAsc) {
        allHospitals.filter { h ->
            val matchesQuery = searchQuery.isBlank() ||
                h.name.contains(searchQuery, true) ||
                h.city.contains(searchQuery, true) ||
                h.specialties.any { it.contains(searchQuery, true) }
            val matchesCity = selectedCity == "All Cities" || h.city.equals(selectedCity, true)
            val matchesSpec = selectedSpecialty == "All" || h.specialties.any { it.equals(selectedSpecialty, true) }
            val matchesEm = !emergencyOnly || h.emergencyAvailable
            val matchesPmjay = !pmjayOnly || h.governmentSchemes.any { it.contains("PM-JAY", true) }
            matchesQuery && matchesCity && matchesSpec && matchesEm && matchesPmjay
        }.let { list ->
            if (sortByPriceAsc) list.sortedBy { it.consultationFeeMin }
            else list.sortedByDescending { it.availableBeds }
        }
    }

    val compareList = remember(allHospitals, compareIds) {
        allHospitals.filter { it.id in compareIds }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Discover Hospitals",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Search published fees, doctors & schemes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { showMap = !showMap }.testTag("toggle_map_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (showMap) Icons.Filled.ViewList else Icons.Filled.Map,
                                contentDescription = "Toggle map",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(if (showMap) "List" else "Map", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search city, hospital, or specialty...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hospital_search_input")
                )
            }

            // City Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrandConfig.SUPPORTED_CITIES.forEach { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = { selectedCity = city },
                            label = { Text(city) }
                        )
                    }
                }
            }

            // Filter & Sort Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = sortByPriceAsc,
                        onClick = { sortByPriceAsc = !sortByPriceAsc },
                        label = { Text(if (sortByPriceAsc) "Sort: Fee Low→High" else "Sort: Open Beds") }
                    )
                    FilterChip(
                        selected = emergencyOnly,
                        onClick = { emergencyOnly = !emergencyOnly },
                        label = { Text("24x7 Emergency") },
                        leadingIcon = if (emergencyOnly) {
                            { Icon(Icons.Filled.Emergency, null, Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = pmjayOnly,
                        onClick = { pmjayOnly = !pmjayOnly },
                        label = { Text("PM-JAY") }
                    )
                    listOf("All", "Cardiology", "Orthopedics", "General Medicine", "Neurology", "Gynecology", "Pediatrics", "Nephrology").forEach { spec ->
                        FilterChip(
                            selected = selectedSpecialty == spec,
                            onClick = { selectedSpecialty = spec },
                            label = { Text(spec) }
                        )
                    }
                }
            }

            // Interactive Map View
            if (showMap && filtered.isNotEmpty()) {
                item {
                    InteractiveHospitalMapCard(
                        hospitals = filtered,
                        selectedHospitalId = detailHospital?.id,
                        onSelectHospital = { detailHospital = it }
                    )
                }
            }

            when (hospitalsState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        icon = Icons.Filled.LocalHospital,
                        title = "Unable to load hospitals",
                        description = hospitalsState.message
                    )
                }
                is UiState.Success -> {
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Search,
                                title = "No hospitals match these filters",
                                description = "Try switching back to All Cities or clearing specialty filters.",
                                ctaLabel = "Reset Filters",
                                onCta = {
                                    searchQuery = ""
                                    selectedCity = "All Cities"
                                    selectedSpecialty = "All"
                                    emergencyOnly = false
                                    pmjayOnly = false
                                }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { hospital ->
                            HospitalListCard(
                                hospital = hospital,
                                distanceKm = distanceKmProvider(hospital),
                                isSelectedForCompare = hospital.id in compareIds,
                                onToggleCompare = { onToggleCompare(hospital.id) },
                                onOpenDetail = { detailHospital = hospital }
                            )
                        }
                    }
                }
            }
        }

        // Sticky Compare Bar
        if (compareList.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null)
                        Text(
                            "${compareList.size}/3 selected",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onClearCompare) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear compare", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { showCompareSheet = true }.testTag("open_compare_sheet_button")
                        ) {
                            Text(
                                "Compare",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Hospital Detail Modal
    val selected = detailHospital
    if (selected != null) {
        ModalBottomSheet(
            onDismissRequest = { detailHospital = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            HospitalDetailSheet(
                hospital = selected,
                onBook = {
                    detailHospital = null
                    onBookWithHospital(selected)
                },
                onEstimate = {
                    detailHospital = null
                    onEstimateWithHospital(selected)
                }
            )
        }
    }

    // Compare Modal Sheet
    if (showCompareSheet && compareList.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showCompareSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            HospitalCompareSheet(hospitals = compareList)
        }
    }
}

@Composable
private fun HospitalListCard(
    hospital: Hospital,
    distanceKm: Double?,
    isSelectedForCompare: Boolean,
    onToggleCompare: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelectedForCompare) 2.dp else 1.dp,
            color = if (isSelectedForCompare) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hospital_card_default),
                    contentDescription = hospital.name,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            hospital.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        VerificationBadge(hospital.verifiedStatus, hospital.simulatedDemo)
                    }
                    Text(
                        "${hospital.city}, ${hospital.state}" + (if (distanceKm != null) " • ${String.format("%.1f", distanceKm)} km" else ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hospital.hasVerifiedRating && hospital.rating > 0.0) {
                            Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(
                                "${hospital.rating}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (hospital.emergencyAvailable) {
                            StatusBadge(
                                label = "24x7 ER",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        StatusBadge(
                            label = "${hospital.availableBeds} beds open",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceMetricPill("OPD Fee", hospital.consultationFeeMin, Modifier.weight(1f))
                PriceMetricPill("Ward/Day", hospital.generalWardPrice, Modifier.weight(1f))
                PriceMetricPill("ICU/Day", hospital.icuPrice, Modifier.weight(1f))
            }

            if (hospital.governmentSchemes.isNotEmpty()) {
                Text(
                    "Schemes: ${hospital.governmentSchemes.take(3).joinToString(" • ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleCompare,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("compare_btn_${hospital.id}")
                ) {
                    Icon(Icons.Filled.CompareArrows, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSelectedForCompare) "Selected" else "Compare")
                }
                Button(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("View Pricing")
                }
            }
        }
    }
}

@Composable
private fun HospitalDetailSheet(
    hospital: Hospital,
    onBook: () -> Unit,
    onEstimate: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(hospital.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(hospital.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            VerificationBadge(hospital.verifiedStatus, hospital.simulatedDemo)
        }

        Text(
            "Published Effective: ${hospital.priceEffectiveDate.ifBlank { "Unavailable" }} • Contact: ${hospital.phone}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onBook, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Book Doctor")
            }
            OutlinedButton(onClick = onEstimate, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Estimate Cost")
            }
            IconButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${hospital.phone}")))
            }) {
                Icon(Icons.Filled.Call, contentDescription = "Call Hospital")
            }
        }

        HorizontalDivider()
        Text("Doctors & OPD Schedules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (hospital.doctors.isEmpty()) {
            Text("No doctor schedule published yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            hospital.doctors.forEach { doc ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${doc.specialty} • ${doc.qualification}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(doc.schedule, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(formatInr(doc.consultationFee), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Diagnostic Test Prices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        hospital.diagnostics.forEach { d ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(d.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(formatInr(d.price), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider()
        Text("Treatment / Package Charges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        hospital.treatments.forEach { t ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(formatInr(t.price), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider()
        Text("Room Inventory & Charges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        hospital.rooms.forEach { r ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${r.category} (${r.availableBeds}/${r.totalBeds} open • ${if (r.acAvailable) "AC" else "Non-AC"})",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text("${formatInr(r.pricePerDay)}/day", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider()
        Text("Insurance & Government Schemes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Private Insurers: ${hospital.acceptedInsurance.joinToString().ifBlank { "None listed" }}", style = MaterialTheme.typography.bodyMedium)
        Text("Govt Schemes: ${hospital.governmentSchemes.joinToString().ifBlank { "None listed" }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        Text(BrandConfig.INSURANCE_DISCLAIMER, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun HospitalCompareSheet(hospitals: List<Hospital>) {
    val maxOpd = hospitals.maxOfOrNull { it.consultationFeeMin }?.coerceAtLeast(1L) ?: 1L
    val maxWard = hospitals.maxOfOrNull { it.generalWardPrice }?.coerceAtLeast(1L) ?: 1L
    val maxIcu = hospitals.maxOfOrNull { it.icuPrice }?.coerceAtLeast(1L) ?: 1L
    val sorted = hospitals.sortedBy { it.consultationFeeMin + it.generalWardPrice }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Price & Facility Comparison", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Sorted low-to-high by combined OPD + General Ward daily rate", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("OPD Consultation Fee (Min)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                sorted.forEach {
                    ComparisonBarRow(it.name, it.consultationFeeMin, maxOpd, MaterialTheme.colorScheme.primary)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("General Ward Charge / Day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                sorted.forEach {
                    ComparisonBarRow(it.name, it.generalWardPrice, maxWard, MaterialTheme.colorScheme.secondary)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ICU Charge / Day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                sorted.forEach {
                    ComparisonBarRow(it.name, it.icuPrice, maxIcu, MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        sorted.forEach { h ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(h.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        VerificationBadge(h.verifiedStatus, h.simulatedDemo)
                    }
                    Text("Doctors: ${h.doctors.size} • Open Beds: ${h.availableBeds}/${h.totalBeds}", style = MaterialTheme.typography.bodyMedium)
                    Text("Facilities: ${h.facilities.take(6).joinToString()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Govt Schemes: ${h.governmentSchemes.joinToString().ifBlank { "None" }}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text("Insurance: ${h.acceptedInsurance.joinToString().ifBlank { "None" }}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
