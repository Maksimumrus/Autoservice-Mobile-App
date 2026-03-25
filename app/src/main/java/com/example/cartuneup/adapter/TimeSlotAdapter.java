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

public class TimeSlotAdapter extends RecyclerView.Adapter<TimeSlotAdapter.TimeSlotViewHolder> {
    private List<String> slots = new ArrayList<>();
    private String selectedSlot = "";
    private final TimeSlotListener listener;

    public TimeSlotAdapter(List<String> slots, TimeSlotListener listener) {
        this.slots = slots;
        this.listener = listener;
    }

    public void updateSlots(List<String> newSlots, String selectedSlot) {
        this.slots.clear();
        this.slots.addAll(newSlots);
        this.selectedSlot = selectedSlot;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TimeSlotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_time_slot, parent, false);
        return new TimeSlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeSlotViewHolder holder, int position) {
        String slot = slots.get(position);
        holder.bind(slot, slot.equals(selectedSlot));
    }

    @Override
    public int getItemCount() {
        return slots.size();
    }

    public interface TimeSlotListener {
        void onTimeSlotSelected(String time);
    }

    class TimeSlotViewHolder extends RecyclerView.ViewHolder {
        private final Button timeButton;

        public TimeSlotViewHolder(@NonNull View itemView) {
            super(itemView);
            timeButton = itemView.findViewById(R.id.time_button);
        }

        public void bind(String time, boolean isSelected) {
            timeButton.setText(time);
            timeButton.setBackgroundTintList(ColorStateList.valueOf(
                    isSelected ? Color.parseColor("#FFBB33") : Color.parseColor("#E9F6FF")
            ));
            timeButton.setOnClickListener(v -> {
                selectedSlot = time;
                notifyDataSetChanged();
                listener.onTimeSlotSelected(time);
            });
        }
    }
}
