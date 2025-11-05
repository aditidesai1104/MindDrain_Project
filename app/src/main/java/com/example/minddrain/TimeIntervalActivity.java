package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.text.format.DateFormat;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class TimeIntervalActivity extends AppCompatActivity {

    private TextView tvStartTime, tvEndTime;
    private Button btnSetInterval;
    private int startHour = -1, startMinute = -1;
    private int endHour = -1, endMinute = -1;
    private String packageName, appName, firebaseKey;

    private static final String CHANNEL_ID = "interval_channel";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_time_interval);

        tvStartTime = findViewById(R.id.tvStartTime);
        tvEndTime = findViewById(R.id.tvEndTime);
        btnSetInterval = findViewById(R.id.btnSetInterval);

        packageName = getIntent().getStringExtra("PACKAGE_NAME");
        appName = getAppName(packageName);
        firebaseKey = sanitizeForFirebaseKey(appName);

        createNotificationChannel();

        tvStartTime.setOnClickListener(v -> showTimePicker(true));
        tvEndTime.setOnClickListener(v -> showTimePicker(false));

        btnSetInterval.setOnClickListener(v -> {
            if (startHour == -1 || endHour == -1) {
                Toast.makeText(this, "Select both start and end times!", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean is24Hour = DateFormat.is24HourFormat(this);
            String startStr = formatTime(startHour, startMinute, is24Hour);
            String endStr = formatTime(endHour, endMinute, is24Hour);

            // Immediate notification
            showNotification("Interval Set", appName + " interval: " + startStr + " to " + endStr);

            // Save to Firebase
            saveIntervalToFirebase(startStr, endStr);

            // Schedule notifications using Handler
            scheduleNotifications();
        });
    }

    private void showTimePicker(boolean isStart) {
        int defaultHour = isStart ? 9 : 18;
        int defaultMinute = 0;
        boolean is24Hour = DateFormat.is24HourFormat(this);

        TimePickerDialog picker = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            if (isStart) {
                startHour = hourOfDay;
                startMinute = minute;
                tvStartTime.setText(formatTime(hourOfDay, minute, is24Hour));
            } else {
                endHour = hourOfDay;
                endMinute = minute;
                tvEndTime.setText(formatTime(hourOfDay, minute, is24Hour));
            }
        }, defaultHour, defaultMinute, is24Hour);

        picker.show();
    }

    private String formatTime(int hour, int minute, boolean is24Hour) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        SimpleDateFormat sdf = is24Hour ? new SimpleDateFormat("HH:mm", Locale.getDefault()) :
                new SimpleDateFormat("hh:mm a", Locale.getDefault());
        return sdf.format(cal.getTime());
    }

    private void createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.app.NotificationManager manager = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                android.app.NotificationChannel channel = new android.app.NotificationChannel(
                        CHANNEL_ID, "Interval Notifications",
                        android.app.NotificationManager.IMPORTANCE_HIGH
                );
                manager.createNotificationChannel(channel);
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void showNotification(String title, String message) {
        IntervalAlarmReceiver receiver = new IntervalAlarmReceiver();
        receiver.onReceive(this, new android.content.Intent()
                .putExtra("NOTIF_TITLE", appName)
                .putExtra("NOTIF_MESSAGE", message)
                .putExtra("NOTIF_ID", (int) System.currentTimeMillis())
                .putExtra("PACKAGE_NAME", packageName));
    }

    private void saveIntervalToFirebase(String start, String end) {
        DatabaseReference dbRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(FirebaseAuth.getInstance().getCurrentUser().getUid())
                .child("AppLimits")
                .child(firebaseKey);

        Map<String, Object> map = new HashMap<>();
        map.put("appName", appName);
        map.put("startTime", start);
        map.put("endTime", end);
        map.put("isBlocked", false);

        dbRef.updateChildren(map);
    }

    private void scheduleNotifications() {
        Calendar now = Calendar.getInstance();

        Calendar calStart = Calendar.getInstance();
        calStart.set(Calendar.HOUR_OF_DAY, startHour);
        calStart.set(Calendar.MINUTE, startMinute);
        calStart.set(Calendar.SECOND, 0);

        Calendar calEnd = Calendar.getInstance();
        calEnd.set(Calendar.HOUR_OF_DAY, endHour);
        calEnd.set(Calendar.MINUTE, endMinute);
        calEnd.set(Calendar.SECOND, 0);

        Calendar calClose = (Calendar) calEnd.clone();
        calClose.add(Calendar.MINUTE, -10);

        Handler handler = new Handler();

        long nowMs = now.getTimeInMillis();

        if (calStart.getTimeInMillis() > nowMs) {
            handler.postDelayed(() -> showNotification("Interval Started", "Interval started for " + appName),
                    calStart.getTimeInMillis() - nowMs);
        } else {
            showNotification("Interval Started", "Interval already started for " + appName);
        }

        if (calClose.getTimeInMillis() > nowMs) {
            handler.postDelayed(() -> showNotification("Hurry Up!", "Only 10 minutes left for " + appName),
                    calClose.getTimeInMillis() - nowMs);
        }

        if (calEnd.getTimeInMillis() > nowMs) {
            handler.postDelayed(() -> showNotification("Interval Ended", "Interval ended for " + appName),
                    calEnd.getTimeInMillis() - nowMs);
        } else {
            showNotification("Interval Ended", "Interval already ended for " + appName);
        }
    }

    private String getAppName(String packageName) {
        try {
            return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(packageName, 0)).toString();
        } catch (Exception e) {
            return packageName;
        }
    }

    private String sanitizeForFirebaseKey(String input) {
        if (input == null) return "unknown_app";
        return input.replaceAll("[.#$\\[\\]/]", "_");
    }
}
