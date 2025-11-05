package com.example.minddrain;

import android.graphics.drawable.Drawable;

public class AppUsageModel1 {
    private String packageName;
    private String appName;
    private Drawable icon;
    private long usageTime;

    private int dailyLimit;   // in minutes
    private int hourlyLimit;  // in minutes
    private boolean isBlocked;

    public AppUsageModel1(String packageName, String appName, Drawable icon, long usageTime) {
        this.packageName = packageName;
        this.appName = appName;
        this.icon = icon;
        this.usageTime = usageTime;
        this.dailyLimit = 0;
        this.hourlyLimit = 0;
        this.isBlocked = false;
    }

    public String getPackageName() { return packageName; }
    public String getAppName() { return appName; }
    public Drawable getIcon() { return icon; }
    public long getUsageTime() { return usageTime; }
    public void setUsageTime(long usageTime) { this.usageTime = usageTime; }

    public int getDailyLimit() { return dailyLimit; }
    public void setDailyLimit(int dailyLimit) { this.dailyLimit = dailyLimit; }

    public int getHourlyLimit() { return hourlyLimit; }
    public void setHourlyLimit(int hourlyLimit) { this.hourlyLimit = hourlyLimit; }

    public boolean isBlocked() { return isBlocked; }
    public void setBlocked(boolean blocked) { this.isBlocked = blocked; }

    public Drawable getAppIcon() {
        return icon;
    }
}
