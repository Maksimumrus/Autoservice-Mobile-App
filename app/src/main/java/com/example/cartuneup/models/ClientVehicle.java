package com.example.cartuneup.models;

import com.google.gson.annotations.SerializedName;

public class ClientVehicle {
    private int id;
    private String licencePlate;
    private String vin;
    private String notes;
    private String brand;
    private String model;
    private int vehicleVariantId;
    private int yearFrom;
    private int yearTo;
    private String generation;
    private String engineModel;
    private String type;
    private String imageUrl;

    // Геттеры и сеттеры (обязательно для Gson)
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getLicencePlate() { return licencePlate; }
    public void setLicencePlate(String licencePlate) { this.licencePlate = licencePlate; }

    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getVehicleVariantId() { return vehicleVariantId; }
    public void setVehicleVariantId(int vehicleVariantId) { this.vehicleVariantId = vehicleVariantId; }

    public int getYearFrom() { return yearFrom; }
    public void setYearFrom(int yearFrom) { this.yearFrom = yearFrom; }

    public int getYearTo() { return yearTo; }
    public void setYearTo(int yearTo) { this.yearTo = yearTo; }

    public String getGeneration() { return generation; }
    public void setGeneration(String generation) { this.generation = generation; }

    public String getEngineModel() { return engineModel; }
    public void setEngineModel(String engineModel) { this.engineModel = engineModel; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}

//public class ClientVehicle {
//    @SerializedName("vehicle_variant")
//    private final VehicleVariant vehicleVariant;
//    @SerializedName("vehicle")
//    private final Vehicle vehicle;
//    private int id;
//    private String licencePlate;
//    private String vin;
//    private String notes;
//    private String color;
//
//    public ClientVehicle(VehicleVariant vehicleVariant, Vehicle vehicle) {
//        this.vehicleVariant = vehicleVariant;
//        this.vehicle = vehicle;
//    }
//
//    public int getId() {
//        return id;
//    }
//
//    public void setId(int id) {
//        this.id = id;
//    }
//
//    public String getLicencePlate() {
//        return licencePlate;
//    }
//
//    public void setLicencePlate(String licencePlate) {
//        this.licencePlate = licencePlate;
//    }
//
//    public String getVin() {
//        return vin;
//    }
//
//    public void setVin(String vin) {
//        this.vin = vin;
//    }
//
//    public String getNotes() {
//        return notes;
//    }
//
//    public void setNotes(String notes) {
//        this.notes = notes;
//    }
//
//    public String getColor() {
//        return color;
//    }
//
//    public void setColor(String color) {
//        this.color = color;
//    }
//
//    public String getBrand() {
//        return vehicle != null ? vehicle.getBrand() : "";
//    }
//
//    public String getModel() {
//        return vehicle != null ? vehicle.getModel() : "";
//    }
//
//    public int getYearFrom() {
//        return vehicleVariant != null ? vehicleVariant.getYearFrom() : 2000;
//    }
//
//    public int getYearTo() {
//        return vehicleVariant != null ? vehicleVariant.getYearTo() : 2001;
//    }
//
//    public String getGeneration() {
//        return vehicleVariant != null ? vehicleVariant.getGeneration() : "";
//    }
//
//    public String getType() {
//        return vehicleVariant != null ? vehicleVariant.getType() : "";
//    }
//
//    public String getEngineModel() { return vehicleVariant != null ? vehicleVariant.getEngineModel() : ""; }
//
//    public String getImageUrl() { return vehicleVariant != null ? vehicleVariant.getImageUrl() : ""; }
//}
