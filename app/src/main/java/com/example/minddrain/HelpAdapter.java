package com.example.minddrain;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HelpAdapter extends RecyclerView.Adapter<HelpAdapter.HelpViewHolder> {

    private final List<String> helpItems;
    private final Map<Integer, Boolean> expandedPositions = new HashMap<>();

    // Map of questions to answers
    private final Map<String, String> answersMap = new HashMap<String, String>() {{
        put("Minddrain has stopped working.",
                "This can happen due to app bugs, Android version incompatibilities, or corrupt data. Try clearing app cache/data, updating the app, or reinstalling. Contact support if the problem persists.");
        put("What are the Supported Browsers?",
                "Minddrain supports major browsers like Chrome, Firefox, Edge, and Samsung Internet for tracking or blocking. Some minor browsers may not be fully supported.");
        put("What If I buy Premium Features and Reinstall or Change the Phone?",
                "Premium features are usually linked to your account or Google Play purchase. Log in with the same account after reinstalling or changing phones to restore purchases.");
        put("App Stops Working on Phone Restart?",
                "Some Android versions aggressively manage background apps and may kill Minddrain on reboot. Ensure app has proper permissions and autostart enabled.");
        put("Handling Parallel Apps",
                "Parallel or cloned apps are treated as separate by Android. Minddrain tracks and blocks each instance independently if supported.");
        put("Minddrain is not blocking split screen.",
                "Due to Android system limitations, preventing apps in split screen mode completely is often impossible.");
        put("Does Minddrain  Track and Block Background Apps?",
                "Minddrain d mainly tracks and blocks foreground apps. Background app blocking is limited by Android.");
        put("Can Simply Pause Profiles to Use Apps.",
                "Yes, users can pause blocking profiles temporarily to allow access to apps normally blocked.");
    }};

    public HelpAdapter(List<String> helpItems) {
        this.helpItems = helpItems;
    }

    @NonNull
    @Override
    public HelpViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_help, parent, false);
        return new HelpViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HelpViewHolder holder, int position) {
        String question = helpItems.get(position);
        holder.questionText.setText(question);

        // Show or hide answer based on expanded state
        boolean expanded = expandedPositions.getOrDefault(position, false);
        holder.answerText.setVisibility(expanded ? View.VISIBLE : View.GONE);
        holder.arrowIcon.setRotation(expanded ? 180f : 0f); // rotate arrow down or up

        holder.arrowIcon.setOnClickListener(v -> {
            boolean isExpanded = expandedPositions.getOrDefault(position, false);
            expandedPositions.put(position, !isExpanded);
            notifyItemChanged(position);
        });

        // Set answer text
        holder.answerText.setText(answersMap.getOrDefault(question, "No answer available."));
    }

    @Override
    public int getItemCount() {
        return helpItems.size();
    }

    public interface OnHelpItemClickListener {
    }

    static class HelpViewHolder extends RecyclerView.ViewHolder {
        TextView questionText, answerText;
        ImageView arrowIcon;

        public HelpViewHolder(@NonNull View itemView) {
            super(itemView);
            questionText = itemView.findViewById(R.id.question_text);
            answerText = itemView.findViewById(R.id.answer_text);
            arrowIcon = itemView.findViewById(R.id.arrow_icon);
        }
    }
}
