package com.example.tarea31_firebase;

import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.crashlytics.FirebaseCrashlytics;

public class CrashlyticsHelper {

    private static final String TAG = "CrashlyticsDemo";

    public static void registrarContextoCrashlytics() {
        FirebaseCrashlytics crashlytics = FirebaseCrashlytics.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            // Solo el UID, nunca email ni password
            crashlytics.setUserId(user.getUid());
        }

        crashlytics.log("Pantalla principal de empleados cargada");

        try {
            // Simula una operación que lanza una excepción controlada
            int divisor = 0;
            int resultado = 10 / divisor;
            Log.d(TAG, "Resultado: " + resultado);
        } catch (ArithmeticException ex) {
            crashlytics.log("Error controlado al calcular métrica en CRUD de empleados");
            crashlytics.recordException(ex);
        }
    }

    public static void provocarCrashDePrueba() {
        FirebaseCrashlytics.getInstance().log("Usuario disparó fallo de prueba en Tarea 3.2");
        throw new RuntimeException("Fallo de prueba Crashlytics - Tarea 3.2");
    }
}
