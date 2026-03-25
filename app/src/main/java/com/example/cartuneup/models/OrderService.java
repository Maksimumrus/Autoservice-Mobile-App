package com.example.cartuneup.models;

public class OrderService {
    private int id;
    private int orderId;
    private int availableServiceId;
    private int quantity;
    private double price;
    private String serviceName;

    public Double getPrice() {
        return price;
    }

    public int getId() {
        return id;
    }

    public int getOrderId() {
        return orderId;
    }

    public int getAvailableServiceId() {
        return availableServiceId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getServiceName() { return serviceName; }

    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
}
