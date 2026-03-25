package com.example.cartuneup;

import android.app.DatePickerDialog;
import android.content.Context;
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
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.TimeAdapter;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.AvailableService;
import com.google.gson.reflect.TypeToken;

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
    private static final String ARG_VEHICLE_ID = "vehicle_id";
    private static final String ARG_VEHICLE_INFO = "vehicle_info";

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
    private BookingCompleteListener bookingCompleteListener;

    public static BookFragment newInstance(int userId, List<AvailableService> services, int vehicleId, String vehicleInfo) {
        BookFragment fragment = new BookFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        args.putSerializable(ARG_SERVICES, new ArrayList<>(services));
        args.putInt(ARG_VEHICLE_ID, vehicleId);
        args.putString(ARG_VEHICLE_INFO, vehicleInfo);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getInt(ARG_USER_ID, -1);
            selectedServices = (List<AvailableService>) getArguments().getSerializable(ARG_SERVICES);
            selectedVehicleId = getArguments().getInt(ARG_VEHICLE_ID, -1);
            selectedVehicle = getArguments().getString(ARG_VEHICLE_INFO, "");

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

        // Устанавливаем текущую дату
        dateText.setText(dateFormat.format(new Date()));
        updateDateDisplay(dateText.getText().toString());
        // Загружаем доступные времена для выбранной даты
        updateAvailableTimes(dateText.getText().toString());

        return view;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof BookingCompleteListener) {
            bookingCompleteListener = (BookingCompleteListener) context;
        } else {
            // Если активность не реализует интерфейс, кидаем исключение или логируем
            Log.w("BookFragment", "Activity does not implement BookingCompleteListener");
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        bookingCompleteListener = null;
    }

    private void initViews(View view) {
        dateText = view.findViewById(R.id.dateText);
        currDay = view.findViewById(R.id.currDay);
        vehicleInfo = view.findViewById(R.id.vehicleInfo);
        calendar = view.findViewById(R.id.calendar);
        clear = view.findViewById(R.id.clear);
        timeRecyclerView = view.findViewById(R.id.recycler_view);

        vehicleInfo.setText(selectedVehicle);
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
                    updateAvailableTimes(s.toString());
                }
            }
        });
    }

    private void setupTimeSlots() {
        timeRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        timeAdapter = new TimeAdapter(availableTimeSlots, this::onTimeSlotSelected);
        timeRecyclerView.setAdapter(timeAdapter);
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

    private void updateAvailableTimes(String date) {
        if (date == null || date.isEmpty()) return;

//        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
//        apiService.getAvailableTimes("available_times", date)
//                .enqueue(new Callback<Map<String, Object>>() {
//                    @Override
//                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
//                        ApiResponseHandler.handleWithList(response,
//                                new TypeToken<List<String>>() {},
//                                times -> {
//                                    if (!isAdded()) return;
//                                    availableTimeSlots.clear();
//                                    availableTimeSlots.addAll(times);
//                                    timeAdapter.updateTimeSlots(availableTimeSlots);
//                                },
//                                error -> {
//                                    if (!isAdded()) return;
//                                    UiUtils.showError(requireContext(), error);
//                                });
//                    }
//
//                    @Override
//                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
//                        if (!isAdded()) return;
//                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке времени");
//                        Log.e("BookFragment", "Load times error", t);
//                    }
//                });
    }

    private void onTimeSlotSelected(String time) {
        if (selectedVehicleId == -1) {
            UiUtils.showError(requireContext(), "Автомобиль не выбран");
            return;
        }

        String selectedDate = dateText.getText().toString();
        if (selectedDate.isEmpty()) {
            UiUtils.showError(requireContext(), "Выберите дату");
            return;
        }

        confirmBooking(selectedDate, time);
    }

    private void confirmBooking(String date, String time) {
        double totalPrice = 0.0;
        StringBuilder servicesList = new StringBuilder();

        for (AvailableService service : selectedServices) {
            if (servicesList.length() > 0) servicesList.append(", ");
            servicesList.append(service.getName());
            if (service.getPrice() != null) totalPrice += service.getPrice();
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Подтверждение записи")
                .setMessage(String.format(Locale.getDefault(),
                        "Вы записываетесь на %s в %s\nАвтомобиль: %s\nУслуги: %s\nОбщая стоимость: %.2f руб.",
                        date, time, selectedVehicle, servicesList, totalPrice))
                .setPositiveButton("Подтвердить", (dialog, which) -> bookAppointment(date, time))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void bookAppointment(String date, String time) {
        if (selectedVehicleId == -1) {
            UiUtils.showError(requireContext(), "Автомобиль не выбран");
            return;
        }

        // Подготавливаем данные для отправки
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
        apiService.bookService("booking", bookingData)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handle(response,
                                body -> {
                                    Object idObj = body.get("id");
                                    String message = (String) body.get("message");
                                    String successMsg = message != null ? message : "Запись успешно создана";
                                    if (idObj != null) {
                                        successMsg += ". Номер заказа: " + idObj;
                                    }
                                    UiUtils.showSuccessToast(requireContext(), successMsg);

                                    // Уведомляем активность об успешной записи
                                    if (bookingCompleteListener != null) {
                                        bookingCompleteListener.onBookingComplete(userId);
                                    } else {
                                        // Если интерфейс не реализован, возвращаемся на экран услуг вручную
                                        if (getActivity() instanceof MainActivity) {
                                            ((MainActivity) getActivity()).showServicesFragment(userId);
                                        }
                                    }
                                },
                                error -> UiUtils.showError(requireContext(), error)
                        );
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        if (!isAdded()) return;
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                        Log.e("BookFragment", "Booking error", t);
                    }
                });
    }

    // Интерфейс для уведомления активности о завершении записи
    public interface BookingCompleteListener {
        void onBookingComplete(int userId);
    }
}