package com.example.minddrain;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class FeedbackActivity extends AppCompatActivity {
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_send_feedback);

        mAuth = FirebaseAuth.getInstance();

        EditText emailField = findViewById(R.id.feedback_email);
        EditText feedbackField = findViewById(R.id.feedback_text);
        Button submitBtn = findViewById(R.id.feedback_submit);

        submitBtn.setOnClickListener(v -> {
            String email = emailField.getText().toString().trim();
            String feedback = feedbackField.getText().toString().trim();

            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(feedback)) {
                Toast.makeText(this, "Please enter your email and feedback.", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser == null) {
                Toast.makeText(this, "User not logged in, cannot submit feedback.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Use the authenticated user's UID for database path matching the security rule
            String uid = currentUser.getUid();
            mDatabase = FirebaseDatabase.getInstance().getReference().child("Users").child(uid).child("feedback");

            // Create feedback entry object
            String feedbackId = mDatabase.push().getKey();
            FeedbackEntry entry = new FeedbackEntry(email, feedback);

            if (feedbackId != null) {
                mDatabase.child(feedbackId).setValue(entry)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(this, "Thank you for your feedback!", Toast.LENGTH_LONG).show();
                                emailField.setText("");
                                feedbackField.setText("");
                            } else {
                                Toast.makeText(this, "Failed to send feedback: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });
    }

    // Model class for feedback data
    public static class FeedbackEntry {
        public String email;
        public String feedback;

        public FeedbackEntry() {
            // Default constructor needed for Firebase deserialization
        }

        public FeedbackEntry(String email, String feedback) {
            this.email = email;
            this.feedback = feedback;
        }
    }
}
