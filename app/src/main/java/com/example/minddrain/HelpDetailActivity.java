package com.example.minddrain;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

public class HelpDetailActivity extends AppCompatActivity {

    private TextView detailTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help_detail);

        detailTextView = findViewById(R.id.help_detail_text);

        String topic = getIntent().getStringExtra("help_topic");
        if (topic != null) {
            detailTextView.setText(getExplanationForTopic(topic));
        }
    }

    private String getExplanationForTopic(String topic) {
        Map<String, String> explanations = new HashMap<>();
        explanations.put("Minddrain has stopped working.",
                "This can happen due to app bugs, Android version incompatibilities, or corrupt data. Try clearing app cache/data, updating the app, or reinstalling. Contact support if the problem persists.");
        explanations.put("What are the Supported Browsers?",
                "Minddrain supports major browsers like Chrome, Firefox, Edge, and Samsung Internet for tracking or blocking. Some minor or custom browsers may not be fully supported.");
        explanations.put("What If I buy Premium Features and Reinstall or Change the Phone?",
                "Premium features are usually linked to your account or Google Play purchase. Log in with the same account after reinstalling or changing phones to restore purchases.");
        explanations.put("App Stops Working on Phone Restart?",
                "Some Android versions aggressively manage background apps and may kill Minddrain on reboot. Make sure the app has necessary permissions and autostart is enabled.");
        explanations.put("Handling Parallel Apps",
                "Parallel or cloned apps are treated as separate by Android. Minddrain tracks and blocks each instance independently if supported.");
        explanations.put("Minddrain is not blocking split screen.",
                "Due to Android system limitations, preventing apps in split screen mode completely is difficult or impossible on many devices.");
        explanations.put("Does Minddrain  Track and Block Background Apps?",
                "Minddrain primarily tracks and blocks foreground apps. Background app management is limited due to Android restrictions.");
        explanations.put("Can Simply Pause Profiles to Use Apps.",
                "Yes, users can pause blocking profiles temporarily to allow access to apps that are normally blocked.");

        return explanations.getOrDefault(topic, "No detailed explanation available for this topic.");
    }
}
