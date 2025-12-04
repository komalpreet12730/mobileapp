package com.example.projectapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class StaffFeedbackDetailActivity extends AppCompatActivity {

    private TextView tvMeta;
    private TextView tvText;
    private EditText etNote;
    private Button btnRespond;
    private Button btnResolve;

    private FirebaseFirestore firestore;
    private String docId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_feedback_detail);

        tvMeta = findViewById(R.id.tvMeta);
        tvText = findViewById(R.id.tvText);
        etNote = findViewById(R.id.etNote);
        btnRespond = findViewById(R.id.btnRespond);
        btnResolve = findViewById(R.id.btnResolve);

        firestore = FirebaseFirestore.getInstance();
        docId = getIntent().getStringExtra("docId");
        if (docId == null) {
            Toast.makeText(this, "No feedback selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadDoc();

        btnRespond.setOnClickListener(v -> updateStatus("responded", true));
        btnResolve.setOnClickListener(v -> updateStatus("resolved", false));
    }

    private void loadDoc() {
        firestore.collection("feedback").document(docId).get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "Not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    Object rating = doc.get("rating");
                    Object status = doc.get("status");
                    String text = doc.getString("text");
                    String staffNote = doc.getString("staffNote");

                    tvMeta.setText("Rating: " + (rating == null ? "-" : rating) + "  •  Status: " + (status == null ? "-" : status));
                    tvText.setText(text == null ? "" : text);
                    etNote.setText(staffNote == null ? "" : staffNote);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Load failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateStatus(String status, boolean notify) {
        String note = etNote.getText().toString().trim();
        firestore.collection("feedback").document(docId).update(
                "status", status,
                "staffNote", note,
                "notified", notify
        ).addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
