package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectapp.data.UserRepository;
import com.example.projectapp.models.MenuItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity {

    private Button btnManageUsers, btnLogout, btnAddProduct;
    private TextView tvWelcome;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    private RecyclerView rvAdminProducts;
    private MenuManageAdapter productAdapter;

    private static final String TAG = "AdminDashboard";

    // Room repository
    private UserRepository userRepo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        tvWelcome = findViewById(R.id.tvWelcomeAdmin);
        btnManageUsers = findViewById(R.id.btnManageUsers);
        btnAddProduct = findViewById(R.id.btnAddProduct);
        btnLogout = findViewById(R.id.btnLogout);
        rvAdminProducts = findViewById(R.id.rvAdminProducts);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        // initialize repo
        userRepo = new UserRepository(this);

        loadAdminName();

        btnManageUsers.setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, ManageUsersActivity.class))
        );

        btnAddProduct.setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, AddProductActivity.class))
        );

        // Logout now clears Room and Firebase
        btnLogout.setOnClickListener(v -> performLogout());

        // setup product list
        productAdapter = new MenuManageAdapter();
        rvAdminProducts.setLayoutManager(new LinearLayoutManager(this));
        rvAdminProducts.setAdapter(productAdapter);

        loadProducts();
    }

    private void loadProducts() {
        firestore.collection("menu_items")
                .orderBy("createdAt")
                .get()
                .addOnSuccessListener((QuerySnapshot qs) -> {
                    List<MenuItem> list = new ArrayList<>();
                    for (var d : qs.getDocuments()) {
                        MenuItem m = d.toObject(MenuItem.class);
                        if (m != null) {
                            m.setId(d.getId());
                            list.add(m);
                        }
                    }
                    productAdapter.update(list);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load menu_items: " + e.getMessage(), e);
                });
    }

    private void loadAdminName() {
        // Try Firebase first (original behavior)
        if (auth.getCurrentUser() != null) {
            String uid = auth.getCurrentUser().getUid();
            firestore.collection("users").document(uid).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("name");
                            String email = doc.getString("email");
                            if (name != null && !name.isEmpty()) {
                                tvWelcome.setText("Welcome, " + name);
                            } else if (email != null) {
                                tvWelcome.setText("Welcome, " + email);
                            } else {
                                tvWelcome.setText("Welcome, Admin");
                            }
                        } else {
                            tvWelcome.setText("Welcome, Admin");
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "Failed to load admin name", e);
                        // Firestore failed — try Room fallback
                        loadAdminNameFromRoomFallback();
                    });
        } else {
            // No Firebase user (offline) → use Room
            loadAdminNameFromRoomFallback();
        }
    }

    private void loadAdminNameFromRoomFallback() {
        userRepo.getLoggedInUser(user -> runOnUiThread(() -> {
            if (user != null) {
                String name = user.name != null && !user.name.isEmpty() ? user.name : user.email;
                if (name != null && !name.isEmpty()) {
                    tvWelcome.setText("Welcome, " + name);
                } else {
                    tvWelcome.setText("Welcome, Admin");
                }
            } else {
                tvWelcome.setText("Welcome, Admin");
            }
        }));
    }

    private void performLogout() {
        // Clear Room logged-in flag then sign out Firebase
        userRepo.logout(() -> runOnUiThread(() -> {
            FirebaseAuth.getInstance().signOut();
            Intent i = new Intent(AdminDashboardActivity.this, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
        }));
    }
}
