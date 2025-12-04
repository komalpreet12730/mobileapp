package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.projectapp.data.UserRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class StaffDashboardActivity extends AppCompatActivity {

    private static final String TAG = "StaffDashboardActivity";

    private Button btnManageMenu;
    private Button btnLogout;
    private Button btnStaffProfile;
    private Button btnCustomerFeedback;
    private ImageView ivStaffAvatar;

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private ListenerRegistration userListener;

    private UserRepository userRepo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Defensive inflate
        try {
            setContentView(R.layout.activity_staff_dashboard);
        } catch (Exception e) {
            Log.e(TAG, "setContentView failed", e);
            Toast.makeText(this, "Layout load failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Defensive find - layout may vary
        ivStaffAvatar = safeFindImageView(R.id.ivStaffAvatar);
        btnManageMenu = safeFindButton(R.id.btnManageMenu);
        btnLogout = safeFindButton(R.id.btnLogoutStaff);
        btnStaffProfile = safeFindButton(R.id.btnStaffProfile);
        btnCustomerFeedback = safeFindButton(R.id.btnCustomerFeedback);
        // NOTE: btnViewTasks removed intentionally

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        userRepo = new UserRepository(this);

        // Wire listeners only if the view exists (avoids NPEs)
        if (btnManageMenu != null) {
            btnManageMenu.setOnClickListener(v -> safeStartActivity(ManageMenuActivity.class));
        }
        if (btnStaffProfile != null) {
            btnStaffProfile.setOnClickListener(v -> safeStartActivity(StaffProfileActivity.class));
        }
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> performLogout());
        }
        if (btnCustomerFeedback != null) {
            btnCustomerFeedback.setOnClickListener(v -> safeStartActivity(StaffFeedbackListActivity.class));
        }

        attachProfileListenerOrFallback();

        // Optional: unread feedback badge update (only if button exists)
        if (btnCustomerFeedback != null) {
            firestore.collection("feedback")
                    .whereEqualTo("status", "new")
                    .addSnapshotListener((snap, e) -> {
                        if (e != null || snap == null) {
                            Log.w(TAG, "feedback listener error", e);
                            return;
                        }
                        int unread = snap.getDocuments().size();
                        runOnUiThread(() -> {
                            if (btnCustomerFeedback != null) {
                                if (unread > 0) btnCustomerFeedback.setText("Customer Feedback (" + unread + ")");
                                else btnCustomerFeedback.setText("Customer Feedback");
                            }
                        });
                    });
        }
    }

    // helper: find Button but return null if missing and log
    private Button safeFindButton(int id) {
        try {
            View v = findViewById(id);
            if (v == null) {
                Log.w(TAG, "View with id " + id + " not found in layout");
                return null;
            }
            return (v instanceof Button) ? (Button) v : null;
        } catch (Exception e) {
            Log.w(TAG, "safeFindButton failed for id=" + id, e);
            return null;
        }
    }

    private ImageView safeFindImageView(int id) {
        try {
            View v = findViewById(id);
            if (v == null) {
                Log.w(TAG, "View with id " + id + " not found in layout");
                return null;
            }
            return (v instanceof ImageView) ? (ImageView) v : null;
        } catch (Exception e) {
            Log.w(TAG, "safeFindImageView failed for id=" + id, e);
            return null;
        }
    }

    private void safeStartActivity(Class<?> cls) {
        try {
            startActivity(new Intent(this, cls));
        } catch (Exception e) {
            Log.e(TAG, "Failed to start activity " + cls.getSimpleName(), e);
            Toast.makeText(this, "Cannot open screen: " + cls.getSimpleName(), Toast.LENGTH_SHORT).show();
        }
    }

    private void attachProfileListenerOrFallback() {
        if (auth.getCurrentUser() == null) {
            Log.d(TAG, "No firebase user - using Room fallback");
            if (ivStaffAvatar != null) ivStaffAvatar.setImageResource(R.mipmap.ic_launcher_round);
            userRepo.getLoggedInUser(user -> runOnUiThread(() -> {
                // future: display staff name if needed
            }));
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        userListener = firestore.collection("users").document(uid)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Log.w(TAG, "Firestore listen failed", e);
                        if (ivStaffAvatar != null) ivStaffAvatar.setImageResource(R.mipmap.ic_launcher_round);
                        return;
                    }

                    if (snapshot == null || !snapshot.exists()) {
                        if (ivStaffAvatar != null) ivStaffAvatar.setImageResource(R.mipmap.ic_launcher_round);
                        return;
                    }

                    String profileUrl = snapshot.getString("profileImage");
                    if (profileUrl != null && !profileUrl.isEmpty()) {
                        if (ivStaffAvatar != null) {
                            Glide.with(StaffDashboardActivity.this)
                                    .load(profileUrl)
                                    .circleCrop()
                                    .placeholder(R.mipmap.ic_launcher_round)
                                    .error(R.mipmap.ic_launcher_round)
                                    .into(ivStaffAvatar);
                        }
                    } else {
                        if (ivStaffAvatar != null) ivStaffAvatar.setImageResource(R.mipmap.ic_launcher_round);
                    }
                });
    }

    private void performLogout() {
        userRepo.logout(() -> runOnUiThread(() -> {
            FirebaseAuth.getInstance().signOut();
            Intent i = new Intent(StaffDashboardActivity.this, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
        }));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (userListener != null) {
                userListener.remove();
                userListener = null;
            }
        } catch (Exception e) {
            Log.w(TAG, "Error removing userListener", e);
        }
    }
}
