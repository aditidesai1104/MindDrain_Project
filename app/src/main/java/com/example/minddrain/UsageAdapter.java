package com.example.minddrain;

import android.content.Context;
import android.graphics.PorterDuff;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class UsageAdapter extends RecyclerView.Adapter<UsageAdapter.ViewHolder> {

    private final Context context;
    private final List<AppUsageModel> appUsageList;

    public UsageAdapter(Context context, List<AppUsageModel> appUsageList) {
        this.context = context;
        this.appUsageList = appUsageList;
    }

    @NonNull
    @Override
    public UsageAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.image_usage, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UsageAdapter.ViewHolder holder, int position) {
        AppUsageModel model = appUsageList.get(position);

        holder.appIcon.setImageDrawable(model.getAppIcon());
        holder.appName.setText(model.getAppName());
        holder.usageTime.setText(formatTime(model.getTotalTimeInMs()));

        // 24 hrs in ms
        long maxMillis = 24 * 60 * 60 * 1000L;
        int percent = (int) ((model.getTotalTimeInMs() * 100) / maxMillis);
        if (percent > 100) percent = 100;  // Clamp at 100%

        holder.progressUsage.setMax(100);
        holder.progressUsage.setProgress(percent);

        holder.progressUsage.getProgressDrawable().setColorFilter(
                context.getResources().getColor(android.R.color.holo_green_light),
                PorterDuff.Mode.SRC_IN
        );
    }

    @Override
    public int getItemCount() {
        return appUsageList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView appIcon;
        TextView appName, usageTime;
        ProgressBar progressUsage;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.appIcon);
            appName = itemView.findViewById(R.id.appName);
            usageTime = itemView.findViewById(R.id.usageTimeText);
            progressUsage = itemView.findViewById(R.id.progressBar);
        }
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        minutes %= 60;
        seconds %= 60;
        if (hours > 0) return hours + "h " + minutes + "m";
        else if (minutes > 0) return minutes + "m " + seconds + "s";
        else return seconds + "s";
    }
}
