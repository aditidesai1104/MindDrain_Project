package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class UsageTrackingService extends Service {

    private Handler handler = new Handler();
    private Runnable runnable;
    private DatabaseReference databaseReference;

    @Override
    public void onCreate() {
        super.onCreate();
        databaseReference = FirebaseDatabase.getInstance().getReference("AppLimits");
        startForeground(1, getForegroundNotification());
        startUsageCheck();
    }

    private NotificationCompat.Builder getNotificationBuilder() {
        String channelId = "tracking_service";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Usage Tracking Service",
                    NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
        return new NotificationCompat.Builder(this, channelId)
                .setContentTitle("MindDrain Active")
                .setContentText("Tracking app usage...")
                .setSmallIcon(R.drawable.ic_bell);
    }

    private android.app.Notification getForegroundNotification() {
        return getNotificationBuilder().build();
    }

    private void startUsageCheck() {
        runnable = new Runnable() {
            @Override
            public void run() {
                checkAppLimits();
                handler.postDelayed(this, 60 * 1000); // every 1 min
            }
        };
        handler.post(runnable);
    }

    private void checkAppLimits() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        long start = now - 1000 * 60 * 60 * 24; // 24h

        UsageEvents usageEvents = usm.queryEvents(start, now);
        UsageEvents.Event event = new UsageEvents.Event();

        databaseReference.get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                for (DataSnapshot appSnap : task.getResult().getChildren()) {
                    String packageName = appSnap.getKey();
                    Long usageTime = appSnap.child("usageTime").getValue(Long.class);
                    Integer dailyLimit = appSnap.child("dailyLimit").getValue(Integer.class);
                    Boolean isBlocked = appSnap.child("isBlocked").getValue(Boolean.class);

                    if (dailyLimit != null && usageTime != null && usageTime >= dailyLimit * 60 * 1000L) {
                        // Send notification
                        sendLimitNotification(packageName);
                    }
                }
            }
        });
    }

    @SuppressLint("NotificationPermission")
    private void sendLimitNotification(String packageName) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "limit_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "App Limit Alerts",
                    NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle("App Limit Reached")
                .setContentText(packageName + " usage time exceeded!")
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        manager.notify(packageName.hashCode(), builder.build());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(runnable);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
