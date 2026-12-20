package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.config.BrandConfig
import com.example.core.PdfBillGenerator
import com.example.data.model.AiTaskState
import com.example.data.model.Appointment
import com.example.data.model.BillLineItem
import com.example.data.model.Hospital
import com.example.data.model.InsurancePolicy
import com.example.data.model.MedicalBill
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.MonoFontFamily

@Composable
fun CareToolsScreen(
    initialTab: Int,
    preselectedHospital: Hospital?,
    hospitalsState: UiState<List<Hospital>>,
    appointmentsState: UiState<List<Appointment>>,
    billsState: UiState<List<MedicalBill>>,
    insuranceState: UiState<List<InsurancePolicy>>,
    schemeAiState: AiTaskState<String>,
    onSaveEstimate: (Hospital, String, String, Long, List<BillLineItem>, String, String, String) -> Unit,
    onUpdateBillActuals: (String, Long, String, String) -> Unit,
    onBookAppointment: (Hospital, String, String, Long, String, String, String) -> Unit,
    onCancelAppointment: (String) -> Unit,
    onSavePolicy: (String, String, String, Long, String) -> Unit,
    onDeletePolicy: (String) -> Unit,
    onAskSchemeAi: (List<InsurancePolicy>, List<Hospital>, String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val bills = (billsState as? UiState.Success)?.data.orEmpty()
    val policies = (insuranceState as? UiState.Success)?.data.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Costs, Bills & Care",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
        )

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Estimator & Bills") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("What Can I Afford?") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Appointments") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Insurance & Schemes") })
        }

        when (selectedTab) {
            0 -> EstimatorAndBillsTab(hospitals, preselectedHospital, bills, onSaveEstimate, onUpdateBillActuals)
            1 -> AffordabilityTab(hospitals) { h -> selectedTab = 0 }
            2 -> AppointmentsTab(hospitals, preselectedHospital, appointments, onBookAppointment, onCancelAppointment)
            3 -> InsuranceTab(hospitals, policies, schemeAiState, onSavePolicy, onDeletePolicy, onAskSchemeAi)
        }
    }
}

