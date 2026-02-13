package com.example.spacewithin;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Random;

public class ExerciseActivity extends AppCompatActivity {

    private TextView exerciseText;
    private Button newExerciseBtn;

    private final String[] ideas = {
            "10–15 minute walk (fresh air + reset)",
            "5 minute stretch: neck + shoulders + hips",
            "10 squats + 10 wall push-ups",
            "5–10 minute beginner yoga flow",
            "Put on one song and move however you want",
            "Short tidy-up + steps around the room (low effort, still movement)"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exercise);

        exerciseText = findViewById(R.id.exerciseText);
        newExerciseBtn = findViewById(R.id.newExerciseBtn);

        newExerciseBtn.setOnClickListener(v -> showNewIdea());
        showNewIdea();
    }

    private void showNewIdea() {
        int index = new Random().nextInt(ideas.length);
        exerciseText.setText(ideas[index]);
    }
}
