package com.example.projectapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Map;

public class CustomerOrderAdapter extends RecyclerView.Adapter<CustomerOrderAdapter.VH> {

    private List<Map<String, Object>> list;

    public CustomerOrderAdapter(List<Map<String, Object>> list) {
        this.list = list;
    }

    public void update(List<Map<String, Object>> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_customer_order_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Map<String, Object> m = list.get(pos);

        String status = m.get("status").toString();
        double total = Double.parseDouble(m.get("totalPrice").toString());
        String id = m.get("docId").toString();

        h.tvTitle.setText("Order — $" + String.format("%.2f", total));
        h.tvStatus.setText("Status: " + status);
        h.tvOrderId.setText("Order ID: " + id.substring(Math.max(id.length() - 6, 0)));
    }

    @Override
    public int getItemCount() {
        return list == null ? 0 : list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvStatus, tvOrderId;
        VH(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvCustomerOrderTitle);
            tvStatus = v.findViewById(R.id.tvCustomerOrderStatus);
            tvOrderId = v.findViewById(R.id.tvCustomerOrderId);
        }
    }
}
