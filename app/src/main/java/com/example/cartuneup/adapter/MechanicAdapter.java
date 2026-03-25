package com.example.cartuneup.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.cartuneup.R;
import com.example.cartuneup.models.Mechanic;

import java.util.List;

public class MechanicAdapter extends RecyclerView.Adapter<MechanicAdapter.ViewHolder> {
    private List<Mechanic> mechanics;
    private OnMechanicClickListener listener;

    public MechanicAdapter(List<Mechanic> mechanics, OnMechanicClickListener listener) {
        this.mechanics = mechanics;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mechanic, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Mechanic mechanic = mechanics.get(position);
        holder.name.setText(mechanic.getFirstName() + " " + mechanic.getLastName());
        holder.phone.setText(mechanic.getPhoneNum());
        holder.specialization.setText(mechanic.getSpecialization());
        holder.experience.setText("Опыт: " + mechanic.getExperience() + " лет");
        if (mechanic.getPhotoUrl() != null && !mechanic.getPhotoUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(mechanic.getPhotoUrl())
                    .placeholder(R.drawable.profile_placeholder)
                    .into(holder.photo);
        }
        holder.itemView.setOnClickListener(v -> listener.onMechanicClick(mechanic));
    }

    @Override
    public int getItemCount() {
        return mechanics.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView name, phone, specialization, experience;

        ViewHolder(View itemView) {
            super(itemView);
            photo = itemView.findViewById(R.id.mechanic_photo);
            name = itemView.findViewById(R.id.mechanic_name);
            phone = itemView.findViewById(R.id.mechanic_phone);
            specialization = itemView.findViewById(R.id.mechanic_specialization);
            experience = itemView.findViewById(R.id.mechanic_experience);
        }
    }

    public interface OnMechanicClickListener {
        void onMechanicClick(Mechanic mechanic);
    }
}
