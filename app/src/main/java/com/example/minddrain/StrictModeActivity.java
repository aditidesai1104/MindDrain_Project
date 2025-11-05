package com.example.minddrain;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class StrictModeActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_ENABLE_ADMIN = 1001;

    private RadioButton rbRestrictAll, rbRestrictSpecific;
    private Button btnNext, btnActivate;

    private int step = 1;
    private String restrictionType = null;
    private boolean deviceAdminGranted = false;

    private DevicePolicyManager devicePolicyManager;
    private ComponentName adminComponent;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_strict_mode);

        devicePolicyManager = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, DeviceAdminReceiver.class);

        rbRestrictAll = findViewById(R.id.rbRestrictAll);
        rbRestrictSpecific = findViewById(R.id.rbRestrictSpecific);
        btnNext = findViewById(R.id.btnNext);
        btnActivate = findViewById(R.id.btnActivate);

        btnActivate.setEnabled(false);

        rbRestrictAll.setOnClickListener(v -> restrictionType = "ALL");
        rbRestrictSpecific.setOnClickListener(v -> restrictionType = "SPECIFIC");

        btnNext.setOnClickListener(v -> {
            if (restrictionType == null) {
                Toast.makeText(this, "Please select a restriction type", Toast.LENGTH_SHORT).show();
                return;
            }
            // For simplicity, jump directly to activate device admin step
            openActivateDeviceAdminStep();
            step = 2;
            btnNext.setVisibility(View.GONE);
            btnActivate.setEnabled(deviceAdminGranted);
        });

        btnActivate.setOnClickListener(v -> {
            if (deviceAdminGranted) {
                activateStrictMode();
            } else {
                Toast.makeText(this, "Please activate device admin first", Toast.LENGTH_SHORT).show();
            }
        });

        checkDeviceAdminStatus();
    }

    private void openActivateDeviceAdminStep() {
        findViewById(R.id.restrictionEditingLayout).setVisibility(View.GONE);
        findViewById(R.id.activateDeviceAdminLayout).setVisibility(View.VISIBLE);
    }

    private void checkDeviceAdminStatus() {
        deviceAdminGranted = devicePolicyManager.isAdminActive(adminComponent);
        btnActivate.setEnabled(deviceAdminGranted);
    }

    public void onRequestDeviceAdmin(View view) {
        if (!devicePolicyManager.isAdminActive(adminComponent)) {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Grant permission to enforce restrictions.");
            startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN);
        } else {
            deviceAdminGranted = true;
            btnActivate.setEnabled(true);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_ENABLE_ADMIN) {
            checkDeviceAdminStatus();
        }
    }

    private void activateStrictMode() {
        Toast.makeText(this, "Strict Mode Activated with restriction: " + restrictionType, Toast.LENGTH_SHORT).show();
        finish();
    }
}
