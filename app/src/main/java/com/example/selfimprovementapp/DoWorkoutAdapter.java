package com.example.selfimprovementapp;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Map;

public class DoWorkoutAdapter extends RecyclerView.Adapter<DoWorkoutAdapter.ViewHolder> {
    private ArrayList<ExerciseEntry> entries;
    private Map<String, String> lastSetHints;

    public DoWorkoutAdapter(ArrayList<ExerciseEntry> entries, Map<String, String> lastSetHints) {
        this.entries = entries;
        this.lastSetHints = lastSetHints;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_do_workout, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ExerciseEntry entry = entries.get(position);

        // 1. ÖNCE: Eski dinleyicileri temizle (Çökmeyi önleyen kritik hamle)
        if (holder.weightWatcher != null) holder.weight.removeTextChangedListener(holder.weightWatcher);
        if (holder.repsWatcher != null) holder.reps.removeTextChangedListener(holder.repsWatcher);

        // 2. VERİYİ SET ET: Dinleyiciler yokken metni yazıyoruz
        holder.name.setText(entry.name);
        holder.weight.setText(entry.weight > 0 ? String.valueOf(entry.weight) : "");
        holder.reps.setText(entry.reps > 0 ? String.valueOf(entry.reps) : "");

        // Son antrenman hiniti — sadece ilk set satırında göster
        String hint = lastSetHints != null ? lastSetHints.get(entry.name) : null;
        if (hint != null) {
            holder.tvLastSet.setVisibility(android.view.View.VISIBLE);
            holder.tvLastSet.setText("LAST: " + hint);
        } else {
            holder.tvLastSet.setVisibility(android.view.View.GONE);
        }

        // 3. YENİ DİNLEYİCİLERİ OLUŞTUR (Ağırlık için)
        holder.weightWatcher = new TextWatcher() {
            public void afterTextChanged(Editable s) {
                if (s != null && s.length() > 0) {
                    try { entry.weight = Double.parseDouble(s.toString()); }
                    catch (NumberFormatException e) { entry.weight = 0; }
                }
            }
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
        };
        holder.weight.addTextChangedListener(holder.weightWatcher);

        // 4. YENİ DİNLEYİCİLERİ OLUŞTUR (Tekrar için)
        holder.repsWatcher = new TextWatcher() {
            public void afterTextChanged(Editable s) {
                if (s != null && s.length() > 0) {
                    try { entry.reps = Integer.parseInt(s.toString()); }
                    catch (NumberFormatException e) { entry.reps = 0; }
                }
            }
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
        };
        holder.reps.addTextChangedListener(holder.repsWatcher);

        // 5. SET EKLEME BUTONU
        holder.btnAddSet.setOnClickListener(v -> {
            int currentPos = holder.getAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION) {
                entries.add(currentPos + 1, new ExerciseEntry(entry.name));
                notifyItemInserted(currentPos + 1);
            }
        });
    }

    @Override
    public int getItemCount() { return entries.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, tvLastSet;
        EditText weight, reps;
        android.widget.ImageButton btnAddSet;

        // Dinleyicileri burada saklıyoruz ki onBind'de temizleyebilelim
        TextWatcher weightWatcher;
        TextWatcher repsWatcher;

        public ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvExName);
            tvLastSet = itemView.findViewById(R.id.tvLastSet);
            weight = itemView.findViewById(R.id.etWeight);
            reps = itemView.findViewById(R.id.etReps);
            btnAddSet = itemView.findViewById(R.id.btnAddSet);
        }
    }
}