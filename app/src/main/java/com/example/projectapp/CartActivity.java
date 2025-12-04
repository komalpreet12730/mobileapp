package com.example.projectapp;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectapp.models.CartItem;

public class CartActivity extends AppCompatActivity {

    private RecyclerView rvCart;
    private TextView tvTotalItems, tvTotalPrice;
    private Button btnCheckout, btnClear;
    private CartAdapter cartAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        rvCart = findViewById(R.id.rvCart);
        tvTotalItems = findViewById(R.id.tvTotalItems);
        tvTotalPrice = findViewById(R.id.tvTotalPrice);
        btnCheckout = findViewById(R.id.btnCheckout);
        btnClear = findViewById(R.id.btnClearCart);

        rvCart.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartAdapter(CartManager.getInstance().getItems(), this::refreshTotals);
        rvCart.setAdapter(cartAdapter);

        btnClear.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Clear cart")
                    .setMessage("Remove all items from the cart?")
                    .setPositiveButton("Yes", (d, w) -> {
                        CartManager.getInstance().clearCart();
                        cartAdapter.update(CartManager.getInstance().getItems());
                        refreshTotals();
                    })
                    .setNegativeButton("No", null)
                    .show();
        });

        btnCheckout.setOnClickListener(v -> {
            if (CartManager.getInstance().getItems().isEmpty()) {
                new AlertDialog.Builder(this).setMessage("Cart is empty").setPositiveButton("OK", null).show();
                return;
            }
            startActivity(new android.content.Intent(this, CheckoutActivity.class));
        });

        // quick confirmation toast
        Toast.makeText(this, "Cart items: " + CartManager.getInstance().totalItems(), Toast.LENGTH_SHORT).show();

        refreshTotals();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // refresh list/totals in case of changes
        cartAdapter.update(CartManager.getInstance().getItems());
        refreshTotals();
    }

    private void refreshTotals() {
        int totalItems = CartManager.getInstance().totalItems();
        double totalPrice = CartManager.getInstance().totalPrice();
        tvTotalItems.setText("Items: " + totalItems);
        tvTotalPrice.setText(String.format("Total: $ %.2f", totalPrice));
    }
}
