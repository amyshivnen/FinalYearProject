package com.example.spacewithin;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Random;

public class AffirmationsActivity extends AppCompatActivity {

    private TextView affirmationText;
    private Button newAffirmationBtn;

    //add more affirmations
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

        newAffirmationBtn.setOnClickListener(v -> showNewAffirmation());
    }

    private void showNewAffirmation() {
        int index = new Random().nextInt(affirmations.length);
        affirmationText.setText(affirmations[index]);
    }
}
