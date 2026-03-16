package com.example.cartuneup.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.R;
import com.example.cartuneup.models.AvailableService;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.ServiceViewHolder> {
    private List<AvailableService> services = new ArrayList<>();
    private Set<Integer> selectedServices = new HashSet<>();
    private final ServiceClickListener clickListener;

    public ServiceAdapter(ServiceClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void updateServices(List<AvailableService> newServices, List<AvailableService> selected) {
        this.services = newServices != null ? newServices : new ArrayList<>();
        this.selectedServices.clear();
        for (AvailableService service : selected) {
            this.selectedServices.add(service.getId());
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.service_item, parent, false);
        return new ServiceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        holder.bind(services.get(position));
    }

    @Override
    public int getItemCount() {
        return services.size();
    }

    class ServiceViewHolder extends RecyclerView.ViewHolder {
        private final CardView cardView;
        private final ImageView serviceImage;
        private final TextView serviceTitle;
        private final TextView servicePrice;
        private final CheckBox checkBox;

        public ServiceViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.service_card);
            serviceImage = itemView.findViewById(R.id.service_image);
            serviceTitle = itemView.findViewById(R.id.service_title);
            servicePrice = itemView.findViewById(R.id.service_price);
            checkBox = itemView.findViewById(R.id.service_checkbox);

            checkBox.setOnClickListener(v -> {
                AvailableService service = services.get(getAdapterPosition());
                boolean isSelected = checkBox.isChecked();
                handleServiceSelection(service, isSelected);
            });

            // Обработчик для всей карточки
            itemView.setOnClickListener(v -> {
                AvailableService service = services.get(getAdapterPosition());
                boolean isSelected = !checkBox.isChecked();
                checkBox.setChecked(isSelected);
                handleServiceSelection(service, isSelected);
            });
        }

        private void handleServiceSelection(AvailableService service, boolean isSelected) {
            if (isSelected) {
                selectedServices.add(service.getId());
                animateSelection(true);
            } else {
                selectedServices.remove(service.getId());
                animateSelection(false);
            }
            clickListener.onServiceClick(service, isSelected);
        }

        private void animateSelection(boolean isSelected) {
            float scale = isSelected ? 0.9f : 1.0f;
            cardView.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .setDuration(200)
                    .start();
        }

        public void bind(AvailableService service) {
            serviceTitle.setText(service.getName());
            servicePrice.setText(String.format(Locale.getDefault(), "%.2f руб.", service.getPrice()));
            checkBox.setChecked(selectedServices.contains(service.getId()));

            Picasso.get()
                    .load(service.getImage_url())
                    .placeholder(R.drawable.placeholder)
                    .error(R.drawable.no_image)
                    .into(serviceImage);
        }
    }

    public interface ServiceClickListener {
        void onServiceClick(AvailableService service, boolean isSelected);
    }
}