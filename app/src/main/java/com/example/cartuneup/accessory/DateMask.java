package com.example.cartuneup.accessory;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateMask implements TextWatcher {

    private static final int MAX_LENGTH = 8; // ддммгггг (без точек)
    private final EditText editText;
    private final DateFormatListener listener;
    private String current = "";

    public DateMask(EditText editText, DateFormatListener listener) {
        this.editText = editText;
        this.editText.addTextChangedListener(this);
        this.listener = listener;
    }

    public static String formatDate(String dateStr) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            Date date = inputFormat.parse(dateStr);

            SimpleDateFormat outputFormat = new SimpleDateFormat("EEEE, dd MMMM yyyy'г.'", new Locale("ru"));
            return outputFormat.format(date);
        } catch (ParseException e) {
            return "";
        }
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        if (!s.toString().equals(current)) {
            String clean = s.toString().replaceAll("[^\\d]", "");
            String cleanCurrent = current.replaceAll("[^\\d]", "");

            if (clean.equals(cleanCurrent)) return;

            if (clean.length() > MAX_LENGTH) {
                clean = clean.substring(0, MAX_LENGTH);
            }

            // Форматируем с дополнением нулями и преобразованием года
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < clean.length(); i++) {
                if (i == 2 || i == 4) {
                    formatted.append(".");
                }

                // Дополняем день и месяц нулями
                if ((i == 1 && clean.length() > 1 && clean.charAt(0) > '3') ||
                        (i == 3 && clean.length() > 3 && clean.charAt(2) > '1')) {
                    formatted.insert(formatted.length() - 1, '0');
                }

                formatted.append(clean.charAt(i));
            }

            // Преобразуем короткий год в полный (25 -> 2025)
            if (clean.length() >= 5) {
                int yearDigits = clean.length() - 4;
                String yearPart = clean.substring(4);

                if (yearDigits <= 2) {
                    int currentYear = Calendar.getInstance().get(Calendar.YEAR);
                    int century = currentYear / 100 * 100;
                    int shortYear = Integer.parseInt(yearPart);
                    int fullYear = century + shortYear;

                    // Корректировка для годов в будущем/прошлом
                    if (fullYear < currentYear - 80) {
                        fullYear += 100;
                    }

                    formatted.replace(6, 6 + yearDigits, String.valueOf(fullYear));
                }
            }

            current = formatted.toString();
            editText.removeTextChangedListener(this);
            editText.setText(current);
            editText.setSelection(current.length());
            editText.addTextChangedListener(this);
        }

        if (listener != null && current.length() >= 6) {
            listener.onDateFormatted(current);
        }
    }

    @Override
    public void afterTextChanged(Editable s) {
        // Валидация даты
        if (s.length() == 10) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            sdf.setLenient(false);

            if (listener != null) {
                listener.onDateFormatted(s.toString());
            }

            try {
                Date date = sdf.parse(s.toString());
                Calendar today = Calendar.getInstance();
                today.set(Calendar.HOUR_OF_DAY, 0);
                today.set(Calendar.MINUTE, 0);
                today.set(Calendar.SECOND, 0);
                today.set(Calendar.MILLISECOND, 0);

                if (date.before(today.getTime())) {
                    editText.setError("Дата не может быть в прошлом");
                } else {
                    editText.setError(null);
                }
            } catch (ParseException e) {
                editText.setError("Некорректная дата");
            }
        }
    }

    public interface DateFormatListener {
        void onDateFormatted(String formattedDate);
    }
}
