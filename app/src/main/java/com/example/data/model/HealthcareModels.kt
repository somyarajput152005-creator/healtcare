package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PatientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val city: String = "Jaipur",
    val state: String = "Rajasthan",
    val ageYears: Long = 0L,
    val bloodGroup: String = "",
    val allergies: String = "",
    val chronicConditions: String = "",
    val consentMedicalData: Boolean = false,
    val preferredLanguage: String = "en",
    val role: String = "patient",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DoctorEntry(
    val name: String = "",
    val specialty: String = "",
    val qualification: String = "",
    val consultationFee: Long = 0L,
    val schedule: String = "",
    val availableToday: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class PricedServiceEntry(
    val name: String = "",
    val category: String = "",
    val price: Long = 0L,
    val effectiveDate: String = "",
    val verifiedStatus: String = "demo"
)

@Keep
@IgnoreExtraProperties
data class RoomInventoryEntry(
    val category: String = "",
    val pricePerDay: Long = 0L,
    val totalBeds: Long = 0L,
    val availableBeds: Long = 0L,
    val acAvailable: Boolean = false,
    val attachedBath: Boolean = false,
    val nursingAvailable: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class Hospital(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val city: String = "",
    val state: String = "",
    val address: String = "",
    val phone: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val specialties: List<String> = emptyList(),
    val facilities: List<String> = emptyList(),
    val emergencyAvailable: Boolean = false,
    val verifiedStatus: String = "demo",
    val simulatedDemo: Boolean = true,
    val hasVerifiedRating: Boolean = false,
    val rating: Double = 0.0,
    val consultationFeeMin: Long = 0L,
    val consultationFeeMax: Long = 0L,
    val generalWardPrice: Long = 0L,
    val privateRoomPrice: Long = 0L,
    val icuPrice: Long = 0L,
    val totalBeds: Long = 0L,
    val availableBeds: Long = 0L,
    val priceEffectiveDate: String = "",
    val acceptedInsurance: List<String> = emptyList(),
    val governmentSchemes: List<String> = emptyList(),
    val doctors: List<DoctorEntry> = emptyList(),
    val diagnostics: List<PricedServiceEntry> = emptyList(),
    val treatments: List<PricedServiceEntry> = emptyList(),
    val rooms: List<RoomInventoryEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hospitalId: String = "",
    val hospitalName: String = "",
    val doctorName: String = "",
    val specialty: String = "",
    val slotDate: String = "",
    val slotTime: String = "",
    val consultationFee: Long = 0L,
    val status: String = "requested",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LabParameter(
    val name: String = "",
    val value: String = "",
    val unit: String = "",
    val referenceRange: String = "",
    val flag: String = "normal",
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class MedicalReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceType: String = "image",
    val language: String = "en",
    val summary: String = "",
    val disclaimer: String = "",
    val outOfRangeCount: Long = 0L,
    val parameters: List<LabParameter> = emptyList(),
    val completedTests: List<String> = emptyList(),
    val pendingOrderedTests: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BillLineItem(
    val label: String = "",
    val category: String = "",
    val amount: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class MedicalBill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hospitalId: String = "",
    val hospitalName: String = "",
    val treatmentName: String = "",
    val roomCategory: String = "General Ward",
    val stayDays: Long = 1L,
    val estimatedTotal: Long = 0L,
    val actualTotal: Long = 0L,
    val insuranceName: String = "",
    val schemeName: String = "",
    val priceSource: String = "",
    val verificationStatus: String = "indicative",
    val exclusionsNote: String = "",
    val varianceReason: String = "",
    val paymentStatus: String = "estimate",
    val lineItems: List<BillLineItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InsurancePolicy(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerName: String = "",
    val policyType: String = "govt_scheme",
    val maskedNumber: String = "",
    val coverageLimit: Long = 0L,
    val verificationStatus: String = "unverified",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmergencyRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val specialty: String = "Emergency Medicine",
    val description: String = "",
    val city: String = "Jaipur",
    val locationShared: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = "searching",
    val acceptedHospitalName: String = "",
    val acceptedHospitalPhone: String = "",
    val acceptedBedType: String = "",
    val aiGuidance: String = "",
    val simulatedDemo: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "user",
    val text: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val resourceType: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val partialText: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}
