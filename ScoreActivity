package com.example.spacewithin;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ScoresActivity extends AppCompatActivity {

    private static final String TAG = "ScoresActivity";

    private static final String PREFS = "offload_prefs";
    private static final String PREF_DEVICE_ID = "device_id";

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    private LinearLayout scoresContainer;
    private TextView topToolText, weeklyChangeText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scores);

        scoresContainer = findViewById(R.id.scoresContainer);
        topToolText = findViewById(R.id.topToolText);
        weeklyChangeText = findViewById(R.id.weeklyChangeText);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        loadScores();
    }

    private void loadScores() {
        String userId = getUserOrDeviceId();

        firestore.collection("tool_feedback")
                .whereEqualTo("user_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    Map<String, Integer> total = new HashMap<>();
                    Map<String, Integer> helpful = new HashMap<>();

                    Map<String, Integer> weekTotal = new HashMap<>();
                    Map<String, Integer> weekHelpful = new HashMap<>();

                    Map<String, Integer> prevTotal = new HashMap<>();
                    Map<String, Integer> prevHelpful = new HashMap<>();

                    long now = System.currentTimeMillis();
                    long weekMs = 7L * 24 * 60 * 60 * 1000;
                    long startThisWeek = now - weekMs;
                    long startPrevWeek = now - (2 * weekMs);

                    for (QueryDocumentSnapshot doc : snapshot) {
                        String tool = doc.getString("tool");
                        Boolean isHelpful = doc.getBoolean("helpful");
                        Long ts = doc.getLong("timestamp");

                        if (tool == null || isHelpful == null || ts == null) continue;

                        // all-time
                        incrementCount(total, tool);
                        if (isHelpful) incrementCount(helpful, tool);

                        // this week
                        if (ts >= startThisWeek) {
                            incrementCount(weekTotal, tool);
                            if (isHelpful) incrementCount(weekHelpful, tool);
                        }
                        // previous week
                        else if (ts >= startPrevWeek) {
                            incrementCount(prevTotal, tool);
                            if (isHelpful) incrementCount(prevHelpful, tool);
                        }
                    }

                    renderScores(total, helpful, weekTotal, weekHelpful, prevTotal, prevHelpful);

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load scores", e);
                    topToolText.setText("Couldn’t load scores.");
                    weeklyChangeText.setText("");
                });
    }

    private void renderScores(
            Map<String, Integer> total,
            Map<String, Integer> helpful,
            Map<String, Integer> weekTotal,
            Map<String, Integer> weekHelpful,
            Map<String, Integer> prevTotal,
            Map<String, Integer> prevHelpful
    ) {
        scoresContainer.removeAllViews();

        //Most helpful tool this week
        String bestTool = null;
        double bestPct = -1;

        for (String tool : weekTotal.keySet()) {
            int t = safeGet(weekTotal, tool);
            int h = safeGet(weekHelpful, tool);
            if (t == 0) continue;

            double pct = (h * 100.0) / t;
            if (pct > bestPct) {
                bestPct = pct;
                bestTool = tool;
            }
        }

        if (bestTool == null) {
            topToolText.setText("Most helpful this week: Not enough data yet");
        } else {
            topToolText.setText("Most helpful this week: " + bestTool + " (" + Math.round(bestPct) + "%)");
        }

        // Weekly change overall 
        int thisWeekTotalCount = sum(weekTotal);
        double thisWeekPct = percent(sum(weekHelpful), thisWeekTotalCount);

        double prevWeekPct = percent(sum(prevHelpful), sum(prevTotal));
        double diff = thisWeekPct - prevWeekPct;

        if (thisWeekTotalCount == 0) {
            weeklyChangeText.setText("Weekly change: Not enough data yet");
        } else {
            String sign = diff >= 0 ? "+" : "";
            weeklyChangeText.setText("Weekly change: " + sign + Math.round(diff) + "% vs last week");
        }

        // each tool effectiveness
        for (String tool : total.keySet()) {
            int t = safeGet(total, tool);
            int h = safeGet(helpful, tool);
            int pct = (t == 0) ? 0 : (int) Math.round((h * 100.0) / t);

            View row = getLayoutInflater().inflate(R.layout.item_score_row, scoresContainer, false);

            TextView toolName = row.findViewById(R.id.toolName);
            TextView toolPct = row.findViewById(R.id.toolPct);
            ProgressBar bar = row.findViewById(R.id.toolBar);

            toolName.setText(tool);
            toolPct.setText(pct + "% helpful");
            bar.setProgress(pct);

            scoresContainer.addView(row);
        }
    }

    private void incrementCount(Map<String, Integer> map, String key) {
        Integer current = map.get(key);
        if (current == null) current = 0;
        map.put(key, current + 1);
    }

    private int safeGet(Map<String, Integer> map, String key) {
        Integer v = map.get(key);
        return v == null ? 0 : v;
    }

    private int sum(Map<String, Integer> map) {
        int s = 0;
        for (Integer v : map.values()) {
            if (v != null) s += v;
        }
        return s;
    }

    private double percent(int helpful, int total) {
        if (total <= 0) return 0;
        return (helpful * 100.0) / total;
    }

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
