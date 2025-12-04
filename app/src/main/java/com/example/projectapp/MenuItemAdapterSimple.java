package com.example.projectapp;

import android.app.Activity;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.projectapp.models.MenuItem;

import java.util.List;

public class MenuItemAdapterSimple extends RecyclerView.Adapter<MenuItemAdapterSimple.VH> {

    private List<MenuItem> list;
    private final boolean openCartAfterAdd;

    public MenuItemAdapterSimple(List<MenuItem> list) {
        this(list, false);
    }

    public MenuItemAdapterSimple(List<MenuItem> list, boolean openCartAfterAdd) {
        this.list = list;
        this.openCartAfterAdd = openCartAfterAdd;
    }

    public void update(List<MenuItem> newList) {
        list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_menu_simple, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MenuItem m = list.get(position);
        holder.name.setText(m.getName());
        holder.price.setText(String.format("$ %.2f", m.getPrice()));

        if (m.getImageUrl() != null && !m.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(m.getImageUrl())
                    .centerCrop()
                    .into(holder.img);
        } else {
            holder.img.setImageResource(R.drawable.category_placeholder);
        }

        holder.btnAdd.setOnClickListener(v -> {
            CartManager.getInstance().addToCart(m);
            Toast.makeText(holder.itemView.getContext(), "Added to cart", Toast.LENGTH_SHORT).show();

            // Update View Cart button text in the current Activity (if present)
            try {
                Activity act = (Activity) holder.itemView.getContext();
                Button cartBtn = act.findViewById(R.id.btnOpenCart);
                if (cartBtn != null) {
                    int total = CartManager.getInstance().totalItems();
                    cartBtn.setText("View Cart (" + total + ")");
                }
            } catch (ClassCastException ignored) {}

            if (openCartAfterAdd) {
                Intent intent = new Intent(holder.itemView.getContext(), CartActivity.class);
                holder.itemView.getContext().startActivity(intent);
            }
        });
    }

    @Override public int getItemCount() { return list == null ? 0 : list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img;
        TextView name, price;
        Button btnAdd;
        VH(@NonNull View itemView) {
            super(itemView);
            img = itemView.findViewById(R.id.ivMenu);
            name = itemView.findViewById(R.id.tvMenuName);
            price = itemView.findViewById(R.id.tvMenuPrice);
            btnAdd = itemView.findViewById(R.id.btnAddToCart);
        }
    }
}
