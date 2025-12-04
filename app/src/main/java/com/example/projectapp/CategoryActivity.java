package com.example.projectapp;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CategoryActivity extends AppCompatActivity implements CategoryAdapter.OnCategoryClick {

    private RecyclerView rvCategories;
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        rvCategories = findViewById(R.id.rvCategories);
        rvCategories.setLayoutManager(new LinearLayoutManager(this));

        List<CategoryItem> list = new ArrayList<>();
        list.add(new CategoryItem("Coffee", "coffee", R.drawable.ic_cat_coffee));
        list.add(new CategoryItem("Tea", "tea", R.drawable.ic_cat_tea));
        list.add(new CategoryItem("Dessert", "desserts", R.drawable.ic_cat_dessert));
        list.add(new CategoryItem("Snacks", "snacks", R.drawable.ic_cat_snacks));
        list.add(new CategoryItem("Drinks", "drinks", R.drawable.ic_cat_drinks));

        adapter = new CategoryAdapter(list, this);
        rvCategories.setAdapter(adapter);
    }

    @Override
    public void onCategorySelected(String key, String title) {
        Intent i = new Intent(this, CategoryItemsActivity.class);
        i.putExtra("category_key", key);
        i.putExtra("category_title", title);
        startActivity(i);
    }
}
