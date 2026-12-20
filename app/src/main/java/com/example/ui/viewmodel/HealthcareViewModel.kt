package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LocationHelper
import com.example.data.model.AiTaskState
import com.example.data.model.Appointment
import com.example.data.model.AuditLog
import com.example.data.model.BillLineItem
import com.example.data.model.ChatMessage
import com.example.data.model.EmergencyRequest
import com.example.data.model.Hospital
import com.example.data.model.InsurancePolicy
import com.example.data.model.MedicalBill
import com.example.data.model.MedicalReport
import com.example.data.model.PatientProfile
import com.example.data.model.UiState
import com.example.data.repository.AiHealthcareRepository
import com.example.data.repository.HealthcareRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "HealthcareVM"
private const val STOP_TIMEOUT_MS = 5000L

class HealthcareViewModel(
    private val repository: HealthcareRepository,
    private val aiRepository: AiHealthcareRepository,
    val currentUserId: String,
    userDisplayName: String,
    userEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error", root)
                emit(UiState.Error(root.message ?: "Unable to sync data from Firestore."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)

    val hospitalsState: StateFlow<UiState<List<Hospital>>> =
        repository.observeHospitals(currentUserId).toUiStateFlow()

    val profileState: StateFlow<UiState<PatientProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow()

    val appointmentsState: StateFlow<UiState<List<Appointment>>> =
        repository.observeAppointments(currentUserId).toUiStateFlow()

    val reportsState: StateFlow<UiState<List<MedicalReport>>> =
        repository.observeReports(currentUserId).toUiStateFlow()

    val billsState: StateFlow<UiState<List<MedicalBill>>> =
        repository.observeBills(currentUserId).toUiStateFlow()

    val insuranceState: StateFlow<UiState<List<InsurancePolicy>>> =
        repository.observeInsurance(currentUserId).toUiStateFlow()

    val emergenciesState: StateFlow<UiState<List<EmergencyRequest>>> =
        repository.observeEmergencies(currentUserId).toUiStateFlow()

    val chatMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeChatMessages(currentUserId).toUiStateFlow()

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).toUiStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _compareIds = MutableStateFlow<Set<String>>(emptySet())
    val compareIds: StateFlow<Set<String>> = _compareIds.asStateFlow()

    private val _selectedHospitalForTools = MutableStateFlow<Hospital?>(null)
    val selectedHospitalForTools: StateFlow<Hospital?> = _selectedHospitalForTools.asStateFlow()

    private val _chatAiState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val chatAiState: StateFlow<AiTaskState<String>> = _chatAiState.asStateFlow()

    private val _reportAiState = MutableStateFlow<AiTaskState<MedicalReport>>(AiTaskState.Idle)
    val reportAiState: StateFlow<AiTaskState<MedicalReport>> = _reportAiState.asStateFlow()

    private val _schemeAiState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val schemeAiState: StateFlow<AiTaskState<String>> = _schemeAiState.asStateFlow()

    private val _emergencyAiState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val emergencyAiState: StateFlow<AiTaskState<String>> = _emergencyAiState.asStateFlow()

    private val _userLat = MutableStateFlow<Double?>(null)
    val userLat: StateFlow<Double?> = _userLat.asStateFlow()
    private val _userLon = MutableStateFlow<Double?>(null)
    val userLon: StateFlow<Double?> = _userLon.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(userDisplayName, userEmail)
            repository.ensureDemoHospitalsSeeded()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateUserLocation(lat: Double, lon: Double) {
        _userLat.value = lat
        _userLon.value = lon
    }

    fun distanceToHospitalKm(h: Hospital): Double? {
        val lat = _userLat.value ?: return null
        val lon = _userLon.value ?: return null
        if (h.latitude == 0.0 && h.longitude == 0.0) return null
        return LocationHelper.haversineKm(lat, lon, h.latitude, h.longitude)
    }

    fun toggleCompare(hospitalId: String) {
        val current = _compareIds.value.toMutableSet()
        if (current.contains(hospitalId)) {
            current.remove(hospitalId)
        } else if (current.size < 3) {
            current.add(hospitalId)
        } else {
            _statusMessage.value = "You can compare up to 3 hospitals at once."
        }
        _compareIds.value = current
    }

    fun clearCompare() {
        _compareIds.value = emptySet()
    }

    fun selectHospitalForTools(hospital: Hospital) {
        _selectedHospitalForTools.value = hospital
    }

    fun saveProfile(profile: PatientProfile) {
        viewModelScope.launch {
            repository.updateProfile(profile)
                .onSuccess { _statusMessage.value = "Patient profile saved securely." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save profile." }
        }
    }

    fun bookAppointment(
        hospital: Hospital,
        doctorName: String,
        specialty: String,
        fee: Long,
        slotDate: String,
        slotTime: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.bookAppointment(
                Appointment(
                    hospitalId = hospital.id,
                    hospitalName = hospital.name,
                    doctorName = doctorName,
                    specialty = specialty,
                    slotDate = slotDate,
                    slotTime = slotTime,
                    consultationFee = fee,
                    notes = notes
                )
            ).onSuccess {
                _statusMessage.value = "Appointment requested with $doctorName."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not request appointment."
            }
        }
    }

    fun cancelAppointment(appointmentId: String) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(appointmentId, "cancelled")
                .onSuccess { _statusMessage.value = "Appointment cancelled." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to cancel appointment." }
        }
    }

    fun saveCostEstimateAsBill(
        hospital: Hospital,
        treatmentName: String,
        roomCategory: String,
        stayDays: Long,
        lineItems: List<BillLineItem>,
        insuranceName: String,
        schemeName: String,
        verificationStatus: String
    ) {
        viewModelScope.launch {
            val total = lineItems.sumOf { it.amount }
            repository.saveBill(
                MedicalBill(
                    hospitalId = hospital.id,
                    hospitalName = hospital.name,
                    treatmentName = treatmentName,
                    roomCategory = roomCategory,
                    stayDays = stayDays,
                    estimatedTotal = total,
                    actualTotal = 0L,
                    insuranceName = insuranceName,
                    schemeName = schemeName,
                    priceSource = "Published ${hospital.priceEffectiveDate.ifBlank { "hospital schedule" }} (${hospital.verifiedStatus})",
                    verificationStatus = verificationStatus,
                    exclusionsNote = "Implants, high-end consumables, emergency ICU upgrades, and complication charges may be billed separately by the hospital.",
                    paymentStatus = "estimate",
                    lineItems = lineItems
                )
            ).onSuccess {
                _statusMessage.value = "Transparent estimate saved to your bills."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save estimate."
            }
        }
    }

    fun updateBillActuals(billId: String, actualTotal: Long, varianceReason: String, paymentStatus: String) {
        viewModelScope.launch {
            repository.updateBillActuals(billId, actualTotal, varianceReason, paymentStatus)
                .onSuccess { _statusMessage.value = "Bill actuals updated." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update bill." }
        }
    }

    fun saveInsurancePolicy(
        providerName: String,
        policyType: String,
        maskedNumber: String,
        coverageLimit: Long,
        notes: String
    ) {
        viewModelScope.launch {
            repository.saveInsurancePolicy(
                InsurancePolicy(
                    providerName = providerName,
                    policyType = policyType,
                    maskedNumber = maskedNumber,
                    coverageLimit = coverageLimit,
                    verificationStatus = "unverified",
                    notes = notes
                )
            ).onSuccess {
                _statusMessage.value = "Policy saved. Verify eligibility directly with the insurer/TPA."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save policy."
            }
        }
    }

    fun deleteInsurancePolicy(policyId: String) {
        viewModelScope.launch {
            repository.deleteInsurancePolicy(policyId)
                .onSuccess { _statusMessage.value = "Policy removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete policy." }
        }
    }

    fun saveHospitalAdmin(hospital: Hospital, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveHospital(hospital, isNew)
                .onSuccess {
                    _statusMessage.value = if (isNew) {
                        "Hospital registered & live for patients."
                    } else {
                        "Hospital pricing & inventory updated."
                    }
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Permission denied or save failed."
                }
        }
    }

    fun sendChatMessage(prompt: String, language: String, history: List<ChatMessage>, hospitals: List<Hospital>) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            repository.saveChatMessage("user", prompt, language)
            _chatAiState.value = AiTaskState.Loading
            val hospitalSummary = hospitals.take(6).joinToString("\n") { h ->
                "- ${h.name} (${h.city}): OPD ₹${h.consultationFeeMin}-₹${h.consultationFeeMax}, Ward ₹${h.generalWardPrice}/day, ICU ₹${h.icuPrice}/day, Schemes: ${h.governmentSchemes.joinToString()}"
            }
            try {
                val reply = aiRepository.streamAssistantReply(
                    history = history,
                    userPrompt = prompt,
                    language = language,
                    hospitalContextSummary = hospitalSummary,
                    onChunk = { partial -> _chatAiState.value = AiTaskState.Streaming(partial) }
                )
                if (reply.isNotBlank()) {
                    repository.saveChatMessage("assistant", reply, language)
                    _chatAiState.value = AiTaskState.Idle
                } else {
                    _chatAiState.value = AiTaskState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatAiState.value = AiTaskState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat AI failed", e)
                _chatAiState.value = AiTaskState.Error(e.localizedMessage ?: "AI assistant unavailable.")
            }
        }
    }

    fun analyzeReport(bitmap: Bitmap?, rawText: String, sourceType: String, language: String) {
        if (bitmap == null && rawText.isBlank()) {
            _statusMessage.value = "Upload a report image or paste lab report text first."
            return
        }
        viewModelScope.launch {
            _reportAiState.value = AiTaskState.Loading
            try {
                val report = aiRepository.analyzeMedicalReport(bitmap, rawText, sourceType, language)
                repository.saveMedicalReport(report)
                    .onSuccess {
                        _reportAiState.value = AiTaskState.Success(report)
                        _statusMessage.value = "Report analyzed and saved securely."
                    }
                    .onFailure {
                        _reportAiState.value = AiTaskState.Success(report)
                        _statusMessage.value = "Analyzed, but failed to save to history: ${it.localizedMessage}"
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Report analysis timed out", e)
                _reportAiState.value = AiTaskState.Error("Analysis timed out. Please retry with a clearer image.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Report analysis failed", e)
                _reportAiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to analyze report.")
            }
        }
    }

    fun clearReportAiState() {
        _reportAiState.value = AiTaskState.Idle
    }

    fun askAiAboutSchemes(policies: List<InsurancePolicy>, hospitals: List<Hospital>, language: String) {
        viewModelScope.launch {
            _schemeAiState.value = AiTaskState.Loading
            try {
                val policyStr = if (policies.isEmpty()) "None added yet" else policies.joinToString(", ") { "${it.providerName} (${it.policyType})" }
                val hospStr = hospitals.take(5).joinToString("; ") { "${it.name} [${it.governmentSchemes.joinToString()}]" }
                val answer = aiRepository.explainInsuranceAndSchemes(policyStr, hospStr, language)
                _schemeAiState.value = AiTaskState.Success(answer)
            } catch (e: TimeoutCancellationException) {
                _schemeAiState.value = AiTaskState.Error("Timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scheme AI failed", e)
                _schemeAiState.value = AiTaskState.Error(e.localizedMessage ?: "Unable to fetch scheme explanation.")
            }
        }
    }

    fun submitEmergency(
        specialty: String,
        description: String,
        city: String,
        shareLocation: Boolean,
        hospitals: List<Hospital>
    ) {
        viewModelScope.launch {
            _emergencyAiState.value = AiTaskState.Loading
            val lat = if (shareLocation) (_userLat.value ?: 0.0) else 0.0
            val lon = if (shareLocation) (_userLon.value ?: 0.0) else 0.0

            val ranked = hospitals
                .filter { it.emergencyAvailable }
                .sortedWith(
                    compareByDescending<Hospital> { it.specialties.contains(specialty) }
                        .thenByDescending { it.city.equals(city, ignoreCase = true) }
                        .thenByDescending { it.availableBeds }
                )

            val guidance = try {
                aiRepository.generateEmergencyGuidance(specialty, description, city, ranked)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Emergency AI guidance error", e)
                "CALL 112 IMMEDIATELY in any life-threatening emergency. Demo guidance unavailable (${e.localizedMessage ?: "network error"})."
            }

            repository.submitEmergencyRequest(
                EmergencyRequest(
                    specialty = specialty,
                    description = description,
                    city = city,
                    locationShared = shareLocation,
                    latitude = lat,
                    longitude = lon,
                    status = "searching",
                    aiGuidance = guidance,
                    simulatedDemo = true
                )
            ).onSuccess {
                _emergencyAiState.value = AiTaskState.Success(guidance)
                _statusMessage.value = "Emergency request sent to demo hospitals. Call 112 immediately in a real emergency."
            }.onFailure {
                _emergencyAiState.value = AiTaskState.Error(it.localizedMessage ?: "Failed to submit emergency request.")
            }
        }
    }

    fun simulateHospitalEmergencyDecision(
        requestId: String,
        status: String,
        hospital: Hospital?,
        bedType: String = "Emergency / ICU Bed"
    ) {
        viewModelScope.launch {
            repository.updateEmergencyResponse(
                requestId = requestId,
                status = status,
                acceptedHospitalName = hospital?.name.orEmpty(),
                acceptedHospitalPhone = if (status == "accepted" || status == "en_route") hospital?.phone.orEmpty() else "",
                acceptedBedType = if (status == "accepted" || status == "en_route") bedType else ""
            ).onSuccess {
                _statusMessage.value = when (status) {
                    "accepted" -> "Simulated hospital accepted the request."
                    "en_route" -> "Status updated: Ambulance / patient en route."
                    else -> "Emergency request updated."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not update emergency request."
            }
        }
    }
}
