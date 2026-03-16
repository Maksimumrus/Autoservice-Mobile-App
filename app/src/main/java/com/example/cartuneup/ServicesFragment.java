package com.example.cartuneup;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.adapter.ServiceAdapter;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.AvailableService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ServicesFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";

    private List<AvailableService> availableServiceList = new ArrayList<>();
    private RecyclerView recyclerView;
    private ServiceAdapter serviceAdapter;
    private EditText searchText;
    private ImageView clearSearch;
    private Button bookButton;
    private TextView selectedCountText;
    private int userId;

    public static ServicesFragment newInstance(int userId) {
        ServicesFragment fragment = new ServicesFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_main, container, false);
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
        serviceAdapter = new ServiceAdapter(this::onServiceClicked);
        recyclerView.setAdapter(serviceAdapter);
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
        bookButton.setOnClickListener(v -> {
            List<AvailableService> selected = ((MainActivity) requireActivity()).getSelectedServices();
            if (selected.isEmpty()) {
                Toast.makeText(getContext(), "Выберите хотя бы одну услугу", Toast.LENGTH_SHORT).show();
            } else {
                ((MainActivity) requireActivity()).showBookFragmentWithServices(
                        userId,
                        new ArrayList<>(selected)
                );
            }
        });
    }

    private void onServiceClicked(AvailableService service, boolean isSelected) {
        List<AvailableService> selectedServices = ((MainActivity) requireActivity()).getSelectedServices();

        if (isSelected) {
            selectedServices.add(service);
        } else {
            selectedServices.remove(service);
        }

        updateSelectedCount();
    }

    private void updateSelectedCount() {
        int count = ((MainActivity) requireActivity()).getSelectedServices().size();
        selectedCountText.setText(String.format(Locale.getDefault(), "Выбрано: %d", count));
        bookButton.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    private void loadServices() {
        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
        apiService.getAvailableServices("available").enqueue(new Callback<List<AvailableService>>() {
            @Override
            public void onResponse(Call<List<AvailableService>> call, Response<List<AvailableService>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    availableServiceList = response.body();
                    filterServices("");
                }
            }

            @Override
            public void onFailure(Call<List<AvailableService>> call, Throwable t) {
                showError("Ошибка загрузки услуг");
            }
        });
    }

    private void filterServices(String query) {
        List<AvailableService> filtered = availableServiceList.stream()
                .filter(service -> service.getName().toLowerCase().contains(query.toLowerCase()))
                .collect(Collectors.toList());
        serviceAdapter.updateServices(filtered, ((MainActivity) requireActivity()).getSelectedServices());
    }

    private void showError(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }
}