package com.example.selfimprovementapp;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SettingsActivity extends AppCompatActivity {
    WorkoutDBHelper db;
    EditText etW, etH, etA, etO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        db = WorkoutDBHelper.getInstance(this);

        etW = findViewById(R.id.etWeight);
        etH = findViewById(R.id.etHeight);
        etA = findViewById(R.id.etAge);
        etO = findViewById(R.id.etOffset);

        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> {
            // Verileri oku
            double weight = Double.parseDouble(etW.getText().toString());
            double height = Double.parseDouble(etH.getText().toString());
            int age = Integer.parseInt(etA.getText().toString());
            int offset = Integer.parseInt(etO.getText().toString());

            // DÜZELTİLMİŞ ÇAĞRI: 5 argüman (Aktivite katsayısını 1.2 olarak sabit gönderiyoruz şimdilik)
            db.updateProfile(weight, height, age, 1.2, offset);

            Toast.makeText(this, ">_ CORE_SYSTEM_UPDATED", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}