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
import androidx.recyclerview.widget.DividerItemDecoration;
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
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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
    private RecyclerView appointmentsRecyclerView;
    private OrdersAdapter adapter;
    private List<Order> appointments = new ArrayList<>();
    private List<ClientVehicle> clientVehicles = new ArrayList<>();
    private TextView noAppointmentsText;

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
        View view = inflater.inflate(R.layout.fragment_my_appointments, container, false);

        appointmentsRecyclerView = view.findViewById(R.id.appointments_recycler_view);
        noAppointmentsText = view.findViewById(R.id.no_appointments_text);

        setupRecyclerView();
        loadAllOrders();

        return view;
    }

    private void setupRecyclerView() {
        adapter = new OrdersAdapter(appointments, this::onAppointmentSelected);
        appointmentsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        appointmentsRecyclerView.setAdapter(adapter);

        DividerItemDecoration dividerItemDecoration = new DividerItemDecoration(
                appointmentsRecyclerView.getContext(),
                DividerItemDecoration.VERTICAL
        );
        appointmentsRecyclerView.addItemDecoration(dividerItemDecoration);
    }

    private void loadAllOrders() {
        ApiService.getData().create(ApiServiceInterface.class)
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
                                        appointments.clear();
                                        adapter.notifyDataSetChanged();
                                        noAppointmentsText.setVisibility(View.VISIBLE);
                                        appointmentsRecyclerView.setVisibility(View.GONE);
                                        return;
                                    }
                                    loadOrdersForVehicles(0, new ArrayList<>());
                                },
                                error -> {
                                    UiUtils.showError(requireContext(), error);
                                    noAppointmentsText.setVisibility(View.VISIBLE);
                                    appointmentsRecyclerView.setVisibility(View.GONE);
                                });
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке автомобилей");
                        noAppointmentsText.setVisibility(View.VISIBLE);
                        appointmentsRecyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private void loadOrdersForVehicles(int index, List<Order> accumulatedOrders) {
        if (index >= clientVehicles.size()) {
            appointments.clear();
            appointments.addAll(accumulatedOrders);
            // Сортируем по дате (от новых к старым)
            appointments.sort((o1, o2) -> o2.getStartDate().compareTo(o1.getStartDate()));
            adapter.notifyDataSetChanged();
            adapter.setClientVehicles(clientVehicles);

            if (appointments.isEmpty()) {
                noAppointmentsText.setVisibility(View.VISIBLE);
                appointmentsRecyclerView.setVisibility(View.GONE);
            } else {
                noAppointmentsText.setVisibility(View.GONE);
                appointmentsRecyclerView.setVisibility(View.VISIBLE);
            }
            return;
        }

        int vehicleId = clientVehicles.get(index).getId();
        ApiService.getData().create(ApiServiceInterface.class)
                .getClientOrder(vehicleId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<Order>>() {},
                                orders -> {
                                    accumulatedOrders.addAll(orders);
                                    loadOrdersForVehicles(index + 1, accumulatedOrders);
                                    Gson gson = new Gson();
                                    String json = gson.toJson(response.body());
                                    Log.d("RAW_JSON", json);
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

    private void onAppointmentSelected(Order appointment) {
        ApiService.getData().create(ApiServiceInterface.class)
                .getOrderById(appointment.getId())
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithData(response,
                                Order.class,
                                fullOrder -> {
                                    ClientVehicle vehicle = findVehicleById(fullOrder.getClientVehicleId());
                                    if (vehicle != null) {
                                        showAppointmentDetails(fullOrder, vehicle);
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

    private void showAppointmentDetails(Order appointment, ClientVehicle vehicle) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Детали записи");

        try {
            String startDateStr = appointment.getStartDate();
            if (startDateStr == null) {
                builder.setMessage("Дата не указана");
                builder.setPositiveButton("OK", null);
                builder.show();
                return;
            }

            SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

            Date startDate = serverFormat.parse(startDateStr);
            String startDateFormatted = dateFormat.format(startDate);
            String startTimeFormatted = timeFormat.format(startDate);

            String endDateStr = appointment.getEndDate();
            String dateTimeInfo;
            if (endDateStr == null) {
                dateTimeInfo = String.format("Дата: %s\nВремя: %s", startDateFormatted, startTimeFormatted);
            } else {
                Date endDate = serverFormat.parse(endDateStr);
                String endDateFormatted = dateFormat.format(endDate);
                String endTimeFormatted = timeFormat.format(endDate);
                if (startDateFormatted.equals(endDateFormatted)) {
                    dateTimeInfo = String.format("Дата: %s\nВремя: %s - %s", startDateFormatted, startTimeFormatted, endTimeFormatted);
                } else {
                    dateTimeInfo = String.format("Начало: %s %s\nОкончание: %s %s", startDateFormatted, startTimeFormatted, endDateFormatted, endTimeFormatted);
                }
            }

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

            builder.setMessage(String.format(Locale.getDefault(),
                    "%s\nСтатус: %s\nАвтомобиль: %s %s\n%sОбщая стоимость: %.2f руб.",
                    dateTimeInfo,
                    getStatusString(appointment.getStatus()),
                    vehicle.getBrand(),
                    vehicle.getModel(),
                    servicesList.toString(),
                    appointment.getTotalPrice()));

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
        ApiService.getData().create(ApiServiceInterface.class)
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