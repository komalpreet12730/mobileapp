package com.example.projectapp;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.projectapp.data.UserEntity;
import com.example.projectapp.data.UserRepository;

public class SplashActivity extends AppCompatActivity {

    private UserRepository userRepo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        userRepo = new UserRepository(this);

        // Decide by checking network first
        boolean network = isNetworkAvailable(this);

        if (network) {
            // Network available → require online login
            goToLoginAndFinish();
            return;
        }

        // No network → fallback to Room saved user or offline customer
        userRepo.getLoggedInUser(user -> runOnUiThread(() -> {
            if (user != null) {
                openDashboardAndFinish(user.role);
            } else {
                // offline and no saved user -> open customer dashboard
                Intent i = new Intent(this, CustomerDashboardActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                finish();
            }
        }));
    }

    private void goToLoginAndFinish() {
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    private void openDashboardAndFinish(String role) {
        Intent i;
        if ("admin".equalsIgnoreCase(role)) {
            i = new Intent(this, AdminDashboardActivity.class);
        } else if ("staff".equalsIgnoreCase(role)) {
            i = new Intent(this, StaffDashboardActivity.class);
        } else {
            i = new Intent(this, CustomerDashboardActivity.class);
        }

        i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    /**
     * Check network availability (works across API levels).
     */
    private static boolean isNetworkAvailable(Context context) {
        if (context == null) return false;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            if (caps == null) return false;
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        } else {
            try {
                NetworkInfo ni = cm.getActiveNetworkInfo();
                return ni != null && ni.isConnected();
            } catch (SecurityException ignored) {
                return false;
            }
        }
    }
}
