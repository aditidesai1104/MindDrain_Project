package com.example.minddrain;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class SettingsActivity extends AppCompatActivity {

    private Switch switchDarkMode;
    private FirebaseFirestore firestore;
    private DocumentReference userSettingsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bottom_sheet_menu); // same layout

        // ---------------- FIREBASE SETUP ----------------
        firestore = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        userSettingsRef = firestore.collection("users").document(userId)
                .collection("settings").document("preferences");

        // ---------------- MENU CLICK HANDLERS (NO REDIRECTION) ----------------

        findViewById(R.id.btnRate).setOnClickListener(v -> openPlayStore());

        findViewById(R.id.btnShare).setOnClickListener(v -> shareApp());

        findViewById(R.id.btnHelp).setOnClickListener(v ->
                Toast.makeText(this, "Help & FAQs will be available soon", Toast.LENGTH_SHORT).show());

        findViewById(R.id.btnFeedback).setOnClickListener(v -> sendFeedback());

        findViewById(R.id.btnAbout).setOnClickListener(v ->
                Toast.makeText(this, "MindDrain App v1.0 © 2025", Toast.LENGTH_SHORT).show());

        // ---------------- DARK MODE TOGGLE ----------------
        switchDarkMode = findViewById(R.id.switchDarkMode);

        // Load setting from Firebase
        userSettingsRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                Boolean isDarkMode = documentSnapshot.getBoolean("DarkMode");
                if (isDarkMode == null) isDarkMode = true; // default
                switchDarkMode.setChecked(isDarkMode);
                AppCompatDelegate.setDefaultNightMode(isDarkMode ?
                        AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            } else {
                // Default first-time user
                switchDarkMode.setChecked(true);
                saveDarkModeToFirebase(true);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            }
        });

        // Toggle dark mode and save to Firebase
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveDarkModeToFirebase(isChecked);
            AppCompatDelegate.setDefaultNightMode(isChecked ?
                    AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    // ---------------- HELPER METHODS ----------------
    private void saveDarkModeToFirebase(boolean isDarkMode) {
        userSettingsRef.set(new UserSettings(isDarkMode))
                .addOnSuccessListener(unused -> {})
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to save setting", Toast.LENGTH_SHORT).show());
    }

    private void openPlayStore() {
        final String appPackageName = getPackageName();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=" + appPackageName)));
        } catch (android.content.ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + appPackageName)));
        }
    }

    private void shareApp() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        String message = "Check out this app: https://play.google.com/store/apps/details?id=" + getPackageName();
        shareIntent.putExtra(Intent.EXTRA_TEXT, message);
        startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

    private void sendFeedback() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:developer@example.com")); // replace with your mail
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "App Feedback - MindDrain");
        try {
            startActivity(emailIntent);
        } catch (Exception e) {
            Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------- MODEL CLASS ----------------
    public static class UserSettings {
        private boolean DarkMode;

        public UserSettings() {} // empty constructor for Firebase

        public UserSettings(boolean darkMode) {
            this.DarkMode = darkMode;
        }

        public boolean isDarkMode() {
            return DarkMode;
        }
    }
}
