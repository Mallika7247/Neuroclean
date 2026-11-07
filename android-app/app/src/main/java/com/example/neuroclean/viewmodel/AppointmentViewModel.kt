package com.example.neuroclean.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.neuroclean.data.repository.AppointmentRepository
import com.example.neuroclean.data.repository.AppointmentRepositoryImpl
import com.example.neuroclean.model.Appointment
import com.example.neuroclean.model.Doctor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class BookingUiState {
    object Idle : BookingUiState()
    object Loading : BookingUiState()
    data class Success(val appointment: Appointment) : BookingUiState()
    data class Error(val errorMessage: String) : BookingUiState()
}

class AppointmentViewModel(
    private val repository: AppointmentRepository = AppointmentRepositoryImpl()
) : ViewModel() {

    private val _selectedDoctor = MutableStateFlow<Doctor?>(null)
    val selectedDoctor: StateFlow<Doctor?> = _selectedDoctor.asStateFlow()

    private val _selectedDate = MutableStateFlow("")
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _selectedTimeSlot = MutableStateFlow("")
    val selectedTimeSlot: StateFlow<String> = _selectedTimeSlot.asStateFlow()

    private val _consultationType = MutableStateFlow("In-Person Clinic Visit")
    val consultationType: StateFlow<String> = _consultationType.asStateFlow()

    private val _reason = MutableStateFlow("")
    val reason: StateFlow<String> = _reason.asStateFlow()

    private val _bookedSlots = MutableStateFlow<List<String>>(emptyList())
    val bookedSlots: StateFlow<List<String>> = _bookedSlots.asStateFlow()

    private val _bookingState = MutableStateFlow<BookingUiState>(BookingUiState.Idle)
    val bookingState: StateFlow<BookingUiState> = _bookingState.asStateFlow()

    private val _patientAppointments = MutableStateFlow<List<Appointment>>(emptyList())
    val patientAppointments: StateFlow<List<Appointment>> = _patientAppointments.asStateFlow()

    private val _isHistoryLoading = MutableStateFlow(false)
    val isHistoryLoading: StateFlow<Boolean> = _isHistoryLoading.asStateFlow()

    fun setDoctor(doctor: Doctor) {
        _selectedDoctor.value = doctor
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        fetchBookedSlots()
    }

    fun selectTimeSlot(time: String) {
        _selectedTimeSlot.value = time
    }

    fun setConsultationType(type: String) {
        _consultationType.value = type
    }

    fun updateReason(input: String) {
        _reason.value = input
    }

    fun fetchBookedSlots() {
        val doc = _selectedDoctor.value ?: return
        val date = _selectedDate.value
        if (date.isEmpty()) return

        viewModelScope.launch {
            repository.getBookedSlots(doc.id, date).collect { slots ->
                _bookedSlots.value = slots
            }
        }
    }

    fun confirmBooking(
        patientId: String,
        patientName: String,
        onSuccess: (Appointment) -> Unit
    ) {
        val doctor = _selectedDoctor.value
        if (doctor == null) {
            _bookingState.value = BookingUiState.Error("No doctor selected.")
            return
        }
        if (_selectedDate.value.isEmpty()) {
            _bookingState.value = BookingUiState.Error("Please select an appointment date.")
            return
        }
        if (_selectedTimeSlot.value.isEmpty()) {
            _bookingState.value = BookingUiState.Error("Please select an available time slot.")
            return
        }

        _bookingState.value = BookingUiState.Loading

        val appointment = Appointment(
            patientId = patientId,
            doctorId = doctor.id,
            patientName = patientName,
            doctorName = doctor.name,
            specialization = doctor.specialization,
            appointmentDate = _selectedDate.value,
            appointmentTime = _selectedTimeSlot.value,
            consultationType = _consultationType.value,
            appointmentStatus = "Pending",
            reason = _reason.value.ifBlank { "Brain Scan Clinical Follow-up" },
            consultationFee = doctor.consultationFee,
            clinicAddress = doctor.clinicAddress,
            doctorExperience = doctor.experienceYears,
            doctorRating = doctor.rating
        )

        repository.bookAppointment(appointment) { success, errorMsg, createdAppointment ->
            if (success && createdAppointment != null) {
                _bookingState.value = BookingUiState.Success(createdAppointment)
                onSuccess(createdAppointment)
            } else {
                _bookingState.value = BookingUiState.Error(errorMsg ?: "Failed to book appointment.")
            }
        }
    }

    fun loadPatientAppointments(patientId: String) {
        viewModelScope.launch {
            _isHistoryLoading.value = true
            repository.getPatientAppointments(patientId).collect { list ->
                _patientAppointments.value = list
                _isHistoryLoading.value = false
            }
        }
    }

    fun cancelAppointment(
        appointmentId: String,
        patientId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        repository.cancelAppointment(appointmentId, patientId) { success, error ->
            if (success) {
                loadPatientAppointments(patientId)
            }
            onResult(success, error)
        }
    }

    fun rescheduleAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String,
        newDate: String,
        newTime: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        repository.rescheduleAppointment(appointmentId, patientId, doctorId, newDate, newTime) { success, error ->
            if (success) {
                loadPatientAppointments(patientId)
            }
            onResult(success, error)
        }
    }

    private val _doctorAppointments = MutableStateFlow<List<Appointment>>(emptyList())
    val doctorAppointments: StateFlow<List<Appointment>> = _doctorAppointments.asStateFlow()

    private val _isDoctorLoading = MutableStateFlow(false)
    val isDoctorLoading: StateFlow<Boolean> = _isDoctorLoading.asStateFlow()

    fun loadDoctorAppointments(doctorId: String) {
        viewModelScope.launch {
            _isDoctorLoading.value = true
            repository.getDoctorAppointments(doctorId).collect { list ->
                _doctorAppointments.value = list
                _isDoctorLoading.value = false
            }
        }
    }

    fun acceptAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String = "",
        onResult: (Boolean, String?) -> Unit
    ) {
        repository.updateAppointmentStatus(appointmentId, patientId, "Accepted") { success, error ->
            if (success && doctorId.isNotEmpty()) {
                loadDoctorAppointments(doctorId)
            }
            onResult(success, error)
        }
    }

    fun rejectAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String = "",
        onResult: (Boolean, String?) -> Unit
    ) {
        repository.updateAppointmentStatus(appointmentId, patientId, "Rejected") { success, error ->
            if (success && doctorId.isNotEmpty()) {
                loadDoctorAppointments(doctorId)
            }
            onResult(success, error)
        }
    }

    fun markAppointmentCompleted(
        appointmentId: String,
        patientId: String,
        doctorId: String = "",
        onResult: (Boolean, String?) -> Unit
    ) {
        repository.updateAppointmentStatus(appointmentId, patientId, "Completed") { success, error ->
            if (success && doctorId.isNotEmpty()) {
                loadDoctorAppointments(doctorId)
            }
            onResult(success, error)
        }
    }

    fun doctorRescheduleAppointment(
        appointmentId: String,
        patientId: String,
        doctorId: String,
        newDate: String,
        newTime: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        repository.doctorRescheduleAppointment(appointmentId, patientId, doctorId, newDate, newTime) { success, error ->
            if (success) {
                loadDoctorAppointments(doctorId)
            }
            onResult(success, error)
        }
    }

    fun resetBookingState() {
        _bookingState.value = BookingUiState.Idle
    }
}
