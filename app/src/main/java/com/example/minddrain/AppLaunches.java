package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class AppLaunches extends AppCompatActivity {

    private static final int USAGE_STATS_PERMISSION_CODE = 1001;

    private TextView launchCountTextView;
    private RecyclerView recyclerView;
    private AppLaunchesAdapter adapter;
    private List<AppLaunchModel> appLaunchList;

    // ✅ For calendar feature
    private LinearLayout calendarContainer;
    private CalendarView calendarView;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_applaunch);

        launchCountTextView = findViewById(R.id.launchCount);
        recyclerView = findViewById(R.id.recyclerViewApps);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // ✅ Calendar container (must exist in your layout)
        calendarContainer = findViewById(R.id.calendarContainer);

        // Setup tab button click listeners
        findViewById(R.id.btnScreenTime).setOnClickListener(v -> {
            startActivity(new Intent(AppLaunches.this, ScreenTime.class));
        });

        findViewById(R.id.btnBrowsingTime).setOnClickListener(v -> {
            startActivity(new Intent(AppLaunches.this, BrowsingTimeActivity.class));
        });

        findViewById(R.id.btnBlockApp).setOnClickListener(v -> {
            startActivity(new Intent(AppLaunches.this, BlockScreenActivity.class));
        });

        // ✅ Today button to toggle calendar
        findViewById(R.id.tvToday).setOnClickListener(v -> toggleCalendarVisibility());

        // ✅ Menu button to open BottomSheet
        findViewById(R.id.ivMenu).setOnClickListener(v -> showBottomMenu());

        if (!hasUsageStatsPermission()) {
            requestUsageStatsPermission();
        } else {
            loadUsageStats();
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setSelectedItemId(R.id.nav_analytics); // Highlight the correct nav item

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                return true;
            } else if (id == R.id.nav_modes) {
                startActivity(new Intent(this,StatsActivity.class));
                return true;
            } else if (id == R.id.nav_analytics) {
                // Stay on this screen
                return true;
            }
            return false;
        });
    }

    // ✅ Bottom sheet menu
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

        if (btnHelp != null)
            btnHelp.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));

        if (btnFeedback != null)
            btnFeedback.setOnClickListener(v -> startActivity(new Intent(this, FeedbackActivity.class)));

        if (btnAbout != null)
            btnAbout.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));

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
                bottomSheetDialog.dismiss();
                recreate();
            });
        }

        bottomSheetDialog.show();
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

    private boolean hasUsageStatsPermission() {
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long time = System.currentTimeMillis();
            List<android.app.usage.UsageStats> stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    time - 86400000,
                    time
            );
            return stats != null && !stats.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private void requestUsageStatsPermission() {
        Toast.makeText(this, "Please grant Usage Access Permission", Toast.LENGTH_LONG).show();
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        startActivityForResult(intent, USAGE_STATS_PERMISSION_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == USAGE_STATS_PERMISSION_CODE) {
            if (hasUsageStatsPermission()) {
                loadUsageStats();
            } else {
                Toast.makeText(this, "Permission not granted, cannot display data", Toast.LENGTH_LONG).show();
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void loadUsageStats() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long startTime = calendar.getTimeInMillis();

        long endTime = System.currentTimeMillis();

        UsageEvents usageEvents = usm.queryEvents(startTime, endTime);
        UsageEvents.Event event = new UsageEvents.Event();

        Map<String, Integer> launchesPerApp = new TreeMap<>();
        int totalLaunches = 0;

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                String pkg = event.getPackageName();
                if (!isUserApp(pkg)) continue;

                int currentCount = launchesPerApp.getOrDefault(pkg, 0);
                launchesPerApp.put(pkg, currentCount + 1);
                totalLaunches++;
            }
        }

        appLaunchList = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : launchesPerApp.entrySet()) {
            String pkg = entry.getKey();
            String appName = getAppNameFromPackage(pkg);
            Drawable appIcon = getAppIconFromPackage(pkg);
            appLaunchList.add(new AppLaunchModel(appName, entry.getValue(), appIcon));
        }

        appLaunchList.sort((a, b) -> Integer.compare(b.getLaunchCount(), a.getLaunchCount()));

        launchCountTextView.setText("Total Launch Count: " + totalLaunches);
        adapter = new AppLaunchesAdapter(appLaunchList);
        recyclerView.setAdapter(adapter);
    }

    private String getAppNameFromPackage(String packageName) {
        try {
            return getPackageManager().getApplicationLabel(
                    getPackageManager().getApplicationInfo(packageName, 0)
            ).toString();
        } catch (Exception e) {
            return packageName;
        }
    }

    private Drawable getAppIconFromPackage(String packageName) {
        try {
            return getPackageManager().getApplicationIcon(packageName);
        } catch (Exception e) {
            return getDrawable(android.R.drawable.sym_def_app_icon);
        }
    }

    private boolean isUserApp(String packageName) {
        return true;
    }
}
