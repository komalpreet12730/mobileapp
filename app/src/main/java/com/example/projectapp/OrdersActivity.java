package com.example.projectapp;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OrdersActivity extends AppCompatActivity {

    private static final String TAG = "OrdersActivity";

    private RecyclerView rvOrders;
    private OrderAdapter adapter;
    private List<Order> orders = new ArrayList<>();
    private FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    // status card views
    private View statusCard;
    private TextView tvStatusTitle;
    private TextView tvStatusBody;
    private Button btnViewOrder;
    private Button btnDismissStatus;

    private String currentUserId;
    private String currentRole = null; // admin/staff/customer

    private ListenerRegistration allOrdersListener;
    private ListenerRegistration customerIdListener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_orders);

        currentUserId = FirebaseAuth.getInstance().getCurrentUser() == null ? null :
                FirebaseAuth.getInstance().getCurrentUser().getUid();

        statusCard = findViewById(R.id.statusCard);
        tvStatusTitle = findViewById(R.id.tvStatusTitle);
        tvStatusBody = findViewById(R.id.tvStatusBody);
        btnViewOrder = findViewById(R.id.btnViewOrder);
        btnDismissStatus = findViewById(R.id.btnDismissStatus);

        rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderAdapter(); // read-only presentation
        rvOrders.setAdapter(adapter);

        btnDismissStatus.setOnClickListener(v -> statusCard.setVisibility(View.GONE));

        btnViewOrder.setOnClickListener(v -> {
            if (!orders.isEmpty()) {
                for (int i = 0; i < orders.size(); i++) {
                    Order o = orders.get(i);
                    if (o.getCustomerId() != null && o.getCustomerId().equals(currentUserId)) {
                        rvOrders.scrollToPosition(i);
                        return;
                    }
                }
                Toast.makeText(OrdersActivity.this, "Could not find your order in the list", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(OrdersActivity.this, "No orders to view", Toast.LENGTH_SHORT).show();
            }
        });

        fetchRoleAndStartListening();
    }

    private void fetchRoleAndStartListening() {
        if (currentUserId == null) {
            currentRole = "customer";
            startListenersForRole();
            return;
        }

        firestore.collection("users").document(currentUserId).get()
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        String role = doc.getString("role");
                        currentRole = role == null ? "customer" : role.toLowerCase();
                        Log.d(TAG, "Fetched role for uid=" + currentUserId + " role=" + currentRole);
                    } else {
                        currentRole = "customer";
                        Log.d(TAG, "No users/" + currentUserId + " doc; defaulting role=customer");
                    }
                    startListenersForRole();
                })
                .addOnFailureListener(e -> {
                    currentRole = "customer";
                    Log.e(TAG, "Failed to read users/" + currentUserId + " -> " + e.getMessage(), e);
                    startListenersForRole();
                });
    }

    private void startListenersForRole() {
        removeAllListeners();

        if ("admin".equals(currentRole) || "staff".equals(currentRole)) {
            Query q = firestore.collection("orders").orderBy("createdAt", Query.Direction.DESCENDING);
            allOrdersListener = q.addSnapshotListener((snapshots, e) -> {
                if (e != null) {
                    Log.e(TAG, "allOrdersListener failed: " + e.getMessage(), e);
                    Toast.makeText(this, "Listen failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    return;
                }
                if (snapshots == null) return;

                orders.clear();
                for (DocumentSnapshot doc : snapshots.getDocuments()) {
                    Order o = doc.toObject(Order.class);
                    if (o != null) {
                        o.setOrderId(doc.getId());
                        orders.add(o);
                    }
                }
                adapter.updateList(orders);
                statusCard.setVisibility(View.GONE);
            });
        } else {
            // Customer: only query by customerId
            if (currentUserId == null) {
                // nothing to listen (avoid permission issue)
                adapter.updateList(new ArrayList<>());
                statusCard.setVisibility(View.GONE);
                return;
            }
            Query qCust = firestore.collection("orders")
                    .whereEqualTo("customerId", currentUserId)
                    .orderBy("createdAt", Query.Direction.DESCENDING);

            customerIdListener = qCust.addSnapshotListener((snapshots, e) -> {
                if (e != null) {
                    Log.e(TAG, "customerIdListener failed: " + e.getMessage(), e);
                    Toast.makeText(this, "Listen failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    return;
                }
                if (snapshots == null) return;

                orders.clear();
                for (DocumentSnapshot doc : snapshots.getDocuments()) {
                    Order o = doc.toObject(Order.class);
                    if (o != null) {
                        o.setOrderId(doc.getId());
                        orders.add(o);
                    }
                }
                adapter.updateList(orders);

                // update status card (latest order)
                if (orders.isEmpty()) {
                    statusCard.setVisibility(View.GONE);
                    return;
                }
                Order latestUserOrder = orders.get(0); // already ordered desc
                String status = latestUserOrder.getStatus() == null ? "placed" : latestUserOrder.getStatus();
                switch (status.toLowerCase()) {
                    case "preparing":
                        tvStatusTitle.setText("We're preparing your order");
                        tvStatusBody.setText("Your order is now being prepared. We'll notify you when it's ready.");
                        statusCard.setVisibility(View.VISIBLE);
                        break;
                    case "completed":
                    case "ready":
                        tvStatusTitle.setText("Your order is ready");
                        tvStatusBody.setText("Your order is ready for pickup — enjoy!");
                        statusCard.setVisibility(View.VISIBLE);
                        break;
                    default:
                        statusCard.setVisibility(View.GONE);
                        break;
                }
            });
        }
    }

    private void removeAllListeners() {
        try { if (allOrdersListener != null) { allOrdersListener.remove(); allOrdersListener = null; } } catch (Exception ignored) {}
        try { if (customerIdListener != null) { customerIdListener.remove(); customerIdListener = null; } } catch (Exception ignored) {}
        mergedOrdersCleanup(); // clear temporary structures (if any)
    }

    private void mergedOrdersCleanup() {
        // nothing to keep here for the simplified customerId-only approach
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        removeAllListeners();
    }
}