@Composable
private fun EstimatorAndBillsTab(
    hospitals: List<Hospital>,
    preselected: Hospital?,
    bills: List<MedicalBill>,
    onSaveEstimate: (Hospital, String, String, Long, List<BillLineItem>, String, String, String) -> Unit,
    onUpdateBillActuals: (String, Long, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedHospital by remember(hospitals, preselected) {
        mutableStateOf(preselected ?: hospitals.firstOrNull())
    }
    var selectedTreatmentIdx by remember(selectedHospital) { mutableIntStateOf(0) }
    var selectedRoomIdx by remember(selectedHospital) { mutableIntStateOf(0) }
    var stayDaysText by remember { mutableStateOf("2") }
    var medicinesAllowanceText by remember { mutableStateOf("1800") }
    var followUpText by remember { mutableStateOf("500") }
    val selectedDiagnostics = remember(selectedHospital) { mutableStateListOf<String>() }
    var editingBill by remember { mutableStateOf<MedicalBill?>(null) }

    val h = selectedHospital
    val stayDays = stayDaysText.toLongOrNull()?.coerceIn(1L, 90L) ?: 1L
    val medsAllowance = medicinesAllowanceText.toLongOrNull()?.coerceIn(0L, 500000L) ?: 0L
    val followUp = followUpText.toLongOrNull()?.coerceIn(0L, 50000L) ?: 0L

    val lineItems = remember(h, selectedTreatmentIdx, selectedRoomIdx, stayDays, medsAllowance, followUp, selectedDiagnostics.toList()) {
        if (h == null) emptyList()
        else buildList {
            val opdFee = h.doctors.firstOrNull()?.consultationFee ?: h.consultationFeeMin
            add(BillLineItem("Initial Consultation", "Consultation", opdFee))
            val treatment = h.treatments.getOrNull(selectedTreatmentIdx)
            if (treatment != null) {
                add(BillLineItem(treatment.name, "Treatment", treatment.price))
            }
            val room = h.rooms.getOrNull(selectedRoomIdx)
            val roomRate = room?.pricePerDay ?: h.generalWardPrice
            add(BillLineItem("${room?.category ?: "General Ward"} × $stayDays day(s)", "Room", roomRate * stayDays))
            h.diagnostics.filter { it.name in selectedDiagnostics }.forEach { d ->
                add(BillLineItem(d.name, "Diagnostics", d.price))
            }
            if (medsAllowance > 0L) add(BillLineItem("Medicines Allowance (Indicative)", "Medicines", medsAllowance))
            if (followUp > 0L) add(BillLineItem("Follow-up Visit", "Follow-up", followUp))
        }
    }
    val estTotal = lineItems.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (h == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = "No hospitals loaded",
                    description = "Visit the Hospitals tab or register a hospital in Admin Portal first."
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Medical Cost Estimator", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            VerificationBadge(h.verifiedStatus, h.simulatedDemo)
                        }

                        Text("Hospital", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hospitals.forEach { cand ->
                                FilterChip(
                                    selected = cand.id == h.id,
                                    onClick = { selectedHospital = cand },
                                    label = { Text("${cand.city} • ${cand.name.take(18)}") }
                                )
                            }
                        }

                        if (h.treatments.isNotEmpty()) {
                            Text("Treatment / Procedure", style = MaterialTheme.typography.labelLarge)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                h.treatments.forEachIndexed { idx, t ->
                                    FilterChip(
                                        selected = selectedTreatmentIdx == idx,
                                        onClick = { selectedTreatmentIdx = idx },
                                        label = { Text("${t.name} (${formatInr(t.price)})") }
                                    )
                                }
                            }
                        }

                        if (h.rooms.isNotEmpty()) {
                            Text("Room Category", style = MaterialTheme.typography.labelLarge)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                h.rooms.forEachIndexed { idx, r ->
                                    FilterChip(
                                        selected = selectedRoomIdx == idx,
                                        onClick = { selectedRoomIdx = idx },
                                        label = { Text("${r.category} (${formatInr(r.pricePerDay)}/d)") }
                                    )
                                }
                            }
                        }

                        if (h.diagnostics.isNotEmpty()) {
                            Text("Optional Diagnostics", style = MaterialTheme.typography.labelLarge)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                h.diagnostics.take(5).forEach { d ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (d.name in selectedDiagnostics) selectedDiagnostics.remove(d.name)
                                                else selectedDiagnostics.add(d.name)
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = d.name in selectedDiagnostics,
                                            onCheckedChange = { checked ->
                                                if (checked) selectedDiagnostics.add(d.name)
                                                else selectedDiagnostics.remove(d.name)
                                            }
                                        )
                                        Text(d.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                        Text(formatInr(d.price), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stayDaysText,
                                onValueChange = { stayDaysText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Days") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = medicinesAllowanceText,
                                onValueChange = { medicinesAllowanceText = it.filter(Char::isDigit).take(6) },
                                label = { Text("Meds Est. ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = followUpText,
                                onValueChange = { followUpText = it.filter(Char::isDigit).take(5) },
                                label = { Text("Follow-up ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider()
                        lineItems.forEach { li ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(li.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(formatInr(li.amount), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                            }
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Estimated Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Source: ${h.priceEffectiveDate.ifBlank { "Indicative" }} • Excludes implants & complications",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatInr(estTotal),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = {
                                val tName = h.treatments.getOrNull(selectedTreatmentIdx)?.name ?: "General Care Estimate"
                                val rName = h.rooms.getOrNull(selectedRoomIdx)?.category ?: "General Ward"
                                onSaveEstimate(
                                    h, tName, rName, stayDays, lineItems,
                                    h.acceptedInsurance.firstOrNull().orEmpty(),
                                    h.governmentSchemes.firstOrNull().orEmpty(),
                                    if (h.simulatedDemo) "indicative" else "verified"
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_bill_estimate_button")
                        ) {
                            Icon(Icons.Filled.ReceiptLong, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save Transparent Estimate")
                        }
                    }
                }
            }
        }

        item {
            Text("Saved Transparent Bills", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        if (bills.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.PictureAsPdf,
                    title = "No saved estimates yet",
                    description = "Save an itemized estimate above to track actual vs estimated costs and export a PDF bill."
                )
            }
        } else {
            items(bills, key = { it.id }) { bill ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bill.treatmentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${bill.hospitalName} • ${bill.roomCategory} (${bill.stayDays}d)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(
                                bill.paymentStatus.uppercase(),
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Est: ${formatInr(bill.estimatedTotal)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold)
                            if (bill.actualTotal > 0L) {
                                Text(
                                    "Actual: ${formatInr(bill.actualTotal)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = if (bill.actualTotal > bill.estimatedTotal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (bill.varianceReason.isNotBlank()) {
                            Text("Variance reason: ${bill.varianceReason}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { editingBill = bill },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Log Actual Bill")
                            }
                            Button(
                                onClick = { PdfBillGenerator.generateAndShareBill(context, bill) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("export_pdf_button_${bill.id}")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF")
                            }
                        }
                    }
                }
            }
        }
    }

    val target = editingBill
    if (target != null) {
        var actualText by remember(target) { mutableStateOf(if (target.actualTotal > 0) "${target.actualTotal}" else "${target.estimatedTotal}") }
        var reason by remember(target) { mutableStateOf(target.varianceReason) }
        var status by remember(target) { mutableStateOf(if (target.paymentStatus == "estimate") "pending" else target.paymentStatus) }

        AlertDialog(
            onDismissRequest = { editingBill = null },
            title = { Text("Update Actual Charges") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = actualText,
                        onValueChange = { actualText = it.filter(Char::isDigit) },
                        label = { Text("Actual Billed Total (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason for additional charges (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("pending", "partially_paid", "paid").forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.replace("_", " ")) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBillActuals(target.id, actualText.toLongOrNull() ?: target.estimatedTotal, reason, status)
                    editingBill = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingBill = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AffordabilityTab(
    hospitals: List<Hospital>,
    onPickHospital: (Hospital) -> Unit
) {
    var budgetText by remember { mutableStateOf("25000") }
    val budget = budgetText.toLongOrNull() ?: 0L

    val matches = remember(hospitals, budget) {
        hospitals.flatMap { h ->
            h.treatments.map { t -> Triple(h, t.name, t.price) }
        }.filter { (_, _, price) -> budget <= 0L || price <= budget }
            .sortedBy { it.third }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = AmberContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Warning, null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                    Text(BrandConfig.AFFORDABILITY_PRIORITY_NOTE, style = MaterialTheme.typography.labelMedium, color = AmberWarning)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("What Can I Afford?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Enter Healthcare Budget (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("budget_input")
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("5000", "15000", "25000", "50000", "150000").forEach { preset ->
                            FilterChip(selected = budgetText == preset, onClick = { budgetText = preset }, label = { Text(formatInr(preset.toLong())) })
                        }
                    }
                }
            }
        }

        if (matches.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Savings,
                    title = "No published packages within ${formatInr(budget)}",
                    description = "Try increasing the budget or explore PM-JAY / State Scheme empaneled hospitals."
                )
            }
        } else {
            items(matches) { (h, treatment, price) ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onPickHospital(h) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(treatment, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${h.name} • ${h.city}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (h.governmentSchemes.isNotEmpty()) {
                                Text("Schemes: ${h.governmentSchemes.take(2).joinToString()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(formatInr(price), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppointmentsTab(
    hospitals: List<Hospital>,
    preselected: Hospital?,
    appointments: List<Appointment>,
    onBook: (Hospital, String, String, Long, String, String, String) -> Unit,
    onCancel: (String) -> Unit
) {
    var selectedH by remember(hospitals, preselected) { mutableStateOf(preselected ?: hospitals.firstOrNull()) }
    var docIdx by remember(selectedH) { mutableIntStateOf(0) }
    var slotDate by remember { mutableStateOf("2026-12-23") }
    var slotTime by remember { mutableStateOf("10:30 AM") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val h = selectedH
        if (h != null) {
            item {
                Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Book Appointment Request", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hospitals.forEach { cand ->
                                FilterChip(selected = cand.id == h.id, onClick = { selectedH = cand }, label = { Text("${cand.city}: ${cand.name.take(14)}") })
                            }
                        }
                        if (h.doctors.isNotEmpty()) {
                            Text("Select Doctor", style = MaterialTheme.typography.labelLarge)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                h.doctors.forEachIndexed { idx, d ->
                                    FilterChip(selected = docIdx == idx, onClick = { docIdx = idx }, label = { Text("${d.name} (${formatInr(d.consultationFee)})") })
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = slotDate, onValueChange = { slotDate = it }, label = { Text("Date") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = slotTime, onValueChange = { slotTime = it }, label = { Text("Slot") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Reason / Notes (optional)") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                val doc = h.doctors.getOrNull(docIdx)
                                onBook(
                                    h,
                                    doc?.name ?: "Duty Medical Officer",
                                    doc?.specialty ?: "General Medicine",
                                    doc?.consultationFee ?: h.consultationFeeMin,
                                    slotDate, slotTime, notes
                                )
                                notes = ""
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("book_appointment_button")
                        ) {
                            Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Submit Appointment Request")
                        }
                    }
                }
            }
        }

        item { Text("My Appointment History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (appointments.isEmpty()) {
            item {
                EmptyStateCard(Icons.Filled.CalendarMonth, "No appointments yet", "Request a consultation slot above.")
            }
        } else {
            items(appointments, key = { it.id }) { a ->
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.doctorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${a.specialty} • ${a.hospitalName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(
                                a.status.uppercase(),
                                when (a.status) {
                                    "confirmed" -> MaterialTheme.colorScheme.tertiaryContainer
                                    "cancelled" -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                when (a.status) {
                                    "confirmed" -> MaterialTheme.colorScheme.onTertiaryContainer
                                    "cancelled" -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                        Text("${a.slotDate} at ${a.slotTime} • Fee: ${formatInr(a.consultationFee)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                        if (a.status == "requested" || a.status == "confirmed") {
                            TextButton(onClick = { onCancel(a.id) }) {
                                Text("Cancel Appointment", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsuranceTab(
    hospitals: List<Hospital>,
    policies: List<InsurancePolicy>,
    schemeAiState: AiTaskState<String>,
    onSavePolicy: (String, String, String, Long, String) -> Unit,
    onDeletePolicy: (String) -> Unit,
    onAskAi: (List<InsurancePolicy>, List<Hospital>, String) -> Unit
) {
    var providerName by remember { mutableStateOf("PM-JAY / Ayushman Bharat") }
    var policyType by remember { mutableStateOf("govt_scheme") }
    var maskedNo by remember { mutableStateOf("XXXX-4821") }
    var limitText by remember { mutableStateOf("500000") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(BrandConfig.INSURANCE_DISCLAIMER, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Insurance / Govt Scheme", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("govt_scheme" to "Govt Scheme", "private_insurance" to "Private", "corporate" to "Corporate").forEach { (k, label) ->
                            FilterChip(selected = policyType == k, onClick = { policyType = k }, label = { Text(label) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (BrandConfig.GOVERNMENT_SCHEMES + BrandConfig.PRIVATE_INSURERS).take(6).forEach { opt ->
                            FilterChip(selected = providerName == opt, onClick = { providerName = opt }, label = { Text(opt.take(20)) })
                        }
                    }
                    OutlinedTextField(value = providerName, onValueChange = { providerName = it }, label = { Text("Scheme or Insurer Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maskedNo, onValueChange = { maskedNo = it }, label = { Text("Masked Card/Policy #") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = limitText, onValueChange = { limitText = it.filter(Char::isDigit) }, label = { Text("Sum Insured ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = { onSavePolicy(providerName, policyType, maskedNo, limitText.toLongOrNull() ?: 0L, "") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Securely")
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onAskAi(policies, hospitals, "en") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Explain Eligible Hospitals & Coverage (AI)")
            }
        }

        when (schemeAiState) {
            is AiTaskState.Loading -> item { CircularProgressIndicator() }
            is AiTaskState.Success -> item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(16.dp)) {
                    Text(schemeAiState.data, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiTaskState.Error -> item {
                Text(schemeAiState.message, color = MaterialTheme.colorScheme.error)
            }
            else -> {}
        }

        items(policies, key = { it.id }) { p ->
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.providerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${p.policyType.replace("_", " ").uppercase()} • ${p.maskedNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Coverage: ${formatInr(p.coverageLimit)} • Status: ${p.verificationStatus}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                    }
                    IconButton(onClick = { onDeletePolicy(p.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete policy", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
