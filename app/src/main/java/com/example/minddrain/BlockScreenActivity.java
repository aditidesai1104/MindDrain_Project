package com.example.minddrain;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

public class BlockScreenActivity extends AppCompatActivity {

    private static final int REQUEST_CONDITION_SET = 1001;

    private List<AppUsageModel1> allAppsList = new ArrayList<>();
    private List<AppUsageModel1> displayList = new ArrayList<>();
    private RecyclerView recyclerView;
    private EditText searchBar;
    private BlockUsageAdapter adapter;
    private TextView sortOption;
    private BottomNavigationView bottomNav;
    private CalendarView calendarView;
    private LinearLayout calendarContainer;
    private TextView tvToday;
    private ImageView imgLogo;

    private DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_block);

        // --- View initializations ---
        recyclerView = findViewById(R.id.recyclerViewApps);
        searchBar = findViewById(R.id.searchBar);
        sortOption = findViewById(R.id.sortOption);
        bottomNav = findViewById(R.id.bottom_nav);
        calendarView = findViewById(R.id.calendarView);
        calendarContainer = findViewById(R.id.calendarContainer);
        tvToday = findViewById(R.id.tvToday);
        imgLogo = findViewById(R.id.imgLogo);

        // --- Button click listeners ---
        findViewById(R.id.btnScreenTime).setOnClickListener(v -> {
            Intent intent = new Intent(BlockScreenActivity.this, ScreenTime.class);
            startActivity(intent);
        });

        findViewById(R.id.btnAppLaunch).setOnClickListener(v -> {
            Intent intent = new Intent(BlockScreenActivity.this, AppLaunches.class);
            startActivity(intent);
        });

        findViewById(R.id.btnBrowsingTime).setOnClickListener(v -> {
            Intent intent = new Intent(BlockScreenActivity.this, BrowsingTimeActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.btnBlockApp).setOnClickListener(v -> {
            // Optionally avoid opening itself repeatedly
            Toast.makeText(this, "You are already on Block Apps screen", Toast.LENGTH_SHORT).show();
        });

        // --- RecyclerView setup ---
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        databaseReference = FirebaseDatabase.getInstance().getReference("Users");

        adapter = new BlockUsageAdapter(this, displayList, app -> {
            Intent intent = new Intent(BlockScreenActivity.this, ConditionSelectionActivity.class);
            intent.putExtra("APP_NAME", app.getAppName());
            intent.putExtra("PACKAGE_NAME", app.getPackageName());
            startActivityForResult(intent, REQUEST_CONDITION_SET);
        });
        recyclerView.setAdapter(adapter);

        loadLaunchableApps();

        // --- Search filter ---
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filterApps(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        // --- Sort and calendar menu ---
        sortOption.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(BlockScreenActivity.this, v);
            popupMenu.getMenuInflater().inflate(R.menu.sort_menu, popupMenu.getMenu());

            // Add custom items dynamically
            popupMenu.getMenu().add("Show Calendar");
            //popupMenu.getMenu().add("Blocked Apps");

            // Set all menu item text color to black
            for (int i = 0; i < popupMenu.getMenu().size(); i++) {
                SpannableString s = new SpannableString(popupMenu.getMenu().getItem(i).getTitle());
                s.setSpan(new android.text.style.ForegroundColorSpan(getResources().getColor(android.R.color.black)), 0, s.length(), 0);
                popupMenu.getMenu().getItem(i).setTitle(s);
            }

            // Handle menu clicks
            popupMenu.setOnMenuItemClickListener(item -> {
                String title = item.getTitle().toString();

                if (title.equals("Blocked Apps")) {
                    // Open LockModeActivity
                    Intent intent = new Intent(BlockScreenActivity.this, LockModeActivity.class);
                    startActivity(intent);
                    return true;
                } else if (title.equals("Show Calendar")) {
                    // Toggle calendar visibility
                    toggleCalendar();
                    return true;
                }
                return false;
            });

            popupMenu.show();
        });


        // --- Bottom navigation ---
        bottomNav.setSelectedItemId(R.id.nav_analytics);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                return true;
            } else if (id == R.id.nav_modes) {
                startActivity(new Intent(this, StatsActivity.class));
                return true;
            } else if (id == R.id.nav_analytics) {
                return true;
            }
            return false;
        });

        tvToday.setOnClickListener(v -> toggleCalendar());
        imgLogo.setOnClickListener(v -> showBottomMenu());

        // --- Usage stats permission ---
        if (!hasUsageStatsPermission()) {
            requestUsageStatsPermission();
        } else {
            startService(new Intent(this, UsageTrackingService.class));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CONDITION_SET && resultCode == RESULT_OK && data != null) {
            String packageName = data.getStringExtra("PACKAGE_NAME");
            String condition = data.getStringExtra("CONDITION");

            if (packageName != null && condition != null) {
                String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

                databaseReference.child(userId).child(packageName).setValue(condition)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Lock condition set for " + packageName, Toast.LENGTH_SHORT).show();
                            showBlockedApps();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(this, "Failed to save lock condition", Toast.LENGTH_SHORT).show();
                        });
            }
        }
    }

    private void showBlockedApps() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        databaseReference.child(userId).get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                displayList.clear();
                for (AppUsageModel1 app : allAppsList) {
                    if (task.getResult().hasChild(app.getPackageName())) {
                        displayList.add(app);
                    }
                }
                adapter.notifyDataSetChanged();

                if (displayList.isEmpty()) {
                    Toast.makeText(this, "No blocked apps set", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Showing blocked apps only", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Could not load blocked apps", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleCalendar() {
        if (calendarContainer.getVisibility() == View.GONE) {
            calendarContainer.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Calendar opened", Toast.LENGTH_SHORT).show();
        } else {
            calendarContainer.setVisibility(View.GONE);
            Toast.makeText(this, "Calendar hidden", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadLaunchableApps() {
        allAppsList.clear();
        PackageManager pm = getPackageManager();
        List<ResolveInfo> launchableApps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER), 0
        );

        for (ResolveInfo ri : launchableApps) {
            try {
                String packageName = ri.activityInfo.packageName;
                String label = ri.loadLabel(pm).toString();
                Drawable icon = ri.loadIcon(pm);
                allAppsList.add(new AppUsageModel1(packageName, label, icon, 0L));
            } catch (Exception ignored) {}
        }

        allAppsList.sort((a, b) -> a.getAppName().compareToIgnoreCase(b.getAppName()));

        displayList.clear();
        displayList.addAll(allAppsList);
        adapter.notifyDataSetChanged();
    }

    private void filterApps(String query) {
        displayList.clear();
        for (AppUsageModel1 app : allAppsList) {
            if (app.getAppName().toLowerCase().contains(query.toLowerCase())) {
                displayList.add(app);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private boolean hasUsageStatsPermission() {
        try {
            AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void requestUsageStatsPermission() {
        Toast.makeText(this, "Please grant Usage Access permission", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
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
}
