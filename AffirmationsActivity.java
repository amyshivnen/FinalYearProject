package com.example.spacewithin;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class AffirmationsActivity extends AppCompatActivity {

    private static final String PREFS = "offload_prefs";
    private static final String PREF_DEVICE_ID = "device_id";
    private static final String TAG = "AffirmationsActivity";

    private TextView affirmationText;
    private Button newAffirmationBtn, helpfulYesBtn, helpfulNoBtn;

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    private String currentTheme = "NEUTRAL";
    private final List<String> currentAffirmations = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_affirmations);

        affirmationText = findViewById(R.id.affirmationText);
        newAffirmationBtn = findViewById(R.id.newAffirmationBtn);
        helpfulYesBtn = findViewById(R.id.helpfulYesBtn);
        helpfulNoBtn = findViewById(R.id.helpfulNoBtn);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        String themeExtra = getIntent().getStringExtra("theme");
        if (themeExtra != null && !themeExtra.trim().isEmpty()) {
            currentTheme = normaliseTheme(themeExtra);
        } else {
            currentTheme = "NEUTRAL";
        }

        loadAffirmationsForTheme(currentTheme);

        newAffirmationBtn.setOnClickListener(v -> showNewAffirmation());
        helpfulYesBtn.setOnClickListener(v -> saveFeedback(true));
        helpfulNoBtn.setOnClickListener(v -> saveFeedback(false));
    }

    //--------LOAD AFFIRMATION------//
    private void loadAffirmationsForTheme(String theme) {
        firestore.collection("affirmations")
                .whereEqualTo("theme", theme)
                .whereEqualTo("active", true)
                .get()
                .addOnSuccessListener(snapshot -> {
                    currentAffirmations.clear();

                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            String text = doc.getString("text");
                            if (text != null && !text.trim().isEmpty()) {
                                currentAffirmations.add(text);
                            }
                        }
                    }

                    if (currentAffirmations.isEmpty()) {
                        loadFallbackAffirmations();
                    } else {
                        showNewAffirmation();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load affirmations", e);
                    loadFallbackAffirmations();
                });
    }

    //----------IF AFFIRMATION FAILS-------//
    private void loadFallbackAffirmations() {
        firestore.collection("affirmations")
                .whereEqualTo("theme", "NEUTRAL")
                .whereEqualTo("active", true)
                .get()
                .addOnSuccessListener(snapshot -> {
                    currentAffirmations.clear();

                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            String text = doc.getString("text");
                            if (text != null && !text.trim().isEmpty()) {
                                currentAffirmations.add(text);
                            }
                        }
                    }

                    if (currentAffirmations.isEmpty()) {
                        affirmationText.setText("You are enough.");
                    } else {
                        showNewAffirmation();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load fallback affirmations", e);
                    affirmationText.setText("You are enough.");
                });
    }

    //--------NEW AFFIRMATION-------//
    private void showNewAffirmation() {
        if (currentAffirmations.isEmpty()) {
            affirmationText.setText("You are enough.");
            return;
        }

        int index = new Random().nextInt(currentAffirmations.size());
        affirmationText.setText(currentAffirmations.get(index));
    }

    // ---------------- SAVE FEEDBACK ---------------- //
    private void saveFeedback(boolean helpful) {

        Map<String, Object> data = new HashMap<>();
        data.put("tool", "AFFIRMATIONS");
        data.put("theme", currentTheme);
        data.put("affirmation", affirmationText.getText().toString());
        data.put("helpful", helpful);
        data.put("timestamp", System.currentTimeMillis());
        data.put("user_id", getUserOrDeviceId());

        firestore.collection("tool_feedback")
                .add(data)
                .addOnSuccessListener(doc ->
                        Toast.makeText(this, "Thanks for your feedback", Toast.LENGTH_SHORT).show()
                )
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to save feedback", Toast.LENGTH_SHORT).show()
                );
    }

    //-------SIMILAR THEMES-------//
    private String normaliseTheme(String theme) {
        if (theme == null || theme.trim().isEmpty()) {
            return "NEUTRAL";
        }

        String t = theme.trim().toUpperCase();

        switch (t) {
            case "HAPPY":
            case "MOTIVATED":
            case "POSITIVE":
                return "POSITIVE";

            case "STRESS":
                return "STRESS";

            case "ANXIETY":
                return "ANXIETY";

            case "OVERWHELM":
                return "OVERWHELM";

            case "LOW_MOOD":
                return "LOW_MOOD";

            case "LONELINESS":
                return "LONELINESS";

            case "NEUTRAL":
            default:
                return "NEUTRAL";
        }
    }

    // ---------------- USER / DEVICE ID ---------------- //
    private String getUserOrDeviceId() {
        if (auth.getCurrentUser() != null) return auth.getCurrentUser().getUid();

        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String id = prefs.getString(PREF_DEVICE_ID, null);

        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(PREF_DEVICE_ID, id).apply();
        }
        return id;
    }
}
