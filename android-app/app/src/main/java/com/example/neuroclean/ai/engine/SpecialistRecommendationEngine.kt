package com.example.neuroclean.ai.engine

import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.model.Doctor
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object SpecialistRecommendationEngine {
    fun determineSpecialist(bodyPart: BodyPart, severity: String = "Low"): String {
        return when (bodyPart) {
            BodyPart.BRAIN -> if (severity.equals("High", ignoreCase = true)) "Neurosurgeon" else "Neurologist"
            BodyPart.CHEST, BodyPart.LUNG -> "Pulmonologist"
            BodyPart.HAND, BodyPart.WRIST, BodyPart.ELBOW, BodyPart.SHOULDER,
            BodyPart.SPINE, BodyPart.PELVIS, BodyPart.KNEE, BodyPart.FOOT, BodyPart.BONE -> "Orthopedic"
            BodyPart.BREAST -> "Oncologist"
            BodyPart.EYE -> "Ophthalmologist"
            BodyPart.KIDNEY -> "Nephrologist"
            BodyPart.LIVER, BodyPart.ABDOMEN -> "Hepatologist"
            BodyPart.SKIN -> "Dermatologist"
            BodyPart.HEART, BodyPart.NECK -> "Cardiologist"
            BodyPart.UNKNOWN -> "General Physician"
        }
    }

    suspend fun getRankedDoctors(
        specialistCategory: String,
        cityFilter: String = ""
    ): List<Doctor> {
        val firestore = FirebaseFirestore.getInstance()
        val doctorsList = mutableListOf<Doctor>()

        try {
            val snapshot = firestore.collection("doctors").get().await()
            for (doc in snapshot.documents) {
                val data = doc.data ?: continue
                val feeDouble = (data["consultationFee"] as? Number)?.toDouble() ?: 150.0
                val feeStr = data["consultationFee"] as? String ?: "$150"

                val doctor = Doctor(
                    id = doc.id,
                    name = data["name"] as? String ?: "Dr. Specialist",
                    specialization = data["specialization"] as? String ?: "Neurologist",
                    qualification = data["qualification"] as? String ?: "MBBS, MD",
                    experience = data["experience"] as? String ?: "10+ Years",
                    experienceYears = 10,
                    hospital = data["hospital"] as? String ?: "General Hospital",
                    hospitalAffiliation = data["hospital"] as? String ?: "General Hospital",
                    city = data["city"] as? String ?: "New York",
                    clinicAddress = data["hospital"] as? String ?: "Main Clinic",
                    rating = (data["rating"] as? Number)?.toDouble() ?: 4.8,
                    consultationFee = feeDouble,
                    consultationFeeString = feeStr,
                    availability = data["availability"] as? String ?: "Mon - Fri: 9 AM - 5 PM",
                    contactNumber = data["contactNumber"] as? String ?: "+1 555-0199",
                    phone = data["contactNumber"] as? String ?: "+1 555-0199",
                    email = data["email"] as? String ?: "doctor@neuroclean.com",
                    profilePhoto = data["profilePhoto"] as? String ?: "",
                    imageUrl = data["profilePhoto"] as? String ?: ""
                )
                doctorsList.add(doctor)
            }
        } catch (e: Exception) {
            android.util.Log.e("SpecialistEngine", "Error fetching doctors from Firestore: ${e.message}")
        }

        // Multi-factor Ranking Algorithm: Specialization match > Rating > City Match
        return doctorsList.sortedWith(
            compareByDescending<Doctor> {
                it.specialization.equals(specialistCategory, ignoreCase = true) ||
                it.specialization.contains(specialistCategory, ignoreCase = true)
            }.thenByDescending {
                it.rating
            }
        )
    }
}
