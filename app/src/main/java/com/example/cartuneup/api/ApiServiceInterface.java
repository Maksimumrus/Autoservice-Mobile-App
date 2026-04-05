package com.example.cartuneup.api;

import com.example.cartuneup.models.Mechanic;
import com.example.cartuneup.models.Order;
import com.example.cartuneup.models.Client;
import com.example.cartuneup.models.AvailableService;
import com.example.cartuneup.models.User;
import com.example.cartuneup.models.Branch;
import com.example.cartuneup.models.Vehicle;
import com.example.cartuneup.models.VehicleVariant;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Query;

public interface ApiServiceInterface {
    @GET("users.php")
    Call<List<User>> getUsers();

    @GET("users.php")
    Call<User> getUserById(
            @Query("id") int id
    );

    @POST("users.php?action=login")
    Call<Map<String, Object>> login(
            @Body Map<String, String> loginRequest
    );

    @POST("users.php?action=register_client")
    Call<Map<String, Object>> register(
            @Body Map<String, String> registrationRequest
    );

    @POST("users.php?action=logout")
    Call<Map<String, Object>> logout(
            @Body Map<String, String> logoutData
    );

    @PUT("users.php")
    Call<Map<String, Object>> updateUser(
            @Query("id") int id,
            @Body Map<String, String> userData
    );

    @DELETE("users.php")
    Call<Map<String, String>> deleteUser(
            @Query("id") int id
    );

    @GET("clients.php")
    Call<List<Client>> getClients(
            @Query("type") String type
    );

    @GET("clients.php")
    Call<Map<String, Object>> getClientById(
            @Query("type") String type,
            @Query("id") int id
    );

    @GET("clients.php")
    Call<Map<String, Object>> getClientVehicles(
            @Query("type") String type,
            @Query("client_id") int clientId
    );

    @Multipart
    @POST("clients.php")
    Call<Map<String, Object>> uploadClientPhoto(
            @Query("type") String type,
            @Query("id") int clientId,
            @Part MultipartBody.Part photo
    );

    @POST("clients.php")
    Call<Map<String, Object>> addClientVehicle(
            @Query("type") String type,
            @Body Map<String, Object> vehicleData
    );

    @PUT("clients.php")
    Call<Map<String, Object>> updateClient(
            @Query("id") int id,
            @Body Map<String, String> clientData
    );

    @PUT("clients.php")
    Call<Map<String, Object>> updateClientVehicle(
            @Query("type") String type,
            @Query("id") int id,
            @Body Map<String, Object> vehicleData
    );

    @DELETE("clients.php")
    Call<Void> deleteClientPhoto(
            @Query("type") String type,
            @Query("id") int clientId
    );

    @DELETE("clients.php")
    Call<Map<String, Object>> deleteClientVehicle(
            @Query("type") String type,
            @Query("id") int id
    );

    @GET("mechanics.php")
    Call<Map<String, Object>> getAllMechanics();

    @GET("mechanics.php")
    Call<List<Mechanic>> getMechanicById(
            @Query("id") int id
    );

    @GET("mechanics.php")
    Call<Map<String, Object>> getMechanicsByBranchId(
            @Query("branch_id") int branchId
    );

    @GET("services.php")
    Call<Map<String, Object>> getAvailableServices(
            @Query("type") String type
    );

    @GET("services.php")
    Call<Map<String, Object>> getMechanicSlots(
            @Query("type") String type,
            @Query("mechanic_id") int mechanicId,
            @Query("date") String date
    );

    @GET("services.php")
    Call<List<Order>> getAllOrders();

    @GET("services.php")
    Call<Map<String, Object>> getClientOrders(
            @Query("client_id") int clientId);

    @GET("services.php")
    Call<Map<String, Object>> getClientOrder(
            @Query("client_vehicle_id") int clientVehicleId);

    @GET("services.php")
    Call<Map<String, Object>> getOrderById(
            @Query("id") int orderId);

    @POST("services.php")
    Call<Map<String, Object>> bookService(
            @Query("type") String type,
            @Body Map<String, Object> bookingData
    );

    @DELETE("services.php")
    Call<Void> cancelOrder(
            @Query("id") int appointmentId
    );

    @GET("vehicles.php")
    Call<Map<String, Object>> getAllVehicles();

    @GET("vehicles.php")
    Call<Map<String, Object>> getVehicleVariants(
            @Query("action") String action,
            @Query("vehicle_id") int vehicleId
    );

    @GET("vehicles.php")
    Call<Map<String, Object>> getVehicleVariantById(
            @Query("variant_id") int variantId
    );

    @GET("vehicles.php")
    Call<List<String>> getVehicleBrands(
            @Query("action") String action
    );

    @GET("vehicles.php")
    Call<List<String>> getVehicleModels(
            @Query("action") String action,
            @Query("brand") String brand
    );

    @GET("branches.php")
    Call<Map<String, Object>> getAllBranches();

    @GET("branches.php")
    Call<List<Branch>> getBranchById(
            @Query("id") int id
    );
}