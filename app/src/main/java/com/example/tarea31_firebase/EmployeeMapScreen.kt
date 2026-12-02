package com.example.tarea31_firebase

import android.Manifest
import android.location.Location
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EmployeeMapScreen(
    employees: List<Employee>,
    onBack: () -> Unit,
    onOpenEmployee: (Employee) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val mappedEmployees = remember(employees) {
        employees.filter { it.latitud != null && it.longitud != null }
    }

    var selectedEmployee by remember { mutableStateOf<Employee?>(null) }
    var currentUserLocation by remember { mutableStateOf<Location?>(null) }
    var distanceText by remember { mutableStateOf<String?>(null) }
    var showRationaleDialog by remember { mutableStateOf(false) }

    val defaultPos = remember(mappedEmployees) {
        if (mappedEmployees.isNotEmpty()) {
            val avgLat = mappedEmployees.mapNotNull { it.latitud }.average()
            val avgLng = mappedEmployees.mapNotNull { it.longitud }.average()
            LatLng(avgLat, avgLng)
        } else {
            LatLng(19.432608, -99.133209)
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultPos, 11f)
    }

    fun calculateDistance(userLoc: Location, emp: Employee?) {
        val empLat = emp?.latitud
        val empLng = emp?.longitud
        if (empLat != null && empLng != null) {
            val results = FloatArray(1)
            Location.distanceBetween(userLoc.latitude, userLoc.longitude, empLat, empLng, results)
            val meters = results[0]
            distanceText = if (meters >= 1000) {
                String.format(Locale.getDefault(), "%.2f km", meters / 1000f)
            } else {
                "${meters.toInt()} m"
            }
        } else {
            distanceText = null
        }
    }

    fun requestLocationFetch() {
        LocationHelper.fetchCurrentLocation(
            context = context,
            onSuccess = { loc ->
                currentUserLocation = loc
                scope.launch {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 14f)
                    )
                }
                calculateDistance(loc, selectedEmployee)
                Toast.makeText(context, "Ubicación centrada exitosamente", Toast.LENGTH_SHORT).show()
            },
            onError = { error ->
                Toast.makeText(context, error, Toast.LENGTH_LONG).show()
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            val type = if (fineGranted) "precisa" else "aproximada"
            Toast.makeText(context, "Ubicación $type concedida. Obteniendo posición...", Toast.LENGTH_SHORT).show()
            requestLocationFetch()
        } else {
            Toast.makeText(
                context,
                "Permiso de ubicación denegado. La app continúa funcionando normalmente sin mostrar tu posición actual.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun handleLocationButtonClick() {
        if (LocationHelper.hasAnyLocationPermission(context)) {
            requestLocationFetch()
        } else {
            showRationaleDialog = true
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Mapa de empleados")
                        Text(
                            text = "${mappedEmployees.size} de ${employees.size} empleados con ubicación",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        DirectoryIcon(DirectorySymbol.BACK, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::handleLocationButtonClick,
                icon = { DirectoryIcon(DirectorySymbol.LOCATION, "Mi ubicación", tint = colors.onPrimary) },
                text = { Text("Mi ubicación") },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = true,
                    compassEnabled = true,
                    myLocationButtonEnabled = false,
                )
            ) {
                for (emp in mappedEmployees) {
                    val lat = emp.latitud ?: continue
                    val lng = emp.longitud ?: continue
                    val pos = LatLng(lat, lng)
                    val title = emp.fullName
                    val snippet = emp[EmployeeField.ROLE].ifBlank { "Puesto sin registrar" }

                    Marker(
                        state = MarkerState(position = pos),
                        title = title,
                        snippet = snippet,
                        onInfoWindowClick = {
                            onOpenEmployee(emp)
                        },
                        onClick = {
                            selectedEmployee = emp
                            currentUserLocation?.let { loc -> calculateDistance(loc, emp) }
                            false
                        }
                    )
                }
            }

            if (mappedEmployees.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceVariant,
                ) {
                    Text(
                        "Ningún empleado tiene coordenadas registradas.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            val emp = selectedEmployee
            if (emp != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 88.dp, end = 16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    emp.fullName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    emp[EmployeeField.ROLE].ifBlank { "Puesto sin registrar" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { selectedEmployee = null }) {
                                DirectoryIcon(DirectorySymbol.CLOSE, "Cerrar selección")
                            }
                        }

                        val distance = distanceText
                        if (distance != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.primaryContainer,
                            ) {
                                Text(
                                    "Distancia desde tu ubicación: $distance",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onPrimaryContainer
                                )
                            }
                        } else {
                            Text(
                                "Toca «Mi ubicación» para calcular la distancia a este empleado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { onOpenEmployee(emp) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Abrir ficha del empleado")
                        }
                    }
                }
            }
        }
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            title = { Text("Explicación sobre uso de Ubicación") },
            text = {
                Text(
                    "Esta aplicación requiere permisos de ubicación (ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION) para centrar el mapa en tu posición actual y calcular la distancia hacia el empleado seleccionado. La aplicación seguirá funcionando normalmente si deniegas el permiso."
                )
            },
            dismissButton = {
                TextButton(onClick = { showRationaleDialog = false }) {
                    Text("Cancelar")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRationaleDialog = false
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) {
                    Text("Conceder permiso")
                }
            }
        )
    }
}
