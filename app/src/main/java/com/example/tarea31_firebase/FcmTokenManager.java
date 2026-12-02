package com.example.tarea31_firebase;

import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

public class FcmTokenManager {

    private static final String TAG = "FcmTokenManager";

    public static void saveCurrentToken() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                Log.w(TAG, "No se pudo obtener el token de FCM", task.getException());
                return;
            }
            String token = task.getResult();
            Log.d(TAG, "Token FCM del dispositivo: " + token);
            saveTokenForUser(currentUser.getUid(), currentUser.getEmail(), token);
        });
    }

    public static void saveTokenForUser(String uid, String email, String token) {
        if (uid == null || token == null) return;

        Map<String, Object> userData = new HashMap<>();
        userData.put("token", token);
        if (email != null) {
            userData.put("email", email);
        }
        userData.put("lastUpdated", ServerValue.TIMESTAMP);

        FirebaseDatabase.getInstance("https://empleados-seguro-3-2-default-rtdb.firebaseio.com")
                .getReference("usuarios")
                .child(uid)
                .updateChildren(userData)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Token FCM guardado correctamente en usuarios/" + uid))
                .addOnFailureListener(e -> Log.e(TAG, "Error al guardar token FCM en Realtime Database", e));
    }
}
