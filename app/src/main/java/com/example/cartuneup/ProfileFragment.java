package com.example.cartuneup;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.cartuneup.accessory.TokenManager;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.accessory.AutoCompleteEditText;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.VehiclesAdapter;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.Client;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.Vehicle;
import com.example.cartuneup.models.VehicleVariant;
import com.google.gson.reflect.TypeToken;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";
    private ActivityResultLauncher<String> requestCameraPermissionLauncher;

    private ActivityResultLauncher<Intent> pickImageLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;

    private ImageView profileImage, btnScrollLeft, btnScrollRight;
    private TextView fullNameText, phoneText, addressText, logoutButton;
    private Button editButton;
    private LinearLayoutManager carsLayoutManager;

    private RecyclerView vehiclesRecyclerView;
    private VehiclesAdapter carsAdapter;
    private List<ClientVehicle> vehiclesList = new ArrayList<>();
    private int currentClientId;

    private Uri photoUri;

    public static ProfileFragment newInstance(int userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentClientId = getArguments().getInt(ARG_USER_ID, -1);
        }

        // Лаунчер для выбора из галереи
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        photoUri = result.getData().getData();
                        uploadProfilePhoto();
                    }
                });

        // Лаунчер для съёмки фото
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                isSuccess -> {
                    if (isSuccess && photoUri != null) {
                        uploadProfilePhoto();
                    }
                });

        // Лаунчер для запроса разрешения камеры
        requestCameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        dispatchTakePictureIntent();
                    } else {
                        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                            new AlertDialog.Builder(requireContext())
                                    .setTitle("Разрешение на камеру")
                                    .setMessage("Без разрешения на камеру вы не сможете сделать фото. Пожалуйста, разрешите доступ в настройках.")
                                    .setPositiveButton("Настройки", (dialog, which) -> {
                                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                                        intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
                                        startActivity(intent);
                                    })
                                    .setNegativeButton("Отмена", null)
                                    .show();
                        } else {
                            UiUtils.showError(requireContext(),
                                    "Для съёмки фото необходимо разрешение на камеру.");
                        }
                    }
                });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        initViews(view);
        setupRecyclerView();
        loadUserData();
        return view;
    }

    private void initViews(View view) {
        profileImage = view.findViewById(R.id.profile_image);
        fullNameText = view.findViewById(R.id.full_name);
        phoneText = view.findViewById(R.id.phone);
        addressText = view.findViewById(R.id.address);
        vehiclesRecyclerView = view.findViewById(R.id.cars_view);
        btnScrollLeft = view.findViewById(R.id.btn_scroll_left);
        btnScrollRight = view.findViewById(R.id.btn_scroll_right);
        editButton = view.findViewById(R.id.edit_button);
        logoutButton = view.findViewById(R.id.logout_button);

        profileImage.setOnClickListener(v -> showImagePickerDialog());
        editButton.setOnClickListener(v -> showEditProfileDialog());
        logoutButton.setOnClickListener(v -> logout());

        btnScrollLeft.setOnClickListener(v -> {
            int firstVisible = carsLayoutManager.findFirstVisibleItemPosition();
            if (firstVisible > 0) {
                carsLayoutManager.smoothScrollToPosition(vehiclesRecyclerView, null, firstVisible - 1);
            }
        });

        btnScrollRight.setOnClickListener(v -> {
            int lastVisible = carsLayoutManager.findLastVisibleItemPosition();
            if (lastVisible < carsAdapter.getItemCount() - 1) {
                carsLayoutManager.smoothScrollToPosition(vehiclesRecyclerView, null, lastVisible + 1);
            }
        });
    }

    private void setupRecyclerView() {
        carsLayoutManager = new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false);
        vehiclesRecyclerView.setLayoutManager(carsLayoutManager);

        carsAdapter = new VehiclesAdapter(
                (vehicle, imageView) -> {
                    if (vehicle.getImageUrl() != null) {
                        Glide.with(this)
                                .load(vehicle.getImageUrl())
                                .placeholder(R.drawable.car_placeholder)
                                .error(R.drawable.car_placeholder)
                                .into(imageView);
                    }
                },
                this::showAddCarDialog,
                this::showCarDetailsDialog
        );

        vehiclesRecyclerView.setAdapter(carsAdapter);

        // Слушатель скролла для обновления видимости стрелок
        vehiclesRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                updateScrollButtonsVisibility();
            }
        });
    }

    private void updateScrollButtonsVisibility() {
        if (carsLayoutManager == null || carsAdapter == null) return;
        int totalItems = carsAdapter.getItemCount();
        if (totalItems == 0) {
            btnScrollLeft.setVisibility(View.GONE);
            btnScrollRight.setVisibility(View.GONE);
            return;
        }
        int firstVisible = carsLayoutManager.findFirstVisibleItemPosition();
        int lastVisible = carsLayoutManager.findLastVisibleItemPosition();

        btnScrollLeft.setVisibility(firstVisible > 0 ? View.VISIBLE : View.GONE);
        btnScrollRight.setVisibility(lastVisible < totalItems - 1 ? View.VISIBLE : View.GONE);
    }

    private void loadUserData() {
        if (currentClientId == -1) {
            UiUtils.showError(requireContext(), "Пользователь не авторизован");
            return;
        }
        loadClientProfile();
        loadClientVehicles();
    }

    private void loadClientProfile() {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getClientById("client", currentClientId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithData(response, Client.class,
                                ProfileFragment.this::updateProfileUI,
                                errorMessage -> UiUtils.showError(requireContext(), errorMessage));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети");
                    }
                });
    }

    private void updateProfileUI(Client client) {
        fullNameText.setText(String.format("%s %s %s",
                client.getLastName(),
                client.getFirstName(),
                client.getPatronymic() != null ? client.getPatronymic() : ""));

        phoneText.setText(client.getPhoneNum());
        // emailText.setText(client.getEmail());
        addressText.setText(client.getAddress() != null ? client.getAddress() : "");

        if (client.getPhotoUrl() != null && !client.getPhotoUrl().isEmpty()) {
            String imageUrl = client.getPhotoUrl().replace("\\", "/");

            Glide.with(this)
                    .load(imageUrl)
                    .error(R.drawable.profile_placeholder) // Запасное изображение при ошибке
                    .circleCrop()
                    .into(profileImage);
        } else {
            profileImage.setImageResource(R.drawable.profile_placeholder);
        }
    }

    private String[] parseFullName(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String lastName = "";
        String firstName = "";
        String patronymic = "";
        if (parts.length >= 1) lastName = parts[0];
        if (parts.length >= 2) firstName = parts[1];
        if (parts.length >= 3) patronymic = parts[2];
        return new String[]{lastName, firstName, patronymic};
    }

    private void showEditProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_profile, null);

        EditText etFullName = dialogView.findViewById(R.id.et_full_name);
        EditText etPhone = dialogView.findViewById(R.id.et_phone);
        EditText etAddress = dialogView.findViewById(R.id.et_address);

        // Формируем текущее ФИО из полей в UI
        String currentFullName = fullNameText.getText().toString().trim();
        etFullName.setText(currentFullName);
        etPhone.setText(phoneText.getText().toString());
        etAddress.setText(addressText.getText().toString());

        builder.setView(dialogView)
                .setTitle("Редактировать профиль")
                .setPositiveButton("Сохранить", (dialog, which) -> {
                    String fullName = etFullName.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();
                    String address = etAddress.getText().toString().trim();

                    if (fullName.isEmpty()) {
                        UiUtils.showErrorToast(requireContext(), "Введите ФИО");
                        return;
                    }
                    if (phone.isEmpty()) {
                        UiUtils.showErrorToast(requireContext(), "Введите телефон");
                        return;
                    }

                    // Разбираем ФИО
                    String[] nameParts = parseFullName(fullName);
                    String lastName = nameParts[0];
                    String firstName = nameParts[1];
                    String patronymic = nameParts[2];

                    if (lastName.isEmpty() || firstName.isEmpty()) {
                        UiUtils.showErrorToast(requireContext(), "Введите хотя бы фамилию и имя");
                        return;
                    }

                    updateProfile(lastName, firstName, patronymic, phone, address);
                })
                .setNegativeButton("Отмена", null)
                .create()
                .show();
    }

    private void updateProfile(String lastName, String firstName, String patronymic,
                               String phone, String address) {
        Map<String, String> profileData = new HashMap<>();
        profileData.put("lastName", lastName);
        profileData.put("firstName", firstName);
        profileData.put("patronymic", patronymic);
        profileData.put("phoneNum", phone);
        //profileData.put("email", email);
        profileData.put("address", address);

        if (lastName.isEmpty() || firstName.isEmpty() || phone.isEmpty()) {
            UiUtils.showError(requireContext(), "Заполните обязательные поля");
            return;
        }

//        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
//            UiUtils.showError(requireContext(), "Введите корректный email");
//            return;
//        }

        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .updateClient(currentClientId, profileData)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handle(response,
                                body -> {
                                    String message = (String) body.get("message");
                                    UiUtils.showSuccessToast(requireContext(), message != null ?
                                            message : "Профиль успешно обновлен");
                                    loadClientProfile();
                                },
                                errorMessage -> {
                                    UiUtils.showError(requireContext(), "Ошибка обновления профиля");
                                });
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети при обновлении профиля");
                        Log.e ("Update", "Error: " + t.getMessage());
                    }
                });
    }

    private void logout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Выход")
                .setMessage("Вы уверены, что хотите выйти?")
                .setPositiveButton("Да", (dialog, which) -> {
                    String token = TokenManager.getToken(requireContext());
                    if (token != null) {
                        Map<String, String> logoutData = new HashMap<>();
                        logoutData.put("token", token);
                        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                                .logout(logoutData)
                                .enqueue(new Callback<Map<String, Object>>() {
                                    @Override
                                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                                        TokenManager.clear(requireContext());
                                        ((MainActivity) requireActivity()).logout();
                                    }
                                    @Override
                                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                                        TokenManager.clear(requireContext());
                                        ((MainActivity) requireActivity()).logout();
                                    }
                                });
                    } else {
                        TokenManager.clear(requireContext());
                        ((MainActivity) requireActivity()).logout();
                    }
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    private void loadClientVehicles() {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getClientVehicles("vehicle", currentClientId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<ClientVehicle>>() {},
                                vehicles -> {
                                    // Добавляем базовый URL к imageUrl, если нужно
                                    for (ClientVehicle v : vehicles) {
                                        String imageUrl = v.getImageUrl();
                                        if (imageUrl != null && !imageUrl.isEmpty() && !imageUrl.startsWith("http")) {
                                            v.setImageUrl(ApiService.BASE_URL + imageUrl);
                                        }
                                    }
                                    updateVehiclesList(vehicles);
                                },
                                error -> UiUtils.showError(ProfileFragment.this.requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(ProfileFragment.this.requireContext(), "Ошибка сети");
                        Log.e("ProfileFragment", "Vehicles load error", t);
                    }
                });
    }

    private void updateVehiclesList(List<ClientVehicle> vehicles) {
        vehiclesList.clear();
        if (vehicles != null) {
            vehiclesList.addAll(vehicles);
        }
        carsAdapter.updateVehicles(vehiclesList, true);
        // Обновляем видимость кнопок после загрузки данных
        vehiclesRecyclerView.post(this::updateScrollButtonsVisibility);
    }

    private void showCarDetailsDialog(ClientVehicle vehicle) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_car_details, null);

        TextView tvBrand = dialogView.findViewById(R.id.tv_brand);
        TextView tvModel = dialogView.findViewById(R.id.tv_model);
        TextView tvType = dialogView.findViewById(R.id.tv_type);
        TextView tvYears = dialogView.findViewById(R.id.tv_years);
        TextView tvGeneration = dialogView.findViewById(R.id.tv_generation);
        TextView tvLicencePlate = dialogView.findViewById(R.id.tv_licence_plate);
        TextView tvVin = dialogView.findViewById(R.id.tv_vin);
        TextView tvEngineModel = dialogView.findViewById(R.id.tv_engine_model);

        tvBrand.setText(vehicle.getBrand());
        tvModel.setText(vehicle.getModel());
        tvType.setText(vehicle.getType());
        tvYears.setText(String.valueOf(vehicle.getYearFrom() + " - " + vehicle.getYearTo()));
        tvGeneration.setText(vehicle.getGeneration());
        tvLicencePlate.setText(vehicle.getLicencePlate());
        tvVin.setText(vehicle.getVin());
        tvEngineModel.setText(vehicle.getEngineModel());

        builder.setView(dialogView)
                .setTitle("Информация об автомобиле")
                .setPositiveButton("Редактировать", (dialog, which) -> {
                    showEditCarDialog(vehicle);
                })
                .setNegativeButton("Закрыть", null)
                .setNeutralButton("Удалить", (dialog, which) -> {
                    showDeleteCarConfirmation(vehicle.getId());
                })
                .create()
                .show();
    }

    private void showAddCarDialog() {
        showEditCarDialog(null);
    }

    private void showEditCarDialog(@Nullable ClientVehicle vehicle) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_edit_car, null);

        AutoCompleteEditText actvBrand = dialogView.findViewById(R.id.actv_brand);
        AutoCompleteEditText actvModel = dialogView.findViewById(R.id.actv_model);
        AutoCompleteEditText actvVariant = dialogView.findViewById(R.id.actv_variant);
