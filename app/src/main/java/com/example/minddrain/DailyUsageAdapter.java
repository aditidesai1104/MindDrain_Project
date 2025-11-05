package com.example.minddrain;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DailyUsageAdapter extends RecyclerView.Adapter<DailyUsageAdapter.ViewHolder> {

    private Context context;
    private List<DailyUsageModel> dailyList;

    public DailyUsageAdapter(Context context, List<DailyUsageModel> dailyList) {
        this.context = context;
        this.dailyList = dailyList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_daily_usage, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DailyUsageModel model = dailyList.get(position);
        holder.tvDate.setText(model.getDate());
        holder.tvUsage.setText(model.getUsageTime());
        holder.imgBrain.setImageResource(model.getBrainIcon());
    }

    @Override
    public int getItemCount() {
        return dailyList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvUsage;
        ImageView imgBrain;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvUsage = itemView.findViewById(R.id.tvUsage);
            imgBrain = itemView.findViewById(R.id.imgBrainState);
        }
    }
}
