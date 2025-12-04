package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.projectapp.models.CartItem;

import java.util.ArrayList;

public class CheckoutActivity extends AppCompatActivity {

    private TextView tvSummary;
    private EditText etCustomerName;
    private Button btnProceedToPay;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_checkout);

        tvSummary = findViewById(R.id.tvOrderSummary);
        etCustomerName = findViewById(R.id.etCheckoutName);
        btnProceedToPay = findViewById(R.id.btnPlaceOrder); // reuse button id

        refreshSummary();

        btnProceedToPay.setOnClickListener(v -> {
            String customerName = etCustomerName.getText() == null ? "" : etCustomerName.getText().toString().trim();
            if (customerName.isEmpty()) {
                Toast.makeText(this, "Enter your name", Toast.LENGTH_SHORT).show();
                return;
            }

            // prepare simple data to pass to PaymentActivity
            int totalItems = CartManager.getInstance().totalItems();
            double totalPrice = CartManager.getInstance().totalPrice();

            ArrayList<String> itemNames = new ArrayList<>();
            ArrayList<Integer> itemQty = new ArrayList<>();
            ArrayList<Double> itemPrice = new ArrayList<>();
            for (CartItem ci : CartManager.getInstance().getItems()) {
                itemNames.add(ci.getMenuItem().getName());
                itemQty.add(ci.getQuantity());
                itemPrice.add(ci.getMenuItem().getPrice());
            }

            Intent intent = new Intent(CheckoutActivity.this, PaymentActivity.class);
            intent.putExtra("customerName", customerName);
            intent.putExtra("totalItems", totalItems);
            intent.putExtra("totalPrice", totalPrice);
            intent.putStringArrayListExtra("itemNames", itemNames);
            intent.putIntegerArrayListExtra("itemQty", itemQty);
            // for doubles, pass as double[]:
            double[] prices = new double[itemPrice.size()];
            for (int i = 0; i < itemPrice.size(); i++) prices[i] = itemPrice.get(i);
            intent.putExtra("itemPrices", prices);

            startActivity(intent);
        });
    }

    private void refreshSummary() {
        int totalItems = CartManager.getInstance().totalItems();
        double totalPrice = CartManager.getInstance().totalPrice();
        tvSummary.setText("Items: " + totalItems + "\nTotal: $ " + String.format("%.2f", totalPrice));
        // prefill name if possible
        if (com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid)
                    .get().addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("name");
                            if (name != null) etCustomerName.setText(name);
                        }
                    });
        }
    }
}
