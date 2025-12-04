package com.example.projectapp;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminOrdersActivity extends AppCompatActivity {

    private RecyclerView rvOrders;
    private OrderAdapter adapter;
    private final List<Order> orders = new ArrayList<>();
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_orders);

        rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));

        // adapter with click listener for status change
        adapter = new OrderAdapter(orders, order -> showStatusDialog(order));
        rvOrders.setAdapter(adapter);

        listenOrdersRealtime();
    }

    private void listenOrdersRealtime() {
        // Listen to ALL orders, newest first
        firestore.collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((@Nullable QuerySnapshot snapshots, @Nullable FirebaseFirestoreException e) -> {
                    if (e != null) {
                        Toast.makeText(AdminOrdersActivity.this, "Listen failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (snapshots == null) return;

                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        switch (dc.getType()) {
                            case ADDED: {
                                Order oAdded = dc.getDocument().toObject(Order.class);
                                if (oAdded != null) {
                                    oAdded.setOrderId(dc.getDocument().getId());
                                    orders.add(0, oAdded);
                                    adapter.notifyItemInserted(0);
                                }
                                break;
                            }
                            case MODIFIED: {
                                Order oMod = dc.getDocument().toObject(Order.class);
                                if (oMod != null) {
                                    oMod.setOrderId(dc.getDocument().getId());
                                    for (int i = 0; i < orders.size(); i++) {
                                        if (orders.get(i).getOrderId() != null &&
                                                orders.get(i).getOrderId().equals(oMod.getOrderId())) {
                                            orders.set(i, oMod);
                                            adapter.notifyItemChanged(i);
                                            break;
                                        }
                                    }
                                }
                                break;
                            }
                            case REMOVED: {
                                Order oRem = dc.getDocument().toObject(Order.class);
                                if (oRem != null) {
                                    oRem.setOrderId(dc.getDocument().getId());
                                    for (int i = 0; i < orders.size(); i++) {
                                        if (orders.get(i).getOrderId() != null &&
                                                orders.get(i).getOrderId().equals(oRem.getOrderId())) {
                                            orders.remove(i);
                                            adapter.notifyItemRemoved(i);
                                            break;
                                        }
                                    }
                                }
                                break;
                            }
                        }
                    }
                });
    }

    private void showStatusDialog(Order order) {
        if (order == null || order.getOrderId() == null) return;

        String[] options = {"Mark Preparing", "Mark Completed", "Cancel"};
        new AlertDialog.Builder(this)
                .setTitle("Change order status")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            updateOrderStatus(order.getOrderId(), "preparing");
                            break;
                        case 1:
                            updateOrderStatus(order.getOrderId(), "completed");
                            break;
                        default:
                            dialog.dismiss();
                            break;
                    }
                })
                .show();
    }

    private void updateOrderStatus(String orderId, String newStatus) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("updatedAt", System.currentTimeMillis());

        firestore.collection("orders").document(orderId)
                .update(updates)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Status updated: " + newStatus, Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
