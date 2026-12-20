package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.BrandConfig
import com.example.data.model.Appointment
import com.example.data.model.Hospital
import com.example.data.model.InsurancePolicy
import com.example.data.model.MedicalBill
import com.example.data.model.MedicalReport
import com.example.data.model.PatientProfile
import com.example.data.model.UiState
import com.example.ui.components.Emergency112Banner
import com.example.ui.components.PriceMetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.MonoFontFamily

@Composable
fun DashboardScreen(
    profileState: UiState<PatientProfile?>,
    hospitalsState: UiState<List<Hospital>>,
    appointmentsState: UiState<List<Appointment>>,
    reportsState: UiState<List<MedicalReport>>,
    billsState: UiState<List<MedicalBill>>,
    insuranceState: UiState<List<InsurancePolicy>>,
    onNavigateHospitals: () -> Unit,
    onNavigateAi: (Int) -> Unit,
    onNavigateCareTools: (Int) -> Unit,
    onNavigateEmergencyAdmin: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val bills = (billsState as? UiState.Success)?.data.orEmpty()
    val policies = (insuranceState as? UiState.Success)?.data.orEmpty()

    val upcomingCount = appointments.count { it.status == "requested" || it.status == "confirmed" }
    val estimatedTotal = bills.sumOf { it.estimatedTotal }
    val displayName = profile?.displayName?.substringBefore(" ").orEmpty().ifBlank { "Patient" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.LocalHospital,
                            contentDescription = BrandConfig.APP_NAME,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            BrandConfig.APP_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            profile?.city?.ifBlank { "India" } ?: "India",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("open_profile_button")
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = "Patient Profile")
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                    }
                }
            }
        }

        // Welcome Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_healthcare),
                        contentDescription = "Modern hospital atrium",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x330B1F33),
                                        Color(0xCC0B1F33)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusBadge(
                            label = "Transparent Healthcare • Demo Mode",
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                        Text(
                            text = "Namaste, $displayName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Compare real prices, analyze lab reports, and plan care with confidence.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Emergency 112 Strip
        item { Emergency112Banner() }

        // KPI Metrics 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Appointments",
                        value = "$upcomingCount",
                        subtitle = "Upcoming",
                        icon = Icons.Filled.CalendarMonth,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigateCareTools(2) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "AI Reports",
                        value = "${reports.size}",
                        subtitle = "Analyzed",
                        icon = Icons.Filled.Description,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigateAi(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Est. Expenses",
                        value = if (estimatedTotal > 0L) formatInr(estimatedTotal) else "₹0",
                        subtitle = "${bills.size} saved bill(s)",
                        icon = Icons.Filled.ReceiptLong,
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigateCareTools(0) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Schemes & Policies",
                        value = "${policies.size}",
                        subtitle = "Active records",
                        icon = Icons.Filled.HealthAndSafety,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigateCareTools(3) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Grid
        item {
            SectionHeader("Smart Care Tools", "Instant patient workflows")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "Compare Prices",
                        icon = Icons.Filled.CompareArrows,
                        onClick = onNavigateHospitals,
                        modifier = Modifier.weight(1f).testTag("qa_compare")
                    )
                    QuickActionTile(
                        title = "AI Assistant",
                        icon = Icons.Filled.AutoAwesome,
                        onClick = { onNavigateAi(0) },
                        modifier = Modifier.weight(1f).testTag("qa_ai_chat")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "What Can I Afford?",
                        icon = Icons.Filled.Savings,
                        onClick = { onNavigateCareTools(1) },
                        modifier = Modifier.weight(1f).testTag("qa_afford")
                    )
                    QuickActionTile(
                        title = "Emergency Desk",
                        icon = Icons.Filled.Emergency,
                        onClick = { onNavigateEmergencyAdmin(0) },
                        modifier = Modifier.weight(1f).testTag("qa_emergency")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "Report Analyzer",
                        icon = Icons.Filled.Description,
                        onClick = { onNavigateAi(1) },
                        modifier = Modifier.weight(1f).testTag("qa_reports")
                    )
                    QuickActionTile(
                        title = "Hospital Admin",
                        icon = Icons.Filled.AdminPanelSettings,
                        onClick = { onNavigateEmergencyAdmin(1) },
                        modifier = Modifier.weight(1f).testTag("qa_admin")
                    )
                }
            }
        }

        // Recent Medical Report Highlight
        if (reports.isNotEmpty()) {
            val latest = reports.first()
            item {
                SectionHeader("Latest Lab Report", "Explained by Gemini AI", "Open", { onNavigateAi(1) })
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateAi(1) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(latest.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                label = if (latest.outOfRangeCount > 0) "${latest.outOfRangeCount} flagged" else "In range",
                                containerColor = if (latest.outOfRangeCount > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = if (latest.outOfRangeCount > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            latest.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Nearby / Featured Hospitals Preview
        item {
            SectionHeader("Tier 2/3 Hospital Network", "Transparent published INR schedules", "View All", onNavigateHospitals)
            Spacer(Modifier.height(8.dp))
            when (hospitalsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                is UiState.Error -> Text(
                    hospitalsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                is UiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        hospitals.take(3).forEach { h ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { onNavigateHospitals() },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(h.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${h.city}, ${h.state} • ${h.availableBeds}/${h.totalBeds} beds open",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        VerificationBadge(h.verifiedStatus, h.simulatedDemo)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PriceMetricPill("OPD", h.consultationFeeMin, Modifier.weight(1f))
                                        PriceMetricPill("Ward/day", h.generalWardPrice, Modifier.weight(1f))
                                        PriceMetricPill("ICU/day", h.icuPrice, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Demo notice footer
        item {
            Text(
                BrandConfig.DEMO_DISCLOSURE,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(60.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
        }
    }
}
