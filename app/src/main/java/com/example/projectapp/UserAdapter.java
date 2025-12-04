package com.example.projectapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Map;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.VH> {

    public interface OnUserActionListener {
        void onEditUser(String docId, Map<String, Object> currentData);
        void onDeleteUser(String docId, Map<String, Object> currentData);
    }

    private List<Map<String, Object>> list;
    private final OnUserActionListener listener;

    public UserAdapter(List<Map<String, Object>> list, OnUserActionListener listener) {
        this.list = list;
        this.listener = listener;
    }

    public void updateList(List<Map<String, Object>> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Map<String, Object> data = list.get(position);
        String name = data.getOrDefault("name", "").toString();
        String email = data.getOrDefault("email", "").toString();
        String role = data.getOrDefault("role", "").toString();

        String docId = data.getOrDefault("_id", "").toString();

        holder.tvName.setText(name);
        holder.tvEmail.setText(email);
        holder.tvRole.setText(role);

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEditUser(docId, data);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteUser(docId, data);
        });
    }

    @Override
    public int getItemCount() {
        return list == null ? 0 : list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvRole;
        ImageButton btnEdit, btnDelete;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvUserName);
            tvEmail = v.findViewById(R.id.tvUserEmail);
            tvRole = v.findViewById(R.id.tvUserRole);
            btnEdit = v.findViewById(R.id.btnEditUser);
            btnDelete = v.findViewById(R.id.btnDeleteUser);
        }
    }
}
