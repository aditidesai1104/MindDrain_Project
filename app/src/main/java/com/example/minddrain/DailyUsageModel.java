package com.example.minddrain;

public class DailyUsageModel {
    private String date;
    private String usageTime;
    private int brainIcon;

    public DailyUsageModel(String date, String usageTime, int brainIcon) {
        this.date = date;
        this.usageTime = usageTime;
        this.brainIcon = brainIcon;
    }

    public String getDate() { return date; }
    public String getUsageTime() { return usageTime; }
    public int getBrainIcon() { return brainIcon; }
}
