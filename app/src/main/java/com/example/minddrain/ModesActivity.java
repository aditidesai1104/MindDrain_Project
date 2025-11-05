package com.example.minddrain;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class ModesActivity extends AppCompatActivity {

    Button btnNormal, btnLock, btnStrict;
    BottomNavigationView bottomNavigationView;

    // Firebase Realtime Database reference for mode data
    DatabaseReference databaseModes;
    // User ID for demonstration (replace with actual user system or Firebase Auth UID)
    private final String userId = "user123";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_modes);

        btnNormal = findViewById(R.id.btn_normal);
        btnLock = findViewById(R.id.btn_lock);
        btnStrict = findViewById(R.id.btn_strict);
        bottomNavigationView = findViewById(R.id.bottom_nav);

        // Initialize Firebase reference to user's mode path
        databaseModes = FirebaseDatabase.getInstance().getReference("user_modes").child(userId);

        btnNormal.setOnClickListener(v -> {
            // Save mode to Firebase
            saveModeToFirebase("normal");
            Toast.makeText(this, "Normal Mode Activated", Toast.LENGTH_SHORT).show();
            // Normal mode does not start a specific activity here
        });

        btnLock.setOnClickListener(v -> {
            // Save mode and launch LockModeActivity
            saveModeToFirebase("locked");
            Toast.makeText(this, "Lock Mode Activated", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LockModeActivity.class));
        });

        btnStrict.setOnClickListener(v -> {
            // Save mode and launch StrictModeActivity
            saveModeToFirebase("strict");
            Toast.makeText(this, "Strict Mode Activated", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, StrictModeActivity.class));
        });

        bottomNavigationView.setSelectedItemId(R.id.nav_modes);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_modes) {
                return true;
            } else if (id == R.id.nav_analytics) {
                startActivity(new Intent(this, ScreenTime.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    private void saveModeToFirebase(String mode) {
        databaseModes.setValue(mode)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Mode saved to Firebase: " + mode, Toast.LENGTH_SHORT).show()
                )
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to save mode to Firebase", Toast.LENGTH_SHORT).show()
                );
    }
}
