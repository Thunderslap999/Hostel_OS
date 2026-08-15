package com.mahedi;

public class Room {
    private String roomNumber;
    private String hallName; // Changed to String!
    private String status;

    public Room(String roomNumber, String hallName, String status) {
        this.roomNumber = roomNumber;
        this.hallName = hallName;
        this.status = status;
    }

    public String getRoomNumber() { return roomNumber; }
    public String getHallName() { return hallName; }
    public String getStatus() { return status; }
}