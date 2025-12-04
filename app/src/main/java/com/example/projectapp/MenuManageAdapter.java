package com.example.projectapp;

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
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class MenuManageAdapter extends RecyclerView.Adapter<MenuManageAdapter.VH> {

    private final List<MenuItem> list = new ArrayList<>();
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public void update(List<MenuItem> items) {
        list.clear();
        if (items != null) list.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_menu_manage, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MenuItem m = list.get(position);
        holder.tvName.setText(m.getName());
        holder.tvCatPrice.setText((m.getCategory() == null ? "" : m.getCategory()) + " • " + String.format("$ %.2f", m.getPrice()));

        if (m.getImageUrl() != null && !m.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext()).load(m.getImageUrl()).centerCrop().into(holder.iv);
        } else {
            holder.iv.setImageResource(R.drawable.category_placeholder);
        }

        holder.btnEdit.setOnClickListener(v -> {
            Intent i = new Intent(v.getContext(), EditProductActivity.class);
            i.putExtra("docId", m.getId());
            v.getContext().startActivity(i);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (m.getId() == null) {
                Toast.makeText(v.getContext(), "Missing product id", Toast.LENGTH_SHORT).show();
                return;
            }
            firestore.collection("menu_items")
                    .document(m.getId())
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(v.getContext(), "Product deleted", Toast.LENGTH_SHORT).show();
                        // optionally remove item from list immediately:
                        list.remove(position);
                        notifyItemRemoved(position);
                    })
                    .addOnFailureListener(e -> Toast.makeText(v.getContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView iv;
        TextView tvName, tvCatPrice;
        Button btnEdit, btnDelete;
        VH(@NonNull View itemView) {
            super(itemView);
            iv = itemView.findViewById(R.id.ivProd);
            tvName = itemView.findViewById(R.id.tvProdName);
            tvCatPrice = itemView.findViewById(R.id.tvProdCategoryPrice);
            btnEdit = itemView.findViewById(R.id.btnEditProd);
            btnDelete = itemView.findViewById(R.id.btnDeleteProd);
        }
    }
}
