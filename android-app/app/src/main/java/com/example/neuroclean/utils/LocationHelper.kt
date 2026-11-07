package com.example.neuroclean.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.math.*

data class UserLocation(
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val isRealLocation: Boolean = false
)

class LocationHelper(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocation || coarseLocation
    }

    @SuppressLint("MissingPermission")
    fun getCurrentLocation(onLocationReceived: (UserLocation) -> Unit) {
        if (!hasLocationPermission()) {
            onLocationReceived(UserLocation(isRealLocation = false))
            return
        }

        try {
            val cancellationTokenSource = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { location: Location? ->
                if (location != null) {
                    onLocationReceived(
                        UserLocation(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            isRealLocation = true
                        )
                    )
                } else {
                    // Fallback to last known location if current location is null
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc: Location? ->
                        if (lastLoc != null) {
                            onLocationReceived(
                                UserLocation(
                                    latitude = lastLoc.latitude,
                                    longitude = lastLoc.longitude,
                                    isRealLocation = true
                                )
                            )
                        } else {
                            onLocationReceived(UserLocation(isRealLocation = false))
                        }
                    }.addOnFailureListener {
                        onLocationReceived(UserLocation(isRealLocation = false))
                    }
                }
            }.addOnFailureListener {
                onLocationReceived(UserLocation(isRealLocation = false))
            }
        } catch (e: Exception) {
            onLocationReceived(UserLocation(isRealLocation = false))
        }
    }

    companion object {
        /**
         * Calculates distance in kilometers between two GPS coordinates using Haversine formula
         */
        fun calculateDistanceKm(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val r = 6371.0 // Earth's radius in kilometers
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                    sin(dLon / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return (r * c * 10).roundToInt() / 10.0
        }
    }
}
