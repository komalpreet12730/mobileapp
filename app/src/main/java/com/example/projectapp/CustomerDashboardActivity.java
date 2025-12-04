package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.Button;

import com.example.projectapp.data.UserEntity;
import com.example.projectapp.data.UserRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

public class CustomerDashboardActivity extends AppCompatActivity {

    private Button btnViewMenu, btnLogout, btnGiveFeedback;
    private FirebaseFirestore firestore;
    private String currentUserId;
    private String lastStatus = "";

    // Room repository
    private UserRepository userRepo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_dashboard);

        btnViewMenu = findViewById(R.id.btnViewMenu);
        btnLogout = findViewById(R.id.btnLogoutCustomer);
        btnGiveFeedback = findViewById(R.id.btnGiveFeedback);

        firestore = FirebaseFirestore.getInstance();
        userRepo = new UserRepository(this);

        // If Firebase user exists, use its UID; otherwise, use Room fallback
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            startRealtimeListener(); // attach listener only when Firebase available
        } else {
            // offline: try Room
            userRepo.getLoggedInUser(user -> {
                if (user != null) {
                    currentUserId = user.staffId;
                    // cannot attach Firestore listener (no internet), but user can still use menu
                } else {
                    // no user at all → still allow view menu but certain features may require login
                    currentUserId = null;
                }
            });
        }

        btnViewMenu.setOnClickListener(v ->
                startActivity(new Intent(this, CategoryActivity.class))
        );

        btnLogout.setOnClickListener(v -> performLogout());

        // New: open CustomerFeedbackActivity
        btnGiveFeedback.setOnClickListener(v -> startActivity(new Intent(this, CustomerFeedbackActivity.class)));

        // Note: if Firebase present, listener started above. If not, it's skipped.
    }

    private void startRealtimeListener() {
        // Only attach if we have a Firebase user and a valid currentUserId
        if (FirebaseAuth.getInstance().getCurrentUser() != null && currentUserId != null) {
            // placeholder helper, optional
            firestore.collection("orders")
                    .whereEqualTo("customerId", currentUserId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(1)
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null || snapshot == null || snapshot.isEmpty()) return;

                        var doc = snapshot.getDocuments().get(0);
                        String status = doc.getString("status");
                        if (status == null) return;

                        if (status.equals(lastStatus)) return;
                        lastStatus = status;

                        if (status.equalsIgnoreCase("preparing")) {
                            showAlert("Order Preparing", "Your order is now being prepared.");
                        } else if (status.equalsIgnoreCase("completed") || status.equalsIgnoreCase("ready")) {
                            showAlert("Order Ready", "Your order is ready for pickup!");
                        }
                    });
        } else {
            // Firestore realtime not available (likely offline) — do nothing; activity remains usable offline.
        }
    }

    private void showAlert(String title, String message) {
        runOnUiThread(() -> {
            new AlertDialog.Builder(CustomerDashboardActivity.this)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("View Orders", (d, w) -> startActivity(new Intent(CustomerDashboardActivity.this, OrdersActivity.class)))
                    .setNegativeButton("Dismiss", null)
                    .show();
        });
    }

    private void performLogout() {
        UserRepository repo = new UserRepository(this);
        repo.logout(() -> runOnUiThread(() -> {
            FirebaseAuth.getInstance().signOut();
            Intent i = new Intent(CustomerDashboardActivity.this, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
        }));
    }
}
