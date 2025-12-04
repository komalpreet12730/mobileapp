package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.projectapp.data.UserEntity;
import com.example.projectapp.data.UserRepository;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvRegisterLink;
    private ProgressBar progressBar;

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    // Room repository (kept for saving logged-in user after online login)
    private UserRepository userRepo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Bind UI
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegisterLink = findViewById(R.id.tvRegisterLink);
        progressBar = findViewById(R.id.progressBar);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        // Initialize Room repository
        userRepo = new UserRepository(this);

        // Login Button Click
        btnLogin.setOnClickListener(v -> attemptLogin());

        // Register link
        tvRegisterLink.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class))
        );
    }

    private void attemptLogin() {
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter valid email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(android.view.View.VISIBLE);
        btnLogin.setEnabled(false);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        progressBar.setVisibility(android.view.View.GONE);
                        btnLogin.setEnabled(true);
                        Toast.makeText(LoginActivity.this,
                                task.getException() != null ?
                                        task.getException().getMessage() : "Login failed",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Login success → fetch Firestore user role
                    String uid = auth.getCurrentUser().getUid();
                    fetchRoleAndRoute(uid);
                });
    }

    private void fetchRoleAndRoute(String uid) {
        firestore.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    progressBar.setVisibility(android.view.View.GONE);
                    btnLogin.setEnabled(true);

                    if (!doc.exists()) {
                        // If no profile doc, still save basic user info and route as customer
                        saveUserToRoomAndRoute(uid, "customer", null);
                        return;
                    }

                    String role = doc.getString("role");
                    if (role == null) role = "customer";

                    // Try to get a display name if available
                    String name = doc.getString("name");

                    // Save to Room (local offline-login) and then route
                    saveUserToRoomAndRoute(uid, role, name);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(android.view.View.GONE);
                    btnLogin.setEnabled(true);
                    Toast.makeText(LoginActivity.this,
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();

                    // fallback: still route as customer (but save minimal local user)
                    saveUserToRoomAndRoute(uid, "customer", null);
                });
    }

    /**
     * Token-aware save: fetches Firebase ID token (if available), saves UserEntity to Room,
     * then routes the user to the correct dashboard.
     */
    private void saveUserToRoomAndRoute(String uid, String role, String displayName) {
        // Build UserEntity (basic fields)
        UserEntity user = new UserEntity();
        user.staffId = uid; // firebase uid
        user.name = (displayName != null && !displayName.isEmpty())
                ? displayName
                : (auth.getCurrentUser() != null ? auth.getCurrentUser().getEmail() : "User");
        user.email = auth.getCurrentUser() != null ? auth.getCurrentUser().getEmail() : "";
        user.role = role;
        user.lastLoginTs = System.currentTimeMillis();
        user.isLoggedIn = true;

        // Try to fetch fresh Firebase ID token (recommended)
        if (auth.getCurrentUser() != null) {
            auth.getCurrentUser().getIdToken(true)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null) {
                            String idToken = task.getResult().getToken();
                            user.authToken = idToken != null ? idToken : "";
                        } else {
                            user.authToken = "";
                        }
                        // save to Room and route
                        userRepo.saveLoggedInUser(user);
                        routeUser(role);
                    });
        } else {
            // no firebase user available (unlikely here) — save without token
            user.authToken = "";
            userRepo.saveLoggedInUser(user);
            routeUser(role);
        }
    }

    private void routeUser(String role) {
        Intent i;

        switch (role.toLowerCase()) {
            case "admin":
                i = new Intent(this, AdminDashboardActivity.class);
                break;
            case "staff":
                i = new Intent(this, StaffDashboardActivity.class);
                break;
            default:
                i = new Intent(this, CustomerDashboardActivity.class);
                break;
        }

        // Prevent going back to login
        i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }
}
