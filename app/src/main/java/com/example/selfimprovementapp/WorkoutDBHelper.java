package com.example.selfimprovementapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WorkoutDBHelper extends SQLiteOpenHelper {
    private static WorkoutDBHelper instance;

    public static synchronized WorkoutDBHelper getInstance(Context context) {
        if (instance == null) instance = new WorkoutDBHelper(context.getApplicationContext());
        return instance;
    }

    private WorkoutDBHelper(Context context) {
        super(context, "WorkoutPlanner.db", null, 7);
    }
    // Veritabanına profil kaydetme/güncelleme
    public void updateProfile(double w, double h, int age, double multiplier, int offset,String goal) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("id", 1);
        v.put("weight", w);
        v.put("height", h);
        v.put("age", age);
        v.put("activity_multiplier", multiplier);
        v.put("manual_offset", offset);
        v.put("goal",goal);
        db.replace("profile", null, v);
    }
    public UserProfile getProfileData() {
        UserProfile p = new UserProfile();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM profile WHERE id = 1", null);

        if (cursor.moveToFirst()) {
            // SQL'den gelen veriyi Class içine dolduruyoruz
            p.weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));
            p.height = cursor.getDouble(cursor.getColumnIndexOrThrow("height"));
            p.age = cursor.getInt(cursor.getColumnIndexOrThrow("age"));
            p.multiplier = cursor.getDouble(cursor.getColumnIndexOrThrow("activity_multiplier"));
            p.offset = cursor.getInt(cursor.getColumnIndexOrThrow("manual_offset"));
            p.goal = cursor.getString(cursor.getColumnIndexOrThrow("goal"));
        }
        cursor.close();
        return p; // Artık Map değil, UserProfile nesnesi dönüyor
    }
    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Beslenme Tabloları
        db.execSQL("CREATE TABLE IF NOT EXISTS foods (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, calories REAL, protein REAL, carbs REAL, fat REAL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS daily_nutrition (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "date TEXT, food_id INTEGER, amount REAL, " +
                "FOREIGN KEY(food_id) REFERENCES foods(id))");

        db.execSQL("CREATE TABLE IF NOT EXISTS nutrition_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "food_name TEXT, calories REAL, protein REAL, carbs REAL, fat REAL, date TEXT)");
        // 2. Antrenman Tabloları

        db.execSQL("CREATE TABLE IF NOT EXISTS templates (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS template_exercises (id INTEGER PRIMARY KEY AUTOINCREMENT, template_id INTEGER, name TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS workout_logs (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, template_name TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS exercise_data (id INTEGER PRIMARY KEY AUTOINCREMENT, log_id INTEGER, name TEXT, weight REAL, reps INTEGER)");
        // WorkoutDBHelper.java
        db.execSQL("CREATE TABLE IF NOT EXISTS step_logs (date TEXT PRIMARY KEY, total_at_end INTEGER)");
        // 3. Profil Tablosu (Az önce eklediğimiz)
        db.execSQL("CREATE TABLE IF NOT EXISTS profile (" +
                "id INTEGER PRIMARY KEY, " +
                "weight REAL, " +
                "height REAL, " +
                "age INTEGER, " +
                "activity_multiplier REAL, " +
                "manual_offset INTEGER,"+
                "goal TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS foodTemplates (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "food_name TEXT, calories REAL, protein REAL, carbs REAL, fat REAL)");

    }
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS nutrition_logs");
        db.execSQL("DROP TABLE IF EXISTS workout_logs");
        db.execSQL("DROP TABLE IF EXISTS exercise_data");
        db.execSQL("DROP TABLE IF EXISTS step_logs");
        db.execSQL("DROP TABLE IF EXISTS profile");
        db.execSQL("DROP TABLE IF EXISTS foodTemplates");
        onCreate(db);
    }
    public void saveFoodTemplate(String name, int kcal, int carb, int protein, int fat) {
        SQLiteDatabase db = this.getWritableDatabase(); // Yazma işlemi için Writable şart
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("food_name", name);
            v.put("calories", kcal);
            v.put("protein", protein);
            v.put("carbs", carb);
            v.put("fat", fat);

            db.insert("foodTemplates", null, v); // Eksik olan kritik satır
            db.setTransactionSuccessful(); // Transaction'ı onayla
        } finally {
            db.endTransaction();
        }
    }
    public Cursor getAllFoodTemplates() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM foodTemplates ORDER BY food_name ASC", null);
    }
    // Spinner içinde listelemek için sadece isimleri döndürür
    public List<String> getAllFoodTemplateNames() {
        List<String> names = new ArrayList<>();
        // "Şablon Seç" gibi bir varsayılan ibare eklemek kullanıcıyı yönlendirir
        names.add("Kayıtlı Şablon Seç...");

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT food_name FROM foodTemplates ORDER BY food_name ASC", null);

        if (cursor.moveToFirst()) {
            do {
                names.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return names;
    }
    // Seçilen isme göre yemeğin tüm besin değerlerini döndürür
    public Cursor getFoodTemplateDetails(String templateName) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM foodTemplates WHERE food_name = ?", new String[]{templateName});
    }

    public void saveTemplate(String templateName, ArrayList<String> exercises) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction(); // Güvenli işlem başlat
        try {
            ContentValues v = new ContentValues();
            v.put("name", templateName);
            long templateId = db.insert("templates", null, v);

            for (String exName : exercises) {
                ContentValues v2 = new ContentValues();
                v2.put("template_id", templateId);
                v2.put("name", exName);
                db.insert("template_exercises", null, v2);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
    public ArrayList<WorkoutTemplate> getAllTemplates() {
        ArrayList<WorkoutTemplate> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM templates", null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                String name = cursor.getString(1);
                list.add(new WorkoutTemplate(id, name));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }
    // 1. Seçilen şablonun içindeki hareket isimlerini getirir
    public ArrayList<String> getExercisesForTemplate(int templateId) {
        ArrayList<String> exercises = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT name FROM template_exercises WHERE template_id = ?", new String[]{String.valueOf(templateId)});
        if (cursor.moveToFirst()) {
            do { exercises.add(cursor.getString(0)); } while (cursor.moveToNext());
        }
        cursor.close();
        return exercises;
    }

    // 2. Tamamlanan antrenmanı ve set verilerini kaydeder
    public void saveWorkoutLog(String templateName, ArrayList<ExerciseEntry> data) {
        SQLiteDatabase db = this.getWritableDatabase();
        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        ContentValues logValues = new ContentValues();
        logValues.put("template_name", templateName);
        logValues.put("date", date);
        long logId = db.insert("workout_logs", null, logValues);

        for (ExerciseEntry entry : data) {
            ContentValues d = new ContentValues();
            d.put("log_id", logId);
            d.put("name", entry.name);
            d.put("weight", entry.weight);
            d.put("reps", entry.reps);
            db.insert("exercise_data", null, d);
        }
    }
    public ArrayList<WorkoutLog> getWorkoutLogs() {
        ArrayList<WorkoutLog> logs = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        // id:0, date:1, template_name:2 (Tablo yapına göre indexleri kontrol et)
        Cursor cursor = db.rawQuery("SELECT * FROM workout_logs ORDER BY id DESC", null);

        if (cursor.moveToFirst()) {
            do {
                logs.add(new WorkoutLog(
                        cursor.getInt(0),      // id
                        cursor.getString(2),   // template_name
                        cursor.getString(1)    // date
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return logs;
    }
    public String getFormattedDetails(int logId) {
        StringBuilder sb = new StringBuilder();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT name, weight, reps FROM exercise_data WHERE log_id = ?",
                new String[]{String.valueOf(logId)});

        if (cursor.moveToFirst()) {
            do {
                String name = cursor.getString(0).toUpperCase(); // Büyük harf terminal havası verir
                double weight = cursor.getDouble(1);
                int reps = cursor.getInt(2);

                // Format: HAREKET_ISMI .......... 80KG x 12
                sb.append(String.format("%-15s %6.1fKG x %d\n", name, weight, reps));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return sb.toString();
    }
    public void logNutrition(String name, double kcal, double protein, double carb, double fat) {
        SQLiteDatabase db = this.getWritableDatabase();
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        ContentValues values = new ContentValues();

        // Tarihi otomatik al (dd-MM-yyyy formatında

        values.put("food_name", name);
        values.put("calories", kcal);
        values.put("protein", protein);
        values.put("carbs", carb);
        values.put("fat", fat);
        values.put("date", currentDate);

        long result = db.insert("nutrition_logs", null, values);
        Log.d("FUEL_DB", "Kayıt sonucu (ID): " + result); // -1 ise tablo yok demektir
    }

    public String getAllNutritionHistory() {
        StringBuilder sb = new StringBuilder();
        SQLiteDatabase db = this.getReadableDatabase();
        // En yeni eklenen en üstte görünecek şekilde çekiyoruz
        Cursor cursor = db.rawQuery("SELECT date, food_name, calories FROM nutrition_logs ORDER BY id DESC", null);

        String lastDate = "";
        if (cursor.moveToFirst()) {
            do {
                String date = cursor.getString(0);
                // Eğer tarih değişirse bir başlık atıyoruz
                if (!date.equals(lastDate)) {
                    sb.append("\n[ ").append(date).append(" ]\n");
                    lastDate = date;
                }
                sb.append("> ").append(cursor.getString(1))
                        .append(" (").append(cursor.getInt(2)).append(" kcal)\n");
            } while (cursor.moveToNext());
        }
        cursor.close();

        // Eğer veri yoksa kullanıcıya bilgi verelim
        return sb.length() > 0 ? sb.toString() : ">_ NO_ARCHIVE_DATA_FOUND";
    }

    public void deleteLastNutrition() {
        SQLiteDatabase db = this.getWritableDatabase();
        // En büyük ID'ye sahip olan (yani en son eklenen) kaydı siliyoruz
        db.execSQL("DELETE FROM nutrition_logs WHERE id = (SELECT MAX(id) FROM nutrition_logs)");
    }

    // Bugünün toplam protein ve kalorisini bir map olarak döndürür
    public Map<String, Double> getTodayNutrients() {
        Map<String, Double> data = new HashMap<>();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT SUM(calories), SUM(protein) FROM nutrition_logs WHERE date = ?", new String[]{today});
        if (cursor.moveToFirst()) {
            data.put("kcal", cursor.getDouble(0));
            data.put("protein", cursor.getDouble(1));
        }
        cursor.close();
        return data;
    }
    public void deleteTemplate(int templateId) {
        SQLiteDatabase db = this.getWritableDatabase();
        // 1. Önce şablona bağlı hareketleri sileriz
        db.delete("template_exercises", "template_id = ?", new String[]{String.valueOf(templateId)});
        // 2. Sonra şablonun kendisini sileriz
        db.delete("templates", "id = ?", new String[]{String.valueOf(templateId)});
    }
    public String getRecentWorkoutSummary() {
        StringBuilder sb = new StringBuilder();
        SQLiteDatabase db = this.getReadableDatabase();

        // En son antrenmanı bul
        Cursor logCursor = db.rawQuery("SELECT id, template_name, date FROM workout_logs ORDER BY id DESC LIMIT 1", null);

        if (logCursor.moveToFirst()) {
            int logId = logCursor.getInt(0);
            String name = logCursor.getString(1);
            String date = logCursor.getString(2);
            sb.append(">_ LAST: ").append(name.toUpperCase()).append(" (").append(date).append(")\n");

            // Hareketleri ve setleri çek
            Cursor c = db.rawQuery("SELECT name, weight, reps FROM exercise_data WHERE log_id = ? ORDER BY id ASC", new String[]{String.valueOf(logId)});
            String lastEx = "";
            if (c.moveToFirst()) {
                do {
                    String exName = c.getString(0);
                    if (!exName.equals(lastEx)) {
                        sb.append("\n").append(exName).append(": ");
                        lastEx = exName;
                    } else { sb.append(" | "); }
                    sb.append(c.getString(1)).append("kg x ").append(c.getString(2));
                } while (c.moveToNext());
            }
            c.close();
        } else {
            sb.append(">_ DATABASE_READY: NO_SESSION_RECORDED");
        }
        logCursor.close();
        return sb.toString();
    }
    public void deleteWorkoutLog(int logId) {
        SQLiteDatabase db = this.getWritableDatabase();
        // 1. Önce o antrenmana ait set verilerini (exercise_data) temizle
        db.delete("exercise_data", "log_id = ?", new String[]{String.valueOf(logId)});
        // 2. Sonra antrenman ana kaydını (workout_logs) sil
        db.delete("workout_logs", "id = ?", new String[]{String.valueOf(logId)});
    }
    // 1. Adım kaydını güncelle veya ekle
    public void updateStepLog(String date, int totalSteps) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("date", date);
        values.put("total_at_end", totalSteps);
        // Conflict durumunda (aynı güne tekrar yazarsa) güncelle
        db.insertWithOnConflict("step_logs", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // 2. Veritabanındaki en son kaydedilen 'toplam' adım sayısını getir
    public int getLatestTotalSteps() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT total_at_end FROM step_logs ORDER BY date DESC LIMIT 1", null);
        int lastTotal = 0;
        if (cursor.moveToFirst()) {
            lastTotal = cursor.getInt(0);
        }
        cursor.close();
        return lastTotal;
    }
    public Cursor getWeeklyStepLogs() {
        SQLiteDatabase db = this.getReadableDatabase();
        // Son 7 kaydı tarihe göre sıralı getir
        return db.rawQuery("SELECT date, total_at_end FROM step_logs ORDER BY date DESC LIMIT 7", null);
    }
    public int getDailyCalorieTarget(int steps) {
        SQLiteDatabase db = this.getReadableDatabase();
        // Profile tablosundan verileri çek (id=1 olan tek kullanıcı)
        Cursor c = db.rawQuery("SELECT * FROM profile WHERE id = 1", null);

        int baseTarget = 2500; // Eğer profil boşsa rasyonel varsayılan değer
        int goalAdjustment = 0;
        if (c.moveToFirst()) {
            double w = c.getDouble(c.getColumnIndexOrThrow("weight"));
            double h = c.getDouble(c.getColumnIndexOrThrow("height"));
            int age = c.getInt(c.getColumnIndexOrThrow("age"));
            double mult = c.getDouble(c.getColumnIndexOrThrow("activity_multiplier"));
            int offset = c.getInt(c.getColumnIndexOrThrow("manual_offset"));
            String goal = c.getString(c.getColumnIndexOrThrow("goal"));
            if(goal != null){
                switch (goal.toLowerCase()){
                    case "bulk":
                        // Kas kazanımı için enerji fazlası (Pozitif Azot Dengesi)
                        goalAdjustment = 400;
                        break;
                    case "cutting":
                        // Yağ yakımı için enerji açığı
                        goalAdjustment = -500;
                        break;
                    default:
                        // Korumak (Maintenance) için 0 kalır
                        goalAdjustment = 0;
                        break;
                }
            }
            // Mifflin-St Jeor Formülü (BMR)
            double bmr = (10 * w) + (6.25 * h) - (5 * age) + 5;

            // Baz Hedef = (BMR * Aktivite) + Senin Manuel Düzeltmen
            baseTarget = (int) (bmr * mult) + offset;
        }
        c.close();

        // ADIM BONUSU: Her 1000 adım yaklaşık 40 kcal yakar. (0.04 katsayısı)
        int bonusCalories = (int) (steps * 0.04);

        return baseTarget + bonusCalories + goalAdjustment;
    }
    // Bir hareketin en son yapıldığı antrenmandaki ilk setini döndürür (kg ve tekrar)
    // Format: "80.0kg × 12" veya null (daha önce yapılmamışsa)
    public String getLastFirstSet(String exerciseName) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT weight, reps FROM exercise_data " +
            "WHERE name = ? AND log_id = (SELECT MAX(log_id) FROM exercise_data WHERE name = ?) " +
            "ORDER BY id ASC LIMIT 1",
            new String[]{exerciseName, exerciseName});
        String result = null;
        if (c.moveToFirst()) {
            double weight = c.getDouble(0);
            int reps = c.getInt(1);
            result = weight + "kg × " + reps;
        }
        c.close();
        return result;
    }

    public void deleteFoodTemplate(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        // food_name kolonuna göre eşleşeni siler
        db.delete("foodTemplates", "food_name = ?", new String[]{name});
    }
}
