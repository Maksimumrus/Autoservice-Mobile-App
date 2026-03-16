package com.example.cartuneup.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.R;
import com.example.cartuneup.models.Order;
import com.example.cartuneup.models.ClientVehicle;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OrdersAdapter extends RecyclerView.Adapter<OrdersAdapter.OrderViewHolder> {
    private final List<Order> appointments;
    private final AppointmentSelectionListener selectionListener;
    private List<ClientVehicle> clientVehicles = new ArrayList<>();

    public OrdersAdapter(List<Order> appointments, AppointmentSelectionListener selectionListener) {
        this.appointments = appointments;
        this.selectionListener = selectionListener;
    }

    public void setClientVehicles(List<ClientVehicle> vehicles) {
        this.clientVehicles.clear();
        this.clientVehicles.addAll(vehicles);
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.my_books_items, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order appointment = appointments.get(position);
        holder.bind(appointment);
    }

    @Override
    public int getItemCount() {
        return appointments.size();
    }

    public interface AppointmentSelectionListener {
        void onOrderSelected(Order appointment);
    }

    class OrderViewHolder extends RecyclerView.ViewHolder {
        private final TextView dateText;
        private final TextView timeText;
        private final TextView vehicleText;
        private final TextView servicesText;
        private final TextView priceText;
        private final TextView statusText;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            dateText = itemView.findViewById(R.id.date_text);
            timeText = itemView.findViewById(R.id.time_text);
            vehicleText = itemView.findViewById(R.id.vehicle_text);
            servicesText = itemView.findViewById(R.id.services_text);
            priceText = itemView.findViewById(R.id.price_text);
            statusText = itemView.findViewById(R.id.status_text);
        }

        public void bind(Order appointment) {
            try {
                SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

                Date startDate = serverFormat.parse(appointment.getStartDate());
                Date endDate = serverFormat.parse(appointment.getEndDate());

                String startDateStr = dateFormat.format(startDate);
                String startTimeStr = timeFormat.format(startDate);
                String endDateStr = dateFormat.format(endDate);
                String endTimeStr = timeFormat.format(endDate);

                // Проверяем, переносится ли запись на следующий день
                boolean isMultiDay = !startDateStr.equals(endDateStr);

                if (isMultiDay) {
                    dateText.setText(String.format("%s - %s", startDateStr, endDateStr));
                    timeText.setText(String.format("%s - %s", startTimeStr, endTimeStr));
                } else {
                    dateText.setText(startDateStr);
                    timeText.setText(String.format("%s - %s", startTimeStr, endTimeStr));
                }

                ClientVehicle vehicle = findVehicleById(appointment.getClientVehicleId());
                if (vehicle != null) {
                    vehicleText.setText(String.format("%s %s (%s)",
                            vehicle.getBrand(),
                            vehicle.getModel(),
                            vehicle.getLicencePlate()));
                } else {
                    vehicleText.setText("Автомобиль не найден");
                }

//                if (appointment.getOrderServices() != null && !appointment.getOrderServices().isEmpty()) {
//                    String services = appointment.getOrderServices().get(0).getName();
//                    if (appointment.getOrderServices().size() > 1) {
//                        services += " + ещё " + (appointment.getOrderServices().size() - 1);
//                    }
//                    servicesText.setText(services);
//                } else {
//                    servicesText.setText("Нет услуг");
//                }

                priceText.setText(String.format(Locale.getDefault(), "%.2f руб.", appointment.getTotalPrice()));

                statusText.setText(getStatusText(appointment.getStatus()));

                itemView.setOnClickListener(v -> selectionListener.onOrderSelected(appointment));
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }

        private ClientVehicle findVehicleById(int vehicleId) {
            for (ClientVehicle vehicle : clientVehicles) {
                if (vehicle.getId() == vehicleId) {
                    return vehicle;
                }
            }
            return null;
        }

        private String getStatusText(String status) {
            switch (status) {
                case "pending": return "Ожидает";
                case "in_progress": return "В процессе";
                case "completed": return "Завершено";
                case "canceled": return "Отменено";
                default: return status;
            }
        }
    }
}