//        Spinner spinnerVariant = dialogView.findViewById(R.id.spinner_variant); // нужно добавить в layout
        EditText etLicencePlate = dialogView.findViewById(R.id.et_licence_plate);
        EditText etVin = dialogView.findViewById(R.id.et_vin);
        EditText etNotes = dialogView.findViewById(R.id.et_notes);

        AtomicReference<VehicleVariant> selectedVariant = new AtomicReference<>();

        List<VehicleVariant> variantsList = new ArrayList<>();

        ArrayAdapter<VehicleVariant> variantAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                variantsList
        );
        actvVariant.setAdapter(variantAdapter);
        actvVariant.setThreshold(1);

        actvBrand.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && actvBrand.getAdapter() != null && !actvBrand.getAdapter().isEmpty()) {
                actvBrand.showDropDown();
            }
        });

        actvModel.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && actvModel.getAdapter() != null && !actvModel.getAdapter().isEmpty()) {
                actvModel.showDropDown();
            }
        });

        actvVariant.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && actvVariant.getAdapter() != null && !actvVariant.getAdapter().isEmpty()) {
                actvVariant.showDropDown();
            }

//        actvVariant.setOnFocusChangeListener((v, hasFocus) -> {
//            if (hasFocus && !variantsList.isEmpty()) {
//                actvVariant.showDropDown();
//            }
        });

        // Сохраняем выбранный объект при клике на элемент
        actvVariant.setOnItemClickListener((parent, view, position, id) -> {
            selectedVariant.set((VehicleVariant) parent.getItemAtPosition(position));
        });

