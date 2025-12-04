package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectapp.models.MenuItem;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class CategoryItemsActivity extends AppCompatActivity {

    private ProgressBar progress;
    private RecyclerView rvItems;
    private TextView tvTitle;
    private LinearLayout tvEmpty;  // FIXED -> correct type
    private MenuItemAdapterSimple adapter;
    private FirebaseFirestore firestore;
    private Button btnOpenCart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_items);

        tvTitle = findViewById(R.id.tvCategoryTitle);
        tvEmpty = findViewById(R.id.tvEmpty);  // fixed
        progress = findViewById(R.id.progressBar);
        rvItems = findViewById(R.id.rvItems);
        btnOpenCart = findViewById(R.id.btnOpenCart);

        btnOpenCart.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        rvItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MenuItemAdapterSimple(new ArrayList<>(), false);
        rvItems.setAdapter(adapter);

        firestore = FirebaseFirestore.getInstance();

        String key = getIntent().getStringExtra("category_key");
        String title = getIntent().getStringExtra("category_title");
        if (title != null) tvTitle.setText(title);

        loadItemsForCategory(key);
    }

    private void loadItemsForCategory(String categoryKey) {
        progress.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        firestore.collection("menu_items")
                .whereEqualTo("category", categoryKey)
                .get()
                .addOnSuccessListener(qsnap -> {
                    ArrayList<MenuItem> items = new ArrayList<>();
                    for (var doc : qsnap.getDocuments()) {
                        MenuItem it = doc.toObject(MenuItem.class);
                        if (it != null) items.add(it);
                    }

                    Collections.sort(items, Comparator.comparing(
                            mi -> mi.getName() == null ? "" : mi.getName(),
                            String::compareToIgnoreCase
                    ));

                    adapter.update(items);

                    if (items.isEmpty()) tvEmpty.setVisibility(View.VISIBLE);
                    else tvEmpty.setVisibility(View.GONE);

                    progress.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                });
    }
}
