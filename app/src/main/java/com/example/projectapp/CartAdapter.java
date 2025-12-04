package com.example.projectapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectapp.models.CartItem;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {

    public interface OnCartChanged {
        void onChanged();
    }

    private List<CartItem> items;
    private final OnCartChanged callback;

    public CartAdapter(List<CartItem> items, OnCartChanged callback) {
        this.items = items;
        this.callback = callback;
    }

    public void update(List<CartItem> newList) {
        this.items = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart_row, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        CartItem ci = items.get(pos);

        // Set values
        h.tvName.setText(ci.getMenuItem().getName());
        h.tvQty.setText(String.valueOf(ci.getQuantity()));
        h.tvPrice.setText(String.format("$ %.2f", ci.getTotalPrice()));

        // Increase quantity
        h.btnPlus.setOnClickListener(v -> {
            ci.setQuantity(ci.getQuantity() + 1);
            notifyItemChanged(pos);
            callback.onChanged();
        });

        // Decrease quantity or remove item
        h.btnMinus.setOnClickListener(v -> {
            if (ci.getQuantity() > 1) {
                ci.setQuantity(ci.getQuantity() - 1);
                notifyItemChanged(pos);
            } else {
                CartManager.getInstance().removeFromCart(ci);
                update(CartManager.getInstance().getItems());
            }
            callback.onChanged();
        });

        // Remove item completely
        h.btnRemove.setOnClickListener(v -> {
            CartManager.getInstance().removeFromCart(ci);
            update(CartManager.getInstance().getItems());
            callback.onChanged();
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // ViewHolder
    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvQty, tvPrice;
        Button btnPlus, btnMinus, btnRemove;

        VH(@NonNull View v) {
            super(v);

            tvName = v.findViewById(R.id.tvCartName);
            tvQty = v.findViewById(R.id.tvCartQty);
            tvPrice = v.findViewById(R.id.tvCartPrice);
            btnPlus = v.findViewById(R.id.btnQtyPlus);
            btnMinus = v.findViewById(R.id.btnQtyMinus);
            btnRemove = v.findViewById(R.id.btnRemoveCart);
        }
    }
}
