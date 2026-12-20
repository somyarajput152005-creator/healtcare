package com.example.config

/**
 * Centralized, configurable branding & compliance metadata.
 * Update [APP_NAME] here and in res/values/strings.xml when finalizing the brand name.
 */
object BrandConfig {
    const val APP_NAME = "CareNav"
    const val APP_TAGLINE = "Smart Healthcare Navigator • India"
    const val EMERGENCY_NUMBER = "112"
    const val DEMO_DISCLOSURE = "Demo hospitals & availability shown below use synthetic data for demonstration. In a real emergency, call 112 or visit the nearest emergency department immediately."
    const val AI_MEDICAL_DISCLAIMER_EN = "AI explanations are for general understanding only and are not a substitute for professional medical diagnosis, prescription, or advice."
    const val AI_MEDICAL_DISCLAIMER_HI = "AI द्वारा दी गई जानकारी केवल सामान्य समझ के लिए है। यह चिकित्सकीय निदान, दवा की पर्ची या डॉक्टर की सलाह का विकल्प नहीं है।"
    const val AFFORDABILITY_PRIORITY_NOTE = "Medical urgency and clinical suitability always take priority over affordability."
    const val INSURANCE_DISCLAIMER = "Final eligibility, cashless approval, and package coverage must be verified directly with the insurer, hospital TPA desk, or government authority."

    val SUPPORTED_CITIES = listOf(
        "All Cities", "Jaipur", "Lucknow", "Indore", "Varanasi", "Patna", "Bhubaneswar"
    )

    val SPECIALTIES = listOf(
        "General Medicine",
        "Cardiology",
        "Orthopedics",
        "Pediatrics",
        "Neurology",
        "Gynecology",
        "Emergency Medicine",
        "Nephrology",
        "Dermatology",
        "Ophthalmology"
    )

    val FACILITIES = listOf(
        "Emergency Ward", "ICU", "Pharmacy", "Ambulance", "Blood Bank",
        "Operation Theatre", "X-Ray", "MRI", "CT Scan", "Pathology",
        "Parking", "Wheelchair Accessible"
    )

    val GOVERNMENT_SCHEMES = listOf(
        "PM-JAY / Ayushman Bharat",
        "CGHS",
        "ECHS",
        "ESIC",
        "State Health Scheme (MJPJAY / RGHS / BSKY)"
    )

    val PRIVATE_INSURERS = listOf(
        "Star Health",
        "HDFC ERGO",
        "ICICI Lombard",
        "Niva Bupa",
        "Care Health",
        "New India Assurance"
    )

    val ROOM_CATEGORIES = listOf(
        "General Ward",
        "Shared Room",
        "Single Private Room",
        "Deluxe Room",
        "ICU"
    )
}
