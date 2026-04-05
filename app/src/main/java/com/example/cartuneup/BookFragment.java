package com.example.cartuneup;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.VehiclesAdapter;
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
    private static final int REQUEST_SERVICES = 100;

    private TextView branchText, mechanicText, servicesText, vehicleText, dateTimeText;
    private EditText mileageEdit;
    private AlertDialog vehicleDialog;
    private Button bookButton;

    // Data
    private int userId;
    private List<AvailableService> selectedServices = new ArrayList<>();
    private int selectedVehicleId = -1;
    private String selectedVehicle = "";
    private Branch selectedBranch;
    private Mechanic selectedMechanic;
    private String selectedDate = "";
    private String selectedTime = "";
    private int selectedMechanicSlotId = 0;

    // Data lists
    private List<Branch> branches = new ArrayList<>();
    private List<Mechanic> mechanics = new ArrayList<>();
    private List<ClientVehicle> clientVehicles = new ArrayList<>();

    private BookingCompleteListener bookingCompleteListener;
    private OnVehicleSelectedListener vehicleListener;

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
        return view;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnVehicleSelectedListener) {
            vehicleListener = (OnVehicleSelectedListener) context;
        } else {
            Log.w("BookFragment", "Activity does not implement OnVehicleSelectedListener");
        }
        // также сохраняем bookingCompleteListener
        if (context instanceof BookingCompleteListener) {
            bookingCompleteListener = (BookingCompleteListener) context;
        } else {
            Log.w("BookFragment", "Activity does not implement BookingCompleteListener");
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        vehicleListener = null;
        bookingCompleteListener = null;
    }

    private void initViews(View view) {
        branchText = view.findViewById(R.id.branch_text);
        mechanicText = view.findViewById(R.id.mechanic_text);
        servicesText = view.findViewById(R.id.services_text);
        vehicleText = view.findViewById(R.id.vehicle_text);
        dateTimeText = view.findViewById(R.id.date_time_text);
        mileageEdit = view.findViewById(R.id.mileage_edit);
        bookButton = view.findViewById(R.id.book_button);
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
        vehicleText.setOnClickListener(v -> showVehicleSelectorDialog());
        dateTimeText.setOnClickListener(v -> showDateTimeDialog());
        bookButton.setOnClickListener(v -> attemptBooking());
    }

    private void loadBranches() {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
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
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getClientVehicles("vehicle", userId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<ClientVehicle>>() {},
                                vehicles -> {
                                    // Добавляем базовый URL к imageUrl, если он относительный
                                    for (ClientVehicle v : vehicles) {
                                        String imageUrl = v.getImageUrl();
                                        if (imageUrl != null && !imageUrl.isEmpty() && !imageUrl.startsWith("http")) {
                                            v.setImageUrl(ApiService.BASE_URL + imageUrl);
                                        }
                                    }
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
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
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
        ServicesFragment fragment = ServicesFragment.newInstance(userId, selectedServices);
        fragment.setTargetFragment(this, REQUEST_SERVICES);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SERVICES && resultCode == Activity.RESULT_OK && data != null) {
            List<AvailableService> services = (List<AvailableService>) data.getSerializableExtra("selected_services");
            if (services != null) {
                selectedServices = services;
                updateSummaryTexts();
            }
        }
    }

    // ---------- Выбор автомобиля (горизонтальный список) ----------
    private void showVehicleSelectorDialog() {
        if (clientVehicles.isEmpty()) {
            UiUtils.showError(requireContext(), "У вас нет автомобилей. Добавьте их в профиле.");
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_vehicle_selector, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.vehicle_recycler);
        ImageButton btnLeft = dialogView.findViewById(R.id.btn_scroll_left);
        ImageButton btnRight = dialogView.findViewById(R.id.btn_scroll_right);

        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false);
        recyclerView.setLayoutManager(layoutManager);

        VehiclesAdapter adapter = new VehiclesAdapter(
                this::loadVehicleImage,
                null,
                vehicle -> {
                    selectedVehicleId = vehicle.getId();
                    selectedVehicle = vehicle.getBrand() + " " + vehicle.getModel() + " (" + vehicle.getLicencePlate() + ")";
                    updateSummaryTexts();
                    if (vehicleListener != null) {
                        vehicleListener.onVehicleSelected(selectedVehicleId, selectedVehicle);
                    }
                    if (vehicleDialog != null && vehicleDialog.isShowing()) {
                        vehicleDialog.dismiss();
                    }
                }
        );
        adapter.updateVehicles(clientVehicles, false);
        recyclerView.setAdapter(adapter);

        // Слушатель прокрутки для обновления видимости стрелок
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                int totalItems = adapter.getItemCount();
                if (totalItems == 0) return;
                int firstVisible = layoutManager.findFirstVisibleItemPosition();
                int lastVisible = layoutManager.findLastVisibleItemPosition();
                btnLeft.setVisibility(firstVisible > 0 ? View.VISIBLE : View.GONE);
                btnRight.setVisibility(lastVisible < totalItems - 1 ? View.VISIBLE : View.GONE);
            }
        });

        // Обработчики нажатия на стрелки
        btnLeft.setOnClickListener(v -> {
            int firstVisible = layoutManager.findFirstVisibleItemPosition();
            if (firstVisible > 0) {
                layoutManager.smoothScrollToPosition(recyclerView, null, firstVisible - 1);
            }
        });

        btnRight.setOnClickListener(v -> {
            int lastVisible = layoutManager.findLastVisibleItemPosition();
            if (lastVisible < adapter.getItemCount() - 1) {
                layoutManager.smoothScrollToPosition(recyclerView, null, lastVisible + 1);
            }
        });

        builder.setView(dialogView)
                .setTitle("Выберите автомобиль")
                .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                .create();

        vehicleDialog = builder.show();

        // Обновить видимость кнопок после отображения диалога
        recyclerView.post(() -> {
            int totalItems = adapter.getItemCount();
            if (totalItems > 0) {
                int firstVisible = layoutManager.findFirstVisibleItemPosition();
                int lastVisible = layoutManager.findLastVisibleItemPosition();
                btnLeft.setVisibility(firstVisible > 0 ? View.VISIBLE : View.GONE);
                btnRight.setVisibility(lastVisible < totalItems - 1 ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void loadVehicleImage(ClientVehicle vehicle, ImageView target) {
        String imageUrl = vehicle.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.car_placeholder)
                    .error(R.drawable.car_placeholder)
                    .into(target);
        } else {
            target.setImageResource(R.drawable.car_placeholder);
        }
    }

    // ---------- Выбор даты и времени ----------
    private void showDateTimeDialog() {
        if (selectedMechanic == null) {
            UiUtils.showError(requireContext(), "Сначала выберите механика");
            return;
        }
        // Вычисляем суммарную длительность услуг в минутах
        int totalDuration = 0;
        for (AvailableService service : selectedServices) {
            totalDuration += service.getTimeRequired();
        }

        DateTimeDialogFragment dialog = DateTimeDialogFragment.newInstance(
                selectedMechanic.getUserId(),
                totalDuration,
                selectedDate,
                selectedMechanicSlotId
        );
        dialog.setOnDateTimeSelectedListener((date, time, slotId) -> {
            selectedDate = date;
            selectedTime = time;
            selectedMechanicSlotId = slotId;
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

        String mileageStr = mileageEdit.getText().toString();
        if (mileageStr.isEmpty()) {
            UiUtils.showError(requireContext(), "Укажите пробег");
            return;
        }
        double mileage = Double.parseDouble(mileageStr);

        Map<String, Object> bookingData = new HashMap<>();
        bookingData.put("clientVehicleId", selectedVehicleId);
        bookingData.put("branchId", selectedBranch.getId());
        bookingData.put("mechanicSlotId", selectedMechanicSlotId);
        bookingData.put("mileage", mileage);

        List<Map<String, Object>> servicesData = new ArrayList<>();
        for (AvailableService service : selectedServices) {
            Map<String, Object> serviceMap = new HashMap<>();
            serviceMap.put("availableServiceId", service.getId());
            serviceMap.put("quantity", 1);
            serviceMap.put("price", service.getPrice());
            servicesData.add(serviceMap);
        }
        bookingData.put("services", servicesData);

        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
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

    public interface OnVehicleSelectedListener {
        void onVehicleSelected(int vehicleId, String vehicleInfo);
    }
}