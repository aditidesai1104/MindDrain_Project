package com.example.minddrain;

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UsageLimitActivity extends AppCompatActivity {

    private String packageName;
    private String appName;
    private String safeAppKey;

    private TextView tvInfo, tvDailyLimit, tvHourlyLimit;
    private Button btnSaveLimits;

    private DatabaseReference databaseReference;
    private FirebaseAuth mAuth;

    private int dailyHours = 0, dailyMinutes = 0;
    private int hourlyHours = 0, hourlyMinutes = 0;

    private static final String CHANNEL_ID = "usage_limit_channel";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_usage_limit);

        packageName = getIntent().getStringExtra("PACKAGE_NAME");
        if (packageName == null) {
            Toast.makeText(this, "No app selected!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // ----- ADDITION: handle limits sent via notification -----
        int dailyLimitFromNotification = getIntent().getIntExtra("DAILY_LIMIT", -1);
        int hourlyLimitFromNotification = getIntent().getIntExtra("HOURLY_LIMIT", -1);
        // --------------------------------------------------------

        appName = resolveAppName(packageName);
        safeAppKey = makeFirebaseSafeKey(appName);

        tvInfo = findViewById(R.id.tvInfo);
        tvDailyLimit = findViewById(R.id.tvDailyLimit);
        tvHourlyLimit = findViewById(R.id.tvHourlyLimit);
        btnSaveLimits = findViewById(R.id.btnSaveLimits);

        tvInfo.setText("Set usage limit for: " + appName);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in first.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (currentUser.isAnonymous()) {
            Toast.makeText(this, "Anonymous users cannot save limits. Please log in with email.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        databaseReference = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(currentUser.getUid())
                .child("AppLimits");

        // ----- ADDITION: show extracted limits if present -----
        if (dailyLimitFromNotification > 0) {
            dailyHours = dailyLimitFromNotification / 60;
            dailyMinutes = dailyLimitFromNotification % 60;
            tvDailyLimit.setText(String.format("%02d hrs : %02d mins", dailyHours, dailyMinutes));
        }

        if (hourlyLimitFromNotification > 0) {
            hourlyHours = hourlyLimitFromNotification / 60;
            hourlyMinutes = hourlyLimitFromNotification % 60;
            tvHourlyLimit.setText(String.format("%02d hrs : %02d mins", hourlyHours, hourlyMinutes));
        }
        // ------------------------------------------------------

        // --- UPDATED: Check existing limits in Firebase before showing TimePicker ---
        tvDailyLimit.setOnClickListener(v -> checkExistingDailyLimitAndShowPicker());
        tvHourlyLimit.setOnClickListener(v -> checkExistingHourlyLimitAndShowPicker());
        btnSaveLimits.setOnClickListener(v -> confirmBeforeSaving());

        requestNotificationPermission();
        startAppUsageMonitorService();
    }

    private void showTimePicker(boolean isDaily) {
        Calendar calendar = Calendar.getInstance();
        int defaultHour = calendar.get(Calendar.HOUR_OF_DAY);
        int defaultMinute = calendar.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    if (isDaily) {
                        dailyHours = hourOfDay;
                        dailyMinutes = minute;
                        tvDailyLimit.setText(String.format("%02d hrs : %02d mins", hourOfDay, minute));
                    } else {
                        hourlyHours = hourOfDay;
                        hourlyMinutes = minute;
                        tvHourlyLimit.setText(String.format("%02d hrs : %02d mins", hourOfDay, minute));
                    }
                },
                defaultHour, defaultMinute, true);

        timePickerDialog.setTitle(isDaily ? "Select Daily Limit (HH:MM)" : "Select Hourly Limit (HH:MM)");
        timePickerDialog.show();
    }

    private void confirmBeforeSaving() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Save")
                .setMessage("Are you sure you want to save these limits?")
                .setPositiveButton("Yes", (dialog, which) -> saveBothLimits())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void saveBothLimits() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated. Cannot save limits.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentUser.isAnonymous()) {
            Toast.makeText(this, "Please log in with email to save limits.", Toast.LENGTH_LONG).show();
            return;
        }

        int dailyLimitMinutes = dailyHours * 60 + dailyMinutes;
        int hourlyLimitMinutes = hourlyHours * 60 + hourlyMinutes;

        if (dailyLimitMinutes <= 0 && hourlyLimitMinutes <= 0) {
            Toast.makeText(this, "Select at least one valid limit!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dailyLimitMinutes > 0 && hourlyLimitMinutes > 0 && dailyLimitMinutes < hourlyLimitMinutes) {
            Toast.makeText(this, "Daily limit must be greater than or equal to hourly limit!", Toast.LENGTH_LONG).show();
            return;
        }

        String username = currentUser.getDisplayName();
        if (username == null || username.isEmpty()) {
            username = currentUser.getEmail();
        }
        if (username == null)
            username = "Unknown User";

        Map<String, Object> limitMap = new HashMap<>();
        limitMap.put("appName", appName);

        if (dailyLimitMinutes > 0) {
            limitMap.put("dailyLimit", dailyLimitMinutes);
            limitMap.put("remainingTime", dailyLimitMinutes * 60L); // seconds
        }
        if (hourlyLimitMinutes > 0)
            limitMap.put("hourlyLimit", hourlyLimitMinutes);
        limitMap.put("username", username);

        databaseReference.child(safeAppKey)
                .updateChildren(limitMap)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this,
                            "Limits for " + appName + " saved successfully!",
                            Toast.LENGTH_LONG).show();
                    showLimitSetNotification();
                    startAppUsageMonitorService();
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to save limits: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void showLimitSetNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return; // No permission, no notification
            }
        }

        int dailyLimitMinutes = dailyHours * 60 + dailyMinutes;
        int hourlyLimitMinutes = hourlyHours * 60 + hourlyMinutes;

        if (dailyLimitMinutes <= 0 && hourlyLimitMinutes <= 0) return;

        StringBuilder content = new StringBuilder();
        if (dailyLimitMinutes > 0) {
            content.append("Daily Limit: ").append(dailyLimitMinutes).append(" mins. ");
        }
        if (hourlyLimitMinutes > 0) {
            content.append("Hourly Limit: ").append(hourlyLimitMinutes).append(" mins.");
        }

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = CHANNEL_ID;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId,
                    "Usage Limit Notifications",
                    NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(this, UsageLimitActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra("PACKAGE_NAME", packageName);
        intent.putExtra("DAILY_LIMIT", dailyLimitMinutes);
        intent.putExtra("HOURLY_LIMIT", hourlyLimitMinutes);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                5001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Time limit set for " + appName)
                .setContentText(content.toString())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        int NOTIFICATION_ID = 999;
        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        1001);
            }
        }
    }

    private void startAppUsageMonitorService() {
        if (!hasUsageStatsPermission(this)) {
            Intent intent = new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS);
            startActivity(intent);
        } else {
            Intent serviceIntent = new Intent(this, AppUsageMonitorService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
        }
    }

    private String resolveAppName(String pkg) {
        try {
            CharSequence label = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0));
            if (label != null) return label.toString();
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return pkg;
    }

    private String makeFirebaseSafeKey(String name) {
        if (name == null) return "unknown_app";
        String safe = name.replaceAll("[.#$\\[\\]/]", "_").trim();
        safe = safe.replaceAll("\\s+", "_");
        if (safe.isEmpty()) return "unknown_app";
        return safe;
    }

    public static boolean hasUsageStatsPermission(Context context) {
        try {
            UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
            long time = System.currentTimeMillis();
            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, time - 1000 * 1000, time);
            return (stats != null && !stats.isEmpty());
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------- NEW METHODS ADDED -------------------
    private void checkExistingDailyLimitAndShowPicker() {
        databaseReference.child(safeAppKey).child("dailyLimit")
                .get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists()) {
                        Integer existingLimit = dataSnapshot.getValue(Integer.class);
                        new AlertDialog.Builder(this)
                                .setTitle("Daily Limit Exists")
                                .setMessage("Daily limit already set: " + existingLimit + " mins.\nDo you want to overwrite it?")
                                .setPositiveButton("Yes", (dialog, which) -> showTimePicker(true))
                                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                                .show();
                    } else {
                        showTimePicker(true);
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error checking existing limit: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void checkExistingHourlyLimitAndShowPicker() {
        databaseReference.child(safeAppKey).child("hourlyLimit")
                .get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists()) {
                        Integer existingLimit = dataSnapshot.getValue(Integer.class);
                        new AlertDialog.Builder(this)
                                .setTitle("Hourly Limit Exists")
                                .setMessage("Hourly limit already set: " + existingLimit + " mins.\nDo you want to overwrite it?")
                                .setPositiveButton("Yes", (dialog, which) -> showTimePicker(false))
                                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                                .show();
                    } else {
                        showTimePicker(false);
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error checking existing limit: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
