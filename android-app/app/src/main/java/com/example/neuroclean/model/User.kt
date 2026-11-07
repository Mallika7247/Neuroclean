package com.example.neuroclean.model

import com.google.firebase.Timestamp

data class UserModel(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "", // Doctor or Patient
    val profileCompleted: Boolean = false,
    val verificationStatus: String = "Pending", // Pending, Approved
    val createdAt: Timestamp = Timestamp.now(),
    // Doctor specific fields
    val registrationNumber: String = "",
    val specialization: String = "",
    val experienceYears: Int = 0,
    val clinicName: String = "",
    val phoneNumber: String = "",
    // Patient specific fields
    val age: String = "",
    val gender: String = "",
    val bloodGroup: String = "",
    val emergencyContact: String = ""
)