package com.example.minddrain;

import android.graphics.drawable.Drawable;

public class AppUsageModel {
    private String packageName;
    private String appName;
    private Drawable appIcon;
    private long totalTimeInMs;
    private int percent;

    public AppUsageModel(String packageName, String appName, Drawable appIcon, long totalTimeInMs) {
        this.packageName = packageName;
        this.appName = appName;
        this.appIcon = appIcon;
        this.totalTimeInMs = totalTimeInMs;
    }

    public String getPackageName() {
        return packageName;
    }

    public String getAppName() {
        return appName;
    }

    public Drawable getAppIcon() {
        return appIcon;
    }

    public long getTotalTimeInMs() {
        return totalTimeInMs;
    }

    public int getPercent() {
        return percent;
    }

    public void setPercent(int percent) {
        this.percent = percent;
    }
}
