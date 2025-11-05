package com.example.minddrain;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class MainActivity extends AppCompatActivity {

    private ImageView ivMenu, ivBell;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String userId;

    private LinearLayout calendarContainer;
    private CalendarView calendarView;
    private TextView tvToday;

    private TextView tvMonthName;

    @SuppressLint({"NonConstantResourceId", "MissingInflatedId"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize Firebase Auth and DB
        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() != null) {
            userId = mAuth.getCurrentUser().getUid();
            mDatabase = FirebaseDatabase.getInstance().getReference();

            // Load theme preference and apply BEFORE setting content view
            loadThemePreference();
        } else {
            // Default theme before UI load
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }

        setContentView(R.layout.activity_main);

        ivMenu = findViewById(R.id.ivMenu);
        ivBell = findViewById(R.id.ivBell);
        tvToday = findViewById(R.id.tvToday);
        calendarContainer = findViewById(R.id.calendarContainer);
        tvMonthName = findViewById(R.id.tvMonthName);

        ivMenu.setOnClickListener(v -> showBottomMenu());
        ivBell.setOnClickListener(v ->
                Toast.makeText(this, "Notifications clicked", Toast.LENGTH_SHORT).show());

        // Navigation cards setup
        findViewById(R.id.cardScreenTime).setOnClickListener(v -> startActivity(new Intent(this, ScreenTime.class)));
        findViewById(R.id.cardAppLaunch).setOnClickListener(v -> startActivity(new Intent(this, AppLaunches.class)));
        findViewById(R.id.cardAppBrowsing).setOnClickListener(v -> startActivity(new Intent(this, BrowsingTimeActivity.class)));
        findViewById(R.id.cardBlockApp).setOnClickListener(v -> startActivity(new Intent(this, BlockScreenActivity.class)));

        // Toggle calendar visibility on "Today" click
        tvToday.setOnClickListener(v -> toggleCalendarVisibility());

        // Setup Bottom Navigation
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                return true;
            } else if (id == R.id.nav_modes) {
                startActivity(new Intent(this, StatsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_analytics) {
                startActivity(new Intent(this, ScreenTime.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    /**
     * Load theme from Firebase, apply immediately
     */
    private void loadThemePreference() {
        if (mDatabase == null || userId == null) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
            return;
        }
        mDatabase.child("users").child(userId).child("theme")
                .get()
                .addOnSuccessListener(snapshot -> {
                    String theme = snapshot.getValue(String.class);
                    if ("dark".equals(theme)) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    } else if ("light".equals(theme)) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    } else {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    }
                })
                .addOnFailureListener(e -> {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                });
    }

    /**
     * Save dark mode state to Firebase for persistent user preference
     */
    private void saveThemePreference(boolean darkMode) {
        if (userId == null || mDatabase == null) return;
        String theme = darkMode ? "dark" : "light";
        mDatabase.child("users").child(userId).child("theme").setValue(theme);
    }

    /**
     * Show bottom menu with switch for dark mode toggle
     */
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
            // Get current theme and toggle switch accordingly
            int currentMode = AppCompatDelegate.getDefaultNightMode();
            switchDarkMode.setChecked(currentMode == AppCompatDelegate.MODE_NIGHT_YES);

            switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    saveThemePreference(true);
                    Toast.makeText(this, "Dark Mode Enabled", Toast.LENGTH_SHORT).show();
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    saveThemePreference(false);
                    Toast.makeText(this, "Light Mode Enabled", Toast.LENGTH_SHORT).show();
                }
                recreate();
            });
        }

        bottomSheetDialog.show();
    }

    /**
     * Toggle calendar visibility when Today is clicked
     */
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
                calendarView.setBackgroundColor(getResources().getColor(android.R.color.white));

                // Set text appearance for black text color on API 23+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    calendarView.setDateTextAppearance(R.style.CustomCalendarDateText);
                    calendarView.setWeekDayTextAppearance(R.style.CalendarHeaderMonthText);
                }

                // Set month name initially
                java.util.Calendar calendar = java.util.Calendar.getInstance();
                tvMonthName.setText(new java.text.SimpleDateFormat("MMMM yyyy").format(calendar.getTime()));

                calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
                    // Update month name whenever date is selected
                    calendar.set(java.util.Calendar.YEAR, year);
                    calendar.set(java.util.Calendar.MONTH, month);
                    tvMonthName.setText(new java.text.SimpleDateFormat("MMMM yyyy").format(calendar.getTime()));

                    Toast.makeText(this, "Selected: " + dayOfMonth + "/" + (month + 1) + "/" + year, Toast.LENGTH_SHORT).show();
                });

                calendarContainer.addView(calendarView);
            }
            calendarContainer.setVisibility(LinearLayout.VISIBLE);
            tvMonthName.setVisibility(TextView.VISIBLE);
        } else {
            calendarContainer.setVisibility(LinearLayout.GONE);
            tvMonthName.setVisibility(TextView.GONE);
        }
    }

}