//        List<VehicleVariant> variantsList = new ArrayList<>();
//        ArrayAdapter<VehicleVariant> variantAdapter = new ArrayAdapter<>(
//                requireContext(),
//                android.R.layout.simple_spinner_item,
//                variantsList
//        );
//        variantAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
//        spinnerVariant.setAdapter(variantAdapter);

        if (vehicle != null) {
            actvBrand.setText(vehicle.getBrand());
            actvModel.setText(vehicle.getModel());
            etLicencePlate.setText(vehicle.getLicencePlate());
            etVin.setText(vehicle.getVin());
            etNotes.setText(vehicle.getNotes());

            actvBrand.setEnabled(false);
            actvModel.setEnabled(false);
            actvVariant.setEnabled(false);
        }

        else {
            actvBrand.setEnabled(true);
            actvModel.setEnabled(true);
            actvVariant.setEnabled(true);
        }

        setupAutoCompleteText(actvBrand, actvModel, actvVariant, variantAdapter, variantsList, selectedVariant, vehicle);

//        else {
//            // Добавление: нужно выбрать марку, модель, вариант
//            variantLayout.setVisibility(View.VISIBLE);
//            setupMarkaSelection(actvBrand, actvModel, spinnerVariant);
//        }

        builder.setView(dialogView)
                .setTitle(vehicle != null ? "Редактировать автомобиль" : "Добавить автомобиль")
                .setPositiveButton("Сохранить", (dialog, which) -> {
                    // Получаем выбранный вариант
                    VehicleVariant variant = selectedVariant.get();
                    if (variant == null) {
                        UiUtils.showErrorToast(requireContext(), "Выберите модификацию автомобиля");
                        return;
                    }

                    String licencePlate = etLicencePlate.getText().toString();
                    String vin = etVin.getText().toString();
                    String notes = etNotes.getText().toString();

                    if (licencePlate.isEmpty() || vin.isEmpty()) {
                        UiUtils.showErrorToast(requireContext(), "Заполните госномер и VIN");
                        return;
                    }

                    if (vehicle != null) {
                        updateCar(vehicle.getId(), variant.getId(), licencePlate, vin, notes);
                    } else {
                        addNewCar(variant.getId(), licencePlate, vin, notes);
                    }
                })
                .setNegativeButton("Отмена", null)
                .create()
                .show();
    }

    private void setupAutoCompleteText(AutoCompleteEditText actvBrand,
                                       AutoCompleteEditText actvModel,
                                       AutoCompleteEditText actvVariant,
                                       ArrayAdapter<VehicleVariant> variantAdapter,
                                       List<VehicleVariant> variantsList,
                                       AtomicReference<VehicleVariant> selectedVariant,
                                       @Nullable ClientVehicle editVehicle) {
        // Загрузка марок
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getVehicleBrands("brands")
                .enqueue(new Callback<List<String>>() {
                    @Override
                    public void onResponse(Call<List<String>> call, Response<List<String>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ArrayAdapter<String> brandAdapter = new ArrayAdapter<>(
                                    requireContext(),
                                    android.R.layout.simple_dropdown_item_1line,
                                    response.body()
                            );
                            actvBrand.setAdapter(brandAdapter);

                            actvBrand.setOnItemClickListener((parent, view, position, id) -> {
                                String selectedMarka = (String) parent.getItemAtPosition(position);
                                loadModelsForBrand(selectedMarka, actvModel, actvVariant, variantAdapter, variantsList, selectedVariant, editVehicle);
                            });

                            if (editVehicle != null && editVehicle.getBrand() != null) {
                                actvBrand.setText(editVehicle.getBrand(), false);
                                loadModelsForBrand(editVehicle.getBrand(), actvModel, actvVariant, variantAdapter, variantsList, selectedVariant, editVehicle);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<List<String>> call, Throwable t) {
                        if (!isAdded()) return;
                        Log.e("ProfileFragment", "Failed to load marks", t);
                    }
                });
    }

    private void loadModelsForBrand(String brand,
                                    AutoCompleteEditText actvModel,
                                    AutoCompleteEditText actvVariant,
                                    ArrayAdapter<VehicleVariant> variantAdapter,
                                    List<VehicleVariant> variantsList,
                                    AtomicReference<VehicleVariant> selectedVariant,
                                    @Nullable ClientVehicle editVehicle) {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getVehicleModels("models", brand)
                .enqueue(new Callback<List<String>>() {
                    @Override
                    public void onResponse(Call<List<String>> call, Response<List<String>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ArrayAdapter<String> modelAdapter = new ArrayAdapter<>(
                                    requireContext(),
                                    android.R.layout.simple_dropdown_item_1line,
                                    response.body()
                            );
                            actvModel.setAdapter(modelAdapter);

                            // При выборе модели загружаем варианты
                            actvModel.setOnItemClickListener((parent, view, position, id) -> {
                                String selectedModel = (String) parent.getItemAtPosition(position);
                                loadVariantsForModel(brand, selectedModel, actvVariant, variantAdapter, variantsList, selectedVariant, editVehicle);
                            });

                            if (editVehicle != null && editVehicle.getModel() != null) {
                                actvModel.setText(editVehicle.getModel(), false);
                                loadVariantsForModel(editVehicle.getBrand(), editVehicle.getModel(),
                                        actvVariant, variantAdapter, variantsList, selectedVariant, editVehicle);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<List<String>> call, Throwable t) {
                        if (!isAdded()) return;
                        Log.e("ProfileFragment", "Failed to load models", t);
                    }
                });
    }

    private void loadVariantsForModel(String brand, String model,
                                      AutoCompleteEditText actvVariant,
                                      ArrayAdapter<VehicleVariant> variantAdapter,
                                      List<VehicleVariant> variantsList,
                                      AtomicReference<VehicleVariant> selectedVariant,
                                      @Nullable ClientVehicle editVehicle) {
        // 1. Получаем все автомобили и ищем vehicle_id по марке и модели
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getAllVehicles()
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<Vehicle>>() {},
                                vehicles -> {
                                    // Ищем автомобиль с такой маркой и моделью
                                    for (Vehicle v : vehicles) {
                                        if (v.getBrand().equalsIgnoreCase(brand) && v.getModel().equalsIgnoreCase(model)) {
                                            // Нашли – загружаем варианты
                                            loadVariantsByVehicleId(v.getId(), actvVariant, variantAdapter, variantsList, selectedVariant, editVehicle);
                                            return;
                                        }
                                    }
                                    UiUtils.showErrorToast(requireContext(), "Автомобиль не найден в базе");
                                },
                                error -> UiUtils.showErrorToast(requireContext(), "Ошибка загрузки автомобилей: " + error)
                        );
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        if (!isAdded()) return;
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке автомобилей");
                    }
                });
    }

    private void loadVariantsByVehicleId(int vehicleId,
                                         AutoCompleteEditText actvVariant,
                                         ArrayAdapter<VehicleVariant> variantAdapter,
                                         List<VehicleVariant> variantsList,
                                         AtomicReference<VehicleVariant> selectedVariant,
                                         @Nullable ClientVehicle editVehicle) {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getVehicleVariants("variants", vehicleId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<VehicleVariant>>() {},
                                variants -> {
                                    variantsList.clear();
                                    variantsList.addAll(variants);
                                    variantAdapter.notifyDataSetChanged();

                                    if (editVehicle != null && editVehicle.getVehicleVariantId() > 0) {
                                        for (VehicleVariant v : variantsList) {
                                            if (v.getId() == editVehicle.getVehicleVariantId()) {
                                                selectedVariant.set(v);
                                                actvVariant.setText(v.toString(), false);
                                                break;
                                            }
                                        }
                                    }

                                    if (variantsList.isEmpty()) {
                                        UiUtils.showErrorToast(requireContext(), "Нет доступных модификаций для этой модели");
                                    }
                                },
                                error -> UiUtils.showErrorToast(requireContext(), "Ошибка загрузки модификаций: " + error)
                        );
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        if (!isAdded()) return;
                        UiUtils.showError(requireContext(), "Ошибка сети при загрузке модификаций");
                    }
                });
    }

    private void addNewCar(int vehicleVariantId, String licencePlate, String vin, String notes) {
        Map<String, Object> carData = new HashMap<>();
        carData.put("clientId", currentClientId);
        carData.put("vehicleVariantId", vehicleVariantId);
        carData.put("licencePlate", licencePlate);
        carData.put("vin", vin);
        carData.put("notes", notes.isEmpty() ? null : notes);

        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .addClientVehicle("vehicle", carData)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithId(response,
                                id -> {
                                    UiUtils.showSuccessToast(requireContext(), "Автомобиль добавлен");
                                    loadClientVehicles();
                                },
                                error -> {
                                    UiUtils.showError(requireContext(), "Ошибка: " + error);
                                    Log.e("Error", "Ошибка: " + error + "Response: " + response.body());
                                }
                        );
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                        Log.e("Error", "Ошибка сети: " + t.getMessage());
                    }
                });
    }

    private void updateCar(int carId, int vehicleVariantId, String licencePlate, String vin, String notes) {
        Map<String, Object> carData = new HashMap<>();
        carData.put("licencePlate", licencePlate);
        carData.put("vin", vin);
        carData.put("notes", notes.isEmpty() ? null : notes);
        // vehicleVariantId при обновлении не отправляем (сервер его не меняет)

        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .updateClientVehicle("vehicle", carId, carData)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handle(response,
                                body -> {
                                    String message = (String) body.get("message");
                                    UiUtils.showSuccessToast(requireContext(),
                                            message != null ? message : "Автомобиль обновлён");
                                    loadClientVehicles();
                                },
                                error -> UiUtils.showError(requireContext(), "Ошибка: " + error)
                        );
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                    }
                });
    }

    private void showDeleteCarConfirmation(int carId) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Удаление автомобиля")
                .setMessage("Вы уверены, что хотите удалить этот автомобиль?")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    deleteCar(carId);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void deleteCar(int carId) {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .deleteClientVehicle("vehicle", carId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(requireContext(), "Автомобиль удален", Toast.LENGTH_SHORT).show();
                            loadClientVehicles();
                        } else {
                            UiUtils.showError(requireContext(), "Ошибка при удалении автомобиля");
                        }
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                    }
                });
    }

    private void showImagePickerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Изменить фото профиля")
                .setItems(new CharSequence[]{"Сделать фото", "Выбрать из галереи", "Удалить фото"},
                        (dialog, which) -> {
                            switch (which) {
                                case 0:
                                    dispatchTakePictureIntent();
                                    break;
                                case 1:
                                    openGallery();
                                    break;
                                case 2:
                                    showDeletePhotoConfirmation();
                                    break;
                            }
                        })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void dispatchTakePictureIntent() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            // Запрашиваем разрешение
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }

        // Разрешение уже есть — создаём файл и запускаем камеру
        File photoFile = null;
        try {
            photoFile = createImageFile();
        } catch (IOException ex) {
            Toast.makeText(requireContext(), "Ошибка создания файла", Toast.LENGTH_SHORT).show();
            return;
        }

        photoUri = FileProvider.getUriForFile(
                requireContext(),
                requireContext().getPackageName() + ".provider",
                photoFile
        );

        takePictureLauncher.launch(photoUri);
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = requireContext().getCacheDir(); // <-- используем кэш
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private void showDeletePhotoConfirmation() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Удаление фото")
                .setMessage("Вы уверены, что хотите удалить фото профиля?")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    // Вызываем метод удаления фото при подтверждении
                    deleteProfilePhoto();
                })
                .setNegativeButton("Отмена", (dialog, which) -> {
                    // Ничего не делаем, просто закрываем диалог
                    dialog.dismiss();
                })
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void deleteProfilePhoto() {
        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .deleteClientPhoto("client_photo", currentClientId)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (response.isSuccessful()) {
                            // Успешное удаление - обновляем UI
                            profileImage.setImageResource(R.drawable.profile_placeholder);
                            Toast.makeText(requireContext(), "Фото удалено", Toast.LENGTH_SHORT).show();
                        } else {
                            try {
                                String error = response.errorBody() != null ?
                                        response.errorBody().string() : "Неизвестная ошибка";
                                UiUtils.showError(requireContext(), "Не удалось удалить фото: " + error);
                            } catch (IOException e) {
                                UiUtils.showError(requireContext(), "Ошибка при удалении фото");
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                    }
                });
    }

    private void uploadProfilePhoto() {
        if (photoUri == null) {
            UiUtils.showError(requireContext(), "Не выбрано фото");
            return;
        }

        try {
            // 1. Получаем информацию о файле
            ContentResolver contentResolver = requireContext().getContentResolver();
            String mimeType = contentResolver.getType(photoUri);
            String displayName = getFileNameFromUri(photoUri);

            // 2. Создаем временный файл
            File outputDir = requireContext().getCacheDir();
            File tempFile = File.createTempFile("upload_", ".jpg", outputDir);

            // 3. Копируем данные с оптимизацией
            try (InputStream inputStream = contentResolver.openInputStream(photoUri);
                 OutputStream outputStream = new FileOutputStream(tempFile)) {

                if (inputStream == null) {
                    throw new IOException("Не удалось открыть поток для чтения файла");
                }

                // Оптимизация: сжимаем изображение перед загрузкой
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                if (bitmap == null) {
                    throw new IOException("Не удалось декодировать изображение");
                }

                // Сжимаем до разумных размеров (макс. 1024px по большей стороне)
                int maxDimension = Math.max(bitmap.getWidth(), bitmap.getHeight());
                if (maxDimension > 1024) {
                    float scale = 1024f / maxDimension;
                    int width = (int) (bitmap.getWidth() * scale);
                    int height = (int) (bitmap.getHeight() * scale);
                    bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true);
                }

                // Сохраняем сжатое изображение
                try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
                    outputStream.write(byteArrayOutputStream.toByteArray());
                }
            }

            // 4. Подготавливаем запрос
            RequestBody requestFile = RequestBody.create(
                    MediaType.parse(mimeType != null ? mimeType : "image/*"),
                    tempFile
            );

            MultipartBody.Part body = MultipartBody.Part.createFormData(
                    "photo",
                    displayName != null ? displayName : "photo.jpg",
                    requestFile
            );

            ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                    .uploadClientPhoto("client_photo", currentClientId, body)
                    .enqueue(new Callback<Map<String, Object>>() {
                        @Override
                        public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                            ApiResponseHandler.handleWithPhotoUrl(response,
                                    url -> {
                                        loadClientProfile(); // перезагрузит профиль с новым URL
                                        UiUtils.showSuccessToast(requireContext(), "Фото загружено");
                                    },
                                    error -> UiUtils.showError(requireContext(), error)
                            );
                        }

                        @Override
                        public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                            tempFile.delete();
                            UiUtils.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                            Log.e("UploadError", "Ошибка загрузки", t);
                        }
                    });

        } catch (IOException e) {
            Log.e("UploadError", "Ошибка обработки фото", e);
            UiUtils.showError(requireContext(), "Ошибка обработки фото: " + e.getMessage());
        }
    }

    // Вспомогательный метод для получения имени файла из Uri
    private String getFileNameFromUri(Uri uri) {
        String displayName = null;
        try (Cursor cursor = requireContext().getContentResolver().query(
                uri,
                new String[]{MediaStore.MediaColumns.DISPLAY_NAME},
                null, null, null)) {

            if (cursor != null && cursor.moveToFirst()) {
                displayName = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME));
            }
        } catch (Exception e) {
            Log.e("FileNameError", "Не удалось получить имя файла", e);
        }
        return displayName;
    }
}