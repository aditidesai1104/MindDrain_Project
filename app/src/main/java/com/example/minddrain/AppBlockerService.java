package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class AppBlockerService extends Service {

    public static final String CHANNEL_ID = "AppBlockerChannel";
    private Handler handler = new Handler();
    private Runnable runnable;

    private FirebaseUser currentUser;
    private DatabaseReference userRef;
    private List<AppLimit> lockedApps;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            userRef = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(currentUser.getUid())
                    .child("AppLimits");

            // Load blocked apps from Firebase
            userRef.get().addOnSuccessListener(snapshot -> {
                lockedApps = new ArrayList<>();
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

                    lockedApps.add(new AppLimit(appName,
                            packageName != null ? packageName : "",
                            null, // icon not needed here
                            dailyLimit,
                            hourlyLimit,
                            timeInterval,
                            blockingLevel,
                            startTime,
                            endTime));
                }

                startMonitoring();
            });
        }
    }

    private void startMonitoring() {
        runnable = new Runnable() {
            @Override
            public void run() {
                checkForegroundApp();
                handler.postDelayed(this, 2000); // check every 2 seconds
            }
        };
        handler.post(runnable);
    }

    private void checkForegroundApp() {
        String currentApp = getForegroundApp();
        if (currentApp == null || lockedApps == null) return;

        for (AppLimit app : lockedApps) {
            if (currentApp.equals(app.getPackageName())) {
                // app is opened
                long remainingTime = calculateRemainingTime(app);
                showNotification(app, remainingTime);
            }
        }
    }

    private String getForegroundApp() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        long time = System.currentTimeMillis();
        List<UsageStats> appList = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                time - 1000 * 60,
                time
        );
        if (appList != null && !appList.isEmpty()) {
            UsageStats recent = Collections.max(appList, Comparator.comparingLong(UsageStats::getLastTimeUsed));
            return recent.getPackageName();
        }
        return null;
    }

    private long calculateRemainingTime(AppLimit app) {
        // Example: subtract usedTime from dailyLimit
        long usedTime = app.getUsedTime(); // You must track this in your app
        long remaining = app.getDailyLimit() * 60 * 1000 - usedTime;
        return remaining > 0 ? remaining : 0;
    }

    @SuppressLint("NotificationPermission")
    private void showNotification(AppLimit app, long remainingTime) {
        PackageManager pm = getPackageManager();
        String appName;
        Drawable appIcon;

        try {
            ApplicationInfo info = pm.getApplicationInfo(app.getPackageName(), 0);
            appName = (String) pm.getApplicationLabel(info);
            appIcon = pm.getApplicationIcon(info);
        } catch (PackageManager.NameNotFoundException e) {
            appName = app.getAppName();
            appIcon = getDrawable(R.mipmap.ic_launcher);
        }

        Bitmap bitmap;
        if (appIcon instanceof BitmapDrawable) {
            bitmap = ((BitmapDrawable) appIcon).getBitmap();
        } else {
            bitmap = Bitmap.createBitmap(appIcon.getIntrinsicWidth(), appIcon.getIntrinsicHeight(),
                    Bitmap.Config.ARGB_8888);
        }

        String timeLeft = formatTime(remainingTime);

        Intent lockIntent = new Intent(this, LockModeActivity.class);
        lockIntent.putExtra("packageName", app.getPackageName());
        lockIntent.putExtra("remainingTime", remainingTime);
        lockIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, lockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(appName + " is blocked")
                .setContentText("Remaining time: " + timeLeft)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setLargeIcon(bitmap)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(app.getPackageName().hashCode(), builder.build());
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "App Blocker Channel",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications for blocked apps");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        seconds %= 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private String findPackageNameByAppName(PackageManager pm, String appName) {
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo info : apps) {
            String label = pm.getApplicationLabel(info).toString();
            if (label.equalsIgnoreCase(appName)) return info.packageName;
        }
        return null;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
