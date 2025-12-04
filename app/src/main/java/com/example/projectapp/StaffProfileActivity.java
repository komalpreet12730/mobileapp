package com.example.projectapp;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class StaffProfileActivity extends AppCompatActivity {

    private static final String TAG = "StaffProfileActivity";

    private EditText etName, etEmail, etPasswordNew;
    private ImageView ivProfilePreview;
    private Button btnChooseImage, btnSaveProfile, btnUpdatePass;
    private ProgressBar progressUpload;

    private FirebaseAuth auth;
    private FirebaseUser user;
    private FirebaseFirestore firestore;

    private Uri selectedImage;
    private final CloudinaryUploader uploader = new CloudinaryUploader();

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImage = uri;
                    Glide.with(this).load(uri).centerCrop().into(ivProfilePreview);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_profile);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        user = auth.getCurrentUser();

        etName = findViewById(R.id.etStaffName);
        etEmail = findViewById(R.id.etStaffEmail);
        etPasswordNew = findViewById(R.id.etStaffNewPassword);
        ivProfilePreview = findViewById(R.id.ivProfilePreview);
        btnChooseImage = findViewById(R.id.btnChooseImage);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnUpdatePass = findViewById(R.id.btnUpdatePassword);
        progressUpload = findViewById(R.id.uploadProgress);

        loadProfile();

        btnChooseImage.setOnClickListener(v -> imagePicker.launch("image/*"));
        btnSaveProfile.setOnClickListener(v -> reauthThen(this::handleUpdateProfile));
        btnUpdatePass.setOnClickListener(v -> reauthThen(this::handleUpdatePassword));
    }

    private void loadProfile() {
        if (user == null) return;
        firestore.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    etName.setText(doc.getString("name"));
                    etEmail.setText(doc.getString("email"));
                    String url = doc.getString("profileImage");
                    if (url != null && !url.isEmpty()) Glide.with(this).load(url).centerCrop().into(ivProfilePreview);
                })
                .addOnFailureListener(e -> Log.w(TAG, "loadProfile failed", e));
    }

    private void reauthThen(Runnable next) {
        if (user == null) return;
        EditText input = new EditText(this);
        input.setHint("Enter current password");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Verify Identity")
                .setMessage("Enter your current password")
                .setView(input)
                .setPositiveButton("Confirm", (d, w) -> {
                    String pass = input.getText().toString().trim();
                    if (pass.isEmpty()) {
                        Toast.makeText(this, "Enter current password", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), pass))
                            .addOnSuccessListener(a -> next.run())
                            .addOnFailureListener(e -> Toast.makeText(this, "Wrong password: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void handleUpdateProfile() {
        String name = etName.getText().toString().trim();
        String newEmail = etEmail.getText().toString().trim();

        if (name.isEmpty() || newEmail.isEmpty()) {
            Toast.makeText(this, "Name and email required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedImage != null) {
            uploadImageThen(name, newEmail);
        } else {
            updateAuthAndFirestore(name, newEmail, null);
        }
    }

    private void uploadImageThen(String name, String newEmail) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImage);
            progressUpload.setVisibility(ProgressBar.VISIBLE);

            uploader.uploadImage(bitmap, new CloudinaryUploader.UploadCallback() {
                @Override
                public void onSuccess(String url) {
                    progressUpload.setVisibility(ProgressBar.GONE);
                    updateAuthAndFirestore(name, newEmail, url);
                }

                @Override
                public void onError(String error) {
                    progressUpload.setVisibility(ProgressBar.GONE);
                    Toast.makeText(StaffProfileActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                }
            });

        } catch (IOException e) {
            Toast.makeText(this, "Failed to read image: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateAuthAndFirestore(String name, String email, String imageUrl) {
        if (user == null) return;

        user.updateEmail(email)
                .addOnSuccessListener(v -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", name);
                    map.put("email", email);
                    if (imageUrl != null) map.put("profileImage", imageUrl);

                    firestore.collection("users").document(user.getUid())
                            .update(map)
                            .addOnSuccessListener(a -> Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(this, "Failed saving profile: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Email update failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void handleUpdatePassword() {
        String newPass = etPasswordNew.getText().toString().trim();
        if (newPass.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }
        if (user == null) return;

        user.updatePassword(newPass)
                .addOnSuccessListener(v -> Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
