package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword;
    private Spinner spinnerRole;
    private Button btnRegister;
    private ProgressBar progressBar;
    private TextView tvLoginLink;

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // view bindings (ensure these IDs exist in your layout)
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        spinnerRole = findViewById(R.id.spinnerRole);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);
        tvLoginLink = findViewById(R.id.tvLoginLink);

        // populate spinner from resources (roles_array)
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.roles_array,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRole.setAdapter(adapter);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        btnRegister.setOnClickListener(v -> registerUser());

        tvLoginLink.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void setUiBusy(boolean busy) {
        btnRegister.setEnabled(!busy);
        progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void registerUser() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim().toLowerCase();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString().trim();
        String role = spinnerRole.getSelectedItem() == null ? "customer" : spinnerRole.getSelectedItem().toString().toLowerCase();

        // validate fields
        if (name.isEmpty()) {
            etName.setError("Please enter your full name");
            etName.requestFocus();
            return;
        }
        if (email.isEmpty()) {
            etEmail.setError("Please enter your email");
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Please enter a valid email");
            etEmail.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }

        setUiBusy(true);

        // first check if email already registered
        auth.fetchSignInMethodsForEmail(email)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        setUiBusy(false);
                        Exception ex = task.getException();
                        Toast.makeText(RegisterActivity.this, "Error checking email: " + (ex != null ? ex.getMessage() : "unknown"), Toast.LENGTH_LONG).show();
                        return;
                    }

                    boolean exists = false;
                    if (task.getResult() != null && task.getResult().getSignInMethods() != null && !task.getResult().getSignInMethods().isEmpty()) {
                        exists = true;
                    }

                    if (exists) {
                        setUiBusy(false);
                        new AlertDialog.Builder(RegisterActivity.this)
                                .setTitle("Email already registered")
                                .setMessage("This email is already used by another account. What would you like to do?")
                                .setPositiveButton("Login", (dlg, which) -> {
                                    startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                                    finish();
                                })
                                .setNeutralButton("Reset password", (dlg, which) -> {
                                    FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                                            .addOnSuccessListener(aVoid ->
                                                    Toast.makeText(RegisterActivity.this, "Password reset email sent to " + email, Toast.LENGTH_LONG).show()
                                            )
                                            .addOnFailureListener(e -> Toast.makeText(RegisterActivity.this, "Failed to send reset: " + e.getMessage(), Toast.LENGTH_LONG).show());
                                })
                                .setNegativeButton("Use different email", null)
                                .show();
                        return;
                    }

                    // create user
                    auth.createUserWithEmailAndPassword(email, password)
                            .addOnCompleteListener(createTask -> {
                                if (createTask.isSuccessful()) {
                                    // get uid safely
                                    String uid = null;
                                    if (auth.getCurrentUser() != null) {
                                        uid = auth.getCurrentUser().getUid();
                                    }
                                    if (uid == null && createTask.getResult() != null && createTask.getResult().getUser() != null) {
                                        uid = createTask.getResult().getUser().getUid();
                                    }

                                    if (uid == null) {
                                        setUiBusy(false);
                                        Toast.makeText(RegisterActivity.this, "Registration succeeded but user id is missing. Please login.", Toast.LENGTH_LONG).show();
                                        auth.signOut();
                                        startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                                        finish();
                                        return;
                                    }

                                    Map<String, Object> userMap = new HashMap<>();
                                    userMap.put("uid", uid);
                                    userMap.put("email", email);
                                    userMap.put("name", name);
                                    userMap.put("role", role);
                                    userMap.put("createdAt", System.currentTimeMillis());

                                    firestore.collection("users").document(uid).set(userMap)
                                            .addOnSuccessListener(aVoid -> {
                                                // sign out so user logs in manually
                                                auth.signOut();
                                                setUiBusy(false);
                                                Toast.makeText(RegisterActivity.this, "Registered. Please login to continue.", Toast.LENGTH_LONG).show();
                                                startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                                                finish();
                                            })
                                            .addOnFailureListener(e -> {
                                                setUiBusy(false);
                                                Toast.makeText(RegisterActivity.this, "Failed to save user: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                            });
                                } else {
                                    setUiBusy(false);
                                    Exception e = createTask.getException();
                                    if (e instanceof com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                                        new AlertDialog.Builder(RegisterActivity.this)
                                                .setTitle("Email already registered")
                                                .setMessage("This email is already registered. Would you like to reset the password or login?")
                                                .setPositiveButton("Reset password", (d, w) -> {
                                                    FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                                                            .addOnSuccessListener(aVoid -> Toast.makeText(RegisterActivity.this, "Reset email sent", Toast.LENGTH_SHORT).show())
                                                            .addOnFailureListener(err -> Toast.makeText(RegisterActivity.this, "Failed: " + err.getMessage(), Toast.LENGTH_LONG).show());
                                                })
                                                .setNegativeButton("Login", (d, w) -> startActivity(new Intent(RegisterActivity.this, LoginActivity.class)))
                                                .show();
                                    } else {
                                        String msg = e == null ? "Registration failed" : e.getMessage();
                                        Toast.makeText(RegisterActivity.this, "Registration failed: " + msg, Toast.LENGTH_LONG).show();
                                    }
                                }
                            });
                });
    }
}
