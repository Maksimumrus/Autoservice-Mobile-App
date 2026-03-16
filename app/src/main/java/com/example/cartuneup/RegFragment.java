package com.example.cartuneup;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.cartuneup.accessory.ApiResponseHandler;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegFragment extends Fragment {

    private EditText login, email, password, repeatPassword, firstName, lastName, patronymic, phone;
    private Button nextButton, regButt;
    private LinearLayout firstStepLayout, secondStepLayout;
    private TextView logButt;
    private ImageView backButt;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_reg, container, false);

        initViews(view);
        setupListeners();

        return view;
    }

    private void initViews(View view) {
        login = view.findViewById(R.id.login);
        email = view.findViewById(R.id.email);
        password = view.findViewById(R.id.password);
        repeatPassword = view.findViewById(R.id.repeatPassword);
        firstName = view.findViewById(R.id.firstName);
        lastName = view.findViewById(R.id.lastName);
        patronymic = view.findViewById(R.id.patronymic);
        phone = view.findViewById(R.id.phone);
        nextButton = view.findViewById(R.id.nextButt);
        backButt = view.findViewById(R.id.backButt);
        regButt = view.findViewById(R.id.regButt);
        logButt = view.findViewById(R.id.logButt);
        firstStepLayout = view.findViewById(R.id.firstStepLayout);
        secondStepLayout = view.findViewById(R.id.secondStepLayout);
    }

    private void setupListeners() {
        nextButton.setOnClickListener(v -> {
            if (validateFirstStep()) {
                firstStepLayout.setVisibility(View.GONE);
                secondStepLayout.setVisibility(View.VISIBLE);
            }
        });

        regButt.setOnClickListener(v -> {
            if (validateSecondStep()) {
                registerUser();
            }
        });

        backButt.setOnClickListener(v -> {
            secondStepLayout.setVisibility(View.GONE);
            firstStepLayout.setVisibility(View.VISIBLE);
        });

        logButt.setOnClickListener(v -> {
            ((MainActivity) requireActivity()).showLoginFragment();
        });
    }

    private boolean validateFirstStep() {
        String loginText = login.getText().toString().trim();
        String emailText = email.getText().toString().trim();
        String passwordText = password.getText().toString().trim();
        String repeatPasswordText = repeatPassword.getText().toString().trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
            UiUtils.showErrorToast(requireContext(), "Введите корректный Email");
            return false;
        }

        if (!passwordText.equals(repeatPasswordText)) {
            UiUtils.showErrorToast(requireContext(), "Пароли не совпадают");
            return false;
        }

        if (loginText.isEmpty() || emailText.isEmpty() ||
                passwordText.isEmpty() || repeatPasswordText.isEmpty()) {
            UiUtils.showErrorToast(requireContext(), "Пожалуйста, заполните все поля");
            return false;
        }

        return true;
    }

    private boolean validateSecondStep() {
        String firstNameText = firstName.getText().toString().trim();
        String lastNameText = lastName.getText().toString().trim();
        String phoneText = phone.getText().toString().trim();

        if (phoneText.length() != 11) {
            UiUtils.showErrorToast(requireContext(), "Введите корректный номер телефона (11 цифр, начинается с 8)");
            return false;
        }

        if (firstNameText.isEmpty() || lastNameText.isEmpty() || phoneText.isEmpty()) {
            UiUtils.showErrorToast(requireContext(), "Пожалуйста, заполните все поля");
            return false;
        }
        return true;
    }

    private void registerUser() {
        Map<String, String> registrationRequest = new HashMap<>();
        registrationRequest.put("email", email.getText().toString().trim());
        registrationRequest.put("login", login.getText().toString().trim());
        registrationRequest.put("password", password.getText().toString().trim());
        registrationRequest.put("first_name", firstName.getText().toString().trim());
        registrationRequest.put("last_name", lastName.getText().toString().trim());
        registrationRequest.put("patronymic", patronymic.getText().toString().trim());
        registrationRequest.put("phone_num", phone.getText().toString().trim());

        ApiServiceInterface apiService = ApiService.getData().create(ApiServiceInterface.class);
        Call<Map<String, Object>> call = apiService.register(registrationRequest);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                ApiResponseHandler.handle(response,
                        body -> {
                    String message = (String) body.get("message");
                    UiUtils.showSuccessDialog(requireContext(),
                            message != null ? message : "Успешная регистрация");
                            ((MainActivity) requireActivity()).showLoginFragment();
                        },
                        errorMessage -> {
                            UiUtils.showErrorDialog(requireContext(), "Ошибка регистрации", errorMessage);
                        }
                );
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                UiUtils.showError(requireContext(), "Проверьте подключение к интернету");
            }
        });
    }
}