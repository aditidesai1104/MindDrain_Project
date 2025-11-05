package com.example.minddrain;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

public class LockModeActivity extends AppCompatActivity {

    private ListView lockedAppsListView;
    private Spinner spinnerBlockingLevel;
    private Button btnSetBlockingLevel;

    private FirebaseUser currentUser;
    private DatabaseReference userRef;

    private ArrayList<AppLimit> lockedApps = new ArrayList<>();
    private AppLimitAdapter adapter;
    private int selectedPosition = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock_mode);

        lockedAppsListView = findViewById(R.id.locked_apps_list);
        spinnerBlockingLevel = findViewById(R.id.spinner_blocking_level);
        btnSetBlockingLevel = findViewById(R.id.btn_save_settings);

        // Start BlockingService
        startService(new Intent(this, BlockingService.class));

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            userRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());
            loadLockedApps();
        }

        // Click on list item -> select blocking level in spinner
        lockedAppsListView.setOnItemClickListener((parent, view, position, id) -> {
            selectedPosition = position;
            AppLimit app = lockedApps.get(position);

            String currentLevel = app.getBlockingLevel() != null ? app.getBlockingLevel().trim() : "";
            String[] levels = getResources().getStringArray(R.array.blocking_levels);
            for (int i = 0; i < levels.length; i++) {
                if (levels[i].trim().equalsIgnoreCase(currentLevel)) {
                    spinnerBlockingLevel.setSelection(i);
                    break;
                }
            }

            adapter.setSelectedPosition(position); // highlight selected app
        });

        // Save blocking level with PIN
        btnSetBlockingLevel.setOnClickListener(v -> {
            if (selectedPosition == -1) {
                Toast.makeText(this, "Select an app first!", Toast.LENGTH_SHORT).show();
                return;
            }

            AppLimit selectedApp = lockedApps.get(selectedPosition);
            String selectedLevel = spinnerBlockingLevel.getSelectedItem().toString().trim();
            // Normalize value (first letter uppercase)
            selectedLevel = selectedLevel.substring(0,1).toUpperCase() + selectedLevel.substring(1).toLowerCase();

            saveBlockingLevelWithPin(selectedApp, selectedLevel);
        });
    }

    private void loadLockedApps() {
        userRef.child("AppLimits").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                lockedApps.clear();
                PackageManager pm = getPackageManager();

                for (DataSnapshot appSnapshot : snapshot.getChildren()) {
                    String appName = appSnapshot.getKey();
                    Long dailyLimit = appSnapshot.child("dailyLimit").getValue(Long.class);
                    Long hourlyLimit = appSnapshot.child("hourlyLimit").getValue(Long.class);
                    String timeInterval = appSnapshot.child("timeInterval").getValue(String.class);
                    String blockingLevel = appSnapshot.child("blockingLevel").getValue(String.class);
                    String startTime = appSnapshot.child("startTime").getValue(String.class);
                    String endTime = appSnapshot.child("endTime").getValue(String.class);

                    if (dailyLimit == null) dailyLimit = 0L;
                    if (hourlyLimit == null) hourlyLimit = 0L;
                    if (timeInterval == null) timeInterval = "";
                    if (blockingLevel == null) blockingLevel = "Relaxed";
                    if (startTime == null) startTime = "";
                    if (endTime == null) endTime = "";

                    String packageName = findPackageNameByAppName(pm, appName);
                    Drawable icon;
                    if (packageName != null) {
                        try {
                            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
                            icon = pm.getApplicationIcon(info);
                        } catch (PackageManager.NameNotFoundException e) {
                            icon = getResources().getDrawable(R.drawable.ic_default_app, getTheme());
                        }
                    } else {
                        icon = getResources().getDrawable(R.drawable.ic_default_app, getTheme());
                    }

                    lockedApps.add(new AppLimit(appName, packageName != null ? packageName : "", icon,
                            dailyLimit, hourlyLimit, timeInterval, blockingLevel, startTime, endTime));
                }

                adapter = new AppLimitAdapter(LockModeActivity.this, lockedApps);
                lockedAppsListView.setAdapter(adapter);
            }

            @Override
            public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
        });
    }

    private String findPackageNameByAppName(PackageManager pm, String appName) {
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo info : apps) {
            String label = pm.getApplicationLabel(info).toString();
            if (label.equalsIgnoreCase(appName)) return info.packageName;
        }
        return null;
    }

    private void saveBlockingLevelWithPin(AppLimit app, String blockingLevel) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Set PIN for " + app.getAppName());

        final EditText input = new EditText(this);
        input.setHint("Enter PIN");
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String enteredPin = input.getText().toString().trim();
            if (enteredPin.isEmpty()) return;

            String pinHash = hashPin(enteredPin);
            String firebaseKey = sanitizeFirebaseKey(app.getAppName());

            // Update Firebase
            userRef.child("AppLimits").child(firebaseKey).child("blockingLevel")
                    .setValue(blockingLevel);
            userRef.child("AppLimits").child(firebaseKey).child("pinHash")
                    .setValue(pinHash);

            // Update app object & adapter
            app.setBlockingLevel(blockingLevel);
            adapter.notifyDataSetChanged();

            // Broadcast to BlockingService
            Intent intent = new Intent("UPDATE_BLOCKING_LEVEL");
            intent.putExtra("packageName", app.getPackageName());
            intent.putExtra("blockingLevel", blockingLevel);
            sendBroadcast(intent);

            dialog.dismiss();
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private String hashPin(String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(pin.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return "";
        }
    }

    private String sanitizeFirebaseKey(String appName) {
        return appName.replace(".", "_").replace("#", "_").replace("$", "_")
                .replace("[", "_").replace("]", "_");
    }
}
