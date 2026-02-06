package com.example.selfimprovementapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;

public class CreateTemplateActivity extends AppCompatActivity {
    ArrayList<String> exerciseList = new ArrayList<>();
    WorkoutDBHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_template);

        db = WorkoutDBHelper.getInstance(this);

        EditText etTemplateName = findViewById(R.id.etTemplateName);
        EditText etExerciseName = findViewById(R.id.etExerciseName);
        TextView tvExerciseList = findViewById(R.id.tvExerciseList);
        Button btnAdd = findViewById(R.id.btnAddExercise);
        Button btnSave = findViewById(R.id.btnSaveAll);

        btnAdd.setOnClickListener(v -> {
            String name = etExerciseName.getText().toString().trim();
            if (!name.isEmpty()) {
                exerciseList.add(name);
                tvExerciseList.append("• " + name + "\n");
                etExerciseName.setText(""); // Girişi temizle
            }
        });

        btnSave.setOnClickListener(v -> {
            String tName = etTemplateName.getText().toString().trim();
            if (!tName.isEmpty() && !exerciseList.isEmpty()) {
                db.saveTemplate(tName, exerciseList);
                Toast.makeText(this, "Şablon başarıyla oluşturuldu!", Toast.LENGTH_SHORT).show();
                finish(); // Ekranı kapat ve geri dön
            } else {
                Toast.makeText(this, "Lütfen isim ve en az bir hareket girin", Toast.LENGTH_SHORT).show();
            }
        });
    }
}