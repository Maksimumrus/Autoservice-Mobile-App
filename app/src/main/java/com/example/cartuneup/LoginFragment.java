package com.example.cartuneup;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cartuneup.accessory.TokenManager;
import com.example.cartuneup.api.ApiResponseHandler;
import com.example.cartuneup.accessory.UiUtils;
import com.example.cartuneup.api.ApiService;
import com.example.cartuneup.api.ApiServiceInterface;
import com.example.cartuneup.models.User;
import com.google.gson.Gson;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginFragment extends Fragment {
    private EditText login;
    private EditText password;
    private Button logButt;
    private TextView regButt;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_login, container, false);

        initViews(view);
        setupListeners();

        return view;
    }

    private void initViews(View view) {
        login = view.findViewById(R.id.login);
        password = view.findViewById(R.id.password);
        logButt = view.findViewById(R.id.logButt);
        regButt = view.findViewById(R.id.regButt);
    }

    private void setupListeners() {
        logButt.setOnClickListener(v -> {
            if (validateInputs()) login();
        });

        regButt.setOnClickListener(v -> {
            ((MainActivity) requireActivity()).showRegistrationFragment();
        });
    }

    private boolean validateInputs() {
        String loginText = login.getText().toString().trim();
        String passwordText = password.getText().toString().trim();

        if (loginText.isEmpty()) {
            UiUtils.showErrorToast(requireContext(), "Введите логин или почту");
            return false;
        }

        if (passwordText.isEmpty()) {
            UiUtils.showErrorToast(requireContext(), "Введите пароль");
            return false;
        }
        return true;
    }

    private void login() {
        String loginText = login.getText().toString().trim();
        String passwordText = password.getText().toString().trim();

        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("login", loginText);
        if (loginText.contains("@")) {
            loginRequest.put("email", loginText);
            loginRequest.remove("login");
        }
        loginRequest.put("password", passwordText);

        // Используем контекст для создания Retrofit с перехватчиком (хотя при логине токена ещё нет)
        ApiServiceInterface apiService = ApiService.getData(requireContext()).create(ApiServiceInterface.class);
        Call<Map<String, Object>> call = apiService.login(loginRequest);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                ApiResponseHandler.handle(response,
                        body -> {
                            // Успешный вход
                            String message = (String) body.get("message");
                            UiUtils.showSuccessToast(requireContext(),
                                    message != null ? message : "Успешный вход");

                            // Извлекаем токен и данные пользователя
                            String token = (String) body.get("token");
                            Object dataObj = body.get("data");
                            if (token == null || dataObj == null) {
                                UiUtils.showError(requireContext(), "Ошибка: сервер не вернул токен или данные");
                                return;
                            }

                            Gson gson = new Gson();
                            User user = gson.fromJson(gson.toJson(dataObj), User.class);
                            if (user == null) {
                                UiUtils.showError(requireContext(), "Ошибка преобразования данных пользователя");
                                return;
                            }

                            // Сохраняем токен и данные
                            TokenManager.saveToken(requireContext(), token, user.getId(), user);

                            // Переходим в главный экран
                            ((MainActivity) requireActivity()).showServicesFragment(user.getId());
                        },
                        errorMessage -> {
                            UiUtils.showErrorDialog(requireContext(), "Ошибка входа", errorMessage);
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