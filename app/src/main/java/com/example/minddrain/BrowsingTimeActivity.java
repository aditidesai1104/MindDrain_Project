package com.example.minddrain;

import android.annotation.SuppressLint;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class BrowsingTimeActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TimelineAdapter adapter;
    private ArrayList<TimelineEvent> eventList = new ArrayList<>();
    private TextView tvDate;

    // Calendar & Bottom Menu
    private LinearLayout calendarContainer;
    private CalendarView calendarView;
    private TextView tvToday;
    private ImageView ivMenu;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_usage_timeline);

        recyclerView = findViewById(R.id.recyclerTimeline);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TimelineAdapter(eventList);
        recyclerView.setAdapter(adapter);

        tvDate = findViewById(R.id.tvDate);
        String today = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
        tvDate.setText(today);

        // --- Added Calendar & Menu Views ---
        tvToday = findViewById(R.id.tvToday);
        calendarContainer = findViewById(R.id.calendarContainer);
        ivMenu = findViewById(R.id.ivMenu);

        if (tvToday != null) {
            tvToday.setOnClickListener(v -> toggleCalendarVisibility());
        }
        if (ivMenu != null) {
            ivMenu.setOnClickListener(v -> showBottomMenu());
        }
        // -----------------------------------

        findViewById(R.id.btnScreenTime).setOnClickListener(v -> {
            startActivity(new Intent(BrowsingTimeActivity.this, ScreenTime.class));
        });

        findViewById(R.id.btnAppLaunch).setOnClickListener(v -> {
            startActivity(new Intent(BrowsingTimeActivity.this, AppLaunches.class));
        });

        findViewById(R.id.btnBrowsingTime).setOnClickListener(v -> {
            startActivity(new Intent(BrowsingTimeActivity.this, BrowsingTimeActivity.class));
        });

        findViewById(R.id.btnBlockApp).setOnClickListener(v -> {
            startActivity(new Intent(BrowsingTimeActivity.this, BlockScreenActivity.class));
        });

        if (!hasUsageStatsPermission()) {
            requestUsageStatsPermission();
        } else {
            loadUsageTimeline();
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setSelectedItemId(R.id.nav_analytics);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                return true;
            } else if (id == R.id.nav_modes) {
                startActivity(new Intent(this, StatsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_analytics) {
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
                calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) ->
                        Toast.makeText(this,
                                "Selected: " + dayOfMonth + "/" + (month + 1) + "/" + year,
                                Toast.LENGTH_SHORT).show()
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

    // --- Permission helpers ---
    private boolean hasUsageStatsPermission() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void requestUsageStatsPermission() {
        Toast.makeText(this, "Please grant Usage Access", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
    }

    // --- Timeline Loading ---
    private void loadUsageTimeline() {
        eventList.clear();
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);

        long end = System.currentTimeMillis();
        long start = end - (1000L * 60 * 60 * 24); // last 24 hours

        UsageEvents usageEvents = usm.queryEvents(start, end);
        UsageEvents.Event event = new UsageEvents.Event();

        PackageManager pm = getPackageManager();
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());

        Map<String, AggregatedUsage> usageMap = new HashMap<>();
        Map<String, Long> foregroundMap = new HashMap<>();

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event);

            int type = event.getEventType();
            String pkg = event.getPackageName();

            if (type == UsageEvents.Event.MOVE_TO_FOREGROUND || type == UsageEvents.Event.ACTIVITY_RESUMED) {
                foregroundMap.put(pkg, event.getTimeStamp());
            } else if (type == UsageEvents.Event.MOVE_TO_BACKGROUND || type == UsageEvents.Event.ACTIVITY_PAUSED) {
                if (foregroundMap.containsKey(pkg)) {
                    long startTime = foregroundMap.get(pkg);
                    long durationMs = event.getTimeStamp() - startTime;
                    foregroundMap.remove(pkg);

                    try {
                        ApplicationInfo appInfo = pm.getApplicationInfo(pkg, 0);
                        AggregatedUsage usage = usageMap.get(pkg);
                        if (usage == null) {
                            usage = new AggregatedUsage(
                                    pm.getApplicationLabel(appInfo).toString(),
                                    pm.getApplicationIcon(appInfo),
                                    startTime,
                                    durationMs,
                                    1
                            );
                        } else {
                            usage.sessionCount++;
                            usage.totalDuration += durationMs;
                            if (startTime > usage.latestStartTime) {
                                usage.latestStartTime = startTime;
                            }
                        }
                        usageMap.put(pkg, usage);

                    } catch (PackageManager.NameNotFoundException e) {
                        e.printStackTrace();
                    }
                }
            }
        }

        for (AggregatedUsage usage : usageMap.values()) {
            String latestTime = sdf.format(new Date(usage.latestStartTime));
            String totalDuration = formatDuration(usage.totalDuration);
            String countInfo = usage.sessionCount + " times";

            eventList.add(new TimelineEvent(
                    usage.appName,
                    "Last opened at " + latestTime + " | Opened " + countInfo,
                    totalDuration,
                    usage.icon,
                    usage.latestStartTime
            ));
        }

        Collections.sort(eventList, (o1, o2) -> Long.compare(o2.getLatestStartTime(), o1.getLatestStartTime()));
        adapter.notifyDataSetChanged();
    }

    private String formatDuration(long durationMs) {
        long seconds = (durationMs / 1000) % 60;
        long minutes = (durationMs / (1000 * 60)) % 60;
        long hours = durationMs / (1000 * 60 * 60);

        if (hours > 0) {
            return String.format(Locale.getDefault(), "%d hr %d min %d sec", hours, minutes, seconds);
        } else if (minutes > 0) {
            return String.format(Locale.getDefault(), "%d min %d sec", minutes, seconds);
        } else {
            return String.format(Locale.getDefault(), "%d sec", seconds);
        }
    }

    private static class AggregatedUsage {
        String appName;
        Drawable icon;
        long latestStartTime;
        long totalDuration;
        int sessionCount;

        AggregatedUsage(String appName, Drawable icon, long latestStartTime, long totalDuration, int sessionCount) {
            this.appName = appName;
            this.icon = icon;
            this.latestStartTime = latestStartTime;
            this.totalDuration = totalDuration;
            this.sessionCount = sessionCount;
        }
    }

    public static class TimelineEvent {
        private final String appName;
        private final String startTimeText;
        private final String durationText;
        private final Drawable appIcon;
        private final long latestStartTime;

        public TimelineEvent(String appName, String startTimeText, String durationText, Drawable appIcon, long latestStartTime) {
            this.appName = appName;
            this.startTimeText = startTimeText;
            this.durationText = durationText;
            this.appIcon = appIcon;
            this.latestStartTime = latestStartTime;
        }

        public String getAppName() { return appName; }
        public String getStartTimeText() { return startTimeText; }
        public String getDurationText() { return durationText; }
        public Drawable getAppIcon() { return appIcon; }
        public long getLatestStartTime() { return latestStartTime; }
    }

    public static class TimelineAdapter extends RecyclerView.Adapter<TimelineAdapter.ViewHolder> {
        private final ArrayList<TimelineEvent> events;

        public TimelineAdapter(ArrayList<TimelineEvent> events) {
            this.events = events;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.timeline_item, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            TimelineEvent event = events.get(position);
            holder.tvAppName.setText(event.getAppName());
            holder.tvStartTime.setText(event.getStartTimeText());
            holder.tvDuration.setText(event.getDurationText());
            holder.ivIcon.setImageDrawable(event.getAppIcon());
        }

        @Override
        public int getItemCount() {
            return events.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvAppName, tvStartTime, tvDuration;
            ImageView ivIcon;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvAppName = itemView.findViewById(R.id.tvAppName);
                tvStartTime = itemView.findViewById(R.id.tvStartTime);
                tvDuration = itemView.findViewById(R.id.tvDuration);
                ivIcon = itemView.findViewById(R.id.ivIcon);
            }
        }
    }
}
