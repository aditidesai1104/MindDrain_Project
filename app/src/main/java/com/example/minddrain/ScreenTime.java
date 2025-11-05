package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ScreenTime extends AppCompatActivity {

    private ProgressBar totalProgress;
    private TextView totalTimeText;
    private ImageView imgBrain;
    private RecyclerView recyclerView;

    private PackageManager packageManager;

    // --- Added for Calendar & Bottom Menu ---
    private LinearLayout calendarContainer;
    private CalendarView calendarView;
    private TextView tvToday;
    private ImageView ivMenu;
    // -----------------------------------------

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_screentime);

        totalProgress = findViewById(R.id.progressHorizontal);
        totalTimeText = findViewById(R.id.tvTotalScreenTime);
        imgBrain = findViewById(R.id.imgTotalScreenTime);
        recyclerView = findViewById(R.id.rvAppUsage);

        // --- Added Views for Calendar & Menu ---
        tvToday = findViewById(R.id.tvToday);
        calendarContainer = findViewById(R.id.calendarContainer);
        ivMenu = findViewById(R.id.ivMenu);

        if (tvToday != null) {
            tvToday.setOnClickListener(v -> toggleCalendarVisibility());
        }
        if (ivMenu != null) {
            ivMenu.setOnClickListener(v -> showBottomMenu());
        }
        // ----------------------------------------

        findViewById(R.id.btnScreenTime).setOnClickListener(v -> {
            Intent intent = new Intent(ScreenTime.this, ScreenTime.class);
            startActivity(intent);
        });

        findViewById(R.id.btnAppLaunch).setOnClickListener(v -> {
            Intent intent = new Intent(ScreenTime.this, AppLaunches.class);
            startActivity(intent);
        });

        findViewById(R.id.btnBrowsingTime).setOnClickListener(v -> {
            Intent intent = new Intent(ScreenTime.this, BrowsingTimeActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.btnBlockApp).setOnClickListener(v -> {
            Intent intent = new Intent(ScreenTime.this, BlockScreenActivity.class);
            startActivity(intent);
        });

        packageManager = getPackageManager();

        if (!hasUsageStatsPermission()) {
            requestUsageStatsPermission();
        } else {
            loadTodayUsage();
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setSelectedItemId(R.id.nav_analytics); // Highlight the correct nav item

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                return true;
            } else if (id == R.id.nav_modes) {
                startActivity(new Intent(this, StatsActivity.class));
                return true;
            } else if (id == R.id.nav_analytics) {
                // Stay on this screen
                return true;
            }
            return false;
        });
    }

    // --- Calendar toggle ---
    private void toggleCalendarVisibility() {
        if (calendarContainer.getVisibility() == LinearLayout.GONE) {
            if (calendarView == null) {
                calendarView = new CalendarView(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                calendarView.setLayoutParams(lp);
                calendarView.setDate(System.currentTimeMillis(), false, true);

                // Set calendar background color if needed (optional)
                calendarView.setBackgroundColor(getResources().getColor(android.R.color.white)); // or black if you want black bg

                // Set text appearance for black text color on API 23+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                    calendarView.setDateTextAppearance(R.style.CustomCalendarDateText);

                calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) ->
                        Toast.makeText(this, "Selected: " + dayOfMonth + "/" + (month + 1) + "/" + year, Toast.LENGTH_SHORT).show()
                );

                calendarContainer.addView(calendarView);
            }
            calendarContainer.setVisibility(LinearLayout.VISIBLE);
        } else {
            calendarContainer.setVisibility(LinearLayout.GONE);
        }
    }


    // --- Bottom Menu ---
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
                if (isChecked) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    Toast.makeText(this, "Dark Mode Enabled", Toast.LENGTH_SHORT).show();
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    Toast.makeText(this, "Light Mode Enabled", Toast.LENGTH_SHORT).show();
                }
                recreate();
            });
        }

        bottomSheetDialog.show();
    }
    // ----------------------

    // --- Permission helpers ---
    private boolean hasUsageStatsPermission() {
        try {
            AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            ApplicationInfo info = getPackageManager().getApplicationInfo(getPackageName(), 0);
            int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, info.uid, info.packageName);
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void requestUsageStatsPermission() {
        Toast.makeText(this, "Please grant Usage Access", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
    }

    // --- Load app usage ---
    private void loadTodayUsage() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return;

        Calendar cal = Calendar.getInstance();
        long endTime = cal.getTimeInMillis();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long startTime = cal.getTimeInMillis();

        UsageEvents events = usm.queryEvents(startTime, endTime);
        UsageEvents.Event event = new UsageEvents.Event();

        Map<String, Long> usageMap = new HashMap<>();
        Map<String, Long> lastResumeMap = new HashMap<>();

        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            String pkg = event.getPackageName();
            if (pkg == null) continue;

            if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                lastResumeMap.put(pkg, event.getTimeStamp());
            } else if (event.getEventType() == UsageEvents.Event.ACTIVITY_PAUSED) {
                if (lastResumeMap.containsKey(pkg)) {
                    long duration = event.getTimeStamp() - lastResumeMap.get(pkg);
                    usageMap.put(pkg, usageMap.getOrDefault(pkg, 0L) + duration);
                    lastResumeMap.remove(pkg);
                }
            }
        }

        long now = System.currentTimeMillis();
        for (String pkg : lastResumeMap.keySet()) {
            long duration = now - lastResumeMap.get(pkg);
            usageMap.put(pkg, usageMap.getOrDefault(pkg, 0L) + duration);
        }

        long totalTime = 0;
        List<AppUsageModel> appUsageList = new ArrayList<>();
        long maxAppUsage = 0;

        for (String pkg : usageMap.keySet()) {
            long time = usageMap.get(pkg);
            if (time <= 0) continue;

            try {
                ApplicationInfo appInfo = packageManager.getApplicationInfo(pkg, 0);
                String appName = packageManager.getApplicationLabel(appInfo).toString();
                Drawable icon = packageManager.getApplicationIcon(appInfo);
                appUsageList.add(new AppUsageModel(pkg, appName, icon, time));
                totalTime += time;
                if (time > maxAppUsage) maxAppUsage = time;

            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
            }
        }

        Collections.sort(appUsageList, (a, b) -> Long.compare(b.getTotalTimeInMs(), a.getTotalTimeInMs()));

        totalTimeText.setText("Screen Time: " + formatTime(totalTime));
        updateTotalProgress(totalTime);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new UsageAdapter(this, appUsageList));
    }

    // --- ProgressBar and brain icon ---
    private void updateTotalProgress(long totalTime) {
        long maxTime = TimeUnit.HOURS.toMillis(24);
        totalProgress.setMax(100);

        int percentUsed = (int) ((totalTime * 100) / maxTime);
        int progressPercent = 100 - percentUsed;
        if (progressPercent < 0) progressPercent = 0;

        totalProgress.setProgress(progressPercent);

        totalProgress.getProgressDrawable().setColorFilter(
                getResources().getColor(android.R.color.holo_green_light),
                PorterDuff.Mode.SRC_IN
        );

        if (percentUsed < 30) imgBrain.setImageResource(R.drawable.brain_good);
        else if (percentUsed < 70) imgBrain.setImageResource(R.drawable.brain_medium);
        else imgBrain.setImageResource(R.drawable.brain_bad);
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
}
