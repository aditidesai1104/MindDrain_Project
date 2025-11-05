package com.example.minddrain;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class AppLimitAdapter extends BaseAdapter {

    private Context context;
    private ArrayList<AppLimit> apps;
    private int selectedPosition = -1;

    public AppLimitAdapter(Context context, ArrayList<AppLimit> apps) {
        this.context = context;
        this.apps = apps;
    }

    public void setSelectedPosition(int position) {
        selectedPosition = position;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() { return apps.size(); }

    @Override
    public Object getItem(int position) { return apps.get(position); }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null)
            convertView = LayoutInflater.from(context).inflate(R.layout.item_app_limit, parent, false);

        AppLimit app = apps.get(position);

        ImageView icon = convertView.findViewById(R.id.app_icon);
        TextView name = convertView.findViewById(R.id.app_name);
        TextView dailyLimit = convertView.findViewById(R.id.app_daily_limit);
        TextView hourlyLimit = convertView.findViewById(R.id.app_hourly_limit);
        TextView timeInterval = convertView.findViewById(R.id.app_time_interval);
        TextView blockingLevel = convertView.findViewById(R.id.app_blocking_level);
        TextView startEndTime = convertView.findViewById(R.id.app_time_range);

        icon.setImageDrawable(app.getAppIcon() != null ? app.getAppIcon() :
                context.getResources().getDrawable(R.drawable.ic_default_app, context.getTheme()));
        name.setText(app.getAppName());
        dailyLimit.setText("Daily: " + app.getDailyLimit() + " min");
        hourlyLimit.setText("Hourly: " + app.getHourlyLimit() + " min");
        timeInterval.setText("Interval: " + app.getTimeInterval());
        blockingLevel.setText("Blocking: " + app.getBlockingLevel());
        startEndTime.setText("Start-End: " + app.getStartTime() + " - " + app.getEndTime());

        if (position == selectedPosition) {
            convertView.setBackgroundColor(ContextCompat.getColor(context, R.color.selected_item_bg));
        } else {
            convertView.setBackgroundColor(ContextCompat.getColor(context, android.R.color.transparent));
        }

        return convertView;
    }
}
