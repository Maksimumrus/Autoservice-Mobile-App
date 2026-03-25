package com.example.cartuneup.adapter;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.R;

import java.util.ArrayList;
import java.util.List;

public class TimeAdapter extends RecyclerView.Adapter<TimeAdapter.TimeViewHolder> {
    private final List<String> timeSlots;
    private final TimeSelectionListener selectionListener;
    private int selectedPosition = -1;

    public TimeAdapter(List<String> timeSlots, TimeSelectionListener selectionListener) {
        this.timeSlots = timeSlots != null ? timeSlots : new ArrayList<>();
        this.selectionListener = selectionListener;
    }

    @NonNull
    @Override
    public TimeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.time_item, parent, false);
        return new TimeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeViewHolder holder, int position) {
        holder.bind(timeSlots.get(position), position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return timeSlots.size();
    }

    public void updateTimeSlots(List<String> newTimeSlots) {
        timeSlots.clear();
        if (newTimeSlots != null) {
            timeSlots.addAll(newTimeSlots);
        }
        selectedPosition = -1;
        notifyDataSetChanged();
    }

    public interface TimeSelectionListener {
        void onTimeSelected(String time);
    }

    class TimeViewHolder extends RecyclerView.ViewHolder {
        private final Button timeButton;

        public TimeViewHolder(@NonNull View itemView) {
            super(itemView);
            timeButton = itemView.findViewById(R.id.time_button);
        }

        public void bind(String time, boolean isSelected) {
            timeButton.setText(time);
            timeButton.setBackgroundTintList(ColorStateList.valueOf(
                    isSelected ? Color.parseColor("#FFBB33") : Color.parseColor("#E9F6FF")
            ));
            timeButton.setTextColor(ColorStateList.valueOf(
                    isSelected ? Color.WHITE : Color.BLACK
            ));

            timeButton.setOnClickListener(v -> {
                int previousPosition = selectedPosition;
                selectedPosition = getAdapterPosition();
                notifyItemChanged(previousPosition);
                notifyItemChanged(selectedPosition);
                selectionListener.onTimeSelected(time);
            });
        }
    }
}
