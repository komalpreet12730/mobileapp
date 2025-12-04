package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;

public class StaffFeedbackListActivity extends AppCompatActivity {

    private ListView listView;
    private FeedbackListAdapter adapter;
    private ArrayList<HashMap<String, Object>> items = new ArrayList<>();

    private FirebaseFirestore firestore;
    private ListenerRegistration listener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_feedback_list);

        listView = findViewById(R.id.lvFeedbackList);
        adapter = new FeedbackListAdapter(this, items);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            String docId = (String) items.get(position).get("_docId");
            Intent i = new Intent(StaffFeedbackListActivity.this, StaffFeedbackDetailActivity.class);
            i.putExtra("docId", docId);
            startActivity(i);
        });

        firestore = FirebaseFirestore.getInstance();
        startListening();
    }

    private void startListening() {
        Query q = firestore.collection("feedback").orderBy("timestamp", Query.Direction.DESCENDING);
        listener = q.addSnapshotListener((QuerySnapshot snapshots, com.google.firebase.firestore.FirebaseFirestoreException e) -> {
            if (e != null) {
                Toast.makeText(this, "Listen failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
            items.clear();
            if (snapshots != null && !snapshots.isEmpty()) {
                for (var doc : snapshots.getDocuments()) {
                    HashMap<String, Object> map = new HashMap<>();
                    map.putAll(doc.getData());
                    map.put("_docId", doc.getId());
                    items.add(map);
                }
            }
            adapter.notifyDataSetChanged();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }
}
