package com.example.cartuneup;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.OrdersAdapter;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.Order;
import com.example.cartuneup.models.OrderService;
import com.google.gson.reflect.TypeToken;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrdersFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";

    private int userId;
    private RecyclerView ordersRecyclerView;
    private OrdersAdapter adapter;
    private List<ClientVehicle> clientVehicles = new ArrayList<>();
    private TextView noOrdersText;

    public static OrdersFragment newInstance(int userId) {
        OrdersFragment fragment = new OrdersFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getInt(ARG_USER_ID);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_orders, container, false);

        ordersRecyclerView = view.findViewById(R.id.appointments_recycler_view);
        noOrdersText = view.findViewById(R.id.no_appointments_text);

        setupRecyclerView();
        loadAllOrders();

        return view;
    }

    private void setupRecyclerView() {
        adapter = new OrdersAdapter(this::onOrderSelected);
        ordersRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ordersRecyclerView.setAdapter(adapter);
    }

    private void loadAllOrders() {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getClientVehicles("vehicle", userId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<ClientVehicle>>() {},
                                vehicles -> {
                                    clientVehicles.clear();
                                    clientVehicles.addAll(vehicles);
                                    if (clientVehicles.isEmpty()) {
                                        adapter.setData(new ArrayList<>(), new ArrayList<>());
                                        noOrdersText.setVisibility(View.VISIBLE);
                                        ordersRecyclerView.setVisibility(View.GONE);
                                        return;
                                    }
                                    loadOrdersForVehicles(0, new ArrayList<>());
                                },
                                error -> {
                                    UiUtils.showError(requireContext(), error);
                                    noOrdersText.setVisibility(View.VISIBLE);
                                    ordersRecyclerView.setVisibility(View.GONE);
                                });
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке автомобилей");
                        noOrdersText.setVisibility(View.VISIBLE);
                        ordersRecyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private void loadOrdersForVehicles(int index, List<Order> accumulatedOrders) {
        if (index >= clientVehicles.size()) {
            // Распределяем заказы на активные и историю
            List<Order> active = new ArrayList<>();
            List<Order> history = new ArrayList<>();
            for (Order order : accumulatedOrders) {
                if ("pending".equals(order.getStatus()) || "in_progress".equals(order.getStatus())) {
                    active.add(order);
                } else {
                    history.add(order);
                }
            }

            // Сортировка активных по дате начала услуги (serviceStart) – ближайшие сверху
            Collections.sort(active, (o1, o2) -> {
                String d1 = o1.getServiceStart() != null ? o1.getServiceStart() : o1.getStartDate();
                String d2 = o2.getServiceStart() != null ? o2.getServiceStart() : o2.getStartDate();
                return d1.compareTo(d2);
            });
            // Сортировка истории по дате завершения (completedAt) – новые сверху
            Collections.sort(history, (o1, o2) -> {
                String d1 = o1.getCompletedAt() != null ? o1.getCompletedAt() : o1.getStartDate();
                String d2 = o2.getCompletedAt() != null ? o2.getCompletedAt() : o2.getStartDate();
                return d2.compareTo(d1);
            });

            adapter.setData(active, history);
            adapter.setClientVehicles(clientVehicles);

            if (active.isEmpty() && history.isEmpty()) {
                noOrdersText.setVisibility(View.VISIBLE);
                ordersRecyclerView.setVisibility(View.GONE);
            } else {
                noOrdersText.setVisibility(View.GONE);
                ordersRecyclerView.setVisibility(View.VISIBLE);
            }
            return;
        }

        int vehicleId = clientVehicles.get(index).getId();
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getClientOrder(vehicleId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<Order>>() {},
                                orders -> {
                                    accumulatedOrders.addAll(orders);
                                    loadOrdersForVehicles(index + 1, accumulatedOrders);
                                },
                                error -> {
                                    Log.e("OrdersFragment", "Ошибка загрузки заказов: " + error);
                                    loadOrdersForVehicles(index + 1, accumulatedOrders);
                                });
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        Log.e("OrdersFragment", "Ошибка сети", t);
                        loadOrdersForVehicles(index + 1, accumulatedOrders);
                    }
                });
    }

    private void onOrderSelected(Order appointment) {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getOrderById(appointment.getId())
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithData(response,
                                Order.class,
                                fullOrder -> {
                                    ClientVehicle vehicle = findVehicleById(fullOrder.getClientVehicleId());
                                    if (vehicle != null) {
                                        showOrderDetails(fullOrder, vehicle);
                                    } else {
                                        Toast.makeText(getContext(), "Автомобиль не найден", Toast.LENGTH_SHORT).show();
                                    }
                                },
                                error -> UiUtils.showError(requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                    }
                });
    }

    private ClientVehicle findVehicleById(int vehicleId) {
        for (ClientVehicle vehicle : clientVehicles) {
            if (vehicle.getId() == vehicleId) {
                return vehicle;
            }
        }
        return null;
    }

    private void showOrderDetails(Order appointment, ClientVehicle vehicle) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Детали записи");

        try {
            SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

            // 1. Реальная дата и время начала услуги (serviceStart)
            String serviceStartStr = appointment.getServiceStart();
            String serviceDate = "Дата не назначена";
            String serviceStartTime = "";
            if (serviceStartStr != null && !serviceStartStr.isEmpty()) {
                Date serviceStart = serverFormat.parse(serviceStartStr);
                serviceDate = dateFormat.format(serviceStart);
                serviceStartTime = timeFormat.format(serviceStart);
            }

            // 2. Дата и время окончания услуги (endDate, если есть)
            String endDateStr = appointment.getEndDate();
            String endTime = "";
            boolean isMultiDay = false;
            String endDateFormatted = "";
            if (endDateStr != null && !endDateStr.isEmpty()) {
                Date endDate = serverFormat.parse(endDateStr);
                endDateFormatted = dateFormat.format(endDate);
                endTime = timeFormat.format(endDate);
                isMultiDay = !serviceDate.equals(endDateFormatted);
            }

            // Формируем строку даты/времени услуги
            String dateTimeInfo;
            if (serviceStartStr == null || serviceStartStr.isEmpty()) {
                dateTimeInfo = "Дата и время не назначены";
            } else if (endDateStr == null || endDateStr.isEmpty()) {
                dateTimeInfo = String.format("Дата: %s\nВремя: %s", serviceDate, serviceStartTime);
            } else if (isMultiDay) {
                dateTimeInfo = String.format("Начало: %s %s\nОкончание: %s %s", serviceDate, serviceStartTime, endDateFormatted, endTime);
            } else {
                dateTimeInfo = String.format("Дата: %s\nВремя: %s - %s", serviceDate, serviceStartTime, endTime);
            }

            // 3. Дата создания заказа (дополнительная информация)
            String createdInfo = "";
            if (appointment.getStartDate() != null) {
                Date createdDate = serverFormat.parse(appointment.getStartDate());
                String createdDateFormatted = dateFormat.format(createdDate);
                String createdTimeFormatted = timeFormat.format(createdDate);
                createdInfo = String.format("Заказ создан: %s %s\n", createdDateFormatted, createdTimeFormatted);
            }

            // 4. Список услуг
            StringBuilder servicesList = new StringBuilder("Услуги:\n");
            if (appointment.getServices() != null && !appointment.getServices().isEmpty()) {
                for (OrderService detail : appointment.getServices()) {
                    servicesList.append("• ")
                            .append(detail.getServiceName())
                            .append(" (")
                            .append(detail.getQuantity())
                            .append(" шт.) - ")
                            .append(String.format(Locale.getDefault(), "%.2f", detail.getPrice()))
                            .append(" руб.\n");
                }
            } else {
                servicesList.append("Нет информации об услугах\n");
            }

            // 5. Итоговое сообщение
            String message = String.format(Locale.getDefault(),
                    "%s\n%sСтатус: %s\nАвтомобиль: %s %s\n%sОбщая стоимость: %.2f руб.",
                    dateTimeInfo,
                    createdInfo,
                    getStatusString(appointment.getStatus()),
                    vehicle.getBrand(),
                    vehicle.getModel(),
                    servicesList.toString(),
                    appointment.getTotalPrice());

            builder.setMessage(message);
            builder.setPositiveButton("OK", null);
            if ("pending".equals(appointment.getStatus())) {
                builder.setNegativeButton("Отменить", (dialog, which) -> cancelAppointment(appointment.getId()));
            }
            builder.show();

        } catch (ParseException e) {
            Toast.makeText(getContext(), "Ошибка формата даты", Toast.LENGTH_SHORT).show();
        }
    }

    private String getStatusString(String status) {
        switch (status) {
            case "pending": return "Ожидает";
            case "in_progress": return "В процессе";
            case "completed": return "Завершено";
            case "canceled": return "Отменено";
            default: return status;
        }
    }

    private void cancelAppointment(int appointmentId) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Подтверждение отмены")
                .setMessage("Вы уверены, что хотите отменить эту запись?")
                .setPositiveButton("Да", (dialog, which) -> performCancellation(appointmentId))
                .setNegativeButton("Нет", null)
                .show();
    }

    private void performCancellation(int appointmentId) {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .cancelOrder(appointmentId)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(getContext(), "Запись успешно отменена", Toast.LENGTH_SHORT).show();
                            loadAllOrders(); // обновляем список
                        } else {
                            Toast.makeText(getContext(), "Ошибка при отмене записи", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        Toast.makeText(getContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}