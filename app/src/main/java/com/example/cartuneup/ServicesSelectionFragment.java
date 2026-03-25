package com.example.cartuneup;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.support.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.ServiceAdapter;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.AvailableService;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ServicesSelectionFragment extends Fragment {
    private static final String ARG_SELECTED_SERVICES = "selected_services";

    private RecyclerView recyclerView;
    private ServiceAdapter serviceAdapter;
    private List<AvailableService> allServices = new ArrayList<>();
    private List<AvailableService> selectedServices = new ArrayList<>();
    private OnServicesSelectedListener listener;

    public static ServicesSelectionFragment newInstance(List<AvailableService> selectedServices) {
        ServicesSelectionFragment fragment = new ServicesSelectionFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_SELECTED_SERVICES, new ArrayList<>(selectedServices));
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            selectedServices = (List<AvailableService>) getArguments().getSerializable(ARG_SELECTED_SERVICES);
            if (selectedServices == null) selectedServices = new ArrayList<>();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_services_selection, container, false);
        recyclerView = view.findViewById(R.id.services_recycler);
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        //serviceAdapter = new ServiceAdapter(this::loadServiceImage, this::onServiceSelected);
        recyclerView.setAdapter(serviceAdapter);
        loadServices();
        return view;
    }

    private void loadServiceImage(AvailableService service, ImageView target) {
        String url = service.getImageUrl();
        if (url != null && !url.isEmpty()) {
            Glide.with(this).load(url).placeholder(R.drawable.placeholder).into(target);
        } else {
            target.setImageResource(R.drawable.no_image);
        }
    }

    private void onServiceSelected(AvailableService service, boolean isSelected) {
        if (isSelected) {
            if (!selectedServices.contains(service)) {
                selectedServices.add(service);
            }
        } else {
            selectedServices.remove(service);
        }
    }

    private void loadServices() {
        ApiService.getData().create(ApiServiceInterface.class)
                .getAvailableServices("available")
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<AvailableService>>() {},
                                services -> {
                                    allServices = services;
                                    // Добавляем базовый URL к картинкам
                                    for (AvailableService s : allServices) {
                                        String img = s.getImageUrl();
                                        if (img != null && !img.startsWith("http")) {
                                            s.setImageUrl(ApiService.BASE_URL + img);
                                        }
                                    }
                                    serviceAdapter.updateServices(allServices, selectedServices);
                                },
                                error -> UiUtils.showError(requireContext(), error));
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        UiUtils.showError(requireContext(), "Ошибка загрузки услуг");
                    }
                });
    }

    // Кнопка "Готово" – вызывается из активности через Toolbar
    public void onDoneClick() {
        if (listener != null) {
            listener.onServicesSelected(selectedServices);
        }
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    public void setOnServicesSelectedListener(OnServicesSelectedListener listener) {
        this.listener = listener;
    }

    public interface OnServicesSelectedListener {
        void onServicesSelected(List<AvailableService> services);
    }
}