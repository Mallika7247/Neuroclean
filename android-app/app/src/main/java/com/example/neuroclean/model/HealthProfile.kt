package com.example.neuroclean.model

data class HealthProfile(
    val userId: String = "",
    val age: String = "45",
    val gender: String = "Male",
    val bloodGroup: String = "O+",
    val height: String = "175 cm",
    val weight: String = "72 kg",
    val allergies: String = "None Known",
    val medicalHistory: String = "Hypertension (Controlled)",
    val familyHistory: String = "No hereditary neurological illness",
    val emergencyContact: String = "+1 555-0199 (Spouse)"
)
