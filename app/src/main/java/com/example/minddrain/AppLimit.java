package com.example.minddrain;

import android.graphics.drawable.Drawable;

public class AppLimit {
    private String appName;
    private String packageName;
    private Drawable appIcon;
    private long dailyLimit;
    private long hourlyLimit;
    private String timeInterval;
    private String blockingLevel;
    private String startTime;
    private String endTime;

    public AppLimit(String appName, String packageName, Drawable appIcon,
                    long dailyLimit, long hourlyLimit, String timeInterval,
                    String blockingLevel, String startTime, String endTime) {
        this.appName = appName;
        this.packageName = packageName;
        this.appIcon = appIcon;
        this.dailyLimit = dailyLimit;
        this.hourlyLimit = hourlyLimit;
        this.timeInterval = timeInterval;
        this.blockingLevel = blockingLevel;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters and Setters
    public String getAppName() { return appName; }
    public String getPackageName() { return packageName; }
    public Drawable getAppIcon() { return appIcon; }
    public long getDailyLimit() { return dailyLimit; }
    public long getHourlyLimit() { return hourlyLimit; }
    public String getTimeInterval() { return timeInterval; }
    public String getBlockingLevel() { return blockingLevel; }
    public void setBlockingLevel(String blockingLevel) { this.blockingLevel = blockingLevel; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public long getUsedTime() {
        return 0;
    }
}
