package com.example.projectapp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;

public class FeedbackListAdapter extends BaseAdapter {

    private final Context ctx;
    private final ArrayList<HashMap<String, Object>> items;

    public FeedbackListAdapter(Context ctx, ArrayList<HashMap<String, Object>> items) {
        this.ctx = ctx;
        this.items = items;
    }

    @Override public int getCount() { return items.size(); }
    @Override public Object getItem(int position) { return items.get(position); }
    @Override public long getItemId(int position) { return position; }

    @SuppressLint("InflateParams")
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(ctx).inflate(android.R.layout.simple_list_item_2, null);
        }
        TextView t1 = convertView.findViewById(android.R.id.text1);
        TextView t2 = convertView.findViewById(android.R.id.text2);

        HashMap<String, Object> data = items.get(position);
        Object rating = data.get("rating");
        Object status = data.get("status");
        String text = data.get("text") == null ? "" : data.get("text").toString();
        t1.setText("★" + (rating == null ? "-" : rating) + "  •  " + (status == null ? "-" : status));
        t2.setText(text.length() > 80 ? text.substring(0, 80) + "…" : text);

        return convertView;
    }
}
