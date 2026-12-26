package com.mahedi;

public class Room {
    // Every DIU Scholar Garden room in this system holds four students
    public static final int CAPACITY = 4;
    public static final String MAINTENANCE = "Maintenance";

    private final String roomNumber;
    private final String hallName;
    private final String status;
    private final int occupancy;

    public Room(String roomNumber, String hallName, String status) {
        this(roomNumber, hallName, status, 0);
    }

    public Room(String roomNumber, String hallName, String status, int occupancy) {
        this.roomNumber = roomNumber;
        this.hallName = hallName;
        this.status = status;
        this.occupancy = occupancy;
    }

    public String getRoomNumber() { return roomNumber; }
    public String getHallName() { return hallName; }
    public String getStatus() { return status; }
    public int getOccupancy() { return occupancy; }

    // Shown in the rooms table, e.g. "3 / 4"
    public String getOccupancyText() { return occupancy + " / " + CAPACITY; }

    public boolean isUnderMaintenance() { return MAINTENANCE.equals(status); }

    public boolean isBoysHall() { return hallName.contains("(Boys)") || hallName.contains("Yunus Khan"); }
    public boolean isGirlsHall() { return hallName.contains("(Girls)") || hallName.contains("Rowshan Ara"); }

    public boolean acceptsGender(String gender) {
        return "Male".equalsIgnoreCase(gender) ? isBoysHall() : isGirlsHall();
    }

    @Override
    public String toString() { return roomNumber + " [" + hallName + "]"; }
}
