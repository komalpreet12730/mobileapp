package com.example.projectapp;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageUsersActivity extends AppCompatActivity implements UserAdapter.OnUserActionListener {

    private RecyclerView rvUsers;
    private ProgressBar progress;
    private UserAdapter adapter;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_users);

        rvUsers = findViewById(R.id.rvUsers);
        progress = findViewById(R.id.progressBar);

        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter(new ArrayList<>(), this);
        rvUsers.setAdapter(adapter);

        firestore = FirebaseFirestore.getInstance();

        loadUsers();
    }

    private void loadUsers() {
        progress.setVisibility(View.VISIBLE);
        firestore.collection("users")
                .orderBy("createdAt")
                .get()
                .addOnSuccessListener(qsnap -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (var doc : qsnap.getDocuments()) {
                        Map<String, Object> data = new HashMap<>();
                        if (doc.getData() != null) data.putAll(doc.getData());
                        data.put("_id", doc.getId());
                        list.add(data);
                    }
                    adapter.updateList(list);
                    progress.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(ManageUsersActivity.this, "Failed to load users: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    @Override
    public void onEditUser(String docId, Map<String, Object> currentData) {
        // Show edit dialog implemented below
        showEditDialog(docId, currentData);
    }

    @Override
    public void onDeleteUser(String docId, Map<String, Object> currentData) {
        new AlertDialog.Builder(this)
                .setTitle("Delete user")
                .setMessage("Delete user profile from Firestore? This will NOT remove the Firebase Authentication account.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    progress.setVisibility(View.VISIBLE);
                    firestore.collection("users").document(docId)
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(ManageUsersActivity.this, "User profile deleted", Toast.LENGTH_SHORT).show();
                                loadUsers();
                            })
                            .addOnFailureListener(e -> Toast.makeText(ManageUsersActivity.this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_LONG).show())
                            .addOnCompleteListener(task -> progress.setVisibility(View.GONE));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditDialog(String docId, Map<String, Object> currentData) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_user, null);

        com.google.android.material.textfield.TextInputEditText etName = dialogView.findViewById(R.id.etEditName);
        android.widget.Spinner spinnerRole = dialogView.findViewById(R.id.spinnerEditRole);

        etName.setText(currentData.getOrDefault("name", "").toString());

        android.widget.ArrayAdapter<CharSequence> adapterSpinner = android.widget.ArrayAdapter.createFromResource(
                this, R.array.roles_array, android.R.layout.simple_spinner_item);
        adapterSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRole.setAdapter(adapterSpinner);

        String currentRole = currentData.getOrDefault("role", "customer").toString();
        for (int i = 0; i < spinnerRole.getCount(); i++) {
            if (spinnerRole.getItemAtPosition(i).toString().equalsIgnoreCase(currentRole)) {
                spinnerRole.setSelection(i);
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Edit user")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = etName.getText() == null ? "" : etName.getText().toString().trim();
                    String newRole = spinnerRole.getSelectedItem() == null ? "customer" : spinnerRole.getSelectedItem().toString().toLowerCase();

                    if (newName.isEmpty()) {
                        Toast.makeText(ManageUsersActivity.this, "Name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    progress.setVisibility(View.VISIBLE);
                    firestore.collection("users").document(docId)
                            .update("name", newName, "role", newRole)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(ManageUsersActivity.this, "User updated", Toast.LENGTH_SHORT).show();
                                loadUsers();
                            })
                            .addOnFailureListener(e -> Toast.makeText(ManageUsersActivity.this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show())
                            .addOnCompleteListener(task -> progress.setVisibility(View.GONE));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
