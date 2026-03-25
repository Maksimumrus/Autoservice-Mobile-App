package com.example.cartuneup;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.ClientVehicle;
import com.example.cartuneup.models.AvailableService;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity
        implements ServicesFragment.OnServicesSelectedListener, BookFragment.BookingCompleteListener {
    private BottomNavigationView bottomNavigationView;
    private AppBarLayout appBarLayout;

    private int currentUserId = 9;
    private List<AvailableService> selectedServices = new ArrayList<>();
    private int selectedVehicleId = -1;
    private String selectedVehicle = "";
    private List<ClientVehicle> clientVehicles = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        handleIntentUserId();

        if (savedInstanceState == null) {
            if (currentUserId == -1) {
                showLoginFragment();
            } else {
                showServicesFragment(currentUserId);
            }
        }
    }

    private void initViews() {
        appBarLayout = findViewById(R.id.header);
        bottomNavigationView = findViewById(R.id.navigation_bar);

        setupNavigation();
    }

    private void handleIntentUserId () {
        if (getIntent().hasExtra("USER_ID")) {
            currentUserId = getIntent().getIntExtra("USER_ID", -1);
        }
    }

    private void setupNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;

            if (item.getItemId() == R.id.home) {
                selectedFragment = ServicesFragment.newInstance(currentUserId);
            }
            else if (item.getItemId() == R.id.calendar) {
                if (selectedServices.isEmpty()) {
                    UiUtils.showToast(this, "Выберите услуги для записи");
                    return false;
                }
                selectedFragment = BookFragment.newInstance(
                        currentUserId,
                        new ArrayList<>(selectedServices),
                        selectedVehicleId,
                        selectedVehicle
                );
            }
            else if (item.getItemId() == R.id.appointments) {
                selectedFragment = OrdersFragment.newInstance(currentUserId);
            }
            else if (item.getItemId() == R.id.profile) {
                selectedFragment = ProfileFragment.newInstance(currentUserId);
            }

            if (selectedFragment != null) {
                replaceFragment(selectedFragment);
            }
            return true;
        });
    }

    private void replaceFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onServicesSelected(int userId, List<AvailableService> selectedServices) {
        showBookFragmentWithServices(userId, selectedServices);
    }

    @Override
    public void onBookingComplete(int userId) {
        // После успешной записи возвращаемся к списку услуг
        showServicesFragment(userId);
    }

    public void showLoginFragment() {
        replaceFragment(new LoginFragment());
        hideNavigation();
    }

    public void showRegistrationFragment() {
        replaceFragment(new RegFragment());
        hideNavigation();
    }

    public void showServicesFragment(int userId) {
        this.currentUserId = userId;
        replaceFragment(ServicesFragment.newInstance(userId));
        showNavigation();
        bottomNavigationView.setSelectedItemId(R.id.home);
    }

    public void showProfileFragment(int userId) {
        this.currentUserId = userId;
        replaceFragment(ProfileFragment.newInstance(userId));
        showNavigation();
        bottomNavigationView.setSelectedItemId(R.id.profile);
    }

    public void logout() {
        currentUserId = -1;
        selectedServices.clear();
        showLoginFragment();
    }

    public void setSelectedServices(List<AvailableService> services) {
        this.selectedServices.clear();
        this.selectedServices.addAll(services);
    }

    public List<AvailableService> getSelectedServices() {
        return new ArrayList<>(selectedServices);
    }

    public void showBookFragmentWithServices(int userId, List<AvailableService> services) {
        if (services == null || services.isEmpty()) {
            UiUtils.showError(this, "Выберите хотя бы одну услугу");
            return;
        }

       setSelectedServices(services);

        if (selectedVehicleId == -1) {
            showVehicleSelector(() -> {
                replaceFragment(BookFragment.newInstance(
                        userId, new ArrayList<>(selectedServices), selectedVehicleId, selectedVehicle));
                bottomNavigationView.setSelectedItemId(R.id.calendar);
            });
        } else {
            replaceFragment(BookFragment.newInstance(
                    userId, new ArrayList<>(selectedServices), selectedVehicleId, selectedVehicle));
            bottomNavigationView.setSelectedItemId(R.id.calendar);
        }
    }

    private void showVehicleSelector(Runnable onSelectionComplete) {
        ApiService.getData().create(ApiServiceInterface.class)
                .getClientVehicles("vehicle", currentUserId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<ClientVehicle>>() {},
                                vehicles -> {
                                    clientVehicles = vehicles;
                                    showVehicleSelectionDialog(onSelectionComplete);
                                },
                                error -> UiUtils.showError(MainActivity.this, error)
                        );
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(MainActivity.this, "Ошибка сети при загрузке автомобилей");
                    }
                });
    }

    private void showVehicleSelectionDialog(Runnable onSelectionComplete) {
                String[] vehicleNames = clientVehicles.stream()
                .map(v -> v.getBrand() + " " + v.getModel() + " (" + v.getLicencePlate() + ")")
                .toArray(String[]::new);

        new AlertDialog.Builder(this)
                .setTitle("Выберите автомобиль")
                .setSingleChoiceItems(vehicleNames, -1, (dialog, which) -> {
                    selectedVehicleId = clientVehicles.get(which).getId();
                    selectedVehicle = vehicleNames[which];
                    dialog.dismiss();
                    onSelectionComplete.run();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void hideNavigation() {
        bottomNavigationView.setVisibility(View.GONE);
        appBarLayout.setVisibility(View.GONE);
    }

    private void showNavigation() {
        bottomNavigationView.setVisibility(View.VISIBLE);
        appBarLayout.setVisibility(View.VISIBLE);
    }
}
