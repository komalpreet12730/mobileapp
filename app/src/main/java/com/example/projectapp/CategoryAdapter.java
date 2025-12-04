package com.example.projectapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {

    public interface OnCategoryClick {
        void onCategorySelected(String key, String title);
    }

    private final List<CategoryItem> list;
    private final OnCategoryClick listener;

    public CategoryAdapter(List<CategoryItem> list, OnCategoryClick listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CategoryItem item = list.get(position);
        holder.title.setText(item.getTitle());

        Glide.with(holder.itemView.getContext())
                .load(item.getDrawableRes())
                .centerCrop()
                .into(holder.bg);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onCategorySelected(item.getKey(), item.getTitle());
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        ImageView bg;
        TextView title;

        VH(View v) {
            super(v);
            bg = v.findViewById(R.id.ivCategoryBg);
            title = v.findViewById(R.id.tvCategoryTitle);
        }
    }
}
