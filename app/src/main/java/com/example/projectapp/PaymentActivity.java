package com.example.projectapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaymentActivity extends AppCompatActivity {

    private TextView tvSummary;
    private EditText etCardNumber, etExpiry, etCvv;
    private Button btnPay;
    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    private String customerName;
    private ArrayList<String> itemNames;
    private ArrayList<Integer> itemQty;
    private ArrayList<Double> itemPrices;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        tvSummary = findViewById(R.id.tvPaymentSummary);
        etCardNumber = findViewById(R.id.etCardNumber);
        etExpiry = findViewById(R.id.etCardExpiry);
        etCvv = findViewById(R.id.etCardCvv);
        btnPay = findViewById(R.id.btnPayNow);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Read extras
        customerName = getIntent().getStringExtra("customerName");
        itemNames = getIntent().getStringArrayListExtra("itemNames");
        itemQty = getIntent().getIntegerArrayListExtra("itemQty");

        // SAFE extraction of itemPrices (works whether it's an ArrayList<Double> or double[])
        itemPrices = new ArrayList<>();
        Object pricesObj = getIntent().getSerializableExtra("itemPrices");
        if (pricesObj instanceof ArrayList<?>) {
            // iterate and convert numbers to double safely
            ArrayList<?> tmp = (ArrayList<?>) pricesObj;
            for (Object o : tmp) {
                if (o instanceof Number) {
                    itemPrices.add(((Number) o).doubleValue());
                } else {
                    // fallback for unexpected types
                    try {
                        itemPrices.add(Double.parseDouble(String.valueOf(o)));
                    } catch (Exception ex) {
                        itemPrices.add(0.0);
                    }
                }
            }
        } else {
            // maybe it was sent as double[]
            double[] arr = getIntent().getDoubleArrayExtra("itemPrices");
            if (arr != null) {
                for (double d : arr) itemPrices.add(d);
            }
        }

        // If still empty, set null so later code can handle it like before
        if (itemPrices.isEmpty()) itemPrices = null;

        buildAndShowSummary();

        btnPay.setOnClickListener(v -> {
            String card = etCardNumber.getText() == null ? "" : etCardNumber.getText().toString().trim();
            if (card.length() < 12) {
                Toast.makeText(PaymentActivity.this, "Enter valid card number (simulate)", Toast.LENGTH_SHORT).show();
                return;
            }
            btnPay.setEnabled(false);
            simulatePaymentAndSave();
        });
    }

    private void buildAndShowSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("Name: ").append(customerName == null ? "Customer" : customerName).append("\n\n");

        if (itemNames == null || itemNames.isEmpty()) {
            sb.append("Items: 0\nTotal: $0.00\n");
            tvSummary.setText(sb.toString());
            return;
        }

        int n = Math.min(itemNames.size(),
                Math.min(itemQty == null ? 0 : itemQty.size(), itemPrices == null ? 0 : itemPrices.size()));

        int totalItems = 0;
        double totalPrice = 0.0;

        for (int i = 0; i < n; i++) {
            String name = itemNames.get(i);
            int qty = (itemQty != null && i < itemQty.size() && itemQty.get(i) != null) ? itemQty.get(i) : 1;
            double price = (itemPrices != null && i < itemPrices.size() && itemPrices.get(i) != null) ? itemPrices.get(i) : 0.0;

            totalItems += qty;
            totalPrice += qty * price;

            sb.append(name)
                    .append(" x").append(qty)
                    .append("  $").append(String.format("%.2f", price))
                    .append("\n");
        }

        String totals = "Items: " + totalItems + "\nTotal: $ " + String.format("%.2f", totalPrice) + "\n\n";
        sb.insert(0, totals);
        tvSummary.setText(sb.toString());
    }

    private void simulatePaymentAndSave() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "You must be logged in to place order", Toast.LENGTH_SHORT).show();
            btnPay.setEnabled(true);
            return;
        }
        String uid = auth.getCurrentUser().getUid();

        int totalItems = 0;
        double totalPrice = 0.0;
        List<Map<String, Object>> itemsForFirestore = new ArrayList<>();

        if (itemNames != null && !itemNames.isEmpty()) {
            int n = Math.min(itemNames.size(),
                    Math.min(itemQty == null ? 0 : itemQty.size(), itemPrices == null ? 0 : itemPrices.size()));
            for (int i = 0; i < n; i++) {
                String name = itemNames.get(i);
                int qty = (itemQty != null && i < itemQty.size() && itemQty.get(i) != null) ? itemQty.get(i) : 1;
                double price = (itemPrices != null && i < itemPrices.size() && itemPrices.get(i) != null) ? itemPrices.get(i) : 0.0;

                totalItems += qty;
                totalPrice += qty * price;

                Map<String, Object> m = new HashMap<>();
                m.put("name", name);
                m.put("qty", qty);
                m.put("price", price);
                itemsForFirestore.add(m);
            }
        }

        Map<String, Object> order = new HashMap<>();
        order.put("customerId", uid);                    // REQUIRED by rules
        order.put("customerName", customerName == null ? "" : customerName);
        order.put("items", itemsForFirestore);
        order.put("totalItems", totalItems);
        order.put("totalPrice", totalPrice);
        order.put("status", "paid");
        order.put("paymentMethod", "card-simulated");
        order.put("createdAt", System.currentTimeMillis());

        firestore.collection("orders").add(order)
                .addOnSuccessListener(ref -> {
                    // clear cart if exists
                    try { CartManager.getInstance().clearCart(); } catch (Exception ignored) {}
                    Toast.makeText(PaymentActivity.this, "Payment successful — order placed!", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnPay.setEnabled(true);
                    Toast.makeText(PaymentActivity.this, "Order save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
