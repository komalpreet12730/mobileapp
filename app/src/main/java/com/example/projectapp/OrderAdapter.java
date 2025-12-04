package com.example.projectapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(Order order);
    }

    private final List<Order> list = new ArrayList<>();
    private final OnItemClickListener clickListener;

    public OrderAdapter(List<Order> orders, OnItemClickListener listener) {
        this.clickListener = listener;
        if (orders != null) this.list.addAll(orders);
    }

    public OrderAdapter() {
        this.clickListener = null;
    }

    public void updateList(List<Order> orders) {
        list.clear();
        if (orders != null) list.addAll(orders);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Order o = list.get(position);
        String name = o.getCustomerName() != null ? o.getCustomerName() : "Customer";
        String money = String.format("$%.2f", o.getTotalPrice());
        holder.tvSummary.setText(name + " — " + money);

        String date = DateFormat.getDateTimeInstance().format(new Date(o.getCreatedAt()));
        holder.tvSub.setText("Items: " + o.getTotalItems() + " • " + date + " • Status: " + (o.getStatus() == null ? "placed" : o.getStatus()));

        StringBuilder sb = new StringBuilder();
        if (o.getItems() != null) {
            for (Map<String, Object> it : o.getItems()) {
                Object nm = it.get("name");
                Object qty = it.get("qty");
                if (nm != null) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(qty == null ? "1x " : qty + "x ");
                    sb.append(nm.toString());
                }
            }
        }
        holder.tvItems.setText(sb.toString());

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onItemClick(o);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvSummary, tvSub, tvItems;
        VH(View v) {
            super(v);
            tvSummary = v.findViewById(R.id.tvOrderSummaryRow);
            tvSub = v.findViewById(R.id.tvOrderSub);
            tvItems = v.findViewById(R.id.tvOrderItemsList);
        }
    }
}
