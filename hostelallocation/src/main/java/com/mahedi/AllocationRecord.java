package com.mahedi;

public class AllocationRecord {
    private final String studentName;
    private final String studentId;
    private final String gender;
    private final String roomNumber;
    private final String hallName;
    private final String allocationDate;

    public AllocationRecord(String studentName, String studentId, String gender, String roomNumber, String hallName, String allocationDate) {
        this.studentName = studentName;
        this.studentId = studentId;
        this.gender = gender;
        this.roomNumber = roomNumber;
        this.hallName = hallName;
        this.allocationDate = allocationDate;
    }

    public String getStudentName() { return studentName; }
    public String getStudentId() { return studentId; }
    public String getGender() { return gender; }
    public String getRoomNumber() { return roomNumber; }
    public String getHallName() { return hallName; }
    public String getAllocationDate() { return allocationDate; }
}
