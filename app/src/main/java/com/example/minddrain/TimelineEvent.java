package com.example.minddrain;

import android.graphics.drawable.Drawable;

public class TimelineEvent {
    private String appName;
    private String startTime;
    private String duration;
    private Drawable appIcon;

    public TimelineEvent(String appName, String startTime, String duration, Drawable appIcon) {
        this.appName = appName;
        this.startTime = startTime;
        this.duration = duration;
        this.appIcon = appIcon;
    }

    public String getAppName() { return appName; }
    public String getStartTime() { return startTime; }
    public String getDuration() { return duration; }
    public Drawable getAppIcon() { return appIcon; }
}
