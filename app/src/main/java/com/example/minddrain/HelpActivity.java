package com.example.minddrain;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Arrays;
import java.util.List;

public class HelpActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);

        List<String> helpItems = Arrays.asList(
                "Minddrain has stopped working.",
                "What are the Supported Browsers?",
                "What If I buy Premium Features and Reinstall or Change the Phone?",
                "App Stops Working on Phone Restart?",
                "Handling Parallel Apps",
                "Minddrain is not blocking split screen.",
                "Does Minddrain Track and Block Background Apps?",
                "Can Simply Pause Profiles to Use Apps."
        );

        RecyclerView recyclerView = findViewById(R.id.help_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        HelpAdapter adapter = new HelpAdapter(helpItems);
        recyclerView.setAdapter(adapter);

        findViewById(R.id.send_logs_btn).setOnClickListener(v -> sendLogs());

        findViewById(R.id.contact_us_btn).setOnClickListener(v -> {
            Intent intent = new Intent(this, FeedbackActivity.class);
            startActivity(intent);
        });
    }

    private void sendLogs() {
        // Example simple log text. Replace with actual logs gathering logic.
        String logs = "User logs: App usage info, events...";

        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, logs);
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, "Send Logs Via");
        if (sendIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(shareIntent);
        } else {
            Toast.makeText(this, "No app available to send logs.", Toast.LENGTH_SHORT).show();
        }
    }
}
