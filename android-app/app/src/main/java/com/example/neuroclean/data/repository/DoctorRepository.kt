package com.example.neuroclean.data.repository

import com.example.neuroclean.model.Doctor
import com.example.neuroclean.model.DoctorFilterState
import com.example.neuroclean.model.FilterSortBy
import com.example.neuroclean.utils.LocationHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface DoctorRepository {
    fun getNearbySpecialists(
        specializations: List<String>,
        userLat: Double,
        userLng: Double,
        filter: DoctorFilterState
    ): Flow<List<Doctor>>

    fun saveSelectedDoctorToFirestore(
        userId: String,
        patientName: String,
        prediction: String,
        doctor: Doctor,
        onResult: (Boolean, String?) -> Unit
    )
}

class DoctorRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : DoctorRepository {

    override fun getNearbySpecialists(
        specializations: List<String>,
        userLat: Double,
        userLng: Double,
        filter: DoctorFilterState
    ): Flow<List<Doctor>> = flow {
        // Generate dataset of qualified specialists centered dynamically relative to user location
        val rawDoctors = getMockDoctorDirectory(userLat, userLng)

        // Filter by specialization matching the recommendation rules if available
        var resultList = if (specializations.isNotEmpty()) {
            rawDoctors.filter { doc ->
                specializations.any { spec -> doc.specialization.equals(spec, ignoreCase = true) } ||
                (filter.selectedSpecialization != null && doc.specialization.equals(filter.selectedSpecialization, ignoreCase = true))
            }
        } else {
            rawDoctors
        }

        // Apply UI filter state
        resultList = resultList.filter { doc ->
            doc.distanceKm <= filter.maxDistanceKm &&
            doc.rating >= filter.minRating &&
            doc.consultationFee <= filter.maxFee
        }

        // Apply sorting
        val sortedList = when (filter.sortBy) {
            FilterSortBy.DISTANCE -> resultList.sortedBy { it.distanceKm }
            FilterSortBy.RATING -> resultList.sortedByDescending { it.rating }
            FilterSortBy.FEE -> resultList.sortedBy { it.consultationFee }
        }

        emit(sortedList)
    }

    override fun saveSelectedDoctorToFirestore(
        userId: String,
        patientName: String,
        prediction: String,
        doctor: Doctor,
        onResult: (Boolean, String?) -> Unit
    ) {
        val timestamp = Timestamp.now()

        val doctorData = mapOf(
            "doctorId" to doctor.id,
            "doctorName" to doctor.name,
            "specialization" to doctor.specialization,
            "experienceYears" to doctor.experienceYears,
            "rating" to doctor.rating,
            "consultationFee" to doctor.consultationFee,
            "clinicAddress" to doctor.clinicAddress,
            "hospitalAffiliation" to doctor.hospitalAffiliation,
            "phone" to doctor.phone,
            "predictionCondition" to prediction,
            "savedAt" to timestamp,
            "patientId" to userId,
            "patientName" to patientName,
            "status" to "Appointment Requested"
        )

        // 1. Update Patient's main user record in Firestore
        firestore.collection("users")
            .document(userId)
            .set(
                mapOf(
                    "selectedDoctor" to doctorData,
                    "lastDoctorRecommendation" to doctor.name,
                    "lastRecommendationDate" to timestamp
                ),
                SetOptions.merge()
            )
            .addOnSuccessListener {
                // 2. Add to user's saved_doctors subcollection
                firestore.collection("users")
                    .document(userId)
                    .collection("saved_doctors")
                    .document(doctor.id)
                    .set(doctorData, SetOptions.merge())

                // 3. Add to global appointments collection for doctor/admin view
                firestore.collection("appointments")
                    .add(doctorData)
                    .addOnSuccessListener {
                        onResult(true, null)
                    }
                    .addOnFailureListener { e ->
                        onResult(true, e.localizedMessage) // Primary save succeeded
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to save selected doctor to Firestore.")
            }
    }

    private fun getMockDoctorDirectory(userLat: Double, userLng: Double): List<Doctor> {
        val seedDoctors = listOf(
            // Neurosurgeons
            Triple("Dr. Eleanor Vance, MD", "Neurosurgeon", 18) to Quadruple(4.9, 142, 0.015, 0.012, 180.0, true, "+1 (555) 234-8901", "Neuroscience Institute, Suite 400"),
            Triple("Dr. Robert Sterling, PhD", "Neurosurgeon", 22) to Quadruple(4.8, 98, -0.022, 0.018, 220.0, true, "+1 (555) 456-7890", "Central Brain & Spine Center"),
            Triple("Dr. Aris Thorne, MD", "Neurosurgeon", 15) to Quadruple(4.9, 215, 0.035, -0.028, 195.0, false, "+1 (555) 678-9012", "Metropolitan Surgical Hospital"),
            Triple("Dr. Marcus Brody, MD", "Neurosurgeon", 12) to Quadruple(4.7, 76, -0.041, -0.035, 160.0, true, "+1 (555) 890-1234", "University Neurosurgery Clinic"),

            // Neurologists
            Triple("Dr. Sophia Martinez, MD", "Neurologist", 14) to Quadruple(4.9, 184, -0.008, 0.009, 130.0, true, "+1 (555) 123-4567", "City Neurological Center"),
            Triple("Dr. David K. Chen, MD", "Neurologist", 16) to Quadruple(4.8, 160, 0.028, 0.022, 140.0, true, "+1 (555) 345-6789", "Advanced Neurology Associates"),
            Triple("Dr. Claire Beauchamp, MD", "Neurologist", 10) to Quadruple(4.6, 89, -0.032, 0.041, 110.0, false, "+1 (555) 789-0123", "Westside Neuro Clinic"),
            Triple("Dr. James Wilson, MD", "Neurologist", 20) to Quadruple(4.9, 310, 0.018, -0.015, 150.0, true, "+1 (555) 901-2345", "St. Jude Neurological Care"),

            // Endocrinologists
            Triple("Dr. Maya Patel, MD", "Endocrinologist", 16) to Quadruple(4.9, 175, 0.012, -0.009, 140.0, true, "+1 (555) 987-6543", "Endocrine & Pituitary Care Clinic"),
            Triple("Dr. Harrison Wells, MD", "Endocrinologist", 19) to Quadruple(4.8, 132, -0.019, -0.024, 160.0, true, "+1 (555) 876-5432", "Pituitary & Metabolic Center"),
            Triple("Dr. Samantha Reed, MD", "Endocrinologist", 11) to Quadruple(4.7, 94, 0.045, 0.038, 125.0, false, "+1 (555) 765-4321", "Valley Endocrine Specialists")
        )

        return seedDoctors.mapIndexed { index, (info, details) ->
            val (name, spec, exp) = info
            val (rating, reviews, latOffset, lngOffset, fee, available, phone, clinic) = details

            val docLat = userLat + latOffset
            val docLng = userLng + lngOffset
            val distance = LocationHelper.calculateDistanceKm(userLat, userLng, docLat, docLng)

            Doctor(
                id = "doc_${index + 101}",
                name = name,
                specialization = spec,
                experienceYears = exp,
                rating = rating,
                reviewCount = reviews,
                latitude = docLat,
                longitude = docLng,
                distanceKm = distance,
                consultationFee = fee,
                availableToday = available,
                phone = phone,
                clinicAddress = clinic,
                hospitalAffiliation = "NeuroClean Affiliated Medical Network"
            )
        }
    }

    private data class Quadruple<A, B, C, D, E, F, G, H>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
        val sixth: F,
        val seventh: G,
        val eighth: H
    )
}
