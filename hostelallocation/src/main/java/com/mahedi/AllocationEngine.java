package com.mahedi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Smart Allocation algorithm, kept free of database and UI code so it can be unit-tested.
 *
 *  1. Priority: seniors (most completed credits) are placed first.
 *  2. Best fit: partly-filled rooms are filled before empty rooms are opened.
 *  3. Every placement must pass every AllocationRule.
 */
public class AllocationEngine {

    /** Outcome for one student: room is null when nothing fitted. */
    public record Result(Student student, Room room, String reason) {
        public boolean isPlaced() { return room != null; }
    }

    private final List<AllocationRule> rules;

    public AllocationEngine() {
        this(List.of(new AllocationRules.GenderRule(), new AllocationRules.MaintenanceRule(),
                new AllocationRules.CapacityRule(), new AllocationRules.SemesterBalanceRule()));
    }

    public AllocationEngine(List<AllocationRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public List<AllocationRule> getRules() { return rules; }

    /** Most credits first; the student ID breaks ties so the order is always the same. */
    public static List<Student> prioritize(List<Student> students) {
        List<Student> sorted = new ArrayList<>(students);
        sorted.sort(Comparator.comparingInt(Student::getCompletedCredits).reversed().thenComparing(Student::getStudentId));
        return sorted;
    }

    /**
     * Works out where each student goes. States is updated in place, so the caller
     * sees the final head-counts. Nothing is saved here.
     */
    public List<Result> allocate(List<Student> students, List<Room> rooms, Map<String, RoomState> states) {
        List<Result> results = new ArrayList<>();
        for (Room r : rooms) states.computeIfAbsent(r.getRoomNumber(), k -> new RoomState());

        for (Student s : prioritize(students)) {
            Room best = null;
            for (Room r : rooms) {
                RoomState st = states.get(r.getRoomNumber());
                if (!passesAll(s, r, st)) continue;
                if (best == null || st.getOccupants() > states.get(best.getRoomNumber()).getOccupants()) best = r;
            }
            if (best != null) {
                states.get(best.getRoomNumber()).add(s);
                results.add(new Result(s, best, "placed"));
            } else {
                results.add(new Result(s, null, explainFailure(s, rooms, states)));
            }
        }
        return results;
    }

    public boolean passesAll(Student s, Room r, RoomState state) {
        return firstBrokenRule(s, r, state) == null;
    }

    private AllocationRule firstBrokenRule(Student s, Room r, RoomState state) {
        for (AllocationRule rule : rules) {
            if (!rule.allows(s, r, state)) return rule;
        }
        return null;
    }

    /**
     * Checks a room swap against the same rules as an allocation. Both students leave
     * first, then each one must be allowed into the other's room.
     * Returns null when the swap is fine, otherwise the reason it is refused.
     */
    public String checkSwap(Student a, Room roomA, RoomState stateA, Student b, Room roomB, RoomState stateB) {
        stateA.remove(a);
        stateB.remove(b);
        AllocationRule broken = firstBrokenRule(a, roomB, stateB);
        if (broken != null) return a.getName() + " cannot move to " + roomB.getRoomNumber() + ". Rule: " + broken.getName() + ".";
        broken = firstBrokenRule(b, roomA, stateA);
        if (broken != null) return b.getName() + " cannot move to " + roomA.getRoomNumber() + ". Rule: " + broken.getName() + ".";
        return null;
    }

    // Names the first rule that rules out every remaining room, checking the rules in order
    private String explainFailure(Student s, List<Room> rooms, Map<String, RoomState> states) {
        List<Room> candidates = new ArrayList<>(rooms);
        for (AllocationRule rule : rules) {
            candidates.removeIf(r -> !rule.allows(s, r, states.get(r.getRoomNumber())));
            if (candidates.isEmpty()) return rule.describeRejection(s);
        }
        return "no eligible room";
    }

    /** Convenience for building states from the rooms' current head-counts. */
    public static Map<String, RoomState> emptyStates(List<Room> rooms) {
        Map<String, RoomState> m = new HashMap<>();
        for (Room r : rooms) m.put(r.getRoomNumber(), new RoomState());
        return m;
    }
}
