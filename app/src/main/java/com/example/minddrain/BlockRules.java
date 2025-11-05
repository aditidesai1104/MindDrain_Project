package com.example.minddrain;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

public class BlockRules {
    private static final String SP = "block_rules_sp";
    private static final String KEY_BLOCKLIST = "blocklist";
    private static final String KEY_SCHEDULE_START = "sch_start"; // minutes from midnight
    private static final String KEY_SCHEDULE_END = "sch_end";

    private static BlockRules INSTANCE;
    private final SharedPreferences sp;

    private BlockRules(Context ctx) {
        sp = ctx.getSharedPreferences(SP, Context.MODE_PRIVATE);
    }

    public static synchronized BlockRules getInstance(Context ctx) {
        if (INSTANCE == null) INSTANCE = new BlockRules(ctx.getApplicationContext());
        return INSTANCE;
    }

    public void setBlocklist(Set<String> pkgs) {
        sp.edit().putString(KEY_BLOCKLIST, TextUtils.join(",", pkgs)).apply();
    }

    public Set<String> getBlocklist() {
        String joined = sp.getString(KEY_BLOCKLIST, "");
        if (joined == null || joined.isEmpty()) return new HashSet<>();
        return new HashSet<>(Arrays.asList(joined.split(",")));
    }

    public void setSchedule(int startMinutes, int endMinutes) {
        sp.edit().putInt(KEY_SCHEDULE_START, startMinutes).putInt(KEY_SCHEDULE_END, endMinutes).apply();
    }

    public boolean withinScheduleNow() {
        int start = sp.getInt(KEY_SCHEDULE_START, 0);
        int end = sp.getInt(KEY_SCHEDULE_END, 24*60);
        Calendar cal = Calendar.getInstance();
        int now = cal.get(Calendar.HOUR_OF_DAY)*60 + cal.get(Calendar.MINUTE);
        if (start <= end) return now >= start && now <= end; // same day
        // overnight window (e.g., 22:00–06:00)
        return now >= start || now <= end;
    }

    public boolean shouldBlockNow(String packageName) {
        return getBlocklist().contains(packageName) && withinScheduleNow();
    }
}

