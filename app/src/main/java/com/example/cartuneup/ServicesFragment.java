package com.example.cartuneup;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.ServiceAdapter;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.AvailableService;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ServicesFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";
    private static final String ARG_SELECTED_SERVICES = "selected_services";
    private static final String ARG_IS_SELECTION_MODE = "is_selection_mode";

    private List<AvailableService> availableServiceList = new ArrayList<>();
    private RecyclerView recyclerView;
    private ServiceAdapter serviceAdapter;
    private EditText searchText;
    private ImageView clearSearch;
    private Button bookButton;
    private TextView selectedCountText;
    private int userId;
    private String currentQuery = "";
    private List<AvailableService> selectedServices = new ArrayList<>();
    private boolean isEditMode = false;

    public static ServicesFragment newInstance(int userId, List<AvailableService> selectedServices) {
        ServicesFragment fragment = new ServicesFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        args.putBoolean(ARG_IS_SELECTION_MODE, true);
        if (selectedServices != null) {
            args.putSerializable(ARG_SELECTED_SERVICES, new ArrayList<>(selectedServices));
        }
        fragment.setArguments(args);
        return fragment;
    }

    public static ServicesFragment newInstance(int userId) {
        ServicesFragment fragment = new ServicesFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        args.putBoolean(ARG_IS_SELECTION_MODE, false);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getInt(ARG_USER_ID, -1);
            isEditMode = getArguments().getBoolean(ARG_IS_SELECTION_MODE, false);
            if (isEditMode) {
                List<AvailableService> saved = (List<AvailableService>) getArguments().getSerializable(ARG_SELECTED_SERVICES);
                if (saved != null) {
                    selectedServices.clear();
                    selectedServices.addAll(saved);
                }
            }
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_services, container, false);
        initViews(view);
        setupRecyclerView();
        setupSearch();
        setupBookButton();
        loadServices();
        return view;
    }

    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.recycler_view);
        searchText = view.findViewById(R.id.search);
        clearSearch = view.findViewById(R.id.clear);
        bookButton = view.findViewById(R.id.book_button);
        selectedCountText = view.findViewById(R.id.selected_count);
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        serviceAdapter = new ServiceAdapter(
                this::loadServiceImage,
                this::onServiceCardClick,
                this::onServiceCheckBoxClick
        );
        recyclerView.setAdapter(serviceAdapter);
        serviceAdapter.attachRecyclerView(recyclerView);
    }

    private void loadServiceImage(AvailableService service, ImageView target) {
        String imageUrl = service.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder)
                    .error(R.drawable.no_image)
                    .into(target);
        } else {
            target.setImageResource(R.drawable.no_image);
        }
    }

    // Обработка клика на CheckBox — сразу меняем выбор
    private void onServiceCheckBoxClick(AvailableService service, boolean isSelected) {
        if (isSelected) {
            if (selectedServices.stream().noneMatch(s -> s.getId() == service.getId())) {
                selectedServices.add(service);
            }
        }
        else {
            selectedServices.removeIf(s -> s.getId() == service.getId());
        }
        updateSelectedCount();
    }

    private void onServiceCardClick(AvailableService service) {
        boolean isSelected = selectedServices.stream().anyMatch(s -> s.getId() == service.getId());
        showServiceDetailsDialog(service, isSelected);
    }

    private void showServiceDetailsDialog(AvailableService service, boolean isSelected) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_service_details, null);

        TextView tvName = dialogView.findViewById(R.id.tv_service_name);
        TextView tvDescription = dialogView.findViewById(R.id.tv_service_description);
        TextView tvDuration = dialogView.findViewById(R.id.tv_service_duration);
        TextView tvPrice = dialogView.findViewById(R.id.tv_service_price);

        tvName.setText(service.getName());
        tvDescription.setText(service.getDescription() != null ? service.getDescription() : "Нет описания");
        tvDuration.setText(String.format("Продолжительность: %s ч", service.getTimeRequired()));
        tvPrice.setText(String.format("Цена: %.2f руб.", service.getPrice()));

        builder.setView(dialogView)
                .setTitle("Информация об услуге")
                .setPositiveButton(isSelected ? "Убрать" : "Выбрать", (dialog, which) -> {
                    boolean newSelected = !isSelected;
                    if (newSelected) {
                        if (!selectedServices.contains(service)) {
                            selectedServices.add(service);
                        }
                    } else {
                        selectedServices.remove(service);
                    }
                    serviceAdapter.updateSingleService(service, newSelected, true); // анимация!
                    updateSelectedCount();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void updateSelectedCount() {
        int count = selectedServices.size();
        selectedCountText.setText(String.format(Locale.getDefault(), "Выбрано: %d", count));
        bookButton.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    private void setupSearch() {
        searchText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterServices(s.toString());
                clearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        clearSearch.setOnClickListener(v -> {
            searchText.setText("");
            clearSearch.setVisibility(View.GONE);
        });
    }

    private void setupBookButton() {
        if (isEditMode) {
            bookButton.setText("Готово");
            bookButton.setOnClickListener(v -> {
                if (userId == -1) {
                    UiUtils.showError(requireContext(), "Пользователь не авторизован");
                    return;
                }
                // Возвращаем результат через target fragment
                Fragment target = getTargetFragment();
                if (target != null) {
                    Intent data = new Intent();
                    data.putExtra("selected_services", new ArrayList<>(selectedServices));
                    target.onActivityResult(getTargetRequestCode(), Activity.RESULT_OK, data);
                }
                requireActivity().getSupportFragmentManager().popBackStack();
            });
        }
        else {
            bookButton.setText("Записаться");
            bookButton.setOnClickListener(v -> {
                if (userId == -1) {
                    UiUtils.showError(requireContext(), "Пользователь не авторизован");
                    return;
                }
                if (selectedServices.isEmpty()) {
                    UiUtils.showError(requireContext(), "Выберите хотя бы одну услугу");
                    return;
                }
                // Переход к бронированию
                if (getActivity() instanceof OnServicesSelectedListener) {
                    ((OnServicesSelectedListener) getActivity()).onServicesSelected(userId, new ArrayList<>(selectedServices));
                } else {
                    UiUtils.showError(requireContext(), "Активность не поддерживает выбор услуг");
                }
            });
        }
    }

//    private void onServiceClicked(AvailableService service, boolean isSelected) {
//        MainActivity activity = (MainActivity) requireActivity();
//        List<AvailableService> selectedServices = activity.getSelectedServices();
//
//        if (isSelected) {
//            boolean alreadySelected = selectedServices.stream()
//                    .anyMatch(s -> s.getId() == service.getId());
//            if (!alreadySelected) {
//                selectedServices.add(service);
//            }
//        } else {
//            selectedServices.removeIf(s -> s.getId() == service.getId());
//        }
//
//        activity.setSelectedServices(selectedServices);
//        updateSelectedCount();
//    }

    private void loadServices() {
        ApiServiceInterface apiService = ApiService.getData(requireContext()).create(ApiServiceInterface.class);
        apiService.getAvailableServices("available").enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                ApiResponseHandler.handleWithList(
                        response,
                        new TypeToken<List<AvailableService>>() {},
                        services -> {
                            if (services == null) {
                                services = new ArrayList<>();
                            }
                            // Добавляем полный URL, если нужно
                            for (AvailableService s : services) {
                                String imageUrl = s.getImageUrl();
                                if (imageUrl != null && !imageUrl.isEmpty() && !imageUrl.startsWith("http")) {
                                    s.setImageUrl(ApiService.BASE_URL + imageUrl);
                                }
                            }
                            availableServiceList.clear();
                            availableServiceList.addAll(services);
                            filterServices(currentQuery);
                        },
                        errorMessage -> {
                            if (!isAdded()) return;
                            UiUtils.showError(requireContext(), errorMessage);
                        }
                );
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (!isAdded()) return;
                UiUtils.showError(requireContext(), "Ошибка сети при загрузке услуг");
                Log.e("Error", "Ошибка услуг: " + t.getMessage());
            }
        });
    }

    private void filterServices(String query) {
        currentQuery = query != null ? query : "";
        String q = currentQuery.trim().toLowerCase(Locale.getDefault());

        List<AvailableService> filtered = availableServiceList.stream()
                .filter(service -> {
                    String name = service.getName();
                    return name != null && name.toLowerCase(Locale.getDefault()).contains(q);
                })
                .collect(Collectors.toList());

        serviceAdapter.updateServices(filtered, selectedServices);
        updateSelectedCount(); // <-- добавить
    }

    // Интерфейс для передачи выбранных услуг в активити
    public interface OnServicesSelectedListener {
        void onServicesSelected(int userId, List<AvailableService> selectedServices);
    }
}