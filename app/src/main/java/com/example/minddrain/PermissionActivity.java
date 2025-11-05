package com.example.minddrain;

import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.minddrain.databinding.ActivityPermissionBinding;

public class PermissionActivity extends AppCompatActivity {

    private @NonNull ActivityPermissionBinding binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPermissionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        updateUi();

        binding.btnUsage.setOnClickListener(v -> openUsageAccess());
        binding.btnAcc.setOnClickListener(v -> openAccessibility());
        binding.btnOverlay.setOnClickListener(v -> openOverlay());
        binding.btnContinue.setOnClickListener(v -> {
            startNextScreenIfPermissionsGranted();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUi();
    }

    private void updateUi() {
        boolean usageOk = hasUsageStatsPermission(this);
        boolean accOk = isAccessibilityEnabled(this, "com.example.minddrain.ForegroundAppService");
        boolean overlayOk = hasOverlayPermission(this);

        binding.txtUsageStatus.setText(usageOk ? "Granted" : "Required");
        binding.txtAccStatus.setText(accOk ? "Enabled" : "Required");
        binding.txtOverlayStatus.setText(overlayOk ? "Granted" : "Optional (overlay)");

        binding.btnContinue.setEnabled(usageOk && accOk); // overlay optional

        if (!usageOk) Toast.makeText(this, "Enable Usage Access", Toast.LENGTH_SHORT).show();
        if (!accOk) Toast.makeText(this, "Enable Accessibility", Toast.LENGTH_SHORT).show();
    }

    private void startNextScreenIfPermissionsGranted() {
        boolean usageOk = hasUsageStatsPermission(this);
        boolean accOk = isAccessibilityEnabled(this, "com.example.minddrain.ForegroundAppService");

        if (usageOk && accOk) {
            // Permissions ok, start Login or Main screen
            startActivity(new Intent(this, Login.class));
            finish();
        } else {
            Toast.makeText(this, "Permissions required to continue", Toast.LENGTH_SHORT).show();
        }
    }

    public static boolean hasUsageStatsPermission(Context context) {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow("android:get_usage_stats",
                android.os.Process.myUid(), context.getPackageName());
        if (mode == AppOpsManager.MODE_DEFAULT) {
            return (context.checkCallingOrSelfPermission("android.permission.PACKAGE_USAGE_STATS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED);
        }
        return (mode == AppOpsManager.MODE_ALLOWED);
    }

    public static boolean isAccessibilityEnabled(Context ctx, String serviceClassName) {
        try {
            int enabled = Settings.Secure.getInt(ctx.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED);
            if (enabled == 1) {
                String settingValue = Settings.Secure.getString(
                        ctx.getContentResolver(),
                        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                );
                if (settingValue != null) {
                    String expectedService = new ComponentName(ctx.getPackageName(), serviceClassName).flattenToString();
                    return settingValue.toLowerCase().contains(expectedService.toLowerCase());
                }
            }
        } catch (Settings.SettingNotFoundException ignored) {}
        return false;
    }

    public static boolean hasOverlayPermission(Context ctx) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(ctx);
    }

    private void openUsageAccess() {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        startActivity(intent);
        Toast.makeText(this, "Find 'MindDrain' and enable Usage Access", Toast.LENGTH_LONG).show();
    }

    private void openAccessibility() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        startActivity(intent);
        Toast.makeText(this, "Enable Accessibility for 'MindDrain'", Toast.LENGTH_LONG).show();
    }

    private void openOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            Toast.makeText(this, "Enable overlay permission for 'MindDrain'", Toast.LENGTH_LONG).show();
        }
    }
}
