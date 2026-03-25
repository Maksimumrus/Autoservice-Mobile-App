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
import com.example.cartuneup.models.OrderService;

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
                String startDateStr = appointment.getStartDate();
                if (startDateStr == null) {
                    dateText.setText("Дата не указана");
                    timeText.setText("Время не указано");
                } else {
                    SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                    SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

                    Date startDate = serverFormat.parse(startDateStr);
                    String startDateFormatted = dateFormat.format(startDate);
                    String startTimeFormatted = timeFormat.format(startDate);

                    String endDateStr = appointment.getEndDate();
                    if (endDateStr != null) {
                        Date endDate = serverFormat.parse(endDateStr);
                        String endDateFormatted = dateFormat.format(endDate);
                        String endTimeFormatted = timeFormat.format(endDate);

                        boolean isMultiDay = !startDateFormatted.equals(endDateFormatted);
                        if (isMultiDay) {
                            dateText.setText(String.format("%s - %s", startDateFormatted, endDateFormatted));
                            timeText.setText(String.format("%s - %s", startTimeFormatted, endTimeFormatted));
                        } else {
                            dateText.setText(startDateFormatted);
                            timeText.setText(String.format("%s - %s", startTimeFormatted, endTimeFormatted));
                        }
                    } else {
                        // endDate отсутствует (заказ ещё не завершён)
                        dateText.setText(startDateFormatted);
                        timeText.setText(startTimeFormatted);
                    }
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

                // Отображение услуг
                if (appointment.getServices() != null && !appointment.getServices().isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (OrderService service : appointment.getServices()) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(service.getServiceName());
                    }
                    servicesText.setText(sb.toString());
                } else {
                    servicesText.setText("Нет услуг");
                }

                priceText.setText(String.format(Locale.getDefault(), "%.2f руб.", appointment.getTotalPrice()));
                statusText.setText(getStatusText(appointment.getStatus()));

                itemView.setOnClickListener(v -> selectionListener.onOrderSelected(appointment));
            } catch (ParseException e) {
                e.printStackTrace();
                dateText.setText("Ошибка формата даты");
                timeText.setText("");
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
            if (status == null) return "Неизвестно";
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
