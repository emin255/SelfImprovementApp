package com.example.selfimprovementapp;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class ActivityHistory extends AppCompatActivity {
    WorkoutDBHelper db;
    RecyclerView rv;
    HistoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = WorkoutDBHelper.getInstance(this);
        rv = findViewById(R.id.rvHistory);
        rv.setLayoutManager(new LinearLayoutManager(this));

        loadHistory();
    }

    private void loadHistory() {
        // Tüm geçmişi getir
        ArrayList<WorkoutLog> logs = db.getWorkoutLogs();

        // Adapter'ı çift olaylı (Click ve Long Click) listener ile kuruyoruz
        adapter = new HistoryAdapter(logs, new HistoryAdapter.OnLogClickListener() {
            @Override
            public void onLogClick(WorkoutLog log) {
                // KISA BASMA: Detayları göster (Senin Dialog kodun)
                showDetailDialog(log);
            }

            @Override
            public void onLogLongClick(WorkoutLog log) {
                // UZUN BASMA: Silme onay penceresi
                showDeleteConfirmation(log);
            }
        });
        rv.setAdapter(adapter);
    }

    private void showDetailDialog(WorkoutLog log) {
        final Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_workout_detail);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = dialog.findViewById(R.id.tvDetailTitle);
        TextView tvContent = dialog.findViewById(R.id.tvDetailContent);
        Button btnClose = dialog.findViewById(R.id.btnCloseDetail);

        tvTitle.setText(">_ LOG: " + log.name.toUpperCase()); // log.name'e direkt erişim

        // Detayları veritabanından getir (Set bazlı gruplanmış veri)
        String details = db.getFormattedDetails(log.id); // log.id'ye direkt erişim
        tvContent.setText(details);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showDeleteConfirmation(WorkoutLog log) {
        new AlertDialog.Builder(this, R.style.CyberpunkDialog)
                .setTitle(">_ ERASE_LOG")
                .setMessage(log.name + " kaydını kalıcı olarak silmek istiyor musun?")
                .setPositiveButton("EVET_SİL", (d, w) -> {
                    db.deleteWorkoutLog(log.id); // Veritabanından silen metod
                    loadHistory(); // Listeyi yenile
                    Toast.makeText(this, ">_ LOG_DELETED", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("İPTAL", null)
                .show();
    }
}