package com.example.selfimprovementapp;

import android.app.Dialog;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NutritionActivity extends AppCompatActivity {
    WorkoutDBHelper db;
    Button goToSaveFoodTemplateActivityButton;
    Spinner spinnerTemplates;
    Button btnConfirmTemplate,deleteTemplate;
    EditText portionEditText;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nutrition);
        db = WorkoutDBHelper.getInstance(this);
        findViewById(R.id.btnSearchFood).setOnClickListener(v -> {
            EditText et = findViewById(R.id.etFoodSearch);
            String query = et.getText().toString();

            if (!query.isEmpty()) {
                fetchUsdaData(query);
            } else {
                Toast.makeText(this, ">_ ERROR: NULL_QUERY", Toast.LENGTH_SHORT).show();
            }
            updateDailySummary();
        });
        goToSaveFoodTemplateActivityButton = findViewById(R.id.btnGoToSaveFoodTemplate);
        goToSaveFoodTemplateActivityButton.setOnClickListener(v -> {
            Intent intent = new Intent(NutritionActivity.this, SaveFoodTemplate.class);
            startActivity(intent);
        });
        findViewById(R.id.btnQuickAdd).setOnClickListener(v -> {
            showManualDialog();
        });
        // onCreate içine ekle:
        findViewById(R.id.btnDeleteLast).setOnClickListener(v -> {
            db.deleteLastNutrition(); // Veritabanından sil
            updateDailySummary();     // Ekranı tazele
            Toast.makeText(this, ">_ LAST_ENTRY_DELETED", Toast.LENGTH_SHORT).show();
        });
        // Spinner ve Onay Butonunu Bağla
        spinnerTemplates = findViewById(R.id.spinnerFoodTemplates);
        btnConfirmTemplate = findViewById(R.id.btnConfirmTemplate);
        deleteTemplate = findViewById(R.id.btnDeleteTemplate);

        // Şablonları yükle
        setupFoodTemplateSpinner();
        // Enjekte (Ekleme) Butonu Mantığı
        btnConfirmTemplate.setOnClickListener(v -> {
            portionEditText = findViewById(R.id.portionEditText);
            String portionInput = portionEditText.getText().toString().trim();
            float multiplier = 1.0f; // Varsayılan değer (1 porsiyon)

            if (!portionInput.isEmpty()) {
                try {
                    multiplier = Float.parseFloat(portionInput);

                } catch (NumberFormatException e) {
                    Toast.makeText(this, ">_ ERROR: INVALID_PORTION_SCALAR", Toast.LENGTH_SHORT).show();
                }
            }
            String selected = spinnerTemplates.getSelectedItem().toString();
            if (!selected.equals("Kayıtlı Şablon Seç...")) {
                Cursor c = db.getFoodTemplateDetails(selected);
                if (c.moveToFirst()) {
                    db.logNutrition(
                            c.getString(c.getColumnIndexOrThrow("food_name")) + " (x" + multiplier + ")",
                            c.getDouble(c.getColumnIndexOrThrow("calories")) * multiplier,
                            c.getDouble(c.getColumnIndexOrThrow("protein")) * multiplier,
                            c.getDouble(c.getColumnIndexOrThrow("carbs")) * multiplier,
                            c.getDouble(c.getColumnIndexOrThrow("fat")) * multiplier
                    );
                    updateDailySummary();
                    Toast.makeText(this, ">_ TEMPLATE_INJECTED_SUCCESSFULLY", Toast.LENGTH_SHORT).show();
                }
                c.close();
            } else {
                Toast.makeText(this, ">_ SELECT_VALID_TEMPLATE", Toast.LENGTH_SHORT).show();
            }
        });

        deleteTemplate.setOnClickListener(v -> {
            // Spinner'da seçili olan ismi al
            String selectedName = spinnerTemplates.getSelectedItem().toString();

            // Varsayılan uyarı metni seçili değilse işlemi yap
            if (!selectedName.equals("Kayıtlı Şablon Seç...")) {
                // Veritabanından sil
                db.deleteFoodTemplate(selectedName);

                // Spinner'ı veritabanından güncel verilerle tekrar yükle
                setupFoodTemplateSpinner();

                Toast.makeText(this, ">_ DATA_PURGED: " + selectedName, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, ">_ ERROR: INVALID_TARGET_FOR_DELETION", Toast.LENGTH_SHORT).show();
            }
        });
        updateDailySummary();

    }

    private void fetchUsdaData(String query) {
        String apiKey = BuildConfig.USDA_API_KEY; // Sadece bu yeterli

        NutritionApi api = RetrofitClient.getClient().create(NutritionApi.class);
        api.searchFood(apiKey, query).enqueue(new Callback<UsdaResponse>() {
            @Override
            public void onResponse(Call<UsdaResponse> call, Response<UsdaResponse> response) {
                // fetchUsdaData metodu içindeki onResponse kısmını bununla güncelle:
                // fetchUsdaData metodu içinde, onResponse'un başı:
                if (response.isSuccessful() && response.body() != null && !response.body().foods.isEmpty()) {
                    UsdaResponse.UsdaFood food = response.body().foods.get(0);

                    // Kullanıcının girdiği gramajı al
                    double userAmount = extractGrams(query);
                    double multiplier = userAmount / 100.0; // 500g için 5.0 çarpanı olur

                    double kcal = 0, protein = 0, carbs = 0, fat = 0;

                    for (UsdaResponse.Nutrient n : food.nutrients) {
                        // USDA'dan gelen 100g'lık veriyi kullanıcı miktarıyla çarpıyoruz
                        if (n.id == 1008 || n.id == 208) kcal = n.value * multiplier;
                        if (n.id == 1003 || n.id == 203) protein = n.value * multiplier;
                        if (n.id == 1005 || n.id == 205) carbs = n.value * multiplier;
                        if (n.id == 1004 || n.id == 204) fat = n.value * multiplier;
                    }

                    // Veritabanına çarptığımız gerçek değerleri yazıyoruz
                    db.logNutrition(userAmount + "g " + food.description, kcal, protein, carbs, fat);

                    runOnUiThread(() -> updateDailySummary());
                }
            }

            @Override
            public void onFailure(Call<UsdaResponse> call, Throwable t) {
                Log.e("FUEL_SYSTEM", "CONNECTION_ERROR: " + t.getMessage());
            }
        });
    }
    private void updateDailySummary() {
        double totalKcal = 0, totalP = 0, totalC = 0, totalF = 0;
        // DİKKAT: logNutrition ile aynı format (dd-MM-yyyy)
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        SQLiteDatabase sqldb = db.getReadableDatabase();

        // 1. Bugünün Toplamını Çek
        Cursor cursor = sqldb.rawQuery(
                "SELECT SUM(calories), SUM(protein), SUM(carbs), SUM(fat) FROM nutrition_logs WHERE date = ?",
                new String[]{today});

        if (cursor.moveToFirst()) {
            totalKcal = cursor.getDouble(0);
            totalP = cursor.getDouble(1);
            totalC = cursor.getDouble(2);
            totalF = cursor.getDouble(3);
        }
        cursor.close();

        // 2. Arşiv Metnini Al
        String history = db.getAllNutritionHistory();

        // 3. Raporu Birleştir
        StringBuilder report = new StringBuilder();
        report.append(">_ FUEL_STATUS [").append(today).append("]\n");
        report.append("----------------------------\n");
        report.append(String.format("KCAL: %.0f / 2500\n", totalKcal));
        report.append(String.format("P: %.1fg | C: %.1fg | F: %.1fg\n", totalP, totalC, totalF));
        report.append("\n>_ ARCHIVE_RECORDS\n");
        report.append("----------------------------\n");
        report.append(history);

        // 4. Ekrana Tek Seferde Bas
        TextView tvSummary = findViewById(R.id.tvDailySummary);
        tvSummary.setText(report.toString());
        // updateDailySummary metodunun en sonuna ekle:
        Log.d("UI_CHECK", "TextView içeriği güncellendi mi? " + tvSummary.getText().length());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Başka ekrandan (SaveFoodTemplate) geri dönüldüğünde listeyi tazele
        setupFoodTemplateSpinner();
    }

    private void showManualDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_manual_nutrition);
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnSave = dialog.findViewById(R.id.btnSaveManual);
        btnSave.setOnClickListener(v -> {
            try {
                String name = ((EditText)dialog.findViewById(R.id.etManualName)).getText().toString();
                String kcalStr = ((EditText)dialog.findViewById(R.id.etManualKcal)).getText().toString();
                String pStr = ((EditText)dialog.findViewById(R.id.etManualP)).getText().toString();
                String cStr = ((EditText)dialog.findViewById(R.id.etManualC)).getText().toString();
                String fStr = ((EditText)dialog.findViewById(R.id.etManualF)).getText().toString();

                if (name.isEmpty() || kcalStr.isEmpty()) {
                    Toast.makeText(this, ">_ ERROR: DATA_MISSING", Toast.LENGTH_SHORT).show();
                    return;
                }

                double kcal = Double.parseDouble(kcalStr);
                double p = pStr.isEmpty() ? 0 : Double.parseDouble(pStr);
                double c = cStr.isEmpty() ? 0 : Double.parseDouble(cStr);
                double f = fStr.isEmpty() ? 0 : Double.parseDouble(fStr);

                db.logNutrition(name, kcal, p, c, f);
                updateDailySummary();
                dialog.dismiss();
                Toast.makeText(this, ">_ MANUAL_INJECTION_SUCCESS", Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                Toast.makeText(this, ">_ ERROR: INVALID_INPUT", Toast.LENGTH_SHORT).show();
            }
        });
        dialog.show();
    }

    private double extractGrams(String query) {
        try {
            // "500g", "500 g", "500gram" gibi ifadelerdeki sayıyı bulur
            String numberOnly = query.replaceAll("[^0-9.]", "").trim();
            if (!numberOnly.isEmpty()) {
                return Double.parseDouble(numberOnly);
            }
        } catch (Exception e) {
            Log.e("FUEL_PARSER", "Miktar okunamadı, varsayılan 100g kullanılıyor.");
        }
        return 100.0; // Sayı bulunamazsa baz miktar 100g kabul edilir
    }
    private void setupFoodTemplateSpinner() {
        List<String> names = db.getAllFoodTemplateNames();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTemplates.setAdapter(adapter);
    }
}