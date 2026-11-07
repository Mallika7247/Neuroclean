package com.example.neuroclean.data.repository

import com.example.neuroclean.model.Appointment
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

interface AppointmentRepository {
    fun checkDoubleBooking(doctorId: String, date: String, time: String): Flow<Boolean>
    fun getBookedSlots(doctorId: String, date: String): Flow<List<String>>
    fun bookAppointment(appointment: Appointment, onResult: (Boolean, String?, Appointment?) -> Unit)
    fun getPatientAppointments(patientId: String): Flow<List<Appointment>>
    fun cancelAppointment(appointmentId: String, patientId: String, onResult: (Boolean, String?) -> Unit)
    fun rescheduleAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String,
        newDate: String,
        newTime: String,
        onResult: (Boolean, String?) -> Unit
    )
    fun getDoctorAppointments(doctorId: String): Flow<List<Appointment>>
    fun updateAppointmentStatus(appointmentId: String, patientId: String, newStatus: String, onResult: (Boolean, String?) -> Unit)
    fun doctorRescheduleAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String,
        newDate: String,
        newTime: String,
        onResult: (Boolean, String?) -> Unit
    )
}

class AppointmentRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AppointmentRepository {

    override fun checkDoubleBooking(doctorId: String, date: String, time: String): Flow<Boolean> = flow {
        try {
            val querySnapshot = firestore.collection("appointments")
                .whereEqualTo("doctorId", doctorId)
                .whereEqualTo("appointmentDate", date)
                .whereEqualTo("appointmentTime", time)
                .get()
                .await()

            val activeBookings = querySnapshot.documents.filter { doc ->
                val status = doc.getString("appointmentStatus") ?: "Pending"
                status != "Cancelled" && status != "Rejected"
            }

            emit(activeBookings.isNotEmpty())
        } catch (e: Exception) {
            emit(false)
        }
    }

