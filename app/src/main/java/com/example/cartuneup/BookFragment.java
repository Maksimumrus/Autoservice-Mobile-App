package com.example.cartuneup;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.accessory.DateMask;
import com.example.cartuneup.adapter.TimeAdapter;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.AvailableService;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";
    private static final String ARG_SERVICES = "selected_services";

    private EditText dateText;
    private TextView currDay, vehicleInfo;
    private ImageView calendar, clear;
    private RecyclerView timeRecyclerView;
    private TimeAdapter timeAdapter;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
    private List<String> availableTimeSlots = new ArrayList<>();
    private int userId;
    private List<AvailableService> selectedServices = new ArrayList<>();
    private List<ClientVehicle> clientVehicles = new ArrayList<>();
    private int selectedVehicleId = -1;
    private String selectedVehicle;
    private double totalPrice = 0.0;

    public static BookFragment newInstance(int userId, List<AvailableService> services, int vehicleId, String vehicleInfo) {
        BookFragment fragment = new BookFragment();
        Bundle args = new Bundle();
        args.putInt("user_id", userId);
        args.putSerializable("selected_services", new ArrayList<>(services));
        args.putInt("vehicle_id", vehicleId);
        args.putString("vehicle_info", vehicleInfo);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getInt("user_id", -1);
            selectedServices = (List<AvailableService>) getArguments().getSerializable("selected_services");
            selectedVehicleId = getArguments().getInt("vehicle_id", -1);
            selectedVehicle = getArguments().getString("vehicle_info", "");

            if (selectedServices == null) {
                selectedServices = new ArrayList<>();
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_book, container, false);
        initViews(view);
        setupDatePicker();
        setupTimeSlots();
        loadClientVehicles();

        // updateAvailableTimes(dateText.getText().toString());
        return view;
    }

    private void initViews(View view) {
        dateText = view.findViewById(R.id.dateText);
        currDay = view.findViewById(R.id.currDay);
        vehicleInfo = view.findViewById(R.id.vehicleInfo);
        calendar = view.findViewById(R.id.calendar);
        clear = view.findViewById(R.id.clear);
        timeRecyclerView = view.findViewById(R.id.recycler_view);
        TextView vehicleInfo = view.findViewById(R.id.vehicleInfo);
        vehicleInfo.setText(selectedVehicle);

        dateText.setText(dateFormat.format(new Date()));
        updateDateDisplay(dateText.getText().toString());
    }

    private void setupDatePicker() {
        calendar.setOnClickListener(v -> showDatePickerDialog());
        clear.setOnClickListener(v -> dateText.setText(""));

        dateText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 10) { // dd.MM.yyyy format
                    updateDateDisplay(s.toString());
                    // updateAvailableTimes(s.toString());
                }
            }
        });
    }

    private void setupTimeSlots() {
        timeRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        timeAdapter = new TimeAdapter(availableTimeSlots, this::onTimeSlotSelected);
        timeRecyclerView.setAdapter(timeAdapter);
    }

    private void loadClientVehicles() {
        // Проверяем, не выбран ли уже автомобиль
        if (selectedVehicleId != -1) {
            return;
        }

//        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
//        apiService.getClientVehicles("vehicle", userId).enqueue(new Callback<List<ClientVehicle>>() {
//            @Override
//            public void onResponse(Call<List<ClientVehicle>> call, Response<List<ClientVehicle>> response) {
//                if (response.isSuccessful() && response.body() != null) {
//                    clientVehicles = response.body();
//                    if (!clientVehicles.isEmpty()) {
//                        showVehicleSelector();
//                    } else {
//                        Toast.makeText(getContext(), "У вас нет зарегистрированных автомобилей", Toast.LENGTH_SHORT).show();
//                    }
//                }
//            }
//
//            @Override
//            public void onFailure(Call<List<ClientVehicle>> call, Throwable t) {
//                Toast.makeText(getContext(), "Ошибка загрузки автомобилей", Toast.LENGTH_SHORT).show();
//            }
//        });
    }

    private void showVehicleSelector() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Выберите автомобиль");

        String[] vehicleNames = clientVehicles.stream()
                .map(v -> v.getBrand() + " " + v.getModel() + " (" + v.getLicencePlate() + ")")
                .toArray(String[]::new);

        builder.setSingleChoiceItems(vehicleNames, -1, (dialog, which) -> {
            selectedVehicleId = clientVehicles.get(which).getId();
            vehicleInfo.setText(vehicleNames[which]);
            dialog.dismiss();
        });

        builder.setNegativeButton("Отмена", (dialog, which) -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });

        builder.show();
    }

