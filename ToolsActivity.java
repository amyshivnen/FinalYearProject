package com.example.spacewithin;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ToolsActivity extends AppCompatActivity {

    private static final String TAG = "ScoresActivity";

    private static final String PREFS = "offload_prefs";
    private static final String PREF_DEVICE_ID = "device_id";

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    private LinearLayout scoresContainer;
    private TextView topToolText, weeklyChangeText;

    private Button openBreathingBtn, openAffirmationsBtn, openGratitudeBtn, openExerciseBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tools);

        scoresContainer = findViewById(R.id.scoresContainer);
        topToolText = findViewById(R.id.topToolText);
        weeklyChangeText = findViewById(R.id.weeklyChangeText);

        openBreathingBtn = findViewById(R.id.openBreathingBtn);
        openAffirmationsBtn = findViewById(R.id.openAffirmationsBtn);
        openGratitudeBtn = findViewById(R.id.openGratitudeBtn);;
        openExerciseBtn = findViewById(R.id.openExerciseBtn);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        setupBottomNav(R.id.nav_scores);
        setupToolButtons();
        loadScores();
    }

    // ---------------- TOOL BUTTONS ---------------- //
    private void setupToolButtons() {
        if (openBreathingBtn != null) {
            openBreathingBtn.setOnClickListener(v ->
                    startActivity(new Intent(this, BreathingActivity.class))
            );
        }

        if (openAffirmationsBtn != null) {
            openAffirmationsBtn.setOnClickListener(v -> {
                Intent intent = new Intent(this, AffirmationsActivity.class);
                intent.putExtra("theme", "NEUTRAL");
                startActivity(intent);
            });
        }

        if (openGratitudeBtn != null) {
            openGratitudeBtn.setOnClickListener(v -> {
                Intent intent = new Intent(this, GratitudeActivity.class);
                intent.putExtra("theme", "NEUTRAL");
                startActivity(intent);
            });
        }

        if (openExerciseBtn != null) {
            openExerciseBtn.setOnClickListener(v ->
                    startActivity(new Intent(this, ExerciseActivity.class))
            );
        }
    }

    // ---------------- LOAD USER TOOL FEEDBACK(from firebase) ---------------- //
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
                    if (topToolText != null) topToolText.setText("Couldn’t load scores.");
                    if (weeklyChangeText != null) weeklyChangeText.setText("");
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

        if (scoresContainer == null) return;
        scoresContainer.removeAllViews();

        // ---------------- MOST HELPFUL TOOL (weekly) ---------------- //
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

        if (topToolText != null) {
            if (bestTool == null) {
                topToolText.setText("Most helpful this week: Not enough data yet");
            } else {
                topToolText.setText("Most helpful this week: " + prettyToolName(bestTool) + " (" + Math.round(bestPct) + "%)");
            }
        }

        // ---------------- WEEKLY CHANGE ---------------- //
        int thisWeekTotalCount = sum(weekTotal);
        double thisWeekPct = percent(sum(weekHelpful), thisWeekTotalCount);

        double prevWeekPct = percent(sum(prevHelpful), sum(prevTotal));
        double diff = thisWeekPct - prevWeekPct;

        if (weeklyChangeText != null) {
            if (thisWeekTotalCount == 0) {
                weeklyChangeText.setText("Weekly change: Not enough data yet");
            } else {
                String sign = diff >= 0 ? "+" : "";
                weeklyChangeText.setText("Weekly change: " + sign + Math.round(diff) + "% vs last week");
            }
        }

        // ---------------- WEEKLY LEADERBOARD ---------------- //
        List<String> tools = new ArrayList<>(weekTotal.keySet());

        java.util.Collections.sort(tools, (a, b) -> {
            int aTotal = safeGet(weekTotal, a);
            int bTotal = safeGet(weekTotal, b);

            int aHelpful = safeGet(weekHelpful, a);
            int bHelpful = safeGet(weekHelpful, b);

            double aPct = percent(aHelpful, aTotal);
            double bPct = percent(bHelpful, bTotal);

            int cmp = Double.compare(bPct, aPct);
            if (cmp != 0) return cmp;

            return Integer.compare(bTotal, aTotal);
        });

        if (tools.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No tool feedback yet. Try a tool and rate if it helped.");
            empty.setTextSize(14f);
            empty.setTextColor(getColor(android.R.color.black));
            empty.setPadding(8, 16, 8, 16);
            scoresContainer.addView(empty);
            return;
        }

        LayoutInflater inflater = getLayoutInflater();
        int rank = 1;

        for (String tool : tools) {
            int totalUses = safeGet(weekTotal, tool);
            int helpfulUses = safeGet(weekHelpful, tool);

            int pct = (int) Math.round(percent(helpfulUses, totalUses));

            View row = inflater.inflate(R.layout.item_score_row, scoresContainer, false);

            TextView toolName = row.findViewById(R.id.toolName);
            TextView toolPct = row.findViewById(R.id.toolPct);
            ProgressBar bar = row.findViewById(R.id.toolBar);

            String medal = "";
            if (rank == 1) medal = "🥇 ";
            else if (rank == 2) medal = "🥈 ";
            else if (rank == 3) medal = "🥉 ";

            if (toolName != null) {
                toolName.setText(medal + "#" + rank + " " + prettyToolName(tool));
            }

            if (toolPct != null) {
                toolPct.setText(pct + "% helpful • " + totalUses + " uses");
            }

            if (bar != null) {
                bar.setProgress(pct);
            }

            scoresContainer.addView(row);
            rank++;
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

    private String prettyToolName(String raw) {
        if (raw == null) return "";
        String s = raw.replace("_", " ").trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }

    //-------MENU-------//
    private void setupBottomNav(int selectedItemId) {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav == null) return;

        bottomNav.setSelectedItemId(selectedItemId);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == selectedItemId) {
                return true;
            }

            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class));
                return true;

            } else if (id == R.id.nav_offload) {
                startActivity(new Intent(this, OffloadActivity.class));
                return true;

            } else if (id == R.id.nav_scores) {
                startActivity(new Intent(this, ToolsActivity.class));
                return true;

            } else if (id == R.id.nav_calendar) {
                startActivity(new Intent(this, CalendarActivity.class));
                return true;

            } else if (id == R.id.nav_trends) {
                startActivity(new Intent(this, TrendsActivity.class));
                return true;
            }

            return false;
        });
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




