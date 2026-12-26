package com.mahedi;

/** The four hostel policies of DIU Scholar Gardens, each one a concrete AllocationRule. */
public final class AllocationRules {
    private AllocationRules() {}

    /** Boys go to Yunus Khan halls, girls to Rowshan Ara halls. */
    public static class GenderRule implements AllocationRule {
        @Override public String getName() { return "Gender-segregated halls"; }
        @Override public boolean allows(Student s, Room r, RoomState state) { return r.acceptsGender(s.getGender()); }
        @Override public String describeRejection(Student s) { return "there is no room in a " + (s.isMale() ? "boys'" : "girls'") + " hall"; }
    }

    /** A room that is out of service takes nobody in. */
    public static class MaintenanceRule implements AllocationRule {
        @Override public String getName() { return "Room must be in service (not under maintenance)"; }
        @Override public boolean allows(Student s, Room r, RoomState state) { return !r.isUnderMaintenance(); }
        @Override public String describeRejection(Student s) { return "every matching room is under maintenance"; }
    }

    /** A room never holds more than Room.CAPACITY students. */
    public static class CapacityRule implements AllocationRule {
        @Override public String getName() { return "Room capacity (" + Room.CAPACITY + ")"; }
        @Override public boolean allows(Student s, Room r, RoomState state) { return !state.isFull(); }
        @Override public String describeRejection(Student s) { return "all matching rooms are full"; }
    }

    /**
     * Bi-semester and tri-semester students have different exam calendars, so a
     * room mixes them: at most half the beds go to one semester system.
     */
    public static class SemesterBalanceRule implements AllocationRule {
        public static final int MAX_PER_SEMESTER = Room.CAPACITY / 2;
        @Override public String getName() { return "Semester balance (max " + MAX_PER_SEMESTER + " per type)"; }
        @Override public boolean allows(Student s, Room r, RoomState state) { return state.countSemester(s.getSemesterType()) < MAX_PER_SEMESTER; }
        @Override public String describeRejection(Student s) { return "every matching room already has " + MAX_PER_SEMESTER + " " + s.getSemesterType() + " students"; }
    }
}
