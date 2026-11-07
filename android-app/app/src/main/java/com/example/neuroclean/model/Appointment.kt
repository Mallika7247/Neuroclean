package com.example.neuroclean.model

import com.google.firebase.Timestamp
import java.util.UUID

data class Appointment(
    val appointmentId: String = UUID.randomUUID().toString(),
    val patientId: String = "",
    val doctorId: String = "",
    val patientName: String = "",
    val doctorName: String = "",
    val specialization: String = "",
    val appointmentDate: String = "", // Format: YYYY-MM-DD
    val appointmentTime: String = "", // Format: HH:MM AM/PM
    val consultationType: String = "In-Person Clinic Visit", // "In-Person Clinic Visit" or "Online Video Consultation"
    val appointmentStatus: String = "Pending", // Pending, Accepted, Rejected, Completed, Cancelled, Rescheduled
    val status: String = "Pending", // Alias field for Firestore requirement
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now(),
    val reason: String = "",
    val consultationFee: Double = 0.0,
    val clinicAddress: String = "",
    val doctorExperience: Int = 0,
    val doctorRating: Double = 5.0
)
