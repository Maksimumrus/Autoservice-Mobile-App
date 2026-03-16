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
import com.example.cartuneup.models.ClientVehicle;

import java.util.ArrayList;
import java.util.List;

public class VehiclesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_CAR = 0;
    private static final int TYPE_ADD = 1;
    private final VehicleImageLoader imageLoader;
    private final AddCarClickListener addCarClickListener;
    private final CarClickListener carClickListener;
    private List<ClientVehicle> vehicles;
    private boolean showAddButton = true;

    public VehiclesAdapter(VehicleImageLoader imageLoader, AddCarClickListener addCarClickListener, CarClickListener carClickListener) {
        this.imageLoader = imageLoader;
        this.vehicles = vehicles != null ? vehicles : new ArrayList<>();
        this.addCarClickListener = addCarClickListener;
        this.carClickListener = carClickListener;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_ADD) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.add_car_item, parent, false);
            return new AddCarViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.cars_item, parent, false);
            return new CarViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder.getItemViewType() == TYPE_ADD) {
            ((AddCarViewHolder) holder).bind();
        } else {
            ((CarViewHolder) holder).bind(vehicles.get(position));
        }
    }

    @Override
    public int getItemViewType(int position) {
        return position == vehicles.size() ? TYPE_ADD : TYPE_CAR;
    }

    @Override
    public int getItemCount() {
        return vehicles.size() + (showAddButton ? 1 : 0);
    }

    public void updateVehicles(List<ClientVehicle> newVehicles, boolean forceShowAddButton) {
        this.vehicles = newVehicles != null ? newVehicles : new ArrayList<>();
        this.showAddButton = forceShowAddButton || vehicles.isEmpty();
        notifyDataSetChanged();
    }

    public interface VehicleImageLoader {
        void loadVehicleImage(ClientVehicle vehicle, ImageView target);
    }

    public interface AddCarClickListener {
        void onAddCarClick();
    }

    public interface CarClickListener {
        void onCarClick(ClientVehicle vehicle);
    }

    class CarViewHolder extends RecyclerView.ViewHolder {
        private final ImageView carImage;
        private final TextView carModelText;
        private final TextView carYearText;
        private final TextView carLicensePlateText;

        public CarViewHolder(@NonNull View itemView) {
            super(itemView);
            carImage = itemView.findViewById(R.id.car_image);
            carModelText = itemView.findViewById(R.id.car_model);
            carLicensePlateText = itemView.findViewById(R.id.car_licence_plate);
            carYearText = itemView.findViewById(R.id.car_year);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    carClickListener.onCarClick(vehicles.get(position));
                }
            });
        }

        public void bind(ClientVehicle vehicle) {
            if (vehicle == null) return;

            carModelText.setText(String.format("%s %s %s %s",
                    vehicle.getBrand(),  // Используем геттер, который обращается к vehicle
                    vehicle.getModel(),
                    vehicle.getGeneration(),
                    vehicle.getEngineModel()));

            carLicensePlateText.setText(String.valueOf(vehicle.getLicencePlate()));
            String yearText = String.valueOf(vehicle.getYearFrom()) + " - " + String.valueOf((vehicle.getYearTo()));
            carYearText.setText(yearText);

            // Загрузка изображения
            String imageUrl = vehicle.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(imageUrl)
                        .into(carImage);
            } else {
                carImage.setImageResource(R.drawable.car_placeholder);
            }
        }
    }

    class AddCarViewHolder extends RecyclerView.ViewHolder {
        public AddCarViewHolder(@NonNull View itemView) {
            super(itemView);
            itemView.setOnClickListener(v -> addCarClickListener.onAddCarClick());
        }

        public void bind() {
        }
    }
}
