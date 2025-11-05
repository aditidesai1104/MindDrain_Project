package com.example.minddrain;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public class AppUsageHelper {

    public static String getForegroundApp(Context context) {
        UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        long time = System.currentTimeMillis();
        List<UsageStats> appList = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, time - 1000 * 10, time);

        if (appList == null || appList.isEmpty()) return "";

        SortedMap<Long, UsageStats> sortedMap = new TreeMap<>();
        for (UsageStats usageStats : appList) {
            sortedMap.put(usageStats.getLastTimeUsed(), usageStats);
        }
        if (!sortedMap.isEmpty()) {
            return sortedMap.get(sortedMap.lastKey()).getPackageName();
        }
        return "";
    }
}
