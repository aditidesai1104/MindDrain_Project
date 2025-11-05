package com.example.minddrain;

import androidx.annotation.DrawableRes;
import java.util.Locale;

public class DayStats {
    public long totalTime;
    public String biggestOffender;
    public String date;

    public DayStats(long totalTime, String biggestOffender, String date) {
        this.totalTime = totalTime;
        this.biggestOffender = biggestOffender;
        this.date = date;
    }

    public String getFormattedTime() {
        long minutes = totalTime / 60000;
        long hours = minutes / 60;
        minutes %= 60;
        return String.format(Locale.getDefault(), "%02dh %02dm", hours, minutes);
    }

    public String getBrainLabel() {
        long hours = totalTime / 3600000;
        if (hours < 2) return "Good";
        else if (hours < 4) return "Medium";
        else return "Bad";
    }

    @DrawableRes
    public int getBrainIcon() {
        long hours = totalTime / 3600000;
        if (hours < 2) return R.drawable.brain_good;
        else if (hours < 4) return R.drawable.brain_medium;
        else return R.drawable.brain_bad;
    }
}
