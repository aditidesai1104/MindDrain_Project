package com.example.minddrain;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.app.PendingIntent;



import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class IntervalAlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "interval_channel";

    @SuppressLint("MissingPermission")
    @Override
    public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("NOTIF_TITLE");   // App Name
        String message = intent.getStringExtra("NOTIF_MESSAGE");
        int notifId = intent.getIntExtra("NOTIF_ID", (int) System.currentTimeMillis());
        String packageName = intent.getStringExtra("PACKAGE_NAME");

        // Get App Icon
        Bitmap largeIcon = null;
        try {
            Drawable icon = context.getPackageManager().getApplicationIcon(packageName);
            if (icon instanceof BitmapDrawable) largeIcon = ((BitmapDrawable) icon).getBitmap();
            else {
                Bitmap bitmap = Bitmap.createBitmap(icon.getIntrinsicWidth(), icon.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                icon.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                icon.draw(canvas);
                largeIcon = bitmap;
            }
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        // Intent to open TimeIntervalActivity
        Intent activityIntent = new Intent(context, TimeIntervalActivity.class);
        activityIntent.putExtra("PACKAGE_NAME", packageName);
        activityIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notifId, activityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        if (largeIcon != null) builder.setLargeIcon(largeIcon);

        NotificationManagerCompat.from(context).notify(notifId, builder.build());
    }
}
