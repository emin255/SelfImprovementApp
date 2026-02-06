package com.example.selfimprovementapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class TemplateAdapter extends RecyclerView.Adapter<TemplateAdapter.ViewHolder> {
    private ArrayList<WorkoutTemplate> list;
    private OnTemplateClickListener listener;

    public interface OnTemplateClickListener {
        void onTemplateClick(WorkoutTemplate template);
        void onTemplateDelete(WorkoutTemplate template);
    }

    public TemplateAdapter(ArrayList<WorkoutTemplate> list, OnTemplateClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_template, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WorkoutTemplate template = list.get(position);
        holder.name.setText(template.name);
        holder.itemView.setOnClickListener(v -> listener.onTemplateClick(template));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onTemplateDelete(template);
            return true;
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name;
        public ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvTemplateName);
        }
    }
}
