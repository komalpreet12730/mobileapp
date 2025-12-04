package com.example.projectapp;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class EditProductActivity extends AppCompatActivity {

    private EditText etName, etPrice;
    private Button btnPickImage, btnSave;
    private ProgressBar progress;
    private String docId;
    private String currentImageUrl;

    private FirebaseFirestore firestore;
    private final CloudinaryUploader uploader = new CloudinaryUploader();

    private Uri selectedImageUri;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_product); // create this layout or reuse add-product with ids

        etName = findViewById(R.id.etProdName);
        etPrice = findViewById(R.id.etProdPrice);
        btnPickImage = findViewById(R.id.btnPickImage);
        btnSave = findViewById(R.id.btnAddProduct); // reuse button id
        progress = findViewById(R.id.progressBar);

        firestore = FirebaseFirestore.getInstance();

        docId = getIntent().getStringExtra("docId");
        if (docId == null) {
            Toast.makeText(this, "Missing product id", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadProduct();

        btnPickImage.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        btnSave.setOnClickListener(v -> saveProduct());
    }

    private void loadProduct() {
        firestore.collection("menu_items").document(docId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        etName.setText(doc.getString("name"));
                        Double price = doc.contains("price") ? doc.getDouble("price") : null;
                        etPrice.setText(price == null ? "" : String.valueOf(price));
                        currentImageUrl = doc.getString("imageUrl");
                    } else {
                        Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load product: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    finish();
                });
    }

    private void saveProduct() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        String priceStr = etPrice.getText() == null ? "" : etPrice.getText().toString().trim();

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

        progress.setVisibility(android.view.View.VISIBLE);
        btnSave.setEnabled(false);

        if (selectedImageUri != null) {
            try {
                Bitmap bm = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImageUri);
                uploader.uploadImage(bm, new CloudinaryUploader.UploadCallback() {
                    @Override
                    public void onSuccess(String url) {
                        updateProduct(name, price, url);
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            progress.setVisibility(android.view.View.GONE);
                            btnSave.setEnabled(true);
                            Toast.makeText(EditProductActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                        });
                    }
                });
            } catch (IOException e) {
                progress.setVisibility(android.view.View.GONE);
                btnSave.setEnabled(true);
                Toast.makeText(this, "Failed to read image: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        } else {
            // no new image
            updateProduct(name, price, currentImageUrl);
        }
    }

    private void updateProduct(String name, double price, String imageUrl) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("name", name);
        doc.put("price", price);
        doc.put("imageUrl", imageUrl == null ? "" : imageUrl);
        doc.put("updatedAt", System.currentTimeMillis());

        firestore.collection("menu_items").document(docId)
                .set(doc, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        progress.setVisibility(android.view.View.GONE);
                        btnSave.setEnabled(true);
                        Toast.makeText(EditProductActivity.this, "Product updated", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        progress.setVisibility(android.view.View.GONE);
                        btnSave.setEnabled(true);
                        Toast.makeText(EditProductActivity.this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                });
    }
}
