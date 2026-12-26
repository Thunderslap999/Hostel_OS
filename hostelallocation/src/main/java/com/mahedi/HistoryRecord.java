package com.mahedi;

/** One archived stay: a student who has checked out of the hostel. */
public class HistoryRecord {
    private final String studentName;
    private final String studentId;
    private final String hallName;
    private final String roomNumber;
    private final String moveInDate;
    private final String moveOutDate;
    private final String reason;

    public HistoryRecord(String studentName, String studentId, String hallName, String roomNumber,
                         String moveInDate, String moveOutDate, String reason) {
        this.studentName = studentName;
        this.studentId = studentId;
        this.hallName = hallName;
        this.roomNumber = roomNumber;
        this.moveInDate = moveInDate;
        this.moveOutDate = moveOutDate;
        this.reason = reason;
    }

    public String getStudentName() { return studentName; }
    public String getStudentId() { return studentId; }
    public String getHallName() { return hallName; }
    public String getRoomNumber() { return roomNumber; }
    public String getMoveInDate() { return moveInDate; }
    public String getMoveOutDate() { return moveOutDate; }
    public String getReason() { return reason; }
}
