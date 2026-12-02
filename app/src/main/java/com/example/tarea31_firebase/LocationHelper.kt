package com.example.tarea31_firebase

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

internal object LocationHelper {

    fun hasFinePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCoarsePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAnyLocationPermission(context: Context): Boolean {
        return hasFinePermission(context) || hasCoarsePermission(context)
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        context: Context,
        onSuccess: (Location) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!hasAnyLocationPermission(context)) {
            onError("Permiso de ubicación no concedido.")
            return
        }

        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val isGpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true

            if (!isGpsEnabled) {
                onError("El GPS o servicio de ubicación está desactivado. Actívalo en los Ajustes de tu dispositivo o ingresa las coordenadas manualmente.")
                return
            }

            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val priority = if (hasFinePermission(context)) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }

            fusedClient.getCurrentLocation(priority, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        onSuccess(location)
                    } else {
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                onSuccess(lastLoc)
                            } else {
                                onError("No se pudo obtener la ubicación GPS actual. Inténtalo de nuevo o ingresa las coordenadas manualmente.")
                            }
                        }.addOnFailureListener {
                            onError("Error al obtener la última ubicación registrada.")
                        }
                    }
                }
                .addOnFailureListener { e ->
                    onError("Error al solicitar ubicación: ${e.localizedMessage ?: "error desconocido"}")
                }
        } catch (e: Exception) {
            onError("No se pudo obtener la ubicación: ${e.localizedMessage}")
        }
    }
}
