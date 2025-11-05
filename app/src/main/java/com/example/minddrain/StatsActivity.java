package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.CalendarView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class StatsActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private LinearLayout brainStateContainer;
    private TextView tvSelectedDate, tvTotalTime, tvTopAppName;
    private ImageView imgBrainState, ivMenu, imgTopApp;
    private UsageStatsManager usageStatsManager;
    private PackageManager packageManager;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        // Views initialization
        calendarView = findViewById(R.id.calendarView);
        brainStateContainer = findViewById(R.id.brainDayContainer);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        imgBrainState = findViewById(R.id.imgBrainState);
        ivMenu = findViewById(R.id.ivMenu);
        imgTopApp = findViewById(R.id.imgTopApp);
        tvTopAppName = findViewById(R.id.tvTopAppName);

        usageStatsManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        packageManager = getPackageManager();

        // Menu icon -> open bottom sheet
        ivMenu.setOnClickListener(v -> showBottomMenu());

        // Calendar day change listener
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            // Populate brain states for the month of the selected date
            populateBrainStatesWithMonthFor(year, month);

            // Update daily stats for selected day
            DayStats stats = getUsageForDay(year, month + 1, dayOfMonth);
            showDailyStats(stats);
        });

        // Initialize brain scroll for current month
        Calendar today = Calendar.getInstance();
        populateBrainStatesWithMonthFor(today.get(Calendar.YEAR), today.get(Calendar.MONTH));

        // Show today stats
        DayStats stats = getUsageForDay(today.get(Calendar.YEAR),
                today.get(Calendar.MONTH) + 1,
                today.get(Calendar.DAY_OF_MONTH));
        showDailyStats(stats);

        // Bottom navigation setup
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setSelectedItemId(R.id.nav_modes);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_modes) {
                return true;
            } else if (id == R.id.nav_analytics) {
                startActivity(new Intent(this, ScreenTime.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_settings) {
                showBottomMenu();
                return true;
            }
            return false;
        });
    }

    private void showBottomMenu() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        bottomSheetDialog.setContentView(R.layout.bottom_sheet_menu);

        LinearLayout btnRate = bottomSheetDialog.findViewById(R.id.btnRate);
        LinearLayout btnShare = bottomSheetDialog.findViewById(R.id.btnShare);
        LinearLayout btnHelp = bottomSheetDialog.findViewById(R.id.btnHelp);
        LinearLayout btnFeedback = bottomSheetDialog.findViewById(R.id.btnFeedback);
        LinearLayout btnAbout = bottomSheetDialog.findViewById(R.id.btnAbout);
        Switch switchDarkMode = bottomSheetDialog.findViewById(R.id.switchDarkMode);

        if (btnRate != null)
            btnRate.setOnClickListener(v -> {
                Intent rateIntent = new Intent(Intent.ACTION_VIEW);
                rateIntent.setData(Uri.parse("market://details?id=" + getPackageName()));
                startActivity(rateIntent);
            });

        if (btnShare != null)
            btnShare.setOnClickListener(v -> {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check out MindDrain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, "Download MindDrain: https://play.google.com/store/apps/details?id=" + getPackageName());
                startActivity(Intent.createChooser(shareIntent, "Share via"));
            });

        if (btnHelp != null) btnHelp.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));
        if (btnFeedback != null) btnFeedback.setOnClickListener(v -> startActivity(new Intent(this, FeedbackActivity.class)));
        if (btnAbout != null) btnAbout.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));

        if (switchDarkMode != null) {
            int currentMode = AppCompatDelegate.getDefaultNightMode();
            switchDarkMode.setChecked(currentMode == AppCompatDelegate.MODE_NIGHT_YES);

            switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                else AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                recreate();
            });
        }

        bottomSheetDialog.show();
    }

    private DayStats getUsageForDay(int year, int month, int day) {
        Calendar start = Calendar.getInstance();
        start.set(year, month - 1, day, 0, 0, 0);
        start.set(Calendar.MILLISECOND, 0);
        Calendar end = Calendar.getInstance();
        end.set(year, month - 1, day, 23, 59, 59);
        end.set(Calendar.MILLISECOND, 999);

        UsageEvents events = usageStatsManager.queryEvents(start.getTimeInMillis(), end.getTimeInMillis());
        UsageEvents.Event event = new UsageEvents.Event();

        Map<String, Long> usageMap = new HashMap<>();
        Map<String, Long> lastResumeMap = new HashMap<>();

        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            String pkg = event.getPackageName();
            if (pkg == null) continue;
            if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED)
                lastResumeMap.put(pkg, event.getTimeStamp());
            else if (event.getEventType() == UsageEvents.Event.ACTIVITY_PAUSED)
                if (lastResumeMap.containsKey(pkg)) {
                    long duration = event.getTimeStamp() - lastResumeMap.get(pkg);
                    usageMap.put(pkg, usageMap.getOrDefault(pkg, 0L) + duration);
                    lastResumeMap.remove(pkg);
                }
        }

        long now = System.currentTimeMillis();
        for (String pkg : lastResumeMap.keySet())
            usageMap.put(pkg, usageMap.getOrDefault(pkg, 0L) + (isToday(year, month, day) ? now - lastResumeMap.get(pkg) : 0));

        long totalTime = 0;
        String topApp = "--";
        long maxTime = 0;
        for (Map.Entry<String, Long> entry : usageMap.entrySet()) {
            long time = entry.getValue();
            totalTime += time;
            if (time > maxTime) {
                maxTime = time;
                topApp = entry.getKey();
            }
        }

        String dateStr = year + "-" + month + "-" + day;
        return new DayStats(totalTime, topApp, dateStr);
    }

    private boolean isToday(int year, int month, int day) {
        Calendar today = Calendar.getInstance();
        return today.get(Calendar.YEAR) == year &&
                (today.get(Calendar.MONTH) + 1) == month &&
                today.get(Calendar.DAY_OF_MONTH) == day;
    }

    private void showDailyStats(DayStats stats) {
        tvSelectedDate.setText("Stats for " + stats.date);
        tvTotalTime.setText("Total Screen Time: " + formatTime(stats.totalTime));

        try {
            ApplicationInfo info = packageManager.getApplicationInfo(stats.biggestOffender, 0);
            String appName = (String) packageManager.getApplicationLabel(info);
            imgTopApp.setImageDrawable(packageManager.getApplicationIcon(info));
            tvTopAppName.setText(appName);
        } catch (PackageManager.NameNotFoundException e) {
            imgTopApp.setImageResource(R.drawable.ic_default_app);
            tvTopAppName.setText("--");
        }

        long percentUsed = (stats.totalTime * 100) / TimeUnit.HOURS.toMillis(24);
        if (percentUsed < 30) imgBrainState.setImageResource(R.drawable.brain_good);
        else if (percentUsed < 70) imgBrainState.setImageResource(R.drawable.brain_medium);
        else imgBrainState.setImageResource(R.drawable.brain_bad);
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        minutes %= 60;
        seconds %= 60;
        if (hours > 0) return hours + "h " + minutes + "m";
        else if (minutes > 0) return minutes + "m " + seconds + "s";
        else return seconds + "s";
    }

    private void populateBrainStatesWithMonthFor(int year, int month) {
        brainStateContainer.removeAllViews();

        Calendar temp = Calendar.getInstance();
        temp.set(year, month, 1);

        Calendar today = Calendar.getInstance();
        int maxDays;

        if (temp.after(today)) {
            // Future month → empty
            return;
        } else if (today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month) {
            // Current month → show up to today
            maxDays = today.get(Calendar.DAY_OF_MONTH);
        } else {
            // Past month → show all days
            maxDays = temp.getActualMaximum(Calendar.DAY_OF_MONTH);
        }

        for (int day = 1; day <= maxDays; day++) {
            DayStats stats = getUsageForDay(year, month + 1, day);

            LinearLayout dayLayout = new LinearLayout(this);
            dayLayout.setOrientation(LinearLayout.VERTICAL);
            dayLayout.setGravity(android.view.Gravity.CENTER);

            ImageView img = new ImageView(this);
            long percentUsed = (stats.totalTime * 100) / TimeUnit.HOURS.toMillis(24);
            if (percentUsed < 30) img.setImageResource(R.drawable.brain_good);
            else if (percentUsed < 70) img.setImageResource(R.drawable.brain_medium);
            else img.setImageResource(R.drawable.brain_bad);

            LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(120, 120);
            imgLp.setMargins(10, 0, 10, 0);
            img.setLayoutParams(imgLp);

            TextView tvDay = new TextView(this);
            tvDay.setText(String.valueOf(day));
            tvDay.setTextSize(12f);
            tvDay.setTextColor(getResources().getColor(android.R.color.black));
            tvDay.setGravity(android.view.Gravity.CENTER);

            dayLayout.addView(img);
            dayLayout.addView(tvDay);

            int finalYear = year, finalMonth = month + 1, finalDay = day;
            dayLayout.setOnClickListener(v -> showDailyStats(getUsageForDay(finalYear, finalMonth, finalDay)));

            brainStateContainer.addView(dayLayout);
        }
    }

    private static class DayStats {
        long totalTime;
        String biggestOffender;
        String date;

        DayStats(long totalTime, String biggestOffender, String date) {
            this.totalTime = totalTime;
            this.biggestOffender = biggestOffender;
            this.date = date;
        }
    }
}
