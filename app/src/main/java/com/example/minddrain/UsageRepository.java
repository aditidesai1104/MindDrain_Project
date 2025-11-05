package com.example.minddrain;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.*;

public class UsageRepository {

    private final Context appContext;
    private final UsageStatsManager usm;

    public UsageRepository(Context ctx) {
        appContext = ctx.getApplicationContext();
        usm = (UsageStatsManager) appContext.getSystemService(Context.USAGE_STATS_SERVICE);
    }

    public static class DayUsage {
        public String dayLabel;
        public long totalForegroundMs;
        public Map<String, Long> perApp = new HashMap<>();
    }

    public List<DayUsage> getLast7DaysUsage() {
        List<DayUsage> result = new ArrayList<>();
        Calendar calEnd = Calendar.getInstance();
        calEnd.set(Calendar.HOUR_OF_DAY, 23);
        calEnd.set(Calendar.MINUTE, 59);
        calEnd.set(Calendar.SECOND, 59);
        calEnd.set(Calendar.MILLISECOND, 999);

        SimpleDateFormat sdf = new SimpleDateFormat("EEE dd", Locale.getDefault());

        for (int i = 0; i < 7; i++) {
            Calendar calStart = (Calendar) calEnd.clone();
            calStart.add(Calendar.DAY_OF_YEAR, -1);
            List<UsageStats> stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    calStart.getTimeInMillis(),
                    calEnd.getTimeInMillis()
            );

            DayUsage du = new DayUsage();
            du.dayLabel = sdf.format(new Date(calStart.getTimeInMillis()));
            long total = 0L;

            if (stats != null) {
                for (UsageStats s : stats) {
                    long fg = s.getTotalTimeInForeground();
                    if (fg > 0) {
                        total += fg;
                        String pkg = s.getPackageName();
                        Long old = du.perApp.get(pkg);
                        du.perApp.put(pkg, (old == null ? fg : old + fg));
                    }
                }
            }
            du.totalForegroundMs = total;
            result.add(0, du); // reverse to chronological
            calEnd = calStart;
        }
        return result;
    }

    public Map<String, Long> getTodayPerApp() {
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long from = start.getTimeInMillis();
        long to = System.currentTimeMillis();

        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, from, to);
        Map<String, Long> map = new HashMap<>();
        if (stats != null) {
            for (UsageStats s : stats) {
                long fg = s.getTotalTimeInForeground();
                if (fg > 0) {
                    String pkg = s.getPackageName();
                    map.put(pkg, map.getOrDefault(pkg, 0L) + fg);
                }
            }
        }
        return map;
    }
}