//    private void updateAvailableTimes(String date) {
//        if (date.isEmpty()) return;
//        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
//        Call<List<String>> call = apiService.getAvailableTimes("available_times", date);
//
//        call.enqueue(new Callback<List<String>>() {
//            @Override
//            public void onResponse(Call<List<String>> call, Response<List<String>> response) {
//                if (response.isSuccessful() && response.body() != null) {
//                    availableTimeSlots.clear();
//                    availableTimeSlots.addAll(response.body());
//                    timeAdapter.notifyDataSetChanged();
//                }
//            }
//
//            @Override
//            public void onFailure(Call<List<String>> call, Throwable t) {
//                Toast.makeText(getContext(), "Ошибка при загрузке времени", Toast.LENGTH_SHORT).show();
//            }
//        });
//    }

    private void onTimeSlotSelected(String time) {
        if (selectedVehicleId == -1) {
            Toast.makeText(getContext(), "Автомобиль не выбран", Toast.LENGTH_SHORT).show();
            return;
        }

        String selectedDate = dateText.getText().toString();
        if (!selectedDate.isEmpty()) {
            confirmBooking(selectedDate, time);
        } else {
            Toast.makeText(getContext(), "Выберите дату", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmBooking(String date, String time) {
        double totalPrice = 0.0;
        StringBuilder servicesList = new StringBuilder();

        for (AvailableService service : selectedServices) {
            if (servicesList.length() > 0) {
                servicesList.append(", ");
            }
            servicesList.append(service.getName());
            if (service.getPrice() != null) {
                totalPrice += service.getPrice();
            }
        }

        new AlertDialog.Builder(getContext())
                .setTitle("Подтверждение записи")
                .setMessage(String.format(Locale.getDefault(),
                        "Вы записываетесь на %s в %s\nАвтомобиль: %s\nУслуги: %s\nОбщая стоимость: %.2f руб.",
                        date, time,
                        selectedVehicle, // Используем сохраненную строку с авто
                        servicesList.toString(),
                        totalPrice))
                .setPositiveButton("Подтвердить", (dialog, which) -> bookAppointment(date, time))
                .setNegativeButton("Отмена", null)
                .show();
    }


    private void bookAppointment(String date, String time) {
        if (selectedVehicleId == -1) {
            Toast.makeText(getContext(), "Автомобиль не выбран", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Map<String, Object>> servicesData = new ArrayList<>();
        for (AvailableService service : selectedServices) {
            Map<String, Object> serviceMap = new HashMap<>();
            serviceMap.put("id", service.getId());
            serviceMap.put("quantity", 1);
            serviceMap.put("price", service.getPrice());
            servicesData.add(serviceMap);
        }

        Map<String, Object> bookingData = new HashMap<>();
        bookingData.put("client_vehicle_id", selectedVehicleId);
        bookingData.put("date", date);
        bookingData.put("time", time);
        bookingData.put("services", servicesData);

        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
        Call<Map<String, Object>> call = apiService.bookService("booking", bookingData);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(getContext(),
                            "Запись успешно создана! Номер заказа: " + response.body().get("id"),
                            Toast.LENGTH_LONG).show();
                    selectedServices = null;
                    ((MainActivity)requireActivity()).showServicesFragment(userId);
                } else {
                    try {
                        String error = response.errorBody() != null ? response.errorBody().string() : "Unknown error";
                        Toast.makeText(getContext(), "Ошибка: " + error, Toast.LENGTH_SHORT).show();
                        Log.e("Ошибка", error);
                    } catch (IOException e) {
                        Toast.makeText(getContext(), "Ошибка при записи", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Toast.makeText(getContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("Ошибка", t.getMessage());
            }
        });
    }

    private void showDatePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, day) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, day);
                    String formattedDate = dateFormat.format(selected.getTime());
                    dateText.setText(formattedDate);
                    updateDateDisplay(formattedDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(calendar.getTimeInMillis());
        calendar.add(Calendar.MONTH, 3);
        dialog.getDatePicker().setMaxDate(calendar.getTimeInMillis());
        dialog.show();
    }

    private void updateDateDisplay(String dateStr) {
        currDay.setText(DateMask.formatDate(dateStr));
    }
}