package com.example.minddrain;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Nothing heavy here; AccessibilityService is user-enabled and started by the system.
        Toast.makeText(context, "FocusGuard ready", Toast.LENGTH_SHORT).show();
    }
}
