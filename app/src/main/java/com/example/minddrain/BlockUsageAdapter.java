package com.example.minddrain;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BlockUsageAdapter extends RecyclerView.Adapter<BlockUsageAdapter.ViewHolder> {

    private final Context context;
    private final List<AppUsageModel1> appList;
    private final OnAppClickListener onAppClickListener;

    public interface OnAppClickListener {
        void onAppClicked(AppUsageModel1 app);
    }

    public BlockUsageAdapter(Context context, List<AppUsageModel1> appList, OnAppClickListener listener) {
        this.context = context;
        this.appList = appList;
        this.onAppClickListener = listener;
    }

    @NonNull
    @Override
    public BlockUsageAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_blockscreen_app, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppUsageModel1 app = appList.get(position);

        holder.ivAppIcon.setImageDrawable(app.getAppIcon());
        holder.tvAppName.setText(app.getAppName());

        // Show usage limit or block conditions like in the image
        if (app.getDailyLimit() > 0) {
            holder.tvCondition.setText("⏰ " + app.getDailyLimit() + " mins Daily");
        } else if (app.getHourlyLimit() > 0) {
            holder.tvCondition.setText("⏰ " + app.getHourlyLimit() + " mins Per Hour");
        } else if (app.isBlocked()) {
            holder.tvCondition.setText("🚫 Blocked");
        } else {
            holder.tvCondition.setText("");
        }

        // Show/hide lock icon depending on blocked state
        holder.ivLockIcon.setVisibility(app.isBlocked() ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && onAppClickListener != null) {
                onAppClickListener.onAppClicked(appList.get(pos));
            }
        });

        holder.ivLockIcon.setOnClickListener(v -> {
            Intent intent = new Intent(context, ConditionSelectionActivity.class);
            intent.putExtra("APP_NAME", app.getAppName());
            intent.putExtra("PACKAGE_NAME", app.getPackageName());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAppIcon, ivLockIcon;
        TextView tvAppName, tvCondition;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAppIcon = itemView.findViewById(R.id.appIcon);
            ivLockIcon = itemView.findViewById(R.id.lockIcon);
            tvAppName = itemView.findViewById(R.id.appName);
            tvCondition = itemView.findViewById(R.id.appCondition);
        }
    }
}
