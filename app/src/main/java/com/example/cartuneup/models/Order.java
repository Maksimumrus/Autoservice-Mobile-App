package com.example.cartuneup.models;

import com.google.gson.annotations.SerializedName;

import java.time.ZonedDateTime;
import java.util.List;

public class Order {
    private int id;
    private int clientVehicleId;
    private int branchId;
    private int mechanicId;
    private int orderSlotId;
    private String startDate;
    private String serviceStart;
    private String endDate;
    private String status;
    private Double totalPrice;
    private String notes;
    private String mileage;
    private String completedAt;
    @SerializedName("services")
    private List<OrderService> services;

    @SerializedName("available_services")
    private List<OrderService> orderServices;

    public int getId() {
        return id;
    }

    public int getClientVehicleId() {
        return clientVehicleId;
    }

    public int getBranchId() { return branchId; }

    public int getMechanicId() { return mechanicId; }

    public int getOrderSlotId() { return orderSlotId; }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getStatus() {
        return status;
    }

    public Double getTotalPrice() {
        return totalPrice;
    }

    public String getNotes() {
        return notes;
    }

    public String getMileage() { return mileage; }

    public String getCompletedAt() { return completedAt; }

    public List<OrderService> getOrderServices() {
        return orderServices;
    }

    public void setOrderServices(List<OrderService> orderServices) { this.orderServices = orderServices; }
    public List<OrderService> getServices() { return services; }

    public String getServiceStart() { return serviceStart; }

    public void setServiceStart(String serviceStart) { this.serviceStart = serviceStart; }
}
