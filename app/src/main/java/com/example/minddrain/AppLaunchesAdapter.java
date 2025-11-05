package com.example.minddrain;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AppLaunchesAdapter extends RecyclerView.Adapter<AppLaunchesAdapter.ViewHolder> {

    private List<AppLaunchModel> appList;

    public AppLaunchesAdapter(List<AppLaunchModel> appList) {
        this.appList = appList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app_launch, parent, false);  // ✅ your item layout
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppLaunchModel app = appList.get(position);
        holder.appName.setText(app.getAppName());
        holder.launchCount.setText("Launches: " + app.getLaunchCount());
        holder.appIcon.setImageDrawable(app.getAppIcon()); // ✅ set logo
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView appName, launchCount;
        ImageView appIcon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            appName = itemView.findViewById(R.id.appName);
            launchCount = itemView.findViewById(R.id.appLaunchCount);
            appIcon = itemView.findViewById(R.id.appIcon); // ✅ reference
        }
    }
}
