package com.example.projectapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class CustomerFeedbackActivity extends AppCompatActivity {

    private EditText etFeedback;
    private Button btnSubmit;
    private ProgressBar pb;
    private LinearLayout layoutStars;
    private int rating = 5;

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.customer_feedback_activity);

        etFeedback = findViewById(R.id.etFeedback);
        btnSubmit = findViewById(R.id.btnSubmitFeedback);
        pb = findViewById(R.id.pbLoading);
        layoutStars = findViewById(R.id.layoutStars);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        buildStarUI();

        btnSubmit.setOnClickListener(v -> submitFeedback());
    }

    private void buildStarUI() {
        layoutStars.removeAllViews();
        int size = (int) (36 * getResources().getDisplayMetrics().density);
        for (int i = 1; i <= 5; i++) {
            ImageView star = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(8, 0, 8, 0);
            star.setLayoutParams(lp);
            star.setImageResource(i <= rating ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
            final int idx = i;
            star.setOnClickListener(v -> {
                rating = idx;
                updateStarImages();
            });
            layoutStars.addView(star);
        }
    }

    private void updateStarImages() {
        for (int i = 0; i < layoutStars.getChildCount(); i++) {
            ImageView star = (ImageView) layoutStars.getChildAt(i);
            star.setImageResource(i < rating ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
        }
    }

    private void submitFeedback() {
        String text = etFeedback.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Please enter feedback", Toast.LENGTH_SHORT).show();
            return;
        }
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "You must be logged in to send feedback", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false);
        pb.setVisibility(View.VISIBLE);

        String uid = auth.getCurrentUser().getUid();
        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", uid);
        payload.put("rating", rating);
        payload.put("text", text);
        payload.put("images", new ArrayList<String>());
        payload.put("timestamp", FieldValue.serverTimestamp());
        payload.put("status", "new");
        payload.put("staffNote", "");
        payload.put("notified", false);

        firestore.collection("feedback").add(payload)
                .addOnSuccessListener(docRef -> {
                    pb.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    etFeedback.setText("");
                    rating = 5;
                    updateStarImages();
                    Toast.makeText(this, "Thanks — feedback submitted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    pb.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    Toast.makeText(this, "Failed to send feedback: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
