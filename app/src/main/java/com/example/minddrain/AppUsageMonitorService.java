package com.example.minddrain;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

public class AppUsageMonitorService extends Service {

    private static final String CHANNEL_ID = "usage_limit_service_channel";
    private static final int NOTIFICATION_ID = 1001;

    private Handler handler;
    private static final long CHECK_INTERVAL_MS = 60000; // 60 seconds

    private FirebaseAuth mAuth;
    private DatabaseReference databaseReference;

    private Map<String, Integer> dailyLimits = new HashMap<>();
    private Map<String, Integer> hourlyLimits = new HashMap<>();

    private boolean notifiedNearLimit = false;

    @Override
    public void onCreate() {
        super.onCreate();

        createNotificationChannel();

        handler = new Handler(Looper.getMainLooper());

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() != null) {
            databaseReference = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(mAuth.getCurrentUser().getUid())
                    .child("AppLimits");

            // Firebase data listener with logs
            databaseReference.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    dailyLimits.clear();
                    hourlyLimits.clear();
                    for (DataSnapshot appSnapshot : snapshot.getChildren()) {
                        String key = appSnapshot.getKey();
                        Integer daily = appSnapshot.child("dailyLimit").getValue(Integer.class);
                        Integer hourly = appSnapshot.child("hourlyLimit").getValue(Integer.class);
                        if (daily != null)
                            dailyLimits.put(key, daily);
                        if (hourly != null)
                            hourlyLimits.put(key, hourly);
                    }
                    Log.d("FirebaseLimits", "Loaded dailyLimits: " + dailyLimits.toString());
                    Log.d("FirebaseLimits", "Loaded hourlyLimits: " + hourlyLimits.toString());
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    Log.e("FirebaseLimits", "Failed to load limits: " + error.getMessage());
                }
            });
            handler.post(usageCheckRunnable);
        } else {
            stopSelf();  // Stop if no authenticated user
        }
    }

    private final Runnable usageCheckRunnable = new Runnable() {
        @Override
        public void run() {
            checkUsageAndNotify();
            handler.postDelayed(this, CHECK_INTERVAL_MS);
        }
    };

    private void checkUsageAndNotify() {
        String foregroundPackage = getForegroundAppPackageName();
        if (foregroundPackage == null) {
            clearNotification();
            notifiedNearLimit = false;
            Log.d("UsageMonitor", "No foreground app detected");
            return;
        }

        String safeKey = makeFirebaseSafeKey(getAppName(foregroundPackage));

        int dailyLimit = dailyLimits.getOrDefault(safeKey, 0);
        int hourlyLimit = hourlyLimits.getOrDefault(safeKey, 0);

        int usedDaily = (int) (getUsedTimeToday(foregroundPackage) / 60000);
        int usedHourly = (int) (getUsedTimeThisHour(foregroundPackage) / 60000);

        Log.d("UsageMonitor", "Checking app: " + foregroundPackage + ", key: " + safeKey);
        Log.d("UsageMonitor", "Used daily: " + usedDaily + " min, used hourly: " + usedHourly + " min");
        Log.d("UsageMonitor", "Limits - daily: " + dailyLimit + " min, hourly: " + hourlyLimit + " min");

        if (usedDaily > 0 && usedDaily < 1) {
            Log.d("UsageMonitor", "Notification: Usage Started");
            showSimpleNotification("Usage Started", "You started using " + getAppName(foregroundPackage));
            notifiedNearLimit = false;
            return;
        }

        int remainingDaily = dailyLimit > 0 ? dailyLimit - usedDaily : Integer.MAX_VALUE;
        int remainingHourly = hourlyLimit > 0 ? hourlyLimit - usedHourly : Integer.MAX_VALUE;
        int remaining = Math.min(remainingDaily, remainingHourly);

        int nearLimitThreshold = 1;  // 20% or 1 minute minimum
        if (dailyLimit > 0) {
            nearLimitThreshold = Math.max(1, dailyLimit / 5);
        }

        if (remaining != Integer.MAX_VALUE && remaining > 0 && remaining <= nearLimitThreshold) {
            if (!notifiedNearLimit) {
                Log.d("UsageMonitor", "Notification: Approaching Limit");
                showSimpleNotification("Approaching Limit", "Only " + remaining + " minutes left for " + getAppName(foregroundPackage));
                notifiedNearLimit = true;
            }
            return;
        }

        if ((dailyLimit > 0 && usedDaily >= dailyLimit) || (hourlyLimit > 0 && usedHourly >= hourlyLimit)) {
            Log.d("UsageMonitor", "Notification: Limit Reached");
            showSimpleNotification("Limit Reached", "You have reached the usage limit for " + getAppName(foregroundPackage));
            notifiedNearLimit = false;
            return;
        }

        clearNotification();
        notifiedNearLimit = false;
    }

    private void showSimpleNotification(String title, String message) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "usage_limit_alert_channel";
        String channelName = "Usage Limit Alerts";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        notificationManager.notify(2000, builder.build());
    }

    private long getUsedTimeToday(String packageName) {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        long startOfDay = getStartOfDayMillis();
        long totalTime = 0;
        if (usm != null) {
            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now);
            if (stats != null) {
                for (UsageStats usageStats : stats) {
                    if (usageStats.getPackageName().equals(packageName)) {
                        totalTime = usageStats.getTotalTimeInForeground();
                        break;
                    }
                }
            }
        }
        return totalTime;
    }

    private long getUsedTimeThisHour(String packageName) {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        long startOfHour = now - (now % (3600 * 1000));
        long totalTime = 0;
        if (usm != null) {
            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfHour, now);
            if (stats != null) {
                for (UsageStats usageStats : stats) {
                    if (usageStats.getPackageName().equals(packageName)) {
                        totalTime = usageStats.getTotalTimeInForeground();
                        break;
                    }
                }
            }
        }
        return totalTime;
    }

    private long getStartOfDayMillis() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private String getForegroundAppPackageName() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 10000, now);
            if (stats == null || stats.isEmpty()) return null;
            SortedMap<Long, UsageStats> runningTasks = new TreeMap<>();
            for (UsageStats usageStats : stats) {
                runningTasks.put(usageStats.getLastTimeUsed(), usageStats);
            }
            if (!runningTasks.isEmpty()) {
                return runningTasks.get(runningTasks.lastKey()).getPackageName();
            }
        }
        return null;
    }

    private String getAppName(String packageName) {
        try {
            return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(packageName, 0)).toString();
        } catch (Exception e) {
            e.printStackTrace();
            return packageName;
        }
    }

    private String makeFirebaseSafeKey(String name) {
        if (name == null) return "unknown_app";
        String safe = name.replaceAll("[.#$\\[\\]/]", "_").trim();
        safe = safe.replaceAll("\\s+", "_");
        if (safe.isEmpty()) return "unknown_app";
        return safe;
    }

    private void clearNotification() {
        NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "App Usage Monitoring",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Notifications for app usage limits.");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(usageCheckRunnable);
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}