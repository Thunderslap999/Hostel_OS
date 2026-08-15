package com.mahedi;

public class Student {
    private String studentId;
    private String name;
    private String department;
    private String gender;
    private int completedCredits;
    private String semesterType;

    public Student(String studentId, String name, String department, String gender, int completedCredits, String semesterType) {
        this.studentId = studentId;
        this.name = name;
        this.department = department;
        this.gender = gender;
        this.completedCredits = completedCredits;
        this.semesterType = semesterType;
    }

    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public String getGender() { return gender; }
    
    // Provides both naming conventions to satisfy all classes safely
    public int getCompletedCredits() { return completedCredits; }
    public int getCreditsCompleted() { return completedCredits; } 

    public String getSemesterType() { return semesterType; }
}