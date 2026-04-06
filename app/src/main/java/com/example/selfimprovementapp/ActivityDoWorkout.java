package com.example.selfimprovementapp;

import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ActivityDoWorkout extends AppCompatActivity {
    ArrayList<ExerciseEntry> exerciseEntries = new ArrayList<>();
    String templateName;
    DoWorkoutAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_do_workout);

        int templateId = getIntent().getIntExtra("TEMPLATE_ID", -1);
        templateName = getIntent().getStringExtra("TEMPLATE_NAME");
        if (templateName == null) templateName = "UNKNOWN_SESSION";

        WorkoutDBHelper db = WorkoutDBHelper.getInstance(this);
        ArrayList<String> names = db.getExercisesForTemplate(templateId);

        for (String n : names) exerciseEntries.add(new ExerciseEntry(n));

        // Her hareket için son antrenmanın ilk setini çek
        Map<String, String> lastSetHints = new HashMap<>();
        for (String n : names) {
            String hint = db.getLastFirstSet(n);
            if (hint != null) lastSetHints.put(n, hint);
        }

        RecyclerView rv = findViewById(R.id.rvDoWorkout);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new DoWorkoutAdapter(exerciseEntries, lastSetHints);
        rv.setAdapter(adapter);

        // BİTİR BUTONU
        findViewById(R.id.btnFinishWorkout).setOnClickListener(v -> {
            // RASYONEL KONTROL: Boş antrenman kaydedilmesin
            if (exerciseEntries.isEmpty()) {
                Toast.makeText(this, ">_ ERR: NO_DATA_TO_SAVE", Toast.LENGTH_SHORT).show();
                return;
            }

            db.saveWorkoutLog(templateName, exerciseEntries);
            Toast.makeText(this, "SYSTEM_SYNC: Veriler DB'ye işlendi!", Toast.LENGTH_SHORT).show();

            // MainActivity'ye döndüğünde arayüzün yenilenmesi için tetikleyici
            finish();
        });

        // SWIPE (SİLME) MANTIĞI - GÜNCELLENDİ
        ItemTouchHelper.SimpleCallback itemTouchHelperCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                // RASYONEL FIX: Silme işleminden önce klavye odağını kapat
                // Bu sayede az önceki TextWatcher hatasını tamamen engelliyoruz
                if (getCurrentFocus() != null) {
                    getCurrentFocus().clearFocus();
                }

                int position = viewHolder.getAdapterPosition();
                exerciseEntries.remove(position);
                adapter.notifyItemRemoved(position);

                Toast.makeText(ActivityDoWorkout.this, ">_ SET_REMOVED", Toast.LENGTH_SHORT).show();
            }
        };

        new ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(rv);
    }
}