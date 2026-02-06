package com.example.selfimprovementapp;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class ActivityWorkout extends AppCompatActivity {
    // ActivityWorkout.java içinde
    EditText etTemplateName;
    private void showAddExercisesDialog(String templateName) {
        ArrayList<String> selectedExercises = new ArrayList<>();
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.CyberpunkDialog);

        // 1. Ana Konteynır
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        // 2. Hareket İsmi Giriş Alanı (OKUNABİLİR VE GÖRÜNÜR)
        final EditText input = new EditText(this);
        input.setHint("Hareket ismi girin...");
        input.setHintTextColor(Color.GRAY);
        input.setTextColor(Color.WHITE);
        layout.addView(input); // Konteynırın içine ekliyoruz

        // 3. Eklenenleri Göstermek İçin Geçici Liste (Diyalog içinde)
        final TextView tvPreview = new TextView(this);
        tvPreview.setText("\nHenüz hareket eklenmedi.");
        tvPreview.setTextColor(Color.CYAN);
        layout.addView(tvPreview);

        builder.setTitle(">_ ADD_EXERCISES_TO: " + templateName);
        builder.setView(layout); // KRİTİK: Konteynırı diyaloğa bağlıyoruz

        builder.setPositiveButton("KAYDET", (dialog, which) -> {
            if (selectedExercises.isEmpty()) {
                Toast.makeText(this, ">_ ERR: LIST_EMPTY", Toast.LENGTH_SHORT).show();
            } else {
                // Şablonu ve hareketleri DB'ye kaydet
                db.saveTemplate(templateName, selectedExercises);
                refreshTemplateList();
                Toast.makeText(this, ">_ SYSTEM_SYNC_SUCCESS", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNeutralButton("HAREKET_EKLE", null); // Kapanmaması için aşağıda override edeceğiz
        builder.setNegativeButton("İPTAL", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        // HAREKET_EKLE butonunu override ediyoruz ki her basıldığında diyalog kapanmasın
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            String exName = input.getText().toString().trim();
            if (!exName.isEmpty()) {
                selectedExercises.add(exName);
                if (selectedExercises.size() == 1) tvPreview.setText("");
                tvPreview.append("• " + exName + "\n");
                input.setText(""); // Girişi temizle
            } else {
                Toast.makeText(this, ">_ ERR: NAME_REQUIRED", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Diyalogdaki listeyi tazeleyen yardımcı metod
    private void updateDialogList(TextView tv, ArrayList<String> list) {
        StringBuilder sb = new StringBuilder("\n--- GİRİLEN HAREKETLER ---\n");
        for (int i = 0; i < list.size(); i++) {
            sb.append(i + 1).append(". ").append(list.get(i)).append("\n");
        }
        tv.setText(sb.toString());
    }
    WorkoutDBHelper db;
    RecyclerView rv;
    TemplateAdapter adapter; // Şablonları listeleyen basit bir adaptör

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workout);
        etTemplateName = findViewById(R.id.etTemplateName);
        db = WorkoutDBHelper.getInstance(this);

        // 1. ŞABLON LİSTESİ
        rv = findViewById(R.id.rvTemplates);
        rv.setLayoutManager(new LinearLayoutManager(this));

        refreshTemplateList();

        // 2. YENİ ŞABLON OLUŞTURMA BUTONU
        // Bu buton seni şablon hazırlama ekranına (veya dialog'a) götürebilir
        findViewById(R.id.btnAddNewTemplate).setOnClickListener(v -> {
            String name = etTemplateName.getText().toString().trim();
            if (!name.isEmpty()) {
                showAddExercisesDialog(name); // Pencereyi aç
            } else {
                Toast.makeText(this, ">_ ERROR: TEMPLATE_NAME_REQUIRED", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void refreshTemplateList() {
        // 1. Veritabanından tüm şablonları çek
        ArrayList<WorkoutTemplate> templates = db.getAllTemplates();

        // 2. Adaptörü hem tıklama hem de uzun basma (silme) için kur
        adapter = new TemplateAdapter(templates, new TemplateAdapter.OnTemplateClickListener() {
            @Override
            public void onTemplateClick(WorkoutTemplate template) {
                // Şablona tıklandığında antrenman ekranına git
                Intent intent = new Intent(ActivityWorkout.this, ActivityDoWorkout.class);
                // Getter/Setter olmadığı için direkt field (template.id) kullanıyoruz
                intent.putExtra("TEMPLATE_ID", template.id);
                intent.putExtra("TEMPLATE_NAME", template.name);
                startActivity(intent);
            }

            @Override
            public void onTemplateDelete(WorkoutTemplate template) {
                // Şablona uzun basıldığında silme onayı penceresini aç
                new AlertDialog.Builder(ActivityWorkout.this, R.style.CyberpunkDialog)
                        .setTitle(">_ DELETE_CONFIRMATION")
                        .setMessage(template.name.toUpperCase() + " şablonunu sistemden silmek istediğine emin misin?")
                        .setPositiveButton("EVET_SİL", (dialog, which) -> {
                            db.deleteTemplate(template.id); // Veritabanından siler
                            refreshTemplateList(); // Listeyi anlık günceller (Rasyonel döngü)
                            Toast.makeText(ActivityWorkout.this, ">_ TEMPLATE_DELETED", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("İPTAL", null)
                        .show();
            }
        });

        // 3. RecyclerView'a adaptörü bağla
        rv.setAdapter(adapter);
    }
}