package com.example.cartuneup.models;

import java.time.ZonedDateTime;

public class OrderSlot {
    private int id;
    private int mechanicId;
    private ZonedDateTime slotStart;
    private ZonedDateTime slotEnd;
    private ZonedDateTime createdAt;

    public int getId() {
        return id;
    }

    public int getMechanicId() {
        return mechanicId;
    }

    public ZonedDateTime getSlotStart() {
        return slotStart;
    }

    public ZonedDateTime getSlotEnd() {
        return slotEnd;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }
}
