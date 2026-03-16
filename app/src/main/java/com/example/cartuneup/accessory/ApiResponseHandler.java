package com.example.cartuneup.accessory;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import retrofit2.Response;

public class ApiResponseHandler {
    public interface OnSuccess {
        void onSuccess(Map<String, Object> body);
    }

    public interface OnSuccessData<T> {
        void onSuccess (T data);
    }

    public interface OnSuccessId {
        void onSuccess (int id);
    }

    public interface OnSuccessPhotoUrl {
        void onSuccess (String photoUrl);
    }

    public interface OnError {
        void onError(String errorMessage);
    }

    public static void handle(Response<Map<String, Object>> response,
                              OnSuccess onSuccess,
                              OnError onError) {

        if (response.isSuccessful() && response.body() != null) {
            Map<String, Object> body = response.body();
            Boolean success = (Boolean) body.get("success");

            if (Boolean.TRUE.equals(success)) {
                onSuccess.onSuccess(body);
            } else {
                onError.onError(extractErrorMessage(body));
            }
        } else {
            // Случай, когда success = false или HTTP-ошибка (401, 404 и т.д.)
            onError.onError(extractErrorFromErrorBody(response));
        }
    }

    public static <T> void handleWithData (
            Response<Map<String, Object>> response,
            Class<T> dataClass,
            OnSuccessData<T> onSuccess,
            OnError onError
    ) {
        handle(response,
                body -> {
                    Object dataObject = body.get("data");
                    if (dataObject == null) {
                        onError.onError("Отсутствуют данные (data = null)");
                        return;
                    }
                    Gson gson = new Gson();
                    T data = gson.fromJson(gson.toJson(dataObject), dataClass);
                    onSuccess.onSuccess(data);
                },
                onError
        );
    }

    public static <T> void handleWithList(
            Response<Map<String, Object>> response,
            TypeToken<List<T>> typeToken,
            OnSuccessData<List<T>> onSuccess,
            OnError onError
    ) {
        handle(response,
                body -> {
                    Object dataObj = body.get("data");
                    if (dataObj == null) {
                        onError.onError("Отсутствуют данные (data == null)");
                        return;
                    }
                    Gson gson = new Gson();
                    List<T> list = gson.fromJson(gson.toJson(dataObj), typeToken.getType());
                    onSuccess.onSuccess(list);
                },
                onError
        );
    }

    public static void handleWithId(
            Response<Map<String, Object>> response,
            OnSuccessId onSuccess,
            OnError onError
    ) {
        handle(response,
                body -> {
                    Object idObj = body.get("id");
                    if (idObj instanceof Number) {
                        onSuccess.onSuccess(((Number) idObj).intValue());
                    }
                    else if (idObj instanceof String) {
                        try {
                            int id = Integer.parseInt((String) idObj);
                            onSuccess.onSuccess(id);
                        }
                        catch (NumberFormatException e) {
                            onError.onError("ID имеет неверный формат: " + idObj);
                        }
                    }
                    else {
                        onError.onError("ID не найден или имеет неверный формат");
                    }
                },
                onError
        );
    }

    public static void handleWithPhotoUrl(
            Response<Map<String, Object>> response,
            OnSuccessPhotoUrl onSuccess,
            OnError onError
    ) {
        handle(response,
                body -> {
                    Object urlObj = body.get("photo_url");
                    String url = urlObj != null ? urlObj.toString() : null;
                    onSuccess.onSuccess(url);
                },
                onError
        );
    }

    private static String extractErrorMessage(Map<String, Object> body) {
        String error = (String) body.get("error");
        String message = (String) body.get("message");
        return error != null ? error : (message != null ? message : "Неизвестная ошибка");
    }

    private static String extractErrorFromErrorBody(Response<?> response) {
        String defaultMsg = "Ошибка сервера: код " + response.code();

        if (response.errorBody() == null) {
            return defaultMsg;
        }

        try {
            String errorBodyStr = response.errorBody().string();
            if (errorBodyStr.isEmpty()) return defaultMsg;

            JSONObject json = new JSONObject(errorBodyStr);
            String error = json.optString("error");
            String message = json.optString("message");

            return !error.isEmpty() ? error : (!message.isEmpty() ? message : errorBodyStr);
        } catch (IOException | JSONException e) {
            Log.e("ApiResponseHandler", "Ошибка парсинга errorBody", e);
            return defaultMsg;
        }
    }
}
