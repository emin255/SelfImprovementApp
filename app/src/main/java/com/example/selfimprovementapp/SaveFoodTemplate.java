package com.example.selfimprovementapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SaveFoodTemplate extends AppCompatActivity {

    private EditText etName, etKcal, etProtein, etCarb, etFat;
    private WorkoutDBHelper dbHelper;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_save_food_template);

        // Veritabanı bağlantısı (Singleton yapısı kullandığını varsayıyorum)
        dbHelper = WorkoutDBHelper.getInstance(this);

        // XML bileşenlerini bağlama
        initializeUI();

        Button btnSave = findViewById(R.id.btnSaveTemplate);
        btnSave.setOnClickListener(v -> handleSaveAction());
    }

    private void initializeUI() {
        etName = findViewById(R.id.etTemplateName);
        etKcal = findViewById(R.id.etTemplateKcal);
        etProtein = findViewById(R.id.etTemplateProtein);
        etCarb = findViewById(R.id.etTemplateCarb);
        etFat = findViewById(R.id.etTemplateFat);
    }

    private void handleSaveAction() {
        String name = etName.getText().toString().trim();
        String kcalStr = etKcal.getText().toString().trim();
        String pStr = etProtein.getText().toString().trim();
        String cStr = etCarb.getText().toString().trim();
        String fStr = etFat.getText().toString().trim();

        // Rasyonel Veri Kontrolü: Boş alan bırakılmamalı
        if (name.isEmpty() || kcalStr.isEmpty() || pStr.isEmpty() || cStr.isEmpty() || fStr.isEmpty()) {
            Toast.makeText(this, ">_ ERROR: ALL_FIELDS_REQUIRED", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Verileri parse etme
            int kcal = Integer.parseInt(kcalStr);
            int protein = Integer.parseInt(pStr);
            int carb = Integer.parseInt(cStr);
            int fat = Integer.parseInt(fStr);

            dbHelper.saveFoodTemplate(name.toUpperCase(), kcal, carb, protein, fat);

            Toast.makeText(this, ">_ SUCCESS: TEMPLATE_ENCRYPTED_TO_DB", Toast.LENGTH_SHORT).show();

            // Kayıt sonrası otomatik geri dönüş
            finish();

        } catch (NumberFormatException e) {
            Toast.makeText(this, ">_ ERROR: INVALID_NUMERIC_DATA", Toast.LENGTH_SHORT).show();
        }
    }
}