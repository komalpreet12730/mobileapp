package com.example.projectapp;

import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.projectapp.models.MenuItem;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.Locale;

public class MenuItemAdminAdapter extends RecyclerView.Adapter<MenuItemAdminAdapter.VH> {

    private static final String TAG = "MenuItemAdminAdapter";
    private List<MenuItem> list;
    private boolean canEdit = false;

    public MenuItemAdminAdapter(List<MenuItem> list) {
        this.list = list;
    }

    public void update(List<MenuItem> newList) {
        list = newList;
        notifyDataSetChanged();
    }

    public void setPermission(boolean allowed) {
        canEdit = allowed;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_product, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        MenuItem m = list.get(position);
        if (m == null) return;

        h.name.setText(m.getName() == null ? "" : m.getName());
        h.price.setText(String.format(Locale.getDefault(), "$%.2f", m.getPrice()));

        if (m.getImageUrl() != null && !m.getImageUrl().isEmpty()) {
            Glide.with(h.itemView).load(m.getImageUrl()).into(h.img);
        } else {
            h.img.setImageResource(android.R.color.transparent);
        }

        h.btnEdit.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        h.btnDelete.setVisibility(canEdit ? View.VISIBLE : View.GONE);

        h.btnEdit.setOnClickListener(v -> {
            String productId = m.getId();
            if (productId == null || productId.trim().isEmpty()) {
                Log.w(TAG, "Edit clicked but product id is missing for item: " + m.getName());
                Toast.makeText(v.getContext(), "Missing product id — cannot edit", Toast.LENGTH_SHORT).show();
                return;
            }
            // pass as "docId" because EditProductActivity reads "docId"
            Intent i = new Intent(v.getContext(), EditProductActivity.class);
            i.putExtra("docId", productId);
            v.getContext().startActivity(i);
        });

        h.btnDelete.setOnClickListener(v -> {
            String productId = m.getId();
            if (productId == null || productId.trim().isEmpty()) {
                Log.w(TAG, "Delete clicked but product id is missing for item: " + m.getName());
                Toast.makeText(v.getContext(), "Missing product id — cannot delete", Toast.LENGTH_SHORT).show();
                return;
            }

            // disable UI until operation completes
            h.btnDelete.setEnabled(false);

            FirebaseFirestore.getInstance()
                    .collection("menu_items")
                    .document(productId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        int removedPos = h.getAdapterPosition();
                        if (removedPos >= 0 && removedPos < list.size()) {
                            list.remove(removedPos);
                            notifyItemRemoved(removedPos);
                        } else {
                            notifyDataSetChanged();
                        }
                        Toast.makeText(v.getContext(), "Product deleted", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        h.btnDelete.setEnabled(true);
                        Log.e(TAG, "Failed to delete productId=" + productId, e);
                        Toast.makeText(v.getContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });
    }

    @Override
    public int getItemCount() {
        return list == null ? 0 : list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView name, price;
        Button btnEdit, btnDelete;
        ImageView img;

        VH(View v) {
            super(v);
            name = v.findViewById(R.id.tvName);
            price = v.findViewById(R.id.tvPrice);
            img = v.findViewById(R.id.ivProduct);
            btnEdit = v.findViewById(R.id.btnEdit);
            btnDelete = v.findViewById(R.id.btnDelete);
        }
    }
}
