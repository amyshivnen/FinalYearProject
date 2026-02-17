package com.example.spacewithin;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class AffirmationsActivity extends AppCompatActivity {

    private TextView affirmationText;
    private Button newAffirmationBtn, helpfulYesBtn, helpfulNoBtn;

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;
    private String currentTheme;


    private static final String PREFS = "offload_prefs";
    private static final String PREF_DEVICE_ID = "device_id";

    private final String[] affirmations = {
            "You are safe in this moment.",
            "Your feelings are valid.",
            "You are doing the best you can.",
            "You don’t have to have everything figured out.",
            "You are allowed to rest.",
            "You are worthy of care and kindness.",
            "This feeling will pass.",
            "You are stronger than you think.",
            "You deserve peace.",
            "You are enough."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_affirmations);

        affirmationText = findViewById(R.id.affirmationText);
        newAffirmationBtn = findViewById(R.id.newAffirmationBtn);
        helpfulYesBtn = findViewById(R.id.helpfulYesBtn);
        helpfulNoBtn = findViewById(R.id.helpfulNoBtn);
        currentTheme = getIntent().getStringExtra("theme");


        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        showNewAffirmation();

        newAffirmationBtn.setOnClickListener(v -> showNewAffirmation());

        helpfulYesBtn.setOnClickListener(v -> saveFeedback(true));
        helpfulNoBtn.setOnClickListener(v -> saveFeedback(false));
    }

    private void showNewAffirmation() {
        int index = new Random().nextInt(affirmations.length);
        affirmationText.setText(affirmations[index]);
    }

    // ---------------- SAVE FEEDBACK ---------------- //
    private void saveFeedback(boolean helpful) {

        Map<String, Object> data = new HashMap<>();
        data.put("tool", "AFFIRMATIONS");
        data.put("theme", currentTheme);
        data.put("helpful", helpful);
        data.put("timestamp", System.currentTimeMillis());
        data.put("user_id", getUserOrDeviceId());

        firestore.collection("tool_feedback").add(data);

        firestore.collection("tool_feedback")
                .add(data)
                .addOnSuccessListener(doc ->
                        Toast.makeText(this, "Thanks for your feedback", Toast.LENGTH_SHORT).show()
                )
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to save feedback", Toast.LENGTH_SHORT).show()
                );
    }

    // ---------------- USER / DEVICE ID ---------------- //
    private String getUserOrDeviceId() {
        if (auth.getCurrentUser() != null)
            return auth.getCurrentUser().getUid();

        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String id = prefs.getString(PREF_DEVICE_ID, null);

        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(PREF_DEVICE_ID, id).apply();
        }
        return id;
    }
}
