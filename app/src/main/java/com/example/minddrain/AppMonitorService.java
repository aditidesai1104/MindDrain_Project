package com.example.minddrain;

import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AppMonitorService extends Service {

    private ScheduledExecutorService scheduler;
    private DatabaseReference appLimitsRef;
    private FirebaseUser currentUser;

    @Override
    public void onCreate() {
        super.onCreate();

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            stopSelf();
            return;
        }

        appLimitsRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(currentUser.getUid())
                .child("AppLimits");

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(this::checkForegroundApp, 0, 1, TimeUnit.SECONDS);
    }

    private void checkForegroundApp() {
        String foregroundPkg = getForegroundAppPackage();
        if (foregroundPkg == null || foregroundPkg.isEmpty()) return;

        appLimitsRef.child(foregroundPkg).child("remainingTime")
                .get()
                .addOnSuccessListener(snapshot -> {
                    Long remaining = snapshot.getValue(Long.class);
                    if (remaining != null && remaining > 0) {
                        startOverlay(foregroundPkg);
                    }
                });
    }

    private void startOverlay(String packageName) {
        appLimitsRef.child(packageName).child("appName")
                .get()
                .addOnSuccessListener(snapshot -> {
                    String appName = snapshot.getValue(String.class);
                    Intent overlayIntent = new Intent(this, TimeLimitOverlayService.class);
                    overlayIntent.putExtra("PACKAGE_NAME", packageName);
                    overlayIntent.putExtra("APP_NAME", appName);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(overlayIntent);
                    } else {
                        startService(overlayIntent);
                    }
                });
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        if (scheduler != null) scheduler.shutdownNow();
        super.onDestroy();
    }

    private String getForegroundAppPackage() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 2000, now);
        if (stats != null && !stats.isEmpty()) {
            UsageStats recent = null;
            for (UsageStats s : stats) {
                if (recent == null || s.getLastTimeUsed() > recent.getLastTimeUsed()) recent = s;
            }
            if (recent != null) return recent.getPackageName();
        }
        return "";
    }
}
