package com.mahedi;

public class AllocationRecord {
    private String studentName;
    private String studentId;
    private String gender;
    private String roomNumber;
    private String hallName; // Changed to String!

    public AllocationRecord(String n, String id, String g, String r, String h) {
        this.studentName = n;
        this.studentId = id;
        this.gender = g;
        this.roomNumber = r;
        this.hallName = h;
    }

    public String getStudentName() { return studentName; }
    public String getStudentId() { return studentId; }
    public String getGender() { return gender; }
    public String getRoomNumber() { return roomNumber; }
    public String getHallName() { return hallName; }
}