package com.example.tarea31_firebase;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilRegisterEmail, tilRegisterPassword, tilRegisterConfirmPassword;
    private TextInputEditText etRegisterEmail, etRegisterPassword, etRegisterConfirmPassword;
    private MaterialButton btnRegister;
    private TextView tvGoToLogin;
    private ProgressBar progressBarRegister;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();

        tilRegisterEmail = findViewById(R.id.tilRegisterEmail);
        tilRegisterPassword = findViewById(R.id.tilRegisterPassword);
        tilRegisterConfirmPassword = findViewById(R.id.tilRegisterConfirmPassword);

        etRegisterEmail = findViewById(R.id.etRegisterEmail);
        etRegisterPassword = findViewById(R.id.etRegisterPassword);
        etRegisterConfirmPassword = findViewById(R.id.etRegisterConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
        progressBarRegister = findViewById(R.id.progressBarRegister);

        btnRegister.setOnClickListener(v -> attemptRegister());

        tvGoToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void attemptRegister() {
        String email = etRegisterEmail.getText() != null ? etRegisterEmail.getText().toString().trim() : "";
        String password = etRegisterPassword.getText() != null ? etRegisterPassword.getText().toString().trim() : "";
        String confirmPassword = etRegisterConfirmPassword.getText() != null ? etRegisterConfirmPassword.getText().toString().trim() : "";

        tilRegisterEmail.setError(null);
        tilRegisterPassword.setError(null);
        tilRegisterConfirmPassword.setError(null);

        if (TextUtils.isEmpty(email)) {
            tilRegisterEmail.setError("El correo electrónico es obligatorio.");
            etRegisterEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilRegisterEmail.setError("Escribe un correo electrónico válido.");
            etRegisterEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            tilRegisterPassword.setError("La contraseña es obligatoria.");
            etRegisterPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            tilRegisterPassword.setError("La contraseña debe tener al menos 6 caracteres.");
            etRegisterPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            tilRegisterConfirmPassword.setError("Confirma tu contraseña.");
            etRegisterConfirmPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            tilRegisterConfirmPassword.setError("Las contraseñas no coinciden.");
            etRegisterConfirmPassword.requestFocus();
            return;
        }

        showLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        FcmTokenManager.saveCurrentToken();
                        Toast.makeText(RegisterActivity.this, "¡Registro exitoso! Bienvenido al sistema.", Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        String errorMessage = getRegisterErrorMessage(task.getException());
                        Toast.makeText(RegisterActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showLoading(boolean loading) {
        progressBarRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
        etRegisterEmail.setEnabled(!loading);
        etRegisterPassword.setEnabled(!loading);
        etRegisterConfirmPassword.setEnabled(!loading);
        tvGoToLogin.setEnabled(!loading);
    }

    private String getRegisterErrorMessage(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Este correo electrónico ya está registrado.";
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            return "La contraseña es muy débil. Debe tener al menos 6 caracteres.";
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "El formato del correo electrónico es inválido.";
        } else if (e instanceof FirebaseNetworkException) {
            return "Sin conexión a internet. Comprueba tu red e inténtalo de nuevo.";
        } else if (e != null && e.getMessage() != null) {
            return "Error en el registro: " + e.getMessage();
        }
        return "Error al registrar la cuenta. Inténtelo de nuevo.";
    }
}
