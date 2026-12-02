package com.example.tarea31_firebase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class ConnectionStatus { CONNECTING, ONLINE, OFFLINE, UNAVAILABLE }

internal data class EditorState(
    val employee: Employee,
    val latText: String = employee.latitud?.toString() ?: "",
    val lngText: String = employee.longitud?.toString() ?: "",
    val errors: Map<EmployeeField, String> = emptyMap(),
    val latError: String? = null,
    val lngError: String? = null,
)

internal class EmployeeDirectoryViewModel : ViewModel() {
    var employees by mutableStateOf(emptyList<Employee>())
        private set
    var connection by mutableStateOf(ConnectionStatus.CONNECTING)
        private set
    var hasLoaded by mutableStateOf(false)
        private set
    var readError by mutableStateOf<String?>(null)
        private set
    var editor by mutableStateOf<EditorState?>(null)
        private set
    var showMap by mutableStateOf(false)
        private set
    var writing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    private val database = try {
        FirebaseDatabase.getInstance("https://empleados-seguro-3-2-default-rtdb.firebaseio.com")
    } catch (_: Exception) {
        try {
            FirebaseDatabase.getInstance()
        } catch (_: Exception) {
            null
        }
    }
    private val employeeRef = database?.getReference("empleados")
    private val connectionRef = database?.getReference(".info/connected")

    private val employeesListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            employees = snapshot.children.mapNotNull { it.toEmployee() }
                .sortedBy { it.fullName.searchable() }
            readError = null
            hasLoaded = true
        }

        override fun onCancelled(error: DatabaseError) {
            if (error.code == DatabaseError.PERMISSION_DENIED) employees = emptyList()
            readError = error.messageForUser("No se pudo cargar el directorio.")
        }
    }

    private val connectionListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (snapshot.value == true) {
                connection = ConnectionStatus.ONLINE
            } else if (connection != ConnectionStatus.CONNECTING) {
                connection = ConnectionStatus.OFFLINE
            }
        }

        override fun onCancelled(error: DatabaseError) {
            connection = ConnectionStatus.OFFLINE
        }
    }

    init {
        if (database == null) {
            connection = ConnectionStatus.UNAVAILABLE
            readError = "Revisa la configuración de Realtime Database en google-services.json."
        } else {
            connectionRef?.addValueEventListener(connectionListener)
            employeeRef?.addValueEventListener(employeesListener)
            viewModelScope.launch {
                delay(4_000)
                if (connection == ConnectionStatus.CONNECTING) connection = ConnectionStatus.OFFLINE
            }
        }
    }

    fun retryRead() {
        val ref = employeeRef ?: return
        readError = null
        ref.removeEventListener(employeesListener)
        ref.addValueEventListener(employeesListener)
    }

    fun openMap() {
        showMap = true
    }

    fun closeMap() {
        showMap = false
    }

    fun openEditor(employee: Employee = Employee()) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            message = "Sesión no iniciada. Por favor, inicia sesión."
            return
        }
        if (!writing) {
            editor = EditorState(employee)
            showMap = false
        }
    }

    fun closeEditor() {
        editor = null
    }

    fun edit(field: EmployeeField, text: String) {
        val state = editor ?: return
        if (writing) return
        val errors = state.errors - field
        val error = if (field in state.errors) field.error(text) else null
        editor = state.copy(
            employee = state.employee.copy(fields = state.employee.fields + (field to text)),
            errors = if (error == null) errors else errors + (field to error),
        )
    }

    fun editLat(text: String) {
        val state = editor ?: return
        if (writing) return
        val err = if (text.isNotBlank()) {
            val d = text.replace(',', '.').toDoubleOrNull()
            if (d == null || d !in -90.0..90.0) "Latitud debe estar entre -90 y 90" else null
        } else null
        editor = state.copy(latText = text, latError = err)
    }

    fun editLng(text: String) {
        val state = editor ?: return
        if (writing) return
        val err = if (text.isNotBlank()) {
            val d = text.replace(',', '.').toDoubleOrNull()
            if (d == null || d !in -180.0..180.0) "Longitud debe estar entre -180 y 180" else null
        } else null
        editor = state.copy(lngText = text, lngError = err)
    }

    fun setCoordinates(lat: Double, lng: Double) {
        val state = editor ?: return
        if (writing) return
        editor = state.copy(
            latText = lat.toString(),
            lngText = lng.toString(),
            latError = null,
            lngError = null,
        )
    }

    fun save() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            message = "Sesión expirada. Inicia sesión nuevamente."
            return
        }

        val state = editor ?: return
        if (writing) return
        val employee = state.employee
        val errors = EmployeeField.entries.mapNotNull { field ->
            field.error(employee[field])?.let { field to it }
        }.toMap()

        val latText = state.latText.trim()
        val lngText = state.lngText.trim()
        val latDouble = latText.replace(',', '.').toDoubleOrNull()
        val lngDouble = lngText.replace(',', '.').toDoubleOrNull()

        var latErr: String? = null
        var lngErr: String? = null

        if (latText.isNotEmpty() && (latDouble == null || latDouble !in -90.0..90.0)) {
            latErr = "La latitud debe estar entre -90 y 90."
        }
        if (lngText.isNotEmpty() && (lngDouble == null || lngDouble !in -180.0..180.0)) {
            lngErr = "La longitud debe estar entre -180 y 180."
        }
        if ((latText.isNotEmpty() && lngText.isEmpty()) || (latText.isEmpty() && lngText.isNotEmpty())) {
            if (latText.isEmpty()) latErr = "Completa ambas coordenadas."
            if (lngText.isEmpty()) lngErr = "Completa ambas coordenadas."
        }

        if (errors.isNotEmpty() || latErr != null || lngErr != null) {
            editor = state.copy(errors = errors, latError = latErr, lngError = lngErr)
            message = "Revisa los campos marcados antes de guardar."
            return
        }

        val ref = writableReference() ?: return
        val creating = employee.id.isEmpty()
        if (!creating && hasLoaded && employees.none { it.id == employee.id }) {
            message = "Este empleado ya no está en el directorio."
            return
        }

        val updatedEmployee = employee.copy(
            latitud = if (latText.isNotEmpty()) latDouble else null,
            longitud = if (lngText.isNotEmpty()) lngDouble else null,
        )

        if (creating) {
            val child = ref.push()
            val newUid = currentUser.uid
            val values = updatedEmployee.copy(
                id = requireNotNull(child.key),
                uid = newUid,
            ).toDatabaseValues()
            child.setValue(values, writeResult("Empleado registrado.", "No se pudo registrar al empleado."))
        } else {
            val updatedUid = updatedEmployee.uid.ifEmpty { currentUser.uid }
            val values = updatedEmployee.copy(uid = updatedUid).toDatabaseValues()
            ref.child(updatedEmployee.id).updateChildren(
                values,
                writeResult("Cambios guardados.", "No se pudieron guardar los cambios."),
            )
        }
    }

    fun delete() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            message = "Sesión expirada. Inicia sesión nuevamente."
            return
        }
        val id = editor?.employee?.id?.takeIf { it.isNotEmpty() } ?: return
        if (writing) return
        val ref = writableReference() ?: return
        ref.child(id).removeValue(writeResult("Empleado eliminado.", "No se pudo eliminar al empleado."))
    }

    fun clearMessage(shown: String) {
        if (message == shown) message = null
    }

    private fun writableReference(): DatabaseReference? {
        if (connection == ConnectionStatus.ONLINE) return employeeRef
        message = when (connection) {
            ConnectionStatus.UNAVAILABLE -> "Configura Realtime Database para guardar cambios."
            ConnectionStatus.CONNECTING -> "Espera a que se establezca la conexión con Firebase."
            else -> "Sin conexión con Firebase. Comprueba tu conexión e inténtalo de nuevo."
        }
        return null
    }

    private fun writeResult(success: String, failure: String): DatabaseReference.CompletionListener {
        writing = true
        return DatabaseReference.CompletionListener { error, _ ->
            writing = false
            if (error == null) closeEditor()
            message = error?.messageForUser(failure) ?: success
        }
    }

    override fun onCleared() {
        employeeRef?.removeEventListener(employeesListener)
        connectionRef?.removeEventListener(connectionListener)
        super.onCleared()
    }
}

private fun DatabaseError.messageForUser(fallback: String): String = when (code) {
    DatabaseError.PERMISSION_DENIED -> "Firebase denegó el acceso. Revisa las reglas del directorio."
    DatabaseError.DISCONNECTED, DatabaseError.NETWORK_ERROR, DatabaseError.UNAVAILABLE ->
        "Sin conexión con Firebase. Comprueba tu conexión e inténtalo de nuevo."
    else -> fallback
}
