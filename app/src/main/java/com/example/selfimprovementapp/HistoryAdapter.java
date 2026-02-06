package com.example.selfimprovementapp;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
    private ArrayList<WorkoutLog> logs;
    private OnLogClickListener listener;

    public interface OnLogClickListener {
        void onLogClick(WorkoutLog log);
        void onLogLongClick(WorkoutLog log);
    }

    public HistoryAdapter(ArrayList<WorkoutLog> logs, OnLogClickListener listener) {
        this.logs = logs;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(v);
    }
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WorkoutLog log = logs.get(position);
        String safeName = (log.name != null) ? log.name.toUpperCase() : "UNKNOWN_SESSION";
        holder.tvName.setText("> " + safeName);
        holder.tvDate.setText(log.date);
        holder.itemView.setOnLongClickListener(v -> {
            listener.onLogLongClick(log);
            return true; // Click olayının burada bittiğini sisteme bildirir
        });
        holder.itemView.setOnClickListener(v -> listener.onLogClick(log));
    }

    @Override
    public int getItemCount() { return logs.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvDate;
        public ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvLogTemplateName);
            tvDate = itemView.findViewById(R.id.tvLogDate);
        }
    }
}