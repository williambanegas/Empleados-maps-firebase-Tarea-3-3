package com.example.tarea31_firebase

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.tarea31_firebase.ui.theme.Tarea31_FirebaseTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    private val directory by viewModels<EmployeeDirectoryViewModel>()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                Toast.makeText(this, "Permiso de notificaciones concedido", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (!checkUserAuth()) return

        requestNotificationPermission()
        FcmTokenManager.saveCurrentToken()
        CrashlyticsHelper.registrarContextoCrashlytics()

        setContent {
            Tarea31_FirebaseTheme {
                val darkTheme = isSystemInDarkTheme()
                val editor = directory.editor
                val message = directory.message
                val snackbar = remember { SnackbarHostState() }
                var query by rememberSaveable { mutableStateOf("") }

                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = editor != null && !darkTheme
                }
                LaunchedEffect(message) {
                    if (message != null) {
                        snackbar.showSnackbar(message, withDismissAction = true)
                        directory.clearMessage(message)
                    }
                }

                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        if (editor == null) {
                            EmployeeDirectory(
                                employees = directory.employees,
                                connection = directory.connection,
                                hasLoaded = directory.hasLoaded,
                                readError = directory.readError,
                                writing = directory.writing,
                                query = query,
                                onQueryChange = { query = it },
                                onNew = { directory.openEditor() },
                                onOpen = directory::openEditor,
                                onRetry = directory::retryRead,
                                onLogout = ::handleLogout,
                                onCrashTest = CrashlyticsHelper::provocarCrashDePrueba,
                            )
                        } else {
                            EmployeeEditor(
                                state = editor,
                                connection = directory.connection,
                                writing = directory.writing,
                                onChange = directory::edit,
                                onBack = directory::closeEditor,
                                onSave = directory::save,
                                onDelete = directory::delete,
                            )
                        }
                        SnackbarHost(
                            hostState = snackbar,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 80.dp),
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (checkUserAuth()) {
            FcmTokenManager.saveCurrentToken()
            CrashlyticsHelper.registrarContextoCrashlytics()
        }
    }

    private fun checkUserAuth(): Boolean {
        if (FirebaseAuth.getInstance().currentUser == null) {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return false
        }
        return true
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun handleLogout() {
        FirebaseAuth.getInstance().signOut()
        Toast.makeText(this, "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show()
        checkUserAuth()
    }
}
