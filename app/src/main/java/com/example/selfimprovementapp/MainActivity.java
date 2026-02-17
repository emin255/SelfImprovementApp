package com.example.selfimprovementapp;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.util.Pair;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements android.hardware.SensorEventListener{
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

        // 1. Hafızadaki veriyi yükle
        loadStepData();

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
        Sensor stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (stepSensor != null) {
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }
    @Override
    protected void onPause() {
        super.onPause();
        // Rasyonel bir kaynak yönetimi: Uygulama arka plandaysa sensörü dinlemeyi bırak
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {

    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int totalSensorSteps = (int) event.values[0];
            currentSteps = totalSensorSteps; // KRİTİK: currentSteps'i güncelle!

            String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(new java.util.Date());

            // 1. GÜN BAŞLANGICI KONTROLÜ
            if (lastSaveDate.isEmpty() || !lastSaveDate.equals(today)) {
                stepsAtStartOfDay = totalSensorSteps;
                lastSaveDate = today;
                saveStepData(stepsAtStartOfDay, today); // 2 parametreli metot çağırdın
            }

            // 2. HESAPLAMA
            int stepsToday = totalSensorSteps - stepsAtStartOfDay;
            if (stepsToday < 0) {
                stepsAtStartOfDay = totalSensorSteps;
                stepsToday = 0;
                saveStepData(stepsAtStartOfDay, today);
            }

            // 3. GÜNCELLEME
            db.updateStepLog(today, stepsToday);
            refreshDashboard(); // Parametresiz çağır, o zaten currentSteps'i kullanacak
        }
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
    private void loadStepData() {
        android.content.SharedPreferences prefs = getSharedPreferences("StepPrefs", MODE_PRIVATE);
        // ANAHTAR: "stepsAtStart"
        stepsAtStartOfDay = prefs.getInt("stepsAtStart", 0);
        lastSaveDate = prefs.getString("lastDate", "");
    }

    private void saveStepData(int startSteps, String date) {
        android.content.SharedPreferences prefs = getSharedPreferences("StepPrefs", MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();
        editor.putInt("stepsAtStart", startSteps);
        editor.putString("lastDate", date);
        editor.apply();

        stepsAtStartOfDay = startSteps;
        lastSaveDate = date;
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

        for (int i = 1; i < dailyData.size(); i++) {
            int stepsThatDay = dailyData.get(i).second - dailyData.get(i - 1).second;
            if (stepsThatDay < 0) stepsThatDay = 0;
            final int finalSteps = stepsThatDay;

            // 1. SÜTUN: Tüm alanı kaplayan dikey bir kutu
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT);
            colParams.weight = 1;
            column.setLayoutParams(colParams);

            // 2. ÇUBUK: Max yükseklik 70dp (Konteynır 120dp olduğu için güvenli)
            int barHeightInDp = Math.min((finalSteps * 70 / 10000), 70);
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