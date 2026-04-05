package com.example.cartuneup.adapter;

import android.graphics.Color;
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

public class OrdersAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_ACTIVE_HEADER = 0;
    private static final int TYPE_HISTORY_HEADER = 1;
    private static final int TYPE_ORDER = 2;

    private List<Order> activeOrders = new ArrayList<>();
    private List<Order> historyOrders = new ArrayList<>();
    private List<ClientVehicle> clientVehicles = new ArrayList<>();
    private final OrderSelectionListener listener;

    public OrdersAdapter(OrderSelectionListener listener) {
        this.listener = listener;
    }

    public void setData(List<Order> active, List<Order> history) {
        this.activeOrders = active != null ? active : new ArrayList<>();
        this.historyOrders = history != null ? history : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setClientVehicles(List<ClientVehicle> vehicles) {
        this.clientVehicles = vehicles != null ? vehicles : new ArrayList<>();
    }

    public int getItemViewType(int position) {
        if (!activeOrders.isEmpty()) {
            if (position == 0) return TYPE_ACTIVE_HEADER;
            if (position <= activeOrders.size()) return TYPE_ORDER;
            int offset = 1 + activeOrders.size();
            if (!historyOrders.isEmpty() && position == offset) return TYPE_HISTORY_HEADER;
            if (position > offset) return TYPE_ORDER;
        } else if (!historyOrders.isEmpty()) {
            if (position == 0) return TYPE_HISTORY_HEADER;
            return TYPE_ORDER;
        }
        return TYPE_ORDER;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_ACTIVE_HEADER || viewType == TYPE_HISTORY_HEADER) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.section_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.order_item, parent, false);
            return new OrderViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderViewHolder) {
            String title = (getItemViewType(position) == TYPE_ACTIVE_HEADER) ? "Активные записи" : "История";
            ((HeaderViewHolder) holder).bind(title);
        } else if (holder instanceof OrderViewHolder) {
            Order order = getOrderAtPosition(position);
            if (order != null) {
                ((OrderViewHolder) holder).bind(order);
            }
        }
    }

    private Order getOrderAtPosition(int position) {
        if (!activeOrders.isEmpty()) {
            if (position > 0 && position <= activeOrders.size()) {
                return activeOrders.get(position - 1);
            }
            int offset = 1 + activeOrders.size();
            if (!historyOrders.isEmpty() && position > offset) {
                return historyOrders.get(position - offset - 1);
            }
        } else if (!historyOrders.isEmpty() && position > 0) {
            return historyOrders.get(position - 1);
        }
        return null;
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

    private int getStatusColor(String status) {
        switch (status) {
            case "pending": return Color.parseColor("#FF9800"); // оранжевый
            case "in_progress": return Color.parseColor("#2196F3"); // синий
            case "completed": return Color.parseColor("#4CAF50"); // зелёный
            case "canceled": return Color.parseColor("#F44336"); // красный
            default: return Color.GRAY;
        }
    }

    @Override
    public int getItemCount() {
        int count = 0;
        if (!activeOrders.isEmpty()) count += 1 + activeOrders.size();
        if (!historyOrders.isEmpty()) count += 1 + historyOrders.size();
        return count;
    }

    class OrderViewHolder extends RecyclerView.ViewHolder {
        private final TextView serviceDateText, serviceTimeText, createdDateText, vehicleText, priceText, statusText;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            serviceDateText = itemView.findViewById(R.id.service_date_text);
            serviceTimeText = itemView.findViewById(R.id.service_time_text);
            createdDateText = itemView.findViewById(R.id.created_date_text);
            vehicleText = itemView.findViewById(R.id.vehicle_text);
            priceText = itemView.findViewById(R.id.price_text);
            statusText = itemView.findViewById(R.id.status_text);
        }

        public void bind(Order order) {
            SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

            // Дата и время начала услуги (serviceStart)
            String serviceStartStr = order.getServiceStart();
            if (serviceStartStr != null && !serviceStartStr.isEmpty()) {
                try {
                    Date serviceStart = serverFormat.parse(serviceStartStr);
                    serviceDateText.setText(dateFormat.format(serviceStart));
                    serviceTimeText.setText(timeFormat.format(serviceStart));
                } catch (ParseException e) {
                    serviceDateText.setText("ошибка даты");
                    serviceTimeText.setText("");
                }
            } else {
                serviceDateText.setText("Дата не назначена");
                serviceTimeText.setText("");
            }

            // Дата создания заказа
            if (order.getStartDate() != null) {
                try {
                    Date createdDate = serverFormat.parse(order.getStartDate());
                    createdDateText.setText("Создан: " + dateFormat.format(createdDate) + " " + timeFormat.format(createdDate));
                } catch (ParseException e) {
                    createdDateText.setText("Создан: дата неизвестна");
                }
            } else {
                createdDateText.setText("Создан: дата неизвестна");
            }

            // Автомобиль
            ClientVehicle vehicle = findVehicleById(order.getClientVehicleId());
            if (vehicle != null) {
                vehicleText.setText(String.format("%s %s (%s)", vehicle.getBrand(), vehicle.getModel(), vehicle.getLicencePlate()));
            } else {
                vehicleText.setText("Автомобиль не найден");
            }

            // Цена
            priceText.setText(String.format(Locale.getDefault(), "%.2f руб.", order.getTotalPrice()));

            // Статус
            statusText.setText(getStatusText(order.getStatus()));
            statusText.setBackgroundColor(getStatusColor(order.getStatus()));
            statusText.setPadding(8, 4, 8, 4);

            // Клик по карточке
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onOrderSelected(order);
            });
        }
    }

    class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final TextView headerText;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            headerText = itemView.findViewById(R.id.header_text);
        }

        void bind(String title) {
            headerText.setText(title);
        }
    }

    public interface OrderSelectionListener {
        void onOrderSelected(Order appointment);
    }
}
