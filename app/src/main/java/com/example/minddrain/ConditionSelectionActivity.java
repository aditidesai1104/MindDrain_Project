package com.example.minddrain;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class ConditionSelectionActivity extends AppCompatActivity {

    private String appName, packageName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_condition_selection);

        appName = getIntent().getStringExtra("APP_NAME");
        packageName = getIntent().getStringExtra("PACKAGE_NAME");

        @SuppressLint({"MissingInflatedId", "LocalSuppress"})
        TextView title = findViewById(R.id.tvTitle);
        @SuppressLint({"MissingInflatedId", "LocalSuppress"})
        LinearLayout usageLimitOption = findViewById(R.id.optionUsageLimit);
        @SuppressLint({"MissingInflatedId", "LocalSuppress"})
        LinearLayout timeIntervalOption = findViewById(R.id.optionTimeInterval);

        if (appName != null) {
            title.setText("Choose condition for " + appName);
        }

        usageLimitOption.setOnClickListener(v -> {
            Intent i = new Intent(this, UsageLimitActivity.class);
            i.putExtra("PACKAGE_NAME", packageName);
            startActivity(i);
        });

        timeIntervalOption.setOnClickListener(v -> {
            Intent i = new Intent(this, TimeIntervalActivity.class);
            i.putExtra("PACKAGE_NAME", packageName);
            startActivity(i);
        });
    }
}
