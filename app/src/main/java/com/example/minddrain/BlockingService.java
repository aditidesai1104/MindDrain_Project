package com.example.minddrain;

import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.os.IBinder;

public class BlockingService extends Service {

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        new Thread(() -> {
            while (true) {
                checkAndBlockApps();
                try { Thread.sleep(5000); } catch (InterruptedException e) {}
            }
        }).start();
        return START_STICKY;
    }

    private void checkAndBlockApps() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        long time = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(time - 10000, time);

        // Example: loop through apps and block if usage >= limit in Strict mode
        // Redirect to BlockedActivity if needed
    }
}
