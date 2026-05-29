package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

object LocationHelper {

    private suspend fun <T> Task<T>.awaitTask(): T? = suspendCoroutine { continuation ->
        this.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resume(null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Location? = withContext(Dispatchers.IO) {
        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            
            // Try last known location first
            val lastLocation = fusedClient.lastLocation.awaitTask()
            if (lastLocation != null) {
                return@withContext lastLocation
            }

            // Fallback to high-accuracy current location request
            val cts = CancellationTokenSource()
            val location = fusedClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cts.token
            ).awaitTask()
            
            return@withContext location
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }

    suspend fun getCityName(context: Context, latitude: Double, longitude: Double): String = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val result = kotlinx.coroutines.suspendCancellableCoroutine<String?> { continuation ->
                    try {
                        geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                val address = addresses.firstOrNull()
                                val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: address?.countryName
                                continuation.resume(city)
                            }
                            override fun onError(errorMessage: String?) {
                                continuation.resume(null)
                            }
                        })
                    } catch (ex: Exception) {
                        continuation.resume(null)
                    }
                }
                if (result != null) return@withContext result
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                val address = addresses?.firstOrNull()
                val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: address?.countryName
                if (city != null) return@withContext city
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val latRound = String.format(Locale.UK, "%.4f", latitude)
        val lonRound = String.format(Locale.UK, "%.4f", longitude)
        return@withContext "Coord: $latRound, $lonRound"
    }
}
