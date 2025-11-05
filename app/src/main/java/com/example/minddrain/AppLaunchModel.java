package com.example.minddrain;

import android.graphics.drawable.Drawable;

public class AppLaunchModel {
    private String appName;
    private int launchCount;
    private Drawable appIcon;  // ✅ new field

    public AppLaunchModel(String appName, int launchCount, Drawable appIcon) {
        this.appName = appName;
        this.launchCount = launchCount;
        this.appIcon = appIcon;
    }

    public String getAppName() {
        return appName;
    }

    public int getLaunchCount() {
        return launchCount;
    }

    public Drawable getAppIcon() {   // ✅ getter
        return appIcon;
    }
}
