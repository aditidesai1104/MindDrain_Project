package com.example.minddrain;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class FloatingTimer {

    private final Context context;
    private final WindowManager windowManager;
    private final View floatingView;
    private final TextView timerText;

    public FloatingTimer(Context context) {
        this.context = context;
        windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

        // Inflate layout with TextView
        floatingView = LayoutInflater.from(context).inflate(R.layout.floating_timer_layout, null);
        timerText = floatingView.findViewById(R.id.timerText);
    }

    public void show() {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, // For Android O+
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = 100; // distance from top

        windowManager.addView(floatingView, params);
    }

    public void updateTimerText(String text) {
        timerText.setText(text);
    }

    public void showTimeUpMessage(String msg) {
        timerText.setText(msg);
    }

    public void remove() {
        if (floatingView != null) {
            windowManager.removeView(floatingView);
        }
    }

    public boolean canShowOverlay() {
        return false;
    }
}
