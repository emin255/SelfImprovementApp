package com.example.selfimprovementapp;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {
    WorkoutDBHelper db;
    EditText etW, etH, etA, etO;
    RadioGroup rgGoal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        db = WorkoutDBHelper.getInstance(this);

        // UI Bileşenlerini Bağla
        etW = findViewById(R.id.etWeight);
        etH = findViewById(R.id.etHeight);
        etA = findViewById(R.id.etAge);
        etO = findViewById(R.id.etOffset);
        rgGoal = findViewById(R.id.rgGoal);

        // 1. ÖNCE MEVCUT VERİLERİ YÜKLE (Ekran boş görünmesin)
        loadCurrentProfile();

        // 2. KAYDET BUTONU
        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> {
            saveProfileData();
        });
    }

    private void loadCurrentProfile() {
        // DB'den UserProfile nesnesini çek
        UserProfile p = db.getProfileData();

        // EditText'leri doldur
        etW.setText(String.valueOf(p.weight));
        etH.setText(String.valueOf(p.height));
        etA.setText(String.valueOf(p.age));
        etO.setText(String.valueOf(p.offset));

        // RadioButton'ı seçili hale getir
        if ("bulk".equals(p.goal)) {
            ((RadioButton) findViewById(R.id.rbBulk)).setChecked(true);
        } else if ("cutting".equals(p.goal)) {
            ((RadioButton) findViewById(R.id.rbCut)).setChecked(true);
        } else {
            ((RadioButton) findViewById(R.id.rbMain)).setChecked(true);
        }
    }

    private void saveProfileData() {
        try {
            // UI'dan değerleri oku
            double weight = Double.parseDouble(etW.getText().toString());
            double height = Double.parseDouble(etH.getText().toString());
            int age = Integer.parseInt(etA.getText().toString());
            int offset = Integer.parseInt(etO.getText().toString());

            // Hedefi belirle
            String selectedGoal;
            int checkedId = rgGoal.getCheckedRadioButtonId();

            if (checkedId == R.id.rbBulk) {
                selectedGoal = "bulk";
            } else if (checkedId == R.id.rbCut) {
                selectedGoal = "cutting";
            } else {
                selectedGoal = "maintenance";
            }

            // DB Güncelleme
            db.updateProfile(weight, height, age, 1.2, offset, selectedGoal);

            Toast.makeText(this, ">_ CORE_SYSTEM_UPDATED", Toast.LENGTH_SHORT).show();
            finish(); // Ayarlar yapıldıktan sonra ana ekrana dön

        } catch (NumberFormatException e) {
            Toast.makeText(this, ">_ ERROR: INVALID_INPUT_FORMAT", Toast.LENGTH_SHORT).show();
        }
    }
}