package com.mahedi;

import java.util.HashMap;
import java.util.Map;

/** Live head-count of one room while the allocation engine is filling it. */
public class RoomState {
    private int occupants;
    private final Map<String, Integer> perSemester = new HashMap<>();

    public RoomState() {}

    public RoomState(int occupants, int bi, int tri) {
        if (bi > 0) perSemester.put("Bi-Semester", bi);
        if (tri > 0) perSemester.put("Tri-Semester", tri);
        this.occupants = Math.max(occupants, bi + tri);
    }

    public int getOccupants() { return occupants; }

    public int countSemester(String semesterType) {
        return perSemester.getOrDefault(semesterType, 0);
    }

    public boolean isFull() { return occupants >= Room.CAPACITY; }

    public void add(Student s) {
        occupants++;
        perSemester.merge(s.getSemesterType(), 1, Integer::sum);
    }

    public void remove(Student s) {
        occupants = Math.max(0, occupants - 1);
        perSemester.computeIfPresent(s.getSemesterType(), (k, v) -> v > 1 ? v - 1 : null);
    }
}
