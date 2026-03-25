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
    private Set<Integer> selectedServicesIds = new HashSet<>();
    private final ServiceCardClickListener cardClickListener;
    private final ServiceCheckBoxClickListener checkBoxClickListener;
    private final ServiceImageLoader imageLoader;
    private RecyclerView recyclerView;

    public List<AvailableService> getCurrentServices() {
        return services;
    }

    public ServiceAdapter(ServiceImageLoader imageLoader,
                          ServiceCardClickListener cardClickListener,
                          ServiceCheckBoxClickListener checkBoxClickListener) {
        this.imageLoader = imageLoader;
        this.cardClickListener = cardClickListener;
        this.checkBoxClickListener = checkBoxClickListener;
    }

    public void attachRecyclerView(RecyclerView recyclerView) {
        this.recyclerView = recyclerView;
    }

    public void updateServices(List<AvailableService> newServices, List<AvailableService> selected) {
        this.services = newServices != null ? newServices : new ArrayList<>();
        this.selectedServicesIds.clear();
        for (AvailableService service : selected) {
            this.selectedServicesIds.add(service.getId());
        }
        notifyDataSetChanged();
    }

    public void updateSingleService(AvailableService service, boolean isSelected, boolean animate) {
        int position = services.indexOf(service);
        if (position != -1) {
            if (isSelected) {
                selectedServicesIds.add(service.getId());
            } else {
                selectedServicesIds.remove(service.getId());
            }
            if (recyclerView != null) {
                RecyclerView.ViewHolder holder = recyclerView.findViewHolderForAdapterPosition(position);
                if (holder instanceof ServiceViewHolder) {
                    ServiceViewHolder svh = (ServiceViewHolder) holder;
                    svh.checkBox.setChecked(isSelected);
                    if (animate) {
                        svh.animateSelection(isSelected);
                    }
                } else {
                    notifyItemChanged(position);
                }
            } else {
                notifyItemChanged(position);
            }
        }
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

            cardView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                AvailableService service = services.get(position);
                cardClickListener.onServiceCardClick(service);
            });

            // Обработчик для CheckBox (мгновенное изменение)
            checkBox.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                AvailableService service = services.get(position);
                boolean isSelected = checkBox.isChecked();
                handleCheckBoxSelection(service, isSelected);
            });
        }

        private void handleCheckBoxSelection(AvailableService service, boolean isSelected) {
            if (isSelected) {
                selectedServicesIds.add(service.getId());
                animateSelection(true);
            } else {
                selectedServicesIds.remove(service.getId());
                animateSelection(false);
            }
            checkBoxClickListener.onServiceCheckBoxClick(service, isSelected);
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
            checkBox.setChecked(selectedServicesIds.contains(service.getId()));
            imageLoader.loadServiceImage(service, serviceImage);
        }
    }

    public interface ServiceCardClickListener {
        void onServiceCardClick(AvailableService service);
    }

    public interface ServiceCheckBoxClickListener {
        void onServiceCheckBoxClick(AvailableService service, boolean isSelected);
    }

    public interface ServiceImageLoader {
        void loadServiceImage(AvailableService service, ImageView target);
    }
}