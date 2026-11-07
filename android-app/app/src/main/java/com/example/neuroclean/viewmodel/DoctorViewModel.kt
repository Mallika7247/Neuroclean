package com.example.neuroclean.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.neuroclean.data.repository.DoctorRepository
import com.example.neuroclean.data.repository.DoctorRepositoryImpl
import com.example.neuroclean.model.Doctor
import com.example.neuroclean.model.DoctorFilterState
import com.example.neuroclean.model.FilterSortBy
import com.example.neuroclean.model.SpecialistRecommendation
import com.example.neuroclean.utils.LocationHelper
import com.example.neuroclean.utils.UserLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class DoctorSaveUiState {
    object Idle : DoctorSaveUiState()
    object Loading : DoctorSaveUiState()
    data class Success(val message: String, val doctor: Doctor) : DoctorSaveUiState()
    data class Error(val errorMessage: String) : DoctorSaveUiState()
}

class DoctorViewModel(
    private val repository: DoctorRepository = DoctorRepositoryImpl()
) : ViewModel() {

    private val _prediction = MutableStateFlow("No Tumor")
    val prediction: StateFlow<String> = _prediction.asStateFlow()

    private val _recommendedSpecialists = MutableStateFlow<List<String>>(emptyList())
    val recommendedSpecialists: StateFlow<List<String>> = _recommendedSpecialists.asStateFlow()

    private val _userLocation = MutableStateFlow(UserLocation())
    val userLocation: StateFlow<UserLocation> = _userLocation.asStateFlow()

    private val _filterState = MutableStateFlow(DoctorFilterState())
    val filterState: StateFlow<DoctorFilterState> = _filterState.asStateFlow()

    private val _doctors = MutableStateFlow<List<Doctor>>(emptyList())
    val doctors: StateFlow<List<Doctor>> = _doctors.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _saveState = MutableStateFlow<DoctorSaveUiState>(DoctorSaveUiState.Idle)
    val saveState: StateFlow<DoctorSaveUiState> = _saveState.asStateFlow()

    fun initPrediction(pred: String) {
        _prediction.value = pred
        _recommendedSpecialists.value = SpecialistRecommendation.getRecommendedSpecialists(pred).map { it.specialistType }
    }

    fun requestLocationAndFetchDoctors(context: Context) {
        _isLoading.value = true
        val locationHelper = LocationHelper(context)
        locationHelper.getCurrentLocation { location ->
            _userLocation.value = location
            fetchDoctors()
        }
    }

    fun fetchDoctors() {
        viewModelScope.launch {
            _isLoading.value = true
            val loc = _userLocation.value
            repository.getNearbySpecialists(
                specializations = _recommendedSpecialists.value,
                userLat = loc.latitude,
                userLng = loc.longitude,
                filter = _filterState.value
            ).collect { doctorList ->
                _doctors.value = doctorList
                _isLoading.value = false
            }
        }
    }

    fun updateSortBy(sortBy: FilterSortBy) {
        _filterState.value = _filterState.value.copy(sortBy = sortBy)
        fetchDoctors()
    }

    fun updateMaxDistance(distanceKm: Double) {
        _filterState.value = _filterState.value.copy(maxDistanceKm = distanceKm)
        fetchDoctors()
    }

    fun updateMinRating(rating: Double) {
        _filterState.value = _filterState.value.copy(minRating = rating)
        fetchDoctors()
    }

    fun updateMaxFee(fee: Double) {
        _filterState.value = _filterState.value.copy(maxFee = fee)
        fetchDoctors()
    }

    fun selectSpecializationFilter(spec: String?) {
        _filterState.value = _filterState.value.copy(selectedSpecialization = spec)
        fetchDoctors()
    }

    fun saveDoctorToFirestore(
        userId: String,
        patientName: String,
        doctor: Doctor
    ) {
        _saveState.value = DoctorSaveUiState.Loading
        repository.saveSelectedDoctorToFirestore(
            userId = userId,
            patientName = patientName,
            prediction = _prediction.value,
            doctor = doctor
        ) { success, errorMsg ->
            if (success) {
                _saveState.value = DoctorSaveUiState.Success(
                    message = "Appointment requested and Dr. ${doctor.name} saved to your records!",
                    doctor = doctor
                )
            } else {
                _saveState.value = DoctorSaveUiState.Error(
                    errorMsg ?: "Could not save appointment to Firestore."
                )
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = DoctorSaveUiState.Idle
    }
}
