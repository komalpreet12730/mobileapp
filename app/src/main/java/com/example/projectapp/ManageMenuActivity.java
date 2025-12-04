package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectapp.models.MenuItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ManageMenuActivity extends AppCompatActivity {

    private RecyclerView rvMenu;
    private Button btnAddProduct;
    private MenuItemAdminAdapter adapter;
    private FirebaseFirestore firestore;

    private boolean isAdminOrStaff = false;
    private String uid;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_menu);

        rvMenu = findViewById(R.id.rvManageMenu);
        btnAddProduct = findViewById(R.id.btnAddProduct);

        rvMenu.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MenuItemAdminAdapter(new ArrayList<>());
        rvMenu.setAdapter(adapter);

        firestore = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        } else {
            uid = null;
        }

        // Initially hide add button until role is checked
        btnAddProduct.setVisibility(View.GONE);

        checkRoleAndLoad();

        btnAddProduct.setOnClickListener(v ->
                startActivity(new Intent(ManageMenuActivity.this, AddProductActivity.class))
        );
    }

    private void checkRoleAndLoad() {
        if (uid == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_LONG).show();
            adapter.setPermission(false);
            return;
        }

        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String role = doc.getString("role");
                        // Case-insensitive comparison to match stored roles ("Admin", "Staff", etc.)
                        isAdminOrStaff = "admin".equalsIgnoreCase(role) || "staff".equalsIgnoreCase(role);
                    } else {
                        isAdminOrStaff = false;
                    }

                    if (!isAdminOrStaff) {
                        Toast.makeText(this, "You do not have access to edit menu items.", Toast.LENGTH_LONG).show();
                        btnAddProduct.setVisibility(View.GONE);
                    } else {
                        btnAddProduct.setVisibility(View.VISIBLE);
                    }

                    loadMenuItems();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to check role: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void loadMenuItems() {
        firestore.collection("menu_items")
                .get()
                .addOnSuccessListener(qsnap -> {
                    List<MenuItem> list = new ArrayList<>();
                    for (var d : qsnap.getDocuments()) {
                        MenuItem m = d.toObject(MenuItem.class);
                        if (m != null) {
                            m.setId(d.getId()); // ensure doc id is stored
                            list.add(m);
                        }
                    }
                    adapter.setPermission(isAdminOrStaff);
                    adapter.update(list);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load menu: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh list when returning from Add/Edit activities
        loadMenuItems();
    }
}
