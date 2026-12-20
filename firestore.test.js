const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "eabhishek547@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied access to hospitals and user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("hospitals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reports").get());
});

test("Patient profile: owner create, partial update, cross-user denial, shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Asha Sharma",
      email: "asha@example.com",
      city: "Jaipur",
      state: "Rajasthan",
      ageYears: 34,
      bloodGroup: "B+",
      allergies: "None",
      chronicConditions: "None",
      consentMedicalData: true,
      preferredLanguage: "en",
      role: "patient",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Lucknow",
      preferredLanguage: "hi",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ city: "Hack" }));

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject shadow field / @DocumentId field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      consentMedicalData: true,
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      consentMedicalData: true,
      preferredLanguage: "en",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Hospitals: signed-in read, owner update, non-owner denial, verified admin update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("hospitals").doc("hosp_jaipur_1").set({
      ownerUid: ALICE_UID,
      name: "Apex Care Hospital Jaipur",
      city: "Jaipur",
      state: "Rajasthan",
      address: "Malviya Nagar, Jaipur",
      phone: "+91 141 2550100",
      latitude: 26.854,
      longitude: 75.812,
      specialties: ["Cardiology", "Orthopedics"],
      facilities: ["Emergency Ward", "ICU", "MRI"],
      emergencyAvailable: true,
      verifiedStatus: "verified",
      simulatedDemo: true,
      hasVerifiedRating: true,
      rating: 4.5,
      consultationFeeMin: 400,
      consultationFeeMax: 800,
      generalWardPrice: 1200,
      privateRoomPrice: 3800,
      icuPrice: 7500,
      totalBeds: 120,
      availableBeds: 24,
      priceEffectiveDate: "2026-11-01",
      acceptedInsurance: ["Star Health", "HDFC ERGO"],
      governmentSchemes: ["PM-JAY / Ayushman Bharat"],
      doctors: [],
      diagnostics: [],
      treatments: [],
      rooms: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Any signed-in user can browse the hospital catalog
  await assertSucceeds(bobDb.collection("hospitals").get());
  await assertSucceeds(bobDb.collection("hospitals").doc("hosp_jaipur_1").get());

  // Non-owner cannot modify hospital pricing
  await assertFails(
    bobDb.collection("hospitals").doc("hosp_jaipur_1").update({
      generalWardPrice: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unverified email admin spoof must be denied
  await assertFails(
    spoofAdminDb.collection("hospitals").doc("hosp_jaipur_1").update({
      generalWardPrice: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner and verified platform admin can update
  await assertSucceeds(
    aliceDb.collection("hospitals").doc("hosp_jaipur_1").update({
      availableBeds: 22,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("hospitals").doc("hosp_jaipur_1").update({
      verifiedStatus: "verified",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Appointments, Reports, Bills, Insurance, Emergencies, Chat, AuditLogs: strict owner isolation & terminal locks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Appointment create & cancel lock
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").set({
      userId: ALICE_UID,
      hospitalId: "hosp_jaipur_1",
      hospitalName: "Apex Care",
      doctorName: "Dr. Meera Verma",
      specialty: "Cardiology",
      slotDate: "2026-12-22",
      slotTime: "10:30 AM",
      consultationFee: 500,
      status: "requested",
      notes: "Follow-up",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Terminal state lock: cancelled appointment cannot be re-opened by non-admin
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      status: "confirmed",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Medical Report
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      title: "CBC Lab Report",
      sourceType: "image",
      language: "en",
      summary: "Hemoglobin slightly low compared to printed range.",
      disclaimer: "AI explanations are not a substitute for medical advice.",
      outOfRangeCount: 1,
      parameters: [],
      completedTests: ["CBC"],
      pendingOrderedTests: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").get());

  // Transparent Bill
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").set({
      userId: ALICE_UID,
      hospitalId: "hosp_jaipur_1",
      hospitalName: "Apex Care",
      treatmentName: "General Fever Evaluation",
      roomCategory: "General Ward",
      stayDays: 2,
      estimatedTotal: 6400,
      actualTotal: 6800,
      insuranceName: "PM-JAY",
      schemeName: "PM-JAY / Ayushman Bharat",
      priceSource: "Hospital Admin Published",
      verificationStatus: "verified",
      exclusionsNote: "Implants excluded",
      varianceReason: "Additional lab test",
      paymentStatus: "estimate",
      lineItems: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Emergency request
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("emergencies").doc("em_1").set({
      userId: ALICE_UID,
      specialty: "Emergency Medicine",
      description: "Chest discomfort",
      city: "Jaipur",
      locationShared: true,
      latitude: 26.854,
      longitude: 75.812,
      status: "searching",
      simulatedDemo: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("emergencies").get());

  // Immutable ChatMessage & AuditLog
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_messages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "user",
      text: "What is HbA1c?",
      language: "en",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_messages").doc("msg_1").update({
      text: "Tampered",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      action: "CREATE_EMERGENCY",
      resourceType: "emergency",
      summary: "Emergency request created with location consent.",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").delete()
  );
});
