package com.mahedi;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AllocationEngineTest {

    private static final String BOYS = "Yunus Khan Scholar Garden-1 (Boys)";
    private static final String GIRLS = "Rowshan Ara Scholar Garden-1 (Girls)";
    private final AllocationEngine engine = new AllocationEngine();

    private static Student s(String id, String gender, int credits, String sem) {
        return new Student(id, "Student " + id, "CSE", gender, credits, sem);
    }

    private static Room room(String no, String hall) { return new Room(no, hall, "Available"); }

    @Test
    void boysAndGirlsGoToTheirOwnHalls() {
        List<Room> rooms = List.of(room("B1", BOYS), room("G1", GIRLS));
        var results = engine.allocate(List.of(s("1", "Male", 10, "Bi-Semester"), s("2", "Female", 10, "Bi-Semester")),
                rooms, AllocationEngine.emptyStates(rooms));
        for (var r : results) {
            assertTrue(r.isPlaced());
            assertTrue(r.room().acceptsGender(r.student().getGender()));
        }
    }

    @Test
    void roomNeverExceedsCapacityAndSemesterBalanceHolds() {
        List<Room> rooms = List.of(room("B1", BOYS));
        List<Student> boys = new ArrayList<>();
        for (int i = 0; i < 6; i++) boys.add(s("b" + i, "Male", i, i % 2 == 0 ? "Bi-Semester" : "Tri-Semester"));
        Map<String, RoomState> states = AllocationEngine.emptyStates(rooms);
        var results = engine.allocate(boys, rooms, states);

        assertEquals(Room.CAPACITY, results.stream().filter(AllocationEngine.Result::isPlaced).count());
        assertEquals(2, states.get("B1").countSemester("Bi-Semester"));
        assertEquals(2, states.get("B1").countSemester("Tri-Semester"));
        results.stream().filter(r -> !r.isPlaced()).forEach(r -> assertNotNull(r.reason()));
    }

    @Test
    void thirdStudentOfSameSemesterIsRefused() {
        List<Room> rooms = List.of(room("B1", BOYS));
        var results = engine.allocate(List.of(s("1", "Male", 1, "Bi-Semester"), s("2", "Male", 2, "Bi-Semester"), s("3", "Male", 3, "Bi-Semester")),
                rooms, AllocationEngine.emptyStates(rooms));
        assertEquals(2, results.stream().filter(AllocationEngine.Result::isPlaced).count());
        var refused = results.stream().filter(r -> !r.isPlaced()).findFirst().orElseThrow();
        assertEquals("1", refused.student().getStudentId(), "lowest-credit student should be the one left out");
        assertTrue(refused.reason().contains("Bi-Semester"));
    }

    @Test
    void seniorsArePlacedFirst() {
        List<Student> order = AllocationEngine.prioritize(List.of(s("a", "Male", 20, "Bi-Semester"), s("b", "Male", 140, "Bi-Semester"), s("c", "Male", 80, "Bi-Semester")));
        assertEquals(List.of("b", "c", "a"), order.stream().map(Student::getStudentId).toList());
    }

    @Test
    void partlyFilledRoomIsFilledBeforeEmptyRoom() {
        List<Room> rooms = List.of(room("B1", BOYS), room("B2", BOYS));
        Map<String, RoomState> states = AllocationEngine.emptyStates(rooms);
        states.put("B2", new RoomState(1, 1, 0));
        var results = engine.allocate(List.of(s("x", "Male", 50, "Tri-Semester")), rooms, states);
        assertEquals("B2", results.get(0).room().getRoomNumber());
    }

    @Test
    void noGirlsHallMeansClearReason() {
        List<Room> rooms = List.of(room("B1", BOYS));
        var results = engine.allocate(List.of(s("g", "Female", 50, "Tri-Semester")), rooms, AllocationEngine.emptyStates(rooms));
        assertFalse(results.get(0).isPlaced());
        assertTrue(results.get(0).reason().contains("girls"));
    }

    @Test
    void maintenanceRoomIsNeverUsed() {
        List<Room> rooms = List.of(new Room("B1", BOYS, Room.MAINTENANCE));
        var results = engine.allocate(List.of(s("1", "Male", 10, "Bi-Semester")), rooms, AllocationEngine.emptyStates(rooms));
        assertFalse(results.get(0).isPlaced());
        assertTrue(results.get(0).reason().contains("maintenance"));
    }

    @Test
    void swapObeysPluggedInRulesToo() {
        AllocationRule noLaw = new AllocationRule() {
            public String getName() { return "No Law students"; }
            public boolean allows(Student st, Room r, RoomState state) { return !st.getDepartment().equals("Law"); }
            public String describeRejection(Student st) { return "studies Law"; }
        };
        Student cse = s("1", "Male", 10, "Bi-Semester");
        Student law = new Student("2", "Law Student", "Law", "Male", 10, "Bi-Semester");
        Room b1 = room("B1", BOYS), b2 = room("B2", BOYS);

        assertNull(engine.checkSwap(cse, b1, new RoomState(4, 2, 2), law, b2, new RoomState(4, 2, 2)), "two full rooms may trade like for like");
        String refusal = new AllocationEngine(List.of(noLaw)).checkSwap(cse, b1, new RoomState(1, 1, 0), law, b2, new RoomState(1, 1, 0));
        assertTrue(refusal.contains("No Law students"), refusal);
    }

    @Test
    void customRuleCanBePluggedIn() {
        // Polymorphism: any AllocationRule works without changing the engine
        AllocationRule onlySeniors = new AllocationRule() {
            public String getName() { return "Seniors only"; }
            public boolean allows(Student st, Room r, RoomState state) { return st.isSenior(); }
            public String describeRejection(Student st) { return "not a senior"; }
        };
        AllocationEngine custom = new AllocationEngine(List.of(onlySeniors));
        List<Room> rooms = List.of(room("B1", BOYS));
        var results = custom.allocate(List.of(s("j", "Male", 10, "Bi-Semester")), rooms, AllocationEngine.emptyStates(rooms));
        assertEquals("not a senior", results.get(0).reason());
    }
}
