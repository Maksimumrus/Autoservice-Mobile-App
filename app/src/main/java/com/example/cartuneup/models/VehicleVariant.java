package com.example.cartuneup.models;

import com.google.gson.annotations.SerializedName;

public class VehicleVariant {
    private int id;
    private int yearFrom;
    private int yearTo;
    private String generation;
    private String type;
    private String engineModel;
    private String imageUrl;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getYearFrom() {
        return yearFrom;
    }

    public void setYearFrom(int yearFrom) {
        this.yearFrom = yearFrom;
    }

    public int getYearTo() {
        return yearTo;
    }

    public void setYearTo(int yearTo) {
        this.yearTo = yearTo;
    }

    public String getGeneration() {
        return generation;
    }

    public void setGeneration(String generation) {
        this.generation = generation;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getEngineModel() {
        return engineModel;
    }

    public void setEngineModel(String engineModel) {
        this.engineModel = engineModel;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(yearFrom);
        if (yearTo > 0) {
            sb.append("-").append(yearTo);
        }
        if (engineModel != null && !engineModel.isEmpty()) {
            sb.append(" ").append(engineModel);
        }
        if (generation != null && !generation.isEmpty()) {
            sb.append(" (").append(generation).append(")");
        }
        if (type != null && !type.isEmpty()) {
            sb.append(" ").append(type);
        }
        return sb.toString();
    }
}
