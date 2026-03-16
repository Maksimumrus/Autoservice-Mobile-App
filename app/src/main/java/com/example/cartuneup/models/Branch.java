package com.example.cartuneup.models;

import java.time.ZonedDateTime;

public class Branch {
    private int id;
    private String name;
    private String address;
    private String phone;
    private ZonedDateTime workStart;
    private ZonedDateTime workEnd;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public ZonedDateTime getWorkStart() {
        return workStart;
    }

    public void setWorkStart(ZonedDateTime workStart) {
        this.workStart = workStart;
    }

    public ZonedDateTime getWorkEnd() {
        return workEnd;
    }

    public void setWorkEnd(ZonedDateTime workEnd) {
        this.workEnd = workEnd;
    }
}
