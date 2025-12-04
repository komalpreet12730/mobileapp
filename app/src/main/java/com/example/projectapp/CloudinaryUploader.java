package com.example.projectapp;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CloudinaryUploader {

    private static final String TAG = "CloudinaryUploader";

    private static final String CLOUD_NAME = "dxz0c5o4w"; // update if needed
    private static final String UPLOAD_PRESET = "ml_default"; // your unsigned preset

    private static final String UPLOAD_URL =
            "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload";

    private final OkHttpClient client = new OkHttpClient();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Gson gson = new Gson();

    public interface UploadCallback {
        void onSuccess(String url);
        void onError(String error);
    }

    public void uploadImage(Bitmap bitmap, UploadCallback callback) {
        if (bitmap == null) {
            postError(callback, "Bitmap is null");
            return;
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        boolean ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
        if (!ok) {
            postError(callback, "Failed to compress image");
            return;
        }
        byte[] data = baos.toByteArray();

        RequestBody fileBody = RequestBody.create(data, MediaType.parse("image/jpeg"));

        MultipartBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", "upload.jpg", fileBody)
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .build();

        Request request = new Request.Builder()
                .url(UPLOAD_URL)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                postError(callback, "Network error: " + e.getMessage());
            }

            @Override public void onResponse(Call call, Response res) throws IOException {
                String bodyStr = res.body() != null ? res.body().string() : "";
                Log.d(TAG, "Cloudinary response code=" + res.code() + " body=" + bodyStr);

                if (!res.isSuccessful()) {
                    postError(callback, "Upload failed: " + bodyStr);
                    return;
                }

                Map<?,?> json = gson.fromJson(bodyStr, Map.class);
                Object secure = json.get("secure_url");
                String url = secure != null ? secure.toString() : (json.get("url") != null ? json.get("url").toString() : null);

                if (url == null) {
                    postError(callback, "No URL in Cloudinary response");
                } else {
                    postSuccess(callback, url);
                }
            }
        });
    }

    private void postSuccess(UploadCallback cb, String url) {
        main.post(() -> cb.onSuccess(url));
    }

    private void postError(UploadCallback cb, String err) {
        main.post(() -> cb.onError(err));
    }
}
