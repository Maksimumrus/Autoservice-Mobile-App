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

import com.example.cartuneup.adapter.TimeSlotAdapter;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DateTimeDialogFragment extends DialogFragment {
    private static final String ARG_SELECTED_DATE = "selected_date";
    private static final String ARG_SELECTED_TIME = "selected_time";

    private TextView dateText;
    private RecyclerView timeRecyclerView;
    private TimeSlotAdapter timeSlotAdapter;
    private Calendar selectedCalendar = Calendar.getInstance();
    private String selectedTime = "";
    private OnDateTimeSelectedListener listener;

    public static DateTimeDialogFragment newInstance(String currentDate, String currentTime) {
        DateTimeDialogFragment fragment = new DateTimeDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_SELECTED_DATE, currentDate);
        args.putString(ARG_SELECTED_TIME, currentTime);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            String dateStr = getArguments().getString(ARG_SELECTED_DATE);
            selectedTime = getArguments().getString(ARG_SELECTED_TIME, "");
            if (dateStr != null && !dateStr.isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                    selectedCalendar.setTime(sdf.parse(dateStr));
                } catch (ParseException e) {
                    // ignore
                }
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
        timeSlotAdapter = new TimeSlotAdapter(new ArrayList<>(), this::onTimeSlotSelected);
        timeRecyclerView.setAdapter(timeSlotAdapter);
        loadTimeSlots(); // загружаем слоты для текущей даты
    }

    private void loadTimeSlots() {
        // Здесь нужно запросить у сервера свободные слоты для выбранной даты и (возможно) механика
        // Пока заглушка — генерируем 15-минутные интервалы с 9:00 до 21:00
        List<String> slots = generateMockTimeSlots();
        timeSlotAdapter.updateSlots(slots, selectedTime);
    }

    private List<String> generateMockTimeSlots() {
        List<String> slots = new ArrayList<>();
        for (int hour = 9; hour <= 20; hour++) {
            for (int minute = 0; minute < 60; minute += 15) {
                String time = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
                slots.add(time);
            }
        }
        return slots;
    }

    private void onTimeSlotSelected(String time) {
        selectedTime = time;
        dismiss();
        if (listener != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            listener.onDateTimeSelected(sdf.format(selectedCalendar.getTime()), time);
        }
    }

    public void setOnDateTimeSelectedListener(OnDateTimeSelectedListener listener) {
        this.listener = listener;
    }

    public interface OnDateTimeSelectedListener {
        void onDateTimeSelected(String date, String time);
    }
}