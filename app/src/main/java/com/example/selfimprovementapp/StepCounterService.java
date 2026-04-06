package com.example.selfimprovementapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StepCounterService extends Service implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor stepSensor;
    private WorkoutDBHelper db;

    private int stepsAtStartOfDay;
    private String lastSaveDate;
    private static final String CHANNEL_ID = "StepCounterChannel";

    @Override
    public void onCreate() {
        super.onCreate();
        db = WorkoutDBHelper.getInstance(this);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);

        loadStepData();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Android 14+ uyumluluğu için health tipiyle başlatıyoruz
        // DB'den son kaydedilen adım sayısını kullan, sıfır gösterme
        Notification notification = createNotification(db.getLatestTotalSteps());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
        } else {
            startForeground(1, notification);
        }

        if (stepSensor != null) {
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI);
        }

        return START_STICKY;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int totalSensorSteps = (int) event.values[0];
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

            // Gün başı kontrolü
            if (lastSaveDate.isEmpty() || !lastSaveDate.equals(today)) {
                stepsAtStartOfDay = totalSensorSteps;
                lastSaveDate = today;
                saveStepData(stepsAtStartOfDay, today);
            }

            int stepsToday = totalSensorSteps - stepsAtStartOfDay;
            if (stepsToday < 0) {
                stepsAtStartOfDay = totalSensorSteps;
                stepsToday = 0;
                saveStepData(stepsAtStartOfDay, today);
            }

            // Veritabanını güncelle
            db.updateStepLog(today, stepsToday);

            // Bildirimi güncelle (Kullanıcı kaç adım attığını bildirimde görsün)
            updateNotification(stepsToday);
        }
    }

    private void loadStepData() {
        SharedPreferences prefs = getSharedPreferences("StepPrefs", MODE_PRIVATE);
        stepsAtStartOfDay = prefs.getInt("stepsAtStart", 0);
        lastSaveDate = prefs.getString("lastDate", "");
    }

    private void saveStepData(int startSteps, String date) {
        SharedPreferences prefs = getSharedPreferences("StepPrefs", MODE_PRIVATE);
        prefs.edit().putInt("stepsAtStart", startSteps).putString("lastDate", date).apply();
    }

    private void updateNotification(int steps) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        manager.notify(1, createNotification(steps));
    }

    private Notification createNotification(int steps) {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Adım Sayar Aktif")
                .setContentText("Bugün: " + steps + " adım attın.")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Adım Sayar Servisi", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        super.onDestroy();
        sensorManager.unregisterListener(this);
    }
}