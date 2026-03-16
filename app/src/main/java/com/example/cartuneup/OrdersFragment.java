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

import com.example.cartuneup.adapter.OrdersAdapter;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.Order;

import java.util.ArrayList;
import java.util.List;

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
        loadAppointments();

        return view;
    }

    private void setupRecyclerView() {
        adapter = new OrdersAdapter(appointments, this::onAppointmentSelected);
        appointmentsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        appointmentsRecyclerView.setAdapter(adapter);

        // Add divider between items
        DividerItemDecoration dividerItemDecoration = new DividerItemDecoration(
                appointmentsRecyclerView.getContext(),
                DividerItemDecoration.VERTICAL
        );
        appointmentsRecyclerView.addItemDecoration(dividerItemDecoration);
    }

    private void loadAppointments() {
        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
        apiService.getClientOrder(userId).enqueue(new Callback<List<Order>>() {
            @Override
            public void onResponse(Call<List<Order>> call, Response<List<Order>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    appointments.clear();
                    appointments.addAll(response.body());

                    Log.d("API_RESPONSE", "Appointments: " + response.body().toString());
                    for (Order appt : response.body()) {
                        Log.d("API_DETAILS", "Appointment ID: " + appt.getId() +
                                ", Details count: " + (appt.getOrderServices() != null ? appt.getOrderServices().size() : 0));
                    }


                    adapter.notifyDataSetChanged();
                    loadClientVehicles();

                    if (appointments.isEmpty()) {
                        noAppointmentsText.setVisibility(View.VISIBLE);
                        appointmentsRecyclerView.setVisibility(View.GONE);
                    } else {
                        noAppointmentsText.setVisibility(View.GONE);
                        appointmentsRecyclerView.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(getContext(), "Ошибка загрузки записей", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Order>> call, Throwable t) {
                Toast.makeText(getContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void onAppointmentSelected(Order appointment) {
        // Находим автомобиль по ID из записи
        ClientVehicle vehicle = findVehicleById(appointment.getClientVehicleId());
        if (vehicle != null) {
            return;
            // showAppointmentDetails(appointment, vehicle);
        } else {
            Toast.makeText(getContext(), "Автомобиль не найден", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadClientVehicles() {
//        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
//        apiService.getClientVehicles("vehicle", userId).enqueue(new Callback<List<ClientVehicle>>() {
//            @Override
//            public void onResponse(Call<List<ClientVehicle>> call, Response<List<ClientVehicle>> response) {
//                if (response.isSuccessful() && response.body() != null) {
//                    clientVehicles.clear();
//                    clientVehicles.addAll(response.body());
//                    // После загрузки автомобилей обновляем адаптер
//                    adapter.setClientVehicles(clientVehicles);
//                    adapter.notifyDataSetChanged();
//
//                    if (appointments.isEmpty()) {
//                        noAppointmentsText.setVisibility(View.VISIBLE);
//                        appointmentsRecyclerView.setVisibility(View.GONE);
//                    } else {
//                        noAppointmentsText.setVisibility(View.GONE);
//                        appointmentsRecyclerView.setVisibility(View.VISIBLE);
//                    }
//                } else {
//                    Toast.makeText(getContext(), "Не удалось загрузить автомобили", Toast.LENGTH_SHORT).show();
//                }
//            }
//
//            @Override
//            public void onFailure(Call<List<ClientVehicle>> call, Throwable t) {
//                Toast.makeText(getContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
//            }
//        });
    }

    private ClientVehicle findVehicleById(int vehicleId) {
        for (ClientVehicle vehicle : clientVehicles) {
            if (vehicle.getId() == vehicleId) {
                return vehicle;
            }
        }
        return null;
    }

//    private void showAppointmentDetails(Order appointment, ClientVehicle vehicle) {
//        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
//        builder.setTitle("Детали записи");
//
//        try {
//            SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
//            Date startDate = serverFormat.parse(appointment.getStartDate());
//            Date endDate = serverFormat.parse(appointment.getEndDate());
//
//            // Форматируем даты и время отдельно
//            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
//            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
//
//            String startDateStr = dateFormat.format(startDate);
//            String startTimeStr = timeFormat.format(startDate);
//            String endDateStr = dateFormat.format(endDate);
//            String endTimeStr = timeFormat.format(endDate);
//
//            // Проверяем, переносится ли запись на следующий день
//            boolean isMultiDay = !startDateStr.equals(endDateStr);
//
//            String dateTimeInfo;
//            if (isMultiDay) {
//                dateTimeInfo = String.format(Locale.getDefault(),
//                        "Начало: %s %s\n" +
//                                "Окончание: %s %s",
//                        startDateStr, startTimeStr,
//                        endDateStr, endTimeStr);
//            } else {
//                dateTimeInfo = String.format(Locale.getDefault(),
//                        "Дата: %s\n" +
//                                "Время: %s - %s",
//                        startDateStr,
//                        startTimeStr, endTimeStr);
//            }
//
//            StringBuilder servicesList = new StringBuilder("Услуги:\n");
//            if (appointment.getOrderServices() != null && !appointment.getOrderServices().isEmpty()) {
//                for (OrderService detail : appointment.getOrderServices()) {
//                    servicesList.append("• ")
//                            .append(detail.getService_name())
//                            .append(" (")
//                            .append(detail.getQuantity())
//                            .append(" шт.) - ")
//                            .append(String.format(Locale.getDefault(), "%.2f", detail.getPrice()))
//                            .append(" руб.\n");
//                }
//            } else {
//                servicesList.append("Нет информации об услугах\n");
//            }
//
//            builder.setMessage(String.format(Locale.getDefault(),
//                    "%s\n" +
//                            "Статус: %s\n" +
//                            "Автомобиль: %s %s\n" +
//                            "%s" +
//                            "Общая стоимость: %.2f руб.",
//                    dateTimeInfo,
//                    getStatusString(appointment.getStatus()),
//                    vehicle.getBrand(),
//                    vehicle.getModel(),
//                    servicesList.toString(),
//                    appointment.getTotalPrice()));
//
//            builder.setPositiveButton("OK", null);
//
//            if ("pending".equals(appointment.getStatus())) {
//                builder.setNegativeButton("Отменить", (dialog, which) -> {
//                    cancelAppointment(appointment.getId());
//                });
//            }
//
//            builder.show();
//        } catch (ParseException e) {
//            Toast.makeText(getContext(), "Ошибка формата даты", Toast.LENGTH_SHORT).show();
//        }
//    }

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
        new AlertDialog.Builder(getContext())
                .setTitle("Подтверждение отмены")
                .setMessage("Вы уверены, что хотите отменить эту запись?")
                .setPositiveButton("Да", (dialog, which) -> {
                    performCancellation(appointmentId);
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    private void performCancellation(int appointmentId) {
        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
        apiService.cancelOrder(appointmentId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(), "Запись успешно отменена", Toast.LENGTH_SHORT).show();
                    loadAppointments(); // Refresh the list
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