package com.example.cartuneup;

import android.app.DatePickerDialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.support.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.adapter.TimeSlotAdapter;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.MechanicSlot;
import com.google.gson.reflect.TypeToken;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DateTimeDialogFragment extends DialogFragment {
    private static final String ARG_MECHANIC_ID = "mechanic_id";
    private static final String ARG_TOTAL_DURATION = "total_duration";
    private static final String ARG_SELECTED_DATE = "selected_date";
    private static final String ARG_SELECTED_SLOT_ID = "selected_slot_id";

    private int mechanicId;
    private int totalDuration; // суммарная длительность выбранных услуг в минутах
    private List<MechanicSlot> allSlots = new ArrayList<>();
    private int selectedSlotId = -1;
    private String selectedSlotTime = "";

    private TextView dateText;
    private RecyclerView timeRecyclerView;
    private TimeSlotAdapter timeSlotAdapter;
    private Calendar selectedCalendar = Calendar.getInstance();
    private OnDateTimeSelectedListener listener;

    public static DateTimeDialogFragment newInstance(int mechanicId, int totalDuration,
                                                     String currentDate, int currentSlotId) {
        DateTimeDialogFragment fragment = new DateTimeDialogFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_MECHANIC_ID, mechanicId);
        args.putInt(ARG_TOTAL_DURATION, totalDuration);
        args.putString(ARG_SELECTED_DATE, currentDate);
        args.putInt(ARG_SELECTED_SLOT_ID, currentSlotId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mechanicId = getArguments().getInt(ARG_MECHANIC_ID, -1);
            totalDuration = getArguments().getInt(ARG_TOTAL_DURATION, 0);
            selectedSlotId = getArguments().getInt(ARG_SELECTED_SLOT_ID, -1);
            String dateStr = getArguments().getString(ARG_SELECTED_DATE);
            if (dateStr != null && !dateStr.isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                    selectedCalendar.setTime(sdf.parse(dateStr));
                } catch (ParseException ignored) {}
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_datetime, container, false);
        dateText = view.findViewById(R.id.date_text);
        timeRecyclerView = view.findViewById(R.id.time_recycler);

        setupDatePicker(view);
        setupTimeSlots();

        return view;
    }

    private void setupDatePicker(View view) {
        Button datePickerButton = view.findViewById(R.id.date_picker_button);
        datePickerButton.setOnClickListener(v -> showDatePicker());
        updateDateDisplay();
    }

    private void updateDateDisplay() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        dateText.setText(sdf.format(selectedCalendar.getTime()));
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(requireContext(),
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(year, month, dayOfMonth);
                    updateDateDisplay();
                    loadTimeSlots(); // загружаем слоты для новой даты
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private void setupTimeSlots() {
        timeRecyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 4));
        timeSlotAdapter = new TimeSlotAdapter();
        timeSlotAdapter.setListener(slot -> {
            selectedSlotId = slot.getId();
            selectedSlotTime = slot.getSlotTime().substring(0,5);
            dismiss();
            if (listener != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                listener.onDateTimeSelected(sdf.format(selectedCalendar.getTime()), selectedSlotTime, selectedSlotId);
            }
        });
        timeRecyclerView.setAdapter(timeSlotAdapter);
        loadTimeSlots();
    }

    private void loadTimeSlots() {
        if (mechanicId == -1) return;
        String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(selectedCalendar.getTime());

        ApiService.getData(requireContext()).create(ApiServiceInterface.class)
                .getMechanicSlots("available_slots", mechanicId, dateStr)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                        ApiResponseHandler.handleWithList(response,
                                new TypeToken<List<MechanicSlot>>() {},
                                slots -> {
                                    allSlots = slots;
                                    List<MechanicSlot> available = filterSlotsByDuration(allSlots, totalDuration);
                                    timeSlotAdapter.updateSlots(available, selectedSlotId);
                                },
                                error -> {
                                    if (getContext() != null) {
                                        UiUtils.showError(requireContext(), error);
                                    }
                                });
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        if (getContext() != null) {
                            UiUtils.showError(requireContext(), "Ошибка сети при загрузке слотов");
                        }
                    }
                });
    }

    private List<MechanicSlot> filterSlotsByDuration(List<MechanicSlot> allSlots, int totalDuration) {
        if (totalDuration <= 0) return new ArrayList<>();
        int slotsNeeded = (int) Math.ceil(totalDuration / 15.0); // 15 минут на слот

        // Отфильтровываем слоты с null временем
        List<MechanicSlot> validSlots = new ArrayList<>();
        for (MechanicSlot slot : allSlots) {
            if (slot.getSlotTime() != null) {
                validSlots.add(slot);
            }
        }

        // Сортируем по времени
        validSlots.sort(Comparator.comparing(MechanicSlot::getSlotTime));

        List<MechanicSlot> result = new ArrayList<>();
        for (int i = 0; i <= validSlots.size() - slotsNeeded; i++) {
            boolean enough = true;
            for (int j = 0; j < slotsNeeded; j++) {
                MechanicSlot slot = validSlots.get(i + j);
                if (!slot.getAvailable().equals(true)) {
                    enough = false;
                    break;
                }
            }
            if (enough) {
                result.add(validSlots.get(i));
            }
        }
        return result;
    }

    public void setOnDateTimeSelectedListener(OnDateTimeSelectedListener listener) {
        this.listener = listener;
    }

    public interface OnDateTimeSelectedListener {
        void onDateTimeSelected(String date, String time, int slotId);
    }
}