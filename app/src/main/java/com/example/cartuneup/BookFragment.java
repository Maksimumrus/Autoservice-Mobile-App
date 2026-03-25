package com.example.cartuneup;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.Branch;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.AvailableService;
import com.example.cartuneup.models.Mechanic;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";
    private static final String ARG_SERVICES = "selected_services";
    private static final String ARG_VEHICLE_ID = "vehicle_id";
    private static final String ARG_VEHICLE_INFO = "vehicle_info";

    private TextView branchText, mechanicText, servicesText, vehicleText, dateTimeText;
    private EditText commentEdit;
    private Button actionButton;  // динамическая кнопка: "Записаться" или "Вернуться"

    // Data
    private int userId;
    private List<AvailableService> selectedServices = new ArrayList<>();
    private int selectedVehicleId = -1;
    private String selectedVehicle = "";
    private Branch selectedBranch;
    private Mechanic selectedMechanic;
    private String selectedDate = "";
    private String selectedTime = "";
    private String comment = "";

    // Data lists
    private List<Branch> branches = new ArrayList<>();
    private List<Mechanic> mechanics = new ArrayList<>();
    private List<ClientVehicle> clientVehicles = new ArrayList<>();

    private boolean isServiceSelectionMode = false; // флаг режима выбора услуг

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
            if (selectedServices == null) selectedServices = new ArrayList<>();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_book, container, false);
        initViews(view);
        setupClickListeners();
        loadBranches();
        loadClientVehicles();
        updateSummaryTexts();
        //updateActionButton();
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
        branchText = view.findViewById(R.id.branch_text);
        mechanicText = view.findViewById(R.id.mechanic_text);
        servicesText = view.findViewById(R.id.services_text);
        vehicleText = view.findViewById(R.id.vehicle_text);
        dateTimeText = view.findViewById(R.id.date_time_text);
        commentEdit = view.findViewById(R.id.comment_edit);
        //actionButton = view.findViewById(R.id.action_button);
    }

    private void setupClickListeners() {
        branchText.setOnClickListener(v -> showBranchDialog());
        mechanicText.setOnClickListener(v -> {
            if (selectedBranch == null) {
                UiUtils.showError(requireContext(), "Сначала выберите филиал");
                return;
            }
            showMechanicDialog();
        });
        servicesText.setOnClickListener(v -> showServiceSelectionFragment());
        //vehicleText.setOnClickListener(v -> showVehicleSelector());
        dateTimeText.setOnClickListener(v -> showDateTimeDialog());
//        actionButton.setOnClickListener(v -> {
//            if (isServiceSelectionMode) {
//                // Возврат из выбора услуг — просто закрываем фрагмент услуг и возвращаемся к записи
//                requireActivity().getSupportFragmentManager().popBackStack();
//                isServiceSelectionMode = false;
//                updateActionButton();
//            } else {
//                attemptBooking();
//            }
//        });
    }

    private void loadBranches() {
        ApiService.getData().create(ApiServiceInterface.class)
                .getAllBranches()
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<Branch>>() {},
                                branchesList -> {
                                    branches = branchesList;
                                },
                                error -> UiUtils.showError(requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке филиалов");
                    }
                });
    }

    private void loadClientVehicles() {
        ApiService.getData().create(ApiServiceInterface.class)
                .getClientVehicles("vehicle", userId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<ClientVehicle>>() {},
                                vehicles -> {
                                    clientVehicles = vehicles;
                                },
                                error -> UiUtils.showError(requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке автомобилей");
                    }
                });
    }

    private void updateSummaryTexts() {
        branchText.setText(selectedBranch != null ? selectedBranch.getName() : "Не выбран");
        mechanicText.setText(selectedMechanic != null ? selectedMechanic.getFirstName() + " " + selectedMechanic.getLastName() : "Не выбран");
        vehicleText.setText(!selectedVehicle.isEmpty() ? selectedVehicle : "Не выбран");
        if (!selectedDate.isEmpty() && !selectedTime.isEmpty()) {
            dateTimeText.setText(selectedDate + " " + selectedTime);
        } else {
            dateTimeText.setText("Выбрать дату и время");
        }

        // Отображение услуг через запятую
        if (selectedServices.isEmpty()) {
            servicesText.setText("Не выбраны");
        } else {
            StringBuilder sb = new StringBuilder();
            for (AvailableService s : selectedServices) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(s.getName());
            }
            servicesText.setText(sb.toString());
        }
    }

//    private void updateActionButton() {
//        if (isServiceSelectionMode) {
//            actionButton.setText("Вернуться");
//        } else {
//            actionButton.setText("Записаться");
//        }
//    }

    // ---------- Выбор филиала (подробное окно) ----------
    private void showBranchDialog() {
        BranchPickerDialog dialog = BranchPickerDialog.newInstance(branches);
        dialog.setOnBranchSelectedListener(branch -> {
            selectedBranch = branch;
            selectedMechanic = null; // сброс механика
            updateSummaryTexts();
            // Загружаем механиков для выбранного филиала
            loadMechanicsForBranch(selectedBranch.getId());
        });
        dialog.show(getParentFragmentManager(), "BranchPicker");
    }

    private void loadMechanicsForBranch(int branchId) {
        ApiService.getData().create(ApiServiceInterface.class)
                .getMechanicsByBranchId(branchId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<Mechanic>>() {},
                                mechanicsList -> {
                                    mechanics = mechanicsList;
                                },
                                error -> UiUtils.showError(requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке механиков");
                    }
                });
    }

    // ---------- Выбор механика (подробное окно) ----------
    private void showMechanicDialog() {
        MechanicPickerDialog dialog = MechanicPickerDialog.newInstance(mechanics);
        dialog.setOnMechanicSelectedListener(mechanic -> {
            selectedMechanic = mechanic;
            updateSummaryTexts();
        });
        dialog.show(getParentFragmentManager(), "MechanicPicker");
    }

    // ---------- Выбор услуг через фрагмент ----------
    private void showServiceSelectionFragment() {
        // Передаём текущий список выбранных услуг
        ServicesSelectionFragment fragment = ServicesSelectionFragment.newInstance(selectedServices);
        fragment.setTargetFragment(this, 0);
        fragment.setOnServicesSelectedListener(services -> {
            selectedServices = services;
            updateSummaryTexts();
            // После выхода из фрагмента услуг снимаем режим выбора
            isServiceSelectionMode = false;
            //updateActionButton();
        });
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
        isServiceSelectionMode = true;
        //updateActionButton();
    }

    // ---------- Выбор автомобиля (горизонтальный список) ----------
//    private void showVehicleSelector() {
//        VehicleSelectionDialog dialog = VehicleSelectionDialog.newInstance(clientVehicles, userId);
//        dialog.setOnVehicleSelectedListener((vehicleId, vehicleInfo) -> {
//            selectedVehicleId = vehicleId;
//            selectedVehicle = vehicleInfo;
//            updateSummaryTexts();
//        });
//        dialog.show(getParentFragmentManager(), "VehicleSelector");
//    }

    // ---------- Выбор даты и времени ----------
    private void showDateTimeDialog() {
        DateTimeDialogFragment dialog = DateTimeDialogFragment.newInstance(selectedDate, selectedTime);
        dialog.setOnDateTimeSelectedListener((date, time) -> {
            selectedDate = date;
            selectedTime = time;
            updateSummaryTexts();
        });
        dialog.show(getParentFragmentManager(), "DateTimeDialog");
    }

    // ---------- Запись ----------
    private void attemptBooking() {
        if (selectedBranch == null) {
            UiUtils.showError(requireContext(), "Выберите филиал");
            return;
        }
        if (selectedMechanic == null) {
            UiUtils.showError(requireContext(), "Выберите механика");
            return;
        }
        if (selectedServices.isEmpty()) {
            UiUtils.showError(requireContext(), "Выберите хотя бы одну услугу");
            return;
        }
        if (selectedVehicleId == -1) {
            UiUtils.showError(requireContext(), "Выберите автомобиль");
            return;
        }
        if (selectedDate.isEmpty() || selectedTime.isEmpty()) {
            UiUtils.showError(requireContext(), "Выберите дату и время");
            return;
        }

        comment = commentEdit.getText().toString();

        Map<String, Object> bookingData = new HashMap<>();
        bookingData.put("client_vehicle_id", selectedVehicleId);
        bookingData.put("branch_id", selectedBranch.getId());
        bookingData.put("mechanic_id", selectedMechanic.getUserId());
        bookingData.put("date", selectedDate);
        bookingData.put("time", selectedTime);
        bookingData.put("comment", comment);

        List<Map<String, Object>> servicesData = new ArrayList<>();
        for (AvailableService service : selectedServices) {
            Map<String, Object> serviceMap = new HashMap<>();
            serviceMap.put("id", service.getId());
            serviceMap.put("quantity", 1);
            serviceMap.put("price", service.getPrice());
            servicesData.add(serviceMap);
        }
        bookingData.put("services", servicesData);

        ApiService.getData().create(ApiServiceInterface.class)
                .bookService("booking", bookingData)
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
                                    if (bookingCompleteListener != null) {
                                        bookingCompleteListener.onBookingComplete(userId);
                                    } else if (getActivity() instanceof MainActivity) {
                                        ((MainActivity) getActivity()).showServicesFragment(userId);
                                    }
                                },
                                error -> UiUtils.showError(requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        if (!isAdded()) return;
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                    }
                });
    }

    public interface BookingCompleteListener {
        void onBookingComplete(int userId);
    }
}