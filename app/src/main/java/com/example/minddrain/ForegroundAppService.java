package com.example.minddrain;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class ForegroundAppService extends Service {

    public static final String EXTRA_LIMIT_MILLIS = "LIMIT_MILLIS";
    private static final String CHANNEL_ID = "timer_channel";

    private FloatingTimer floatingTimer;
    private CountDownTimer countDownTimer;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        long millis = 0;
        if (intent != null) {
            millis = intent.getLongExtra(EXTRA_LIMIT_MILLIS, 0);
        }

        if (millis <= 0) {
            stopSelf();
            return START_NOT_STICKY;
        }

        // Start Foreground Service
        startForegroundServiceWithNotification();

        // Create floating timer overlay
        floatingTimer = new FloatingTimer(this);

        // Start countdown
        countDownTimer = new CountDownTimer(millis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int minutes = (int) (millisUntilFinished / 1000 / 60);
                int seconds = (int) ((millisUntilFinished / 1000) % 60);
                String timeText = String.format("%02d:%02d", minutes, seconds);
                floatingTimer.updateTimerText(timeText);
            }

            @Override
            public void onFinish() {
                floatingTimer.showTimeUpMessage("TIME UP");
                stopSelf();
            }
        }.start();

        floatingTimer.show();
        return START_STICKY;
    }

    private void startForegroundServiceWithNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Timer Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("MindDrain Timer")
                .setContentText("Countdown running…")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .build();

        startForeground(1, notification);
    }

    @Override
    public void onDestroy() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        if (floatingTimer != null) {
            floatingTimer.remove();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Not bindable
    }
}
