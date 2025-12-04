package com.example.projectapp;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class AddProductActivity extends AppCompatActivity {

    private TextInputEditText etName, etPrice;
    private Spinner spinnerCategory;
    private SwitchMaterial swAvailable;
    private Button btnAdd, btnChooseImage;
    private ProgressBar progress;
    private ImageView ivPreview;

    private FirebaseFirestore firestore;

    // categories keys (keep same as your backend expects)
    private final String[] categories = new String[] {"coffee","drinks","tea","snacks","desserts"};
    private final String[] categoriesDisplay = new String[] {"Coffee","Drinks","Tea","Snacks","Desserts"};

    // temporary selected image
    private Uri selectedImageUri = null;
    private Bitmap selectedBitmap = null;

    // image picker
    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                selectedImageUri = uri;
                try {
                    selectedBitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                    // preview using Glide (keeps memory friendly)
                    Glide.with(this).load(uri).centerCrop().into(ivPreview);
                } catch (IOException e) {
                    selectedBitmap = null;
                    Glide.with(this).clear(ivPreview);
                    ivPreview.setImageResource(android.R.color.transparent);
                    Toast.makeText(this, "Failed to load image: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        etName = findViewById(R.id.etProdName);
        etPrice = findViewById(R.id.etProdPrice);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        swAvailable = findViewById(R.id.swAvailable);
        btnAdd = findViewById(R.id.btnAddProduct);
        progress = findViewById(R.id.progressBar);
        btnChooseImage = findViewById(R.id.btnChooseImage);
        ivPreview = findViewById(R.id.ivPreview);

        firestore = FirebaseFirestore.getInstance();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, categoriesDisplay
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);

        btnChooseImage.setOnClickListener(v -> imagePicker.launch("image/*"));

        btnAdd.setOnClickListener(v -> addProduct());
    }

    private void addProduct() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        String priceStr = etPrice.getText() == null ? "" : etPrice.getText().toString().trim();
        int selected = spinnerCategory.getSelectedItemPosition();
        String categoryKey = categories[Math.max(0, Math.min(selected, categories.length - 1))];
        boolean available = swAvailable.isChecked();

        if (name.isEmpty() || priceStr.isEmpty()) {
            Toast.makeText(this, "Enter name and price", Toast.LENGTH_SHORT).show();
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException ex) {
            Toast.makeText(this, "Invalid price", Toast.LENGTH_SHORT).show();
            return;
        }

        progress.setVisibility(View.VISIBLE);
        btnAdd.setEnabled(false);

        // If user selected an image, upload it first to Cloudinary. Otherwise save with empty imageUrl.
        if (selectedBitmap != null) {
            new CloudinaryUploader().uploadImage(selectedBitmap, new CloudinaryUploader.UploadCallback() {
                @Override
                public void onSuccess(String url) {
                    // Save product now with the returned URL
                    saveProductToFirestore(name, price, categoryKey, available, url);
                }

                @Override
                public void onError(String error) {
                    progress.setVisibility(View.GONE);
                    btnAdd.setEnabled(true);
                    Toast.makeText(AddProductActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            // no image: save product with empty imageUrl
            saveProductToFirestore(name, price, categoryKey, available, "");
        }
    }

    private void saveProductToFirestore(String name, double price, String categoryKey, boolean available, String imageUrl) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("name", name);
        doc.put("price", price);
        doc.put("category", categoryKey);
        doc.put("imageUrl", imageUrl);
        doc.put("available", available);
        doc.put("createdAt", System.currentTimeMillis());

        firestore.collection("menu_items").add(doc)
                .addOnSuccessListener(ref -> {
                    progress.setVisibility(View.GONE);
                    btnAdd.setEnabled(true);
                    Toast.makeText(AddProductActivity.this, "Product added", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    btnAdd.setEnabled(true);
                    Toast.makeText(AddProductActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
