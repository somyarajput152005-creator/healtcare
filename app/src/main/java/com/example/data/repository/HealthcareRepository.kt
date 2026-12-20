package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.Appointment
import com.example.data.model.AuditLog
import com.example.data.model.BillLineItem
import com.example.data.model.ChatMessage
import com.example.data.model.DoctorEntry
import com.example.data.model.EmergencyRequest
import com.example.data.model.Hospital
import com.example.data.model.InsurancePolicy
import com.example.data.model.LabParameter
import com.example.data.model.MedicalBill
import com.example.data.model.MedicalReport
import com.example.data.model.PatientProfile
import com.example.data.model.PricedServiceEntry
import com.example.data.model.RoomInventoryEntry
import com.example.data.seed.DemoHospitalCatalog
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HealthcareRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: (error as? Exception)
        if (root != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(root, operation, path)
        }
        throw error
    }

    // --- REALTIME STREAMS ---

    fun observeHospitals(userId: String): Flow<List<Hospital>> =
        db.collection("hospitals")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Hospital::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.city }, { it.consultationFeeMin }))
            }
            .logFirestoreErrors(userId, OperationType.LIST, "hospitals")

    fun observeProfile(userId: String): Flow<PatientProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(PatientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAppointments(userId: String): Flow<List<Appointment>> = flow {
        val path = "users/$userId/appointments"
        emitAll(
            db.collection("users").document(userId).collection("appointments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Appointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeReports(userId: String): Flow<List<MedicalReport>> = flow {
        val path = "users/$userId/reports"
        emitAll(
            db.collection("users").document(userId).collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MedicalReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeBills(userId: String): Flow<List<MedicalBill>> = flow {
        val path = "users/$userId/bills"
        emitAll(
            db.collection("users").document(userId).collection("bills")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MedicalBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeInsurance(userId: String): Flow<List<InsurancePolicy>> = flow {
        val path = "users/$userId/insurance"
        emitAll(
            db.collection("users").document(userId).collection("insurance")
                .snapshots()
                .map { snap ->
                    snap.toObjects(InsurancePolicy::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeEmergencies(userId: String): Flow<List<EmergencyRequest>> = flow {
        val path = "users/$userId/emergencies"
        emitAll(
            db.collection("users").document(userId).collection("emergencies")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmergencyRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeChatMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/chat_messages"
        emitAll(
            db.collection("users").document(userId).collection("chat_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        val path = "users/$userId/audit_logs"
        emitAll(
            db.collection("users").document(userId).collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    // --- SEEDING DEMO HOSPITALS (Idempotent) ---

    suspend fun ensureDemoHospitalsSeeded(): Result<Unit> {
        val path = "hospitals"
        return try {
            val uid = requireUserId()
            val existing = db.collection("hospitals").limit(1).get().await()
            if (existing.isEmpty) {
                val batch = db.batch()
                DemoHospitalCatalog.buildSeedHospitals(ownerUid = uid).forEach { hospital ->
                    val docRef = db.collection("hospitals").document(hospital.id)
                    batch.set(docRef, hospitalToCreateMap(hospital, uid))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PATIENT PROFILE ---

    suspend fun ensureProfileInitialized(
        displayName: String,
        email: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Patient" }.take(120),
                    "email" to email.take(160),
                    "city" to "Jaipur",
                    "state" to "Rajasthan",
                    "ageYears" to 0L,
                    "bloodGroup" to "",
                    "allergies" to "",
                    "chronicConditions" to "",
                    "consentMedicalData" to false,
                    "preferredLanguage" to "en",
                    "role" to "patient",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(profile: PatientProfile): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            val safeName = profile.displayName.trim().ifBlank { "Patient" }.take(120)
            val safeAge = profile.ageYears.coerceIn(0L, 130L)
            val safeLang = if (profile.preferredLanguage == "hi") "hi" else "en"
            val safeRole = if (profile.role == "hospital_admin") "hospital_admin" else "patient"
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to profile.email.take(160),
                        "city" to profile.city.trim().take(80),
                        "state" to profile.state.trim().take(80),
                        "ageYears" to safeAge,
                        "bloodGroup" to profile.bloodGroup.trim().take(10),
                        "allergies" to profile.allergies.trim().take(400),
                        "chronicConditions" to profile.chronicConditions.trim().take(400),
                        "consentMedicalData" to profile.consentMedicalData,
                        "preferredLanguage" to safeLang,
                        "role" to safeRole,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "city" to profile.city.trim().take(80),
                        "state" to profile.state.trim().take(80),
                        "ageYears" to safeAge,
                        "bloodGroup" to profile.bloodGroup.trim().take(10),
                        "allergies" to profile.allergies.trim().take(400),
                        "chronicConditions" to profile.chronicConditions.trim().take(400),
                        "consentMedicalData" to profile.consentMedicalData,
                        "preferredLanguage" to safeLang,
                        "role" to safeRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "UPDATE_PROFILE", "patient_profile", "Updated profile & consent (${if (profile.consentMedicalData) "granted" else "revoked"}). ")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- HOSPITAL ADMIN CRUD ---

    suspend fun saveHospital(hospital: Hospital, isNew: Boolean): Result<String> {
        var path = "hospitals"
        return try {
            val uid = requireUserId()
            val docRef = if (isNew || hospital.id.isBlank()) {
                db.collection("hospitals").document()
            } else {
                db.collection("hospitals").document(hospital.id)
            }
            path = docRef.path
            if (isNew || hospital.id.isBlank()) {
                docRef.set(hospitalToCreateMap(hospital, uid)).await()
                recordAuditLog(uid, "CREATE_HOSPITAL", "hospital", "Registered hospital: ${hospital.name.take(80)}")
            } else {
                val updateMap = mapOf(
                    "name" to hospital.name.trim().take(160),
                    "city" to hospital.city.trim().take(80),
                    "state" to hospital.state.trim().take(80),
                    "address" to hospital.address.trim().take(300),
                    "phone" to hospital.phone.trim().take(32),
                    "latitude" to hospital.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to hospital.longitude.coerceIn(-180.0, 180.0),
                    "specialties" to hospital.specialties.take(25),
                    "facilities" to hospital.facilities.take(25),
                    "emergencyAvailable" to hospital.emergencyAvailable,
                    "verifiedStatus" to if (hospital.verifiedStatus in listOf("verified", "pending", "demo")) hospital.verifiedStatus else "pending",
                    "simulatedDemo" to hospital.simulatedDemo,
                    "hasVerifiedRating" to hospital.hasVerifiedRating,
                    "rating" to hospital.rating.coerceIn(0.0, 5.0),
                    "consultationFeeMin" to hospital.consultationFeeMin.coerceIn(0L, 50000L),
                    "consultationFeeMax" to hospital.consultationFeeMax.coerceIn(0L, 100000L),
                    "generalWardPrice" to hospital.generalWardPrice.coerceIn(0L, 100000L),
                    "privateRoomPrice" to hospital.privateRoomPrice.coerceIn(0L, 200000L),
                    "icuPrice" to hospital.icuPrice.coerceIn(0L, 500000L),
                    "totalBeds" to hospital.totalBeds.coerceIn(0L, 10000L),
                    "availableBeds" to hospital.availableBeds.coerceIn(0L, 10000L),
                    "priceEffectiveDate" to hospital.priceEffectiveDate.trim().take(32),
                    "acceptedInsurance" to hospital.acceptedInsurance.take(20),
                    "governmentSchemes" to hospital.governmentSchemes.take(15),
                    "doctors" to hospital.doctors.take(20).map(::doctorToMap),
                    "diagnostics" to hospital.diagnostics.take(30).map(::serviceToMap),
                    "treatments" to hospital.treatments.take(25).map(::serviceToMap),
                    "rooms" to hospital.rooms.take(12).map(::roomToMap),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
                recordAuditLog(uid, "UPDATE_HOSPITAL", "hospital", "Updated pricing/inventory for ${hospital.name.take(80)}")
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- APPOINTMENTS ---

    suspend fun bookAppointment(appointment: Appointment): Result<Unit> {
        var path = "appointments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("appointments").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "hospitalId" to appointment.hospitalId.take(128),
                "hospitalName" to appointment.hospitalName.take(160),
                "doctorName" to appointment.doctorName.take(120),
                "specialty" to appointment.specialty.take(100),
                "slotDate" to appointment.slotDate.take(32),
                "slotTime" to appointment.slotTime.take(32),
                "consultationFee" to appointment.consultationFee.coerceIn(0L, 100000L),
                "status" to "requested",
                "notes" to appointment.notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            recordAuditLog(uid, "BOOK_APPOINTMENT", "appointment", "Requested ${appointment.doctorName} at ${appointment.hospitalName}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(appointmentId: String, status: String): Result<Unit> {
        var path = "appointments"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank())
            val safeStatus = if (status in listOf("requested", "confirmed", "cancelled", "completed")) status else "cancelled"
            val ref = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAuditLog(uid, "UPDATE_APPOINTMENT", "appointment", "Appointment $appointmentId marked $safeStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEDICAL REPORTS ---

    suspend fun saveMedicalReport(report: MedicalReport): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reports").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to report.title.trim().ifBlank { "Lab Report Analysis" }.take(160),
                "sourceType" to if (report.sourceType in listOf("image", "pdf", "text")) report.sourceType else "image",
                "language" to if (report.language == "hi") "hi" else "en",
                "summary" to report.summary.take(6000),
                "disclaimer" to report.disclaimer.take(600),
                "outOfRangeCount" to report.outOfRangeCount.coerceIn(0L, 200L),
                "parameters" to report.parameters.take(40).map(::labParamToMap),
                "completedTests" to report.completedTests.take(30),
                "pendingOrderedTests" to report.pendingOrderedTests.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            recordAuditLog(uid, "SAVE_REPORT", "medical_report", "Saved AI explanation: ${report.title.take(80)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- BILLS ---

    suspend fun saveBill(bill: MedicalBill): Result<String> {
        var path = "bills"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("bills").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "hospitalId" to bill.hospitalId.take(128),
                "hospitalName" to bill.hospitalName.take(160),
                "treatmentName" to bill.treatmentName.take(160),
                "roomCategory" to bill.roomCategory.take(80),
                "stayDays" to bill.stayDays.coerceIn(0L, 365L),
                "estimatedTotal" to bill.estimatedTotal.coerceIn(0L, 50000000L),
                "actualTotal" to bill.actualTotal.coerceIn(0L, 50000000L),
                "insuranceName" to bill.insuranceName.take(120),
                "schemeName" to bill.schemeName.take(120),
                "priceSource" to bill.priceSource.take(200),
                "verificationStatus" to if (bill.verificationStatus in listOf("verified", "indicative", "unavailable")) bill.verificationStatus else "indicative",
                "exclusionsNote" to bill.exclusionsNote.take(1000),
                "varianceReason" to bill.varianceReason.take(600),
                "paymentStatus" to if (bill.paymentStatus in listOf("estimate", "pending", "paid", "partially_paid")) bill.paymentStatus else "estimate",
                "lineItems" to bill.lineItems.take(30).map(::billItemToMap),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            recordAuditLog(uid, "SAVE_BILL", "bill", "Saved estimate for ${bill.treatmentName} (${bill.hospitalName})")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBillActuals(
        billId: String,
        actualTotal: Long,
        varianceReason: String,
        paymentStatus: String
    ): Result<Unit> {
        var path = "bills"
        return try {
            val uid = requireUserId()
            require(billId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("bills").document(billId)
            path = ref.path
            ref.update(
                mapOf(
                    "actualTotal" to actualTotal.coerceIn(0L, 50000000L),
                    "varianceReason" to varianceReason.trim().take(600),
                    "paymentStatus" to if (paymentStatus in listOf("estimate", "pending", "paid", "partially_paid")) paymentStatus else "pending",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- INSURANCE POLICIES ---

    suspend fun saveInsurancePolicy(policy: InsurancePolicy): Result<Unit> {
        var path = "insurance"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("insurance").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "providerName" to policy.providerName.trim().take(160),
                "policyType" to if (policy.policyType in listOf("govt_scheme", "private_insurance", "corporate")) policy.policyType else "govt_scheme",
                "maskedNumber" to policy.maskedNumber.trim().take(64),
                "coverageLimit" to policy.coverageLimit.coerceIn(0L, 100000000L),
                "verificationStatus" to if (policy.verificationStatus in listOf("unverified", "pending", "verified")) policy.verificationStatus else "unverified",
                "notes" to policy.notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            recordAuditLog(uid, "ADD_INSURANCE", "insurance", "Added policy/scheme: ${policy.providerName.take(80)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInsurancePolicy(policyId: String): Result<Unit> {
        var path = "insurance"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("insurance").document(policyId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- EMERGENCY REQUESTS ---

    suspend fun submitEmergencyRequest(req: EmergencyRequest): Result<String> {
        var path = "emergencies"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("emergencies").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "specialty" to req.specialty.take(100),
                "description" to req.description.trim().ifBlank { "Emergency assistance requested" }.take(600),
                "city" to req.city.trim().ifBlank { "Jaipur" }.take(80),
                "locationShared" to req.locationShared,
                "latitude" to req.latitude.coerceIn(-90.0, 90.0),
                "longitude" to req.longitude.coerceIn(-180.0, 180.0),
                "status" to "searching",
                "acceptedHospitalName" to "",
                "acceptedHospitalPhone" to "",
                "acceptedBedType" to "",
                "aiGuidance" to req.aiGuidance.take(2000),
                "simulatedDemo" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            recordAuditLog(uid, "CREATE_EMERGENCY", "emergency", "Submitted emergency request (${req.specialty}, locationShared=${req.locationShared})")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEmergencyResponse(
        requestId: String,
        status: String,
        acceptedHospitalName: String = "",
        acceptedHospitalPhone: String = "",
        acceptedBedType: String = "",
        aiGuidance: String? = null
    ): Result<Unit> {
        var path = "emergencies"
        return try {
            val uid = requireUserId()
            require(requestId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("emergencies").document(requestId)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "status" to if (status in listOf("searching", "accepted", "en_route", "cancelled")) status else "searching",
                "acceptedHospitalName" to acceptedHospitalName.take(160),
                "acceptedHospitalPhone" to acceptedHospitalPhone.take(32),
                "acceptedBedType" to acceptedBedType.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (aiGuidance != null) {
                payload["aiGuidance"] = aiGuidance.take(2000)
            }
            ref.update(payload).await()
            recordAuditLog(uid, "UPDATE_EMERGENCY", "emergency", "Emergency $requestId status -> $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CHAT MESSAGES ---

    suspend fun saveChatMessage(sender: String, text: String, language: String): Result<Unit> {
        var path = "chat_messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("chat_messages").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "sender" to if (sender == "assistant") "assistant" else "user",
                    "text" to text.take(8000),
                    "language" to if (language == "hi") "hi" else "en",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun recordAuditLog(uid: String, action: String, resourceType: String, summary: String) {
        try {
            db.collection("users").document(uid).collection("audit_logs").document().set(
                mapOf(
                    "userId" to uid,
                    "action" to action.take(80),
                    "resourceType" to resourceType.take(80),
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit log failures should not block primary user flow
        }
    }

    private fun hospitalToCreateMap(h: Hospital, ownerUid: String): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "name" to h.name.trim().take(160),
        "city" to h.city.trim().take(80),
        "state" to h.state.trim().take(80),
        "address" to h.address.trim().take(300),
        "phone" to h.phone.trim().take(32),
        "latitude" to h.latitude.coerceIn(-90.0, 90.0),
        "longitude" to h.longitude.coerceIn(-180.0, 180.0),
        "specialties" to h.specialties.take(25),
        "facilities" to h.facilities.take(25),
        "emergencyAvailable" to h.emergencyAvailable,
        "verifiedStatus" to if (h.verifiedStatus in listOf("verified", "pending", "demo")) h.verifiedStatus else "pending",
        "simulatedDemo" to h.simulatedDemo,
        "hasVerifiedRating" to h.hasVerifiedRating,
        "rating" to h.rating.coerceIn(0.0, 5.0),
        "consultationFeeMin" to h.consultationFeeMin.coerceIn(0L, 50000L),
        "consultationFeeMax" to h.consultationFeeMax.coerceIn(0L, 100000L),
        "generalWardPrice" to h.generalWardPrice.coerceIn(0L, 100000L),
        "privateRoomPrice" to h.privateRoomPrice.coerceIn(0L, 200000L),
        "icuPrice" to h.icuPrice.coerceIn(0L, 500000L),
        "totalBeds" to h.totalBeds.coerceIn(0L, 10000L),
        "availableBeds" to h.availableBeds.coerceIn(0L, 10000L),
        "priceEffectiveDate" to h.priceEffectiveDate.trim().take(32),
        "acceptedInsurance" to h.acceptedInsurance.take(20),
        "governmentSchemes" to h.governmentSchemes.take(15),
        "doctors" to h.doctors.take(20).map(::doctorToMap),
        "diagnostics" to h.diagnostics.take(30).map(::serviceToMap),
        "treatments" to h.treatments.take(25).map(::serviceToMap),
        "rooms" to h.rooms.take(12).map(::roomToMap),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun doctorToMap(d: DoctorEntry): Map<String, Any> = mapOf(
        "name" to d.name.trim().take(120),
        "specialty" to d.specialty.trim().take(100),
        "qualification" to d.qualification.trim().take(120),
        "consultationFee" to d.consultationFee.coerceIn(0L, 100000L),
        "schedule" to d.schedule.trim().take(120),
        "availableToday" to d.availableToday
    )

    private fun serviceToMap(s: PricedServiceEntry): Map<String, Any> = mapOf(
        "name" to s.name.trim().take(120),
        "category" to s.category.trim().take(80),
        "price" to s.price.coerceIn(0L, 5000000L),
        "effectiveDate" to s.effectiveDate.trim().take(32),
        "verifiedStatus" to if (s.verifiedStatus in listOf("verified", "pending", "demo")) s.verifiedStatus else "pending"
    )

    private fun roomToMap(r: RoomInventoryEntry): Map<String, Any> = mapOf(
        "category" to r.category.trim().take(80),
        "pricePerDay" to r.pricePerDay.coerceIn(0L, 500000L),
        "totalBeds" to r.totalBeds.coerceIn(0L, 5000L),
        "availableBeds" to r.availableBeds.coerceIn(0L, 5000L),
        "acAvailable" to r.acAvailable,
        "attachedBath" to r.attachedBath,
        "nursingAvailable" to r.nursingAvailable
    )

    private fun labParamToMap(p: LabParameter): Map<String, Any> = mapOf(
        "name" to p.name.take(100),
        "value" to p.value.take(60),
        "unit" to p.unit.take(40),
        "referenceRange" to p.referenceRange.take(80),
        "flag" to if (p.flag in listOf("normal", "high", "low", "borderline")) p.flag else "normal",
        "explanation" to p.explanation.take(300)
    )

    private fun billItemToMap(item: BillLineItem): Map<String, Any> = mapOf(
        "label" to item.label.take(120),
        "category" to item.category.take(60),
        "amount" to item.amount.coerceIn(0L, 50000000L)
    )
}
