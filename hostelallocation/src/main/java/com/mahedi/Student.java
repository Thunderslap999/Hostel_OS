package com.mahedi;

// ENCAPSULATION: all state is private and exposed through read-only getters
public class Student {
    public static final int SENIOR_CREDITS = 100;

    private final String studentId;
    private final String name;
    private final String department;
    private final String gender;
    private final int completedCredits;
    private final String semesterType;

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

    public int getCompletedCredits() { return completedCredits; }

    public String getSemesterType() { return semesterType; }

    public boolean isMale() { return "Male".equalsIgnoreCase(gender); }
    public boolean isSenior() { return completedCredits > SENIOR_CREDITS; }

    @Override
    public String toString() { return name + " (" + studentId + ")"; }
}
