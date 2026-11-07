package com.example.neuroclean.model

import java.util.UUID

data class Doctor(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val specialization: String = "", // e.g. Neurosurgeon, Neurologist, Pulmonologist, Orthopedic, etc.
    val qualification: String = "MBBS, MD",
    val experience: String = "10+ Years",
    val experienceYears: Int = 10,
    val hospital: String = "General Hospital",
    val hospitalAffiliation: String = "General Hospital",
    val city: String = "New York",
    val clinicAddress: String = "Medical Center",
    val rating: Double = 5.0,
    val reviewCount: Int = 45,
    val consultationFee: Double = 150.0,
    val consultationFeeString: String = "$150",
    val availability: String = "Mon-Fri: 9 AM - 5 PM",
    val availableToday: Boolean = true,
    val contactNumber: String = "+1 555-0199",
    val phone: String = "+1 555-0199",
    val email: String = "doctor@neuroclean.com",
    val profilePhoto: String = "",
    val imageUrl: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val distanceKm: Double = 0.0
)

enum class FilterSortBy {
    DISTANCE,
    RATING,
    FEE
}

data class DoctorFilterState(
    val maxDistanceKm: Double = 50.0,
    val minRating: Double = 0.0,
    val maxFee: Double = 1000.0,
    val selectedSpecialization: String? = null,
    val sortBy: FilterSortBy = FilterSortBy.DISTANCE
)
