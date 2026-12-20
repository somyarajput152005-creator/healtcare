package com.example.data.seed

import com.example.data.model.DoctorEntry
import com.example.data.model.Hospital
import com.example.data.model.PricedServiceEntry
import com.example.data.model.RoomInventoryEntry

/**
 * Clearly marked synthetic demo hospital dataset covering Tier 2 & Tier 3 Indian cities.
 * Prices are illustrative demo entries dated Nov 2026 and marked simulatedDemo = true.
 */
object DemoHospitalCatalog {
    fun buildSeedHospitals(ownerUid: String): List<Hospital> = listOf(
        Hospital(
            id = "demo_jaipur_apex",
            ownerUid = ownerUid,
            name = "Aravalli Multispecialty Care (Demo)",
            city = "Jaipur",
            state = "Rajasthan",
            address = "Sector 9, Malviya Nagar, Jaipur 302017",
            phone = "+91 141 2550100",
            latitude = 26.8542,
            longitude = 75.8124,
            specialties = listOf("Cardiology", "Orthopedics", "General Medicine", "Emergency Medicine", "Pediatrics"),
            facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Ambulance", "Operation Theatre", "MRI", "CT Scan", "X-Ray", "Pathology", "Parking", "Wheelchair Accessible"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = true,
            rating = 4.5,
            consultationFeeMin = 400,
            consultationFeeMax = 800,
            generalWardPrice = 1200,
            privateRoomPrice = 3800,
            icuPrice = 7500,
            totalBeds = 140,
            availableBeds = 24,
            priceEffectiveDate = "2026-11-01",
            acceptedInsurance = listOf("Star Health", "HDFC ERGO", "ICICI Lombard", "Care Health"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "CGHS", "State Health Scheme (MJPJAY / RGHS / BSKY)"),
            doctors = listOf(
                DoctorEntry("Dr. Meera Verma", "Cardiology", "MD, DM Cardiology", 700, "Mon-Sat • 10:00 AM - 2:00 PM", true),
                DoctorEntry("Dr. Rajesh Kulkarni", "Orthopedics", "MS Ortho", 600, "Mon-Fri • 11:00 AM - 4:00 PM", true),
                DoctorEntry("Dr. Kavita Rathore", "General Medicine", "MD Medicine", 400, "Daily • 9:00 AM - 5:00 PM", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 350, "2026-11-01", "demo"),
                PricedServiceEntry("HbA1c Diabetes Panel", "Pathology", 550, "2026-11-01", "demo"),
                PricedServiceEntry("Lipid Profile", "Pathology", 650, "2026-11-01", "demo"),
                PricedServiceEntry("ECG (12-Lead)", "Cardiology", 300, "2026-11-01", "demo"),
                PricedServiceEntry("MRI Brain (Plain)", "Radiology", 4500, "2026-11-01", "demo"),
                PricedServiceEntry("Chest X-Ray", "Radiology", 400, "2026-11-01", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Viral Fever Inpatient Observation", "General Medicine", 5500, "2026-11-01", "demo"),
                PricedServiceEntry("Laparoscopic Appendectomy", "General Surgery", 38000, "2026-11-01", "demo"),
                PricedServiceEntry("Coronary Angiography", "Cardiology", 14500, "2026-11-01", "demo"),
                PricedServiceEntry("Cataract Surgery (Phaco)", "Ophthalmology", 22000, "2026-11-01", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 1200, 50, 11, false, false, true),
                RoomInventoryEntry("Shared Room", 2200, 36, 7, true, true, true),
                RoomInventoryEntry("Single Private Room", 3800, 30, 4, true, true, true),
                RoomInventoryEntry("Deluxe Room", 5600, 12, 1, true, true, true),
                RoomInventoryEntry("ICU", 7500, 12, 1, true, false, true)
            )
        ),
        Hospital(
            id = "demo_jaipur_janhit",
            ownerUid = ownerUid,
            name = "Janhit Community Hospital (Demo)",
            city = "Jaipur",
            state = "Rajasthan",
            address = "Tonk Road, Sanganer, Jaipur 302029",
            phone = "+91 141 2770244",
            latitude = 26.8211,
            longitude = 75.7889,
            specialties = listOf("General Medicine", "Pediatrics", "Gynecology", "Orthopedics"),
            facilities = listOf("Emergency Ward", "Pharmacy", "Ambulance", "Blood Bank", "X-Ray", "Pathology", "Wheelchair Accessible"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = false,
            rating = 0.0,
            consultationFeeMin = 150,
            consultationFeeMax = 350,
            generalWardPrice = 600,
            privateRoomPrice = 1900,
            icuPrice = 4200,
            totalBeds = 90,
            availableBeds = 19,
            priceEffectiveDate = "2026-10-15",
            acceptedInsurance = listOf("New India Assurance", "Care Health"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "ESIC", "State Health Scheme (MJPJAY / RGHS / BSKY)"),
            doctors = listOf(
                DoctorEntry("Dr. Suresh Meena", "General Medicine", "MBBS, MD", 150, "Mon-Sat • 9:00 AM - 2:00 PM", true),
                DoctorEntry("Dr. Anita Joshi", "Gynecology", "MS OBG", 300, "Mon-Sat • 10:00 AM - 3:00 PM", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 180, "2026-10-15", "demo"),
                PricedServiceEntry("HbA1c Diabetes Panel", "Pathology", 320, "2026-10-15", "demo"),
                PricedServiceEntry("Lipid Profile", "Pathology", 380, "2026-10-15", "demo"),
                PricedServiceEntry("Chest X-Ray", "Radiology", 220, "2026-10-15", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Viral Fever Inpatient Observation", "General Medicine", 3000, "2026-10-15", "demo"),
                PricedServiceEntry("Normal Delivery Package", "Gynecology", 12500, "2026-10-15", "demo"),
                PricedServiceEntry("Laparoscopic Appendectomy", "General Surgery", 24000, "2026-10-15", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 600, 48, 12, false, false, true),
                RoomInventoryEntry("Shared Room", 1100, 22, 4, false, true, true),
                RoomInventoryEntry("Single Private Room", 1900, 14, 2, true, true, true),
                RoomInventoryEntry("ICU", 4200, 6, 1, true, false, true)
            )
        ),
        Hospital(
            id = "demo_lucknow_gomti",
            ownerUid = ownerUid,
            name = "Gomti Heart & Trauma Centre (Demo)",
            city = "Lucknow",
            state = "Uttar Pradesh",
            address = "Vibhuti Khand, Gomti Nagar, Lucknow 226010",
            phone = "+91 522 2720311",
            latitude = 26.8625,
            longitude = 81.0031,
            specialties = listOf("Cardiology", "Neurology", "Emergency Medicine", "Nephrology", "General Medicine"),
            facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Ambulance", "Blood Bank", "Operation Theatre", "MRI", "CT Scan", "Pathology", "Parking", "Wheelchair Accessible"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = true,
            rating = 4.6,
            consultationFeeMin = 500,
            consultationFeeMax = 950,
            generalWardPrice = 1500,
            privateRoomPrice = 4400,
            icuPrice = 8500,
            totalBeds = 200,
            availableBeds = 31,
            priceEffectiveDate = "2026-11-10",
            acceptedInsurance = listOf("Star Health", "HDFC ERGO", "Niva Bupa", "ICICI Lombard"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "CGHS", "ECHS"),
            doctors = listOf(
                DoctorEntry("Dr. Vivek Srivastava", "Cardiology", "MD, DM", 850, "Mon-Fri • 9:30 AM - 2:30 PM", true),
                DoctorEntry("Dr. Farhan Siddiqui", "Neurology", "MD, DM Neuro", 950, "Tue-Sat • 11:00 AM - 4:00 PM", true),
                DoctorEntry("Dr. Pooja Mishra", "Emergency Medicine", "MEM", 500, "24x7 Shift Coverage", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 380, "2026-11-10", "demo"),
                PricedServiceEntry("ECG (12-Lead)", "Cardiology", 350, "2026-11-10", "demo"),
                PricedServiceEntry("2D Echo", "Cardiology", 1900, "2026-11-10", "demo"),
                PricedServiceEntry("MRI Brain (Plain)", "Radiology", 4900, "2026-11-10", "demo"),
                PricedServiceEntry("CT Head", "Radiology", 2400, "2026-11-10", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Coronary Angiography", "Cardiology", 15500, "2026-11-10", "demo"),
                PricedServiceEntry("Dialysis Session", "Nephrology", 2400, "2026-11-10", "demo"),
                PricedServiceEntry("Knee Replacement (Unilateral)", "Orthopedics", 145000, "2026-11-10", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 1500, 70, 14, false, false, true),
                RoomInventoryEntry("Shared Room", 2600, 50, 9, true, true, true),
                RoomInventoryEntry("Single Private Room", 4400, 48, 5, true, true, true),
                RoomInventoryEntry("ICU", 8500, 32, 3, true, false, true)
            )
        ),
        Hospital(
            id = "demo_indore_malwa",
            ownerUid = ownerUid,
            name = "Malwa MedCare Institute (Demo)",
            city = "Indore",
            state = "Madhya Pradesh",
            address = "AB Road, Vijay Nagar, Indore 452010",
            phone = "+91 731 4040900",
            latitude = 22.7533,
            longitude = 75.8937,
            specialties = listOf("Orthopedics", "Ophthalmology", "General Medicine", "Pediatrics", "Dermatology"),
            facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Operation Theatre", "CT Scan", "X-Ray", "Pathology", "Parking", "Wheelchair Accessible"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = true,
            rating = 4.3,
            consultationFeeMin = 300,
            consultationFeeMax = 650,
            generalWardPrice = 950,
            privateRoomPrice = 2900,
            icuPrice = 6000,
            totalBeds = 110,
            availableBeds = 22,
            priceEffectiveDate = "2026-11-05",
            acceptedInsurance = listOf("Star Health", "ICICI Lombard", "Care Health"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "ESIC"),
            doctors = listOf(
                DoctorEntry("Dr. Harish Patidar", "Orthopedics", "MS Ortho", 600, "Mon-Sat • 10:00 AM - 4:00 PM", true),
                DoctorEntry("Dr. Sneha Deshmukh", "Ophthalmology", "MS Eye", 450, "Mon-Fri • 10:30 AM - 3:30 PM", true),
                DoctorEntry("Dr. Amit Tiwari", "Pediatrics", "MD Pediatrics", 350, "Daily • 9:00 AM - 1:00 PM", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 280, "2026-11-05", "demo"),
                PricedServiceEntry("HbA1c Diabetes Panel", "Pathology", 450, "2026-11-05", "demo"),
                PricedServiceEntry("CT Head", "Radiology", 2100, "2026-11-05", "demo"),
                PricedServiceEntry("Chest X-Ray", "Radiology", 300, "2026-11-05", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Cataract Surgery (Phaco)", "Ophthalmology", 18500, "2026-11-05", "demo"),
                PricedServiceEntry("Knee Replacement (Unilateral)", "Orthopedics", 122000, "2026-11-05", "demo"),
                PricedServiceEntry("Viral Fever Inpatient Observation", "General Medicine", 4200, "2026-11-05", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 950, 44, 10, false, false, true),
                RoomInventoryEntry("Shared Room", 1800, 30, 7, true, true, true),
                RoomInventoryEntry("Single Private Room", 2900, 26, 4, true, true, true),
                RoomInventoryEntry("ICU", 6000, 10, 1, true, false, true)
            )
        ),
        Hospital(
            id = "demo_varanasi_kashi",
            ownerUid = ownerUid,
            name = "Kashi Seva Hospital (Demo)",
            city = "Varanasi",
            state = "Uttar Pradesh",
            address = "Sigra Crossing, Varanasi 221010",
            phone = "+91 542 2224810",
            latitude = 25.3176,
            longitude = 82.9739,
            specialties = listOf("General Medicine", "Gynecology", "Nephrology", "Pediatrics", "Emergency Medicine"),
            facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Ambulance", "Blood Bank", "X-Ray", "Pathology", "Wheelchair Accessible"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = false,
            rating = 0.0,
            consultationFeeMin = 200,
            consultationFeeMax = 450,
            generalWardPrice = 700,
            privateRoomPrice = 2100,
            icuPrice = 4800,
            totalBeds = 95,
            availableBeds = 16,
            priceEffectiveDate = "2026-10-28",
            acceptedInsurance = listOf("New India Assurance", "Care Health", "Star Health"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "CGHS"),
            doctors = listOf(
                DoctorEntry("Dr. Alok Pandey", "General Medicine", "MD", 250, "Mon-Sat • 9:00 AM - 2:00 PM", true),
                DoctorEntry("Dr. Renu Singh", "Nephrology", "DM Nephro", 450, "Mon-Thu • 11:00 AM - 3:00 PM", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 200, "2026-10-28", "demo"),
                PricedServiceEntry("Kidney Function Test (KFT)", "Pathology", 420, "2026-10-28", "demo"),
                PricedServiceEntry("Chest X-Ray", "Radiology", 250, "2026-10-28", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Dialysis Session", "Nephrology", 1600, "2026-10-28", "demo"),
                PricedServiceEntry("Normal Delivery Package", "Gynecology", 13000, "2026-10-28", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 700, 46, 9, false, false, true),
                RoomInventoryEntry("Single Private Room", 2100, 32, 5, true, true, true),
                RoomInventoryEntry("ICU", 4800, 17, 2, true, false, true)
            )
        ),
        Hospital(
            id = "demo_patna_magadh",
            ownerUid = ownerUid,
            name = "Magadh Diagnostic & Trauma Care (Demo)",
            city = "Patna",
            state = "Bihar",
            address = "Kankarbagh Main Road, Patna 800020",
            phone = "+91 612 2354120",
            latitude = 25.5941,
            longitude = 85.1376,
            specialties = listOf("Cardiology", "General Medicine", "Emergency Medicine", "Orthopedics"),
            facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Ambulance", "Operation Theatre", "MRI", "CT Scan", "X-Ray", "Pathology"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = true,
            rating = 4.2,
            consultationFeeMin = 300,
            consultationFeeMax = 700,
            generalWardPrice = 850,
            privateRoomPrice = 2700,
            icuPrice = 5800,
            totalBeds = 130,
            availableBeds = 18,
            priceEffectiveDate = "2026-11-12",
            acceptedInsurance = listOf("HDFC ERGO", "Niva Bupa", "Star Health"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "ECHS", "ESIC"),
            doctors = listOf(
                DoctorEntry("Dr. Prashant Kumar", "Cardiology", "MD, DM", 650, "Mon-Sat • 10:00 AM - 2:00 PM", true),
                DoctorEntry("Dr. Nidhi Sinha", "General Medicine", "MD", 300, "Daily • 9:00 AM - 4:00 PM", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 240, "2026-11-12", "demo"),
                PricedServiceEntry("ECG (12-Lead)", "Cardiology", 250, "2026-11-12", "demo"),
                PricedServiceEntry("MRI Brain (Plain)", "Radiology", 4100, "2026-11-12", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Coronary Angiography", "Cardiology", 13200, "2026-11-12", "demo"),
                PricedServiceEntry("Laparoscopic Appendectomy", "General Surgery", 29000, "2026-11-12", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 850, 56, 10, false, false, true),
                RoomInventoryEntry("Single Private Room", 2700, 48, 6, true, true, true),
                RoomInventoryEntry("ICU", 5800, 26, 2, true, false, true)
            )
        ),
        Hospital(
            id = "demo_bhubaneswar_kalinga",
            ownerUid = ownerUid,
            name = "Kalinga Swasthya Kendra (Demo)",
            city = "Bhubaneswar",
            state = "Odisha",
            address = "Patia Square, Chandrasekharpur, Bhubaneswar 751024",
            phone = "+91 674 2740822",
            latitude = 20.3533,
            longitude = 85.8189,
            specialties = listOf("General Medicine", "Pediatrics", "Neurology", "Ophthalmology", "Dermatology"),
            facilities = listOf("Emergency Ward", "ICU", "Pharmacy", "Ambulance", "X-Ray", "MRI", "Pathology", "Parking", "Wheelchair Accessible"),
            emergencyAvailable = true,
            verifiedStatus = "demo",
            simulatedDemo = true,
            hasVerifiedRating = true,
            rating = 4.4,
            consultationFeeMin = 300,
            consultationFeeMax = 750,
            generalWardPrice = 1000,
            privateRoomPrice = 3200,
            icuPrice = 6400,
            totalBeds = 125,
            availableBeds = 27,
            priceEffectiveDate = "2026-11-08",
            acceptedInsurance = listOf("ICICI Lombard", "Niva Bupa", "Care Health", "Star Health"),
            governmentSchemes = listOf("PM-JAY / Ayushman Bharat", "State Health Scheme (MJPJAY / RGHS / BSKY)"),
            doctors = listOf(
                DoctorEntry("Dr. Debashish Mohanty", "Neurology", "MD, DM", 750, "Mon-Fri • 10:00 AM - 2:00 PM", true),
                DoctorEntry("Dr. Subhashree Das", "Pediatrics", "MD Pediatrics", 350, "Mon-Sat • 9:00 AM - 3:00 PM", true)
            ),
            diagnostics = listOf(
                PricedServiceEntry("CBC (Complete Blood Count)", "Pathology", 300, "2026-11-08", "demo"),
                PricedServiceEntry("Lipid Profile", "Pathology", 520, "2026-11-08", "demo"),
                PricedServiceEntry("MRI Brain (Plain)", "Radiology", 4300, "2026-11-08", "demo")
            ),
            treatments = listOf(
                PricedServiceEntry("Cataract Surgery (Phaco)", "Ophthalmology", 19500, "2026-11-08", "demo"),
                PricedServiceEntry("Viral Fever Inpatient Observation", "General Medicine", 4600, "2026-11-08", "demo")
            ),
            rooms = listOf(
                RoomInventoryEntry("General Ward", 1000, 48, 12, false, false, true),
                RoomInventoryEntry("Shared Room", 1900, 32, 8, true, true, true),
                RoomInventoryEntry("Single Private Room", 3200, 30, 5, true, true, true),
                RoomInventoryEntry("ICU", 6400, 15, 2, true, false, true)
            )
        )
    )
}
