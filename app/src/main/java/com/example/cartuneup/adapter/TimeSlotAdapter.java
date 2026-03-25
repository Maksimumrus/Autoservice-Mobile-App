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
import com.example.cartuneup.models.MechanicSlot;

import java.util.ArrayList;
import java.util.List;

public class TimeSlotAdapter extends RecyclerView.Adapter<TimeSlotAdapter.TimeSlotViewHolder> {
    private List<MechanicSlot> slots = new ArrayList<>();
    private int selectedSlotId = -1;
    private TimeSlotListener listener;

    public void setListener(TimeSlotListener listener) {
        this.listener = listener;
    }

    public void updateSlots(List<MechanicSlot> newSlots, int selectedSlotId) {
        this.slots.clear();
        this.slots.addAll(newSlots);
        this.selectedSlotId = selectedSlotId;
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
        MechanicSlot slot = slots.get(position);
        boolean isSelected = slot.getId() == selectedSlotId;
        holder.bind(slot, isSelected);
    }

    @Override
    public int getItemCount() {
        return slots.size();
    }

    public interface TimeSlotListener {
        void onTimeSlotSelected(MechanicSlot slot);
    }

    class TimeSlotViewHolder extends RecyclerView.ViewHolder {
        private final Button timeButton;

        public TimeSlotViewHolder(@NonNull View itemView) {
            super(itemView);
            timeButton = itemView.findViewById(R.id.time_button);
        }

        public void bind(MechanicSlot slot, boolean isSelected) {
            String time = slot.getSlotTime().substring(0,5); // "09:00"
            timeButton.setText(time);
            timeButton.setBackgroundTintList(ColorStateList.valueOf(
                    isSelected ? Color.parseColor("#FFBB33") : Color.parseColor("#E9F6FF")
            ));
            timeButton.setOnClickListener(v -> {
                if (listener != null) listener.onTimeSlotSelected(slot);
            });
        }
    }
}