    override fun getBookedSlots(doctorId: String, date: String): Flow<List<String>> = flow {
        try {
            val querySnapshot = firestore.collection("appointments")
                .whereEqualTo("doctorId", doctorId)
                .whereEqualTo("appointmentDate", date)
                .get()
                .await()

            val bookedTimes = querySnapshot.documents
                .filter { doc ->
                    val status = doc.getString("appointmentStatus") ?: "Pending"
                    status != "Cancelled" && status != "Rejected"
                }
                .mapNotNull { it.getString("appointmentTime") }

            emit(bookedTimes)
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override fun bookAppointment(
        appointment: Appointment,
        onResult: (Boolean, String?, Appointment?) -> Unit
    ) {
        // Double-check availability before writing to Firestore
        firestore.collection("appointments")
            .whereEqualTo("doctorId", appointment.doctorId)
            .whereEqualTo("appointmentDate", appointment.appointmentDate)
            .whereEqualTo("appointmentTime", appointment.appointmentTime)
            .get()
            .addOnSuccessListener { snapshot ->
                val activeCollision = snapshot.documents.any { doc ->
                    val status = doc.getString("appointmentStatus") ?: "Pending"
                    status != "Cancelled" && status != "Rejected"
                }

                if (activeCollision) {
                    onResult(false, "This time slot (${appointment.appointmentTime} on ${appointment.appointmentDate}) is already booked. Please select another slot.", null)
                    return@addOnSuccessListener
                }

                val appointmentMap = mapOf(
                    "appointmentId" to appointment.appointmentId,
                    "patientId" to appointment.patientId,
                    "doctorId" to appointment.doctorId,
                    "patientName" to appointment.patientName,
                    "doctorName" to appointment.doctorName,
                    "specialization" to appointment.specialization,
                    "appointmentDate" to appointment.appointmentDate,
                    "appointmentTime" to appointment.appointmentTime,
                    "consultationType" to appointment.consultationType,
                    "appointmentStatus" to appointment.appointmentStatus,
                    "status" to appointment.appointmentStatus,
                    "createdAt" to Timestamp.now(),
                    "updatedAt" to Timestamp.now(),
                    "reason" to appointment.reason,
                    "consultationFee" to appointment.consultationFee,
                    "clinicAddress" to appointment.clinicAddress,
                    "doctorExperience" to appointment.doctorExperience,
                    "doctorRating" to appointment.doctorRating
                )

                        // 1. Primary write to global appointments collection
                firestore.collection("appointments")
                    .document(appointment.appointmentId)
                    .set(appointmentMap, SetOptions.merge())
                    .addOnSuccessListener {
                        // 2. Also write to patient's subcollection
                        firestore.collection("users")
                            .document(appointment.patientId)
                            .collection("patient_appointments")
                            .document(appointment.appointmentId)
                            .set(appointmentMap, SetOptions.merge())

                        // 3. Write notification to Firestore notifications collection
                        val notifMap = mapOf(
                            "id" to java.util.UUID.randomUUID().toString(),
                            "userId" to appointment.patientId,
                            "senderId" to appointment.doctorId,
                            "title" to "Appointment Booked",
                            "message" to "Your appointment with ${appointment.doctorName} for ${appointment.appointmentDate} at ${appointment.appointmentTime} is confirmed pending review.",
                            "type" to "Appointment Booked",
                            "timestamp" to Timestamp.now(),
                            "isRead" to false
                        )
                        firestore.collection("notifications").document(notifMap["id"] as String).set(notifMap)

                        onResult(true, null, appointment)
                    }
                    .addOnFailureListener { e ->
                        onResult(false, e.localizedMessage ?: "Failed to save appointment to Firestore.", null)
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to verify slot availability.", null)
            }
    }

    override fun getPatientAppointments(patientId: String): Flow<List<Appointment>> = callbackFlow {
        val listenerRegistration = firestore.collection("appointments")
            .whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val appointments = snapshot.documents.mapNotNull { doc ->
                        try {
                            Appointment(
                                appointmentId = doc.getString("appointmentId") ?: doc.id,
                                patientId = doc.getString("patientId") ?: "",
                                doctorId = doc.getString("doctorId") ?: "",
                                patientName = doc.getString("patientName") ?: "",
                                doctorName = doc.getString("doctorName") ?: "",
                                specialization = doc.getString("specialization") ?: "",
                                appointmentDate = doc.getString("appointmentDate") ?: "",
                                appointmentTime = doc.getString("appointmentTime") ?: "",
                                consultationType = doc.getString("consultationType") ?: "In-Person Clinic Visit",
                                appointmentStatus = doc.getString("appointmentStatus") ?: "Pending",
                                createdAt = doc.getTimestamp("createdAt") ?: Timestamp.now(),
                                reason = doc.getString("reason") ?: "",
                                consultationFee = doc.getDouble("consultationFee") ?: 0.0,
                                clinicAddress = doc.getString("clinicAddress") ?: "",
                                doctorExperience = doc.getLong("doctorExperience")?.toInt() ?: 0,
                                doctorRating = doc.getDouble("doctorRating") ?: 5.0
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }.sortedByDescending { it.appointmentDate }

                    trySend(appointments)
                }
            }

        awaitClose { listenerRegistration.remove() }
    }

    override fun cancelAppointment(
        appointmentId: String,
        patientId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val updateMap = mapOf("appointmentStatus" to "Cancelled")

        firestore.collection("appointments")
            .document(appointmentId)
            .update(updateMap)
            .addOnSuccessListener {
                firestore.collection("users")
                    .document(patientId)
                    .collection("patient_appointments")
                    .document(appointmentId)
                    .update(updateMap)

                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to cancel appointment.")
            }
    }

    override fun rescheduleAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String,
        newDate: String,
        newTime: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        // Double-check availability for the new date and time
        firestore.collection("appointments")
            .whereEqualTo("doctorId", doctorId)
            .whereEqualTo("appointmentDate", newDate)
            .whereEqualTo("appointmentTime", newTime)
            .get()
            .addOnSuccessListener { snapshot ->
                val activeCollision = snapshot.documents.any { doc ->
                    doc.id != appointmentId &&
                    (doc.getString("appointmentStatus") ?: "Pending").let { it != "Cancelled" && it != "Rejected" }
                }

                if (activeCollision) {
                    onResult(false, "The requested slot ($newTime on $newDate) is already booked. Please choose a different time.")
                    return@addOnSuccessListener
                }

                val updateMap = mapOf(
                    "appointmentDate" to newDate,
                    "appointmentTime" to newTime,
                    "appointmentStatus" to "Pending"
                )

                firestore.collection("appointments")
                    .document(appointmentId)
                    .update(updateMap)
                    .addOnSuccessListener {
                        firestore.collection("users")
                            .document(patientId)
                            .collection("patient_appointments")
                            .document(appointmentId)
                            .update(updateMap)

                        onResult(true, null)
                    }
                    .addOnFailureListener { e ->
                        onResult(false, e.localizedMessage ?: "Failed to reschedule appointment.")
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to check slot availability.")
            }
    }

    override fun getDoctorAppointments(doctorId: String): Flow<List<Appointment>> = callbackFlow {
        val query = if (doctorId.isNotBlank() && doctorId != "all") {
            firestore.collection("appointments").whereEqualTo("doctorId", doctorId)
        } else {
            firestore.collection("appointments")
        }

        val listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val appointments = snapshot.documents.mapNotNull { doc ->
                    try {
                        Appointment(
                            appointmentId = doc.getString("appointmentId") ?: doc.id,
                            patientId = doc.getString("patientId") ?: "",
                            doctorId = doc.getString("doctorId") ?: "",
                            patientName = doc.getString("patientName") ?: "",
                            doctorName = doc.getString("doctorName") ?: "",
                            specialization = doc.getString("specialization") ?: "",
                            appointmentDate = doc.getString("appointmentDate") ?: "",
                            appointmentTime = doc.getString("appointmentTime") ?: "",
                            consultationType = doc.getString("consultationType") ?: "In-Person Clinic Visit",
                            appointmentStatus = doc.getString("appointmentStatus") ?: "Pending",
                            createdAt = doc.getTimestamp("createdAt") ?: Timestamp.now(),
                            reason = doc.getString("reason") ?: "",
                            consultationFee = doc.getDouble("consultationFee") ?: 0.0,
                            clinicAddress = doc.getString("clinicAddress") ?: "",
                            doctorExperience = doc.getLong("doctorExperience")?.toInt() ?: 0,
                            doctorRating = doc.getDouble("doctorRating") ?: 5.0
                        )
                    } catch (e: Exception) {
                        null
                    }
                }.sortedWith(compareByDescending<Appointment> { it.appointmentDate }.thenBy { it.appointmentTime })

                trySend(appointments)
            }
        }

        awaitClose { listenerRegistration.remove() }
    }

    override fun updateAppointmentStatus(
        appointmentId: String,
        patientId: String,
        newStatus: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val updateMap = mapOf("appointmentStatus" to newStatus)

        firestore.collection("appointments")
            .document(appointmentId)
            .update(updateMap)
            .addOnSuccessListener {
                if (patientId.isNotBlank()) {
                    firestore.collection("users")
                        .document(patientId)
                        .collection("patient_appointments")
                        .document(appointmentId)
                        .update(updateMap)

                    val notifType = when (newStatus) {
                        "Accepted" -> "Appointment Accepted"
                        "Rejected" -> "Appointment Rejected"
                        else -> "Appointment Accepted"
                    }

                    val notifMsg = when (newStatus) {
                        "Accepted" -> "Your appointment request has been accepted by the specialist doctor."
                        "Rejected" -> "Your appointment request was declined by the clinic."
                        "Completed" -> "Your consultation appointment has been marked as completed."
                        else -> "Your appointment status was updated to $newStatus."
                    }

                    val notifId = java.util.UUID.randomUUID().toString()
                    val notifMap = mapOf(
                        "id" to notifId,
                        "userId" to patientId,
                        "title" to notifType,
                        "message" to notifMsg,
                        "type" to notifType,
                        "timestamp" to Timestamp.now(),
                        "isRead" to false
                    )
                    firestore.collection("notifications").document(notifId).set(notifMap)
                }
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to update appointment status.")
            }
    }

    override fun doctorRescheduleAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String,
        newDate: String,
        newTime: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        firestore.collection("appointments")
            .whereEqualTo("doctorId", doctorId)
            .whereEqualTo("appointmentDate", newDate)
            .whereEqualTo("appointmentTime", newTime)
            .get()
            .addOnSuccessListener { snapshot ->
                val activeCollision = snapshot.documents.any { doc ->
                    doc.id != appointmentId &&
                    (doc.getString("appointmentStatus") ?: "Pending").let { it != "Cancelled" && it != "Rejected" }
                }

                if (activeCollision) {
                    onResult(false, "The requested slot ($newTime on $newDate) is already booked. Please choose a different time.")
                    return@addOnSuccessListener
                }

                val updateMap = mapOf(
                    "appointmentDate" to newDate,
                    "appointmentTime" to newTime,
                    "appointmentStatus" to "Rescheduled"
                )

                firestore.collection("appointments")
                    .document(appointmentId)
                    .update(updateMap)
                    .addOnSuccessListener {
                        if (patientId.isNotBlank()) {
                            firestore.collection("users")
                                .document(patientId)
                                .collection("patient_appointments")
                                .document(appointmentId)
                                .update(updateMap)
                        }
                        onResult(true, null)
                    }
                    .addOnFailureListener { e ->
                        onResult(false, e.localizedMessage ?: "Failed to reschedule appointment.")
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to check slot availability.")
            }
    }
}
