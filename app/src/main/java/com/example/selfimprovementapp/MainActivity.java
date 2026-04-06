package com.example.selfimprovementapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity{
    WorkoutDBHelper db;
    private UserProfile cachedProfile;
    private SensorManager sensorManager;
    private int stepsAtStartOfDay; // Gün başında kaydedilen değer
    private String lastSaveDate; // Son kaydedilen tarih (gg/aa/yyyy)

    private int currentSteps;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        setContentView(R.layout.activity_main);
        db = WorkoutDBHelper.getInstance(this);

        Intent serviceIntent = new Intent(this, StepCounterService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        checkPermissionsAndStartService();
        initButtons(); //
        drawStepGraph(); //
    }

    private void initButtons() {
        findViewById(R.id.btnGoFuel).setOnClickListener(v -> startActivity(new Intent(this, NutritionActivity.class)));
        findViewById(R.id.btnGoWorkout).setOnClickListener(v -> startActivity(new Intent(this, ActivityWorkout.class)));
        findViewById(R.id.tvMainWorkoutSummary).setOnClickListener(v -> startActivity(new Intent(this, ActivityHistory.class)));
        findViewById(R.id.btnGoSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        cachedProfile = db.getProfileData();
        currentSteps = db.getLatestTotalSteps();
        refreshDashboard(); // Ekran her öne geldiğinde verileri tazele
    }
    @Override
    protected void onPause() {
        super.onPause();
        // Rasyonel bir kaynak yönetimi: Uygulama arka plandaysa sensörü dinlemeyi bırak
    }
    private void refreshDashboard() {
        Map<String, Double> nutrients = db.getTodayNutrients();
        double kcal = nutrients.getOrDefault("kcal", 0.0);
        double protein = nutrients.getOrDefault("protein", 0.0);
        double currentWeight = cachedProfile.weight;
        int proteinTarget = (calculateProteinTarget(currentWeight,cachedProfile.goal));
        // 1. ADIM HESABI
        int todaySteps = currentSteps - stepsAtStartOfDay;
        if (todaySteps < 0) todaySteps = 0;

        // 2. UI ELEMANLARINI BAĞLA
        ProgressBar pbKcal = findViewById(R.id.pbKcal);
        ProgressBar pbSteps = findViewById(R.id.pbSteps);
        ProgressBar pbProtein = findViewById(R.id.pbProtein);

        TextView tvKcal = findViewById(R.id.tvKcalLabel);
        TextView tvSteps = findViewById(R.id.tvStepCountLabel);
        TextView tvProtein = findViewById(R.id.tvProteinLabel);

        // 3. KALORİ HEDEFİ (Adıma göre dinamik)
        int dynamicCalorieTarget = db.getDailyCalorieTarget(todaySteps);
        pbKcal.setMax(dynamicCalorieTarget);
        pbKcal.setProgress((int) kcal);
        tvKcal.setText(String.format(Locale.getDefault(),"KCAL: %.0f / %d", kcal, dynamicCalorieTarget));

        // 4. ADIM BARINI GÜNCELLE (ASIL ÇÖZÜM BURASI)
        pbSteps.setMax(20000); // Hedef 20k
        pbSteps.setProgress(todaySteps);
        tvSteps.setText(String.format(Locale.getDefault(),">_ STEPS: %d / 20000", todaySteps));

        // 5. PROTEİN GÜNCELLE
        pbProtein.setProgress((int) protein);
        pbProtein.setMax(proteinTarget);
        tvProtein.setText(String.format(Locale.getDefault(),"PROTEIN: %.1f / %d g", protein,proteinTarget));

        // 6. RECAP
        String finalSummary = db.getRecentWorkoutSummary();
        TextView tvWorkoutRecap = findViewById(R.id.tvMainWorkoutSummary);
        tvWorkoutRecap.setText(finalSummary);
    }
    private void checkPermissionsAndStartService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // Android 10+
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                    != PackageManager.PERMISSION_GRANTED) {

                // İzin iste
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.POST_NOTIFICATIONS},
                        100);
            } else {
                // İzin zaten var, servisi başlat
                startStepService();
            }
        } else {
            // Eski sürümlerde izin istemeye gerek yok
            startStepService();
        }
    }

    private void startStepService() {
        Intent serviceIntent = new Intent(this, StepCounterService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }
    private void drawStepGraph() {
        LinearLayout container = findViewById(R.id.llGraphContainer);
        if (container == null) return;
        container.removeAllViews();

        Cursor cursor = db.getWeeklyStepLogs();
        ArrayList<android.util.Pair<String, Integer>> dailyData = new ArrayList<>();

        if (cursor.moveToFirst()) {
            do {
                dailyData.add(0, new android.util.Pair<>(cursor.getString(0), cursor.getInt(1)));
            } while (cursor.moveToNext());
        }
        cursor.close();

        for (int i = 0; i < dailyData.size(); i++) {
            // DB'de zaten günlük adım sayısı tutuluyor, fark almaya gerek yok
            final int finalSteps = Math.max(dailyData.get(i).second, 0);

            // 1. SÜTUN: Tüm alanı kaplayan dikey bir kutu
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT);
            colParams.weight = 1;
            column.setLayoutParams(colParams);

            // 2. ÇUBUK: Max yükseklik 70dp (Konteynır 120dp olduğu için güvenli)
            int barHeightInDp = Math.min((finalSteps * 70 / 30000), 70);
            View bar = new View(this);
            int widthPx = (int) (20 * getResources().getDisplayMetrics().density); // 20dp genişlik
            int heightPx = (int) (barHeightInDp * getResources().getDisplayMetrics().density);

            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(widthPx, heightPx);
            barParams.setMargins(0, 0, 0, 8); // Yazı ile arasına 8dp boşluk
            bar.setLayoutParams(barParams);
            bar.setBackgroundColor(getResources().getColor(R.color.cp_neon_cyan));

            // 3. GÜN ETİKETİ: Beyaz ve görünür
            TextView tvDay = new TextView(this);
            String dayName = getDayName(dailyData.get(i).first); // Pzt, Sal...
            tvDay.setText(dayName);
            tvDay.setTextColor(android.graphics.Color.WHITE);
            tvDay.setTextSize(10);
            tvDay.setGravity(android.view.Gravity.CENTER);
            tvDay.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            // 4. BİRLEŞTİR VE EKLE
            column.addView(bar);
            column.addView(tvDay);

            column.setOnClickListener(v -> Toast.makeText(this, ">_ " + finalSteps + " steps", Toast.LENGTH_SHORT).show());
            container.addView(column);
        }
    }
    private String getDayName(String dateString) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdf.parse(dateString);
            // "EEE" -> Pzt, Sal, Çar şeklinde 3 harfli gün ismi verir
            return new SimpleDateFormat("EEE", Locale.getDefault()).format(date);
        } catch (Exception e) {
            return "??";
        }
    }
    public int calculateProteinTarget(double weight, String goal) {
        double multiplier;
        switch (goal.toLowerCase()) {
            case "cutting": multiplier = 2.3; break;
            case "bulk":    multiplier = 1.8; break;
            default:        multiplier = 2.0; break; // Maintenance
        }
        return (int) (weight * multiplier);
    }
}