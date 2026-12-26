package com.mahedi;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs the real SQL against a throw-away database file. */
class DatabaseTest {

    @TempDir Path tmp;

    private static final String BOYS = Database.HALLS[1];   // Yunus Khan-2 (index 1 = rooms NB-101, NB-105, ...)

    @BeforeEach
    void freshDatabase() {
        Database.useDatabaseFile(tmp.resolve("test.db").toString());
        Database.createTables();
    }

    @Test
    void firstRunSeedsDemoDataAndHashedAdmin() {
        assertEquals(100, Database.getTotalRoomsCount());
        assertEquals(94 * Room.CAPACITY, Database.getTotalStudentsCount());
        assertEquals(90 * Room.CAPACITY, Database.getAllocatedCount());
        assertEquals(16, Database.getUnallocatedStudents().size());
        assertEquals(90, Database.getOccupiedRoomsCount());

        Admin admin = Database.findAdmin("admin");
        assertNotNull(admin);
        assertTrue(PasswordHasher.isHashed(admin.getPasswordHash()), "seeded password must not be plain text");
        assertTrue(Database.verifyAdmin("admin", "1234"));
        assertFalse(Database.verifyAdmin("admin", "wrong"));
    }

    @Test
    void plainTextPasswordIsUpgradedOnLogin() throws Exception {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement("INSERT INTO admins(full_name, phone, username, password) VALUES('Old','N/A','legacy','oldpass')")) {
            ps.executeUpdate();
        }
        assertTrue(Database.verifyAdmin("legacy", "oldpass"));
        assertTrue(PasswordHasher.isHashed(Database.findAdmin("legacy").getPasswordHash()));
        assertTrue(Database.verifyAdmin("legacy", "oldpass"));
    }

    @Test
    void passwordChangeNeedsCurrentPassword() {
        assertFalse(Database.changePassword("admin", "nope", "newpass1"));
        assertTrue(Database.changePassword("admin", "1234", "newpass1"));
        assertFalse(Database.verifyAdmin("admin", "1234"));
        assertTrue(Database.verifyAdmin("admin", "newpass1"));
        // Updating the profile must not touch the password (the old bug reset it to 1234)
        assertTrue(Database.updateAdminProfile("admin", "Main Office", "01712345678"));
        assertTrue(Database.verifyAdmin("admin", "newpass1"));
    }

    @Test
    void lastAdminAndSelfCannotBeDeleted() {
        assertTrue(Database.deleteAdmin("admin", "someoneelse").startsWith("Error"));
        Database.registerAdmin("Second", "01712345678", "second", "secret1");
        assertTrue(Database.deleteAdmin("admin", "admin").startsWith("Error"));
        assertTrue(Database.deleteAdmin("admin", "second").startsWith("Success"));
    }

    @Test
    void duplicateStudentAndRoomAreReported() {
        Student s = new Student("251-15-577", "Md Mahedi Hassan", "CSE", "Male", 60, "Tri-Semester");
        assertTrue(Database.insertStudent(s));
        assertFalse(Database.insertStudent(s));
        assertTrue(Database.insertRoom(new Room("ZZ-1", BOYS, "Available")));
        assertFalse(Database.insertRoom(new Room("ZZ-1", BOYS, "Available")));
    }

    @Test
    void checkedOutStudentIsNotAllocatedAgain() {
        String id = "251-15-1000";
        String room = Database.findRoomOf(id);
        assertNotNull(room);
        assertTrue(Database.checkoutStudent(id, "Graduated / Alumni").startsWith("Success"));

        assertNull(Database.findStudent(id));
        assertNull(Database.findRoomOf(id));
        assertEquals("Available", statusOf(room));
        assertEquals(1, Database.getHistoricalRecords().size());
        assertTrue(Database.getUnallocatedStudents().stream().noneMatch(s -> s.getStudentId().equals(id)),
                "a checked-out student must not reappear in the allocation queue");
        assertTrue(Database.checkoutStudent(id, "Other").startsWith("Error"));
    }

    @Test
    void smartAllocationRunSavesAndUpdatesStatus() {
        List<AllocationEngine.Result> results = new AllocationEngine().allocate(
                Database.getUnallocatedStudents(), Database.getAvailableRooms(), Database.getRoomStates());
        long placed = results.stream().filter(AllocationEngine.Result::isPlaced).count();
        assertEquals(16, placed);
        assertEquals(16, Database.saveAllocations(results));
        assertTrue(Database.getUnallocatedStudents().isEmpty());
        assertEquals(94, Database.getOccupiedRoomsCount());

        for (AllocationEngine.Result r : results) assertTrue(r.room().acceptsGender(r.student().getGender()));
        for (RoomState st : Database.getRoomStates().values()) {
            assertTrue(st.getOccupants() <= Room.CAPACITY);
            assertTrue(st.countSemester("Bi-Semester") <= 2 && st.countSemester("Tri-Semester") <= 2);
        }
    }

    @Test
    void swapRefusesOppositeGenderHall() {
        // NB-101 is a boys' hall (index 1), NB-102 a girls' hall (index 2)
        String boy = firstStudentIn("NB-101"), girl = firstStudentIn("NB-102");
        String result = Database.executeRoomSwap(boy, girl);
        assertTrue(result.contains("Gender-segregated"), result);
        assertEquals("NB-101", Database.findRoomOf(boy));
    }

    @Test
    void swapRefusesBreakingSemesterBalance() {
        // Both rooms hold 2 bi + 2 tri: moving a bi student in for a tri student would make 3 bi
        String bi = studentIn("NB-101", "Bi-Semester"), tri = studentIn("NB-105", "Tri-Semester");
        String result = Database.executeRoomSwap(bi, tri);
        assertTrue(result.contains("Semester balance"), result);
        assertEquals("NB-101", Database.findRoomOf(bi), "a refused swap must not move anybody");
    }

    @Test
    void validSwapMovesBothStudents() {
        String a = studentIn("NB-101", "Bi-Semester"), b = studentIn("NB-105", "Bi-Semester");
        assertTrue(Database.executeRoomSwap(a, b).startsWith("Success"));
        assertEquals("NB-105", Database.findRoomOf(a));
        assertEquals("NB-101", Database.findRoomOf(b));
        assertEquals(Room.CAPACITY, Database.getRoomOccupancy("NB-101"));
    }

    @Test
    void occupiedRoomAndAllocatedStudentCannotBeDeleted() {
        assertTrue(Database.deleteRoom("NB-101").startsWith("Error"));
        assertTrue(Database.deleteRoom("NB-200").startsWith("Success"));
        assertTrue(Database.deleteStudent(firstStudentIn("NB-101")).startsWith("Error"));
        String waiting = Database.getUnallocatedStudents().get(0).getStudentId();
        assertTrue(Database.deleteStudent(waiting).startsWith("Success"));
    }

    @Test
    void maintenanceRoomsAreSkipped() {
        int before = Database.getAvailableRooms().size();
        assertTrue(Database.toggleMaintenance("NB-200").startsWith("Success"));
        assertEquals("Maintenance", statusOf("NB-200"));
        assertEquals(before - 1, Database.getAvailableRooms().size());
        Database.syncAllRoomStatuses();
        assertEquals("Maintenance", statusOf("NB-200"), "sync must keep maintenance");
        Database.toggleMaintenance("NB-200");
        assertEquals("Available", statusOf("NB-200"));
    }

    @Test
    void trendCoversSixMonthsAndCountsEveryMoveIn() {
        Map<String, int[]> trend = Database.getMonthlyTrend(6);
        assertEquals(6, trend.size());
        assertEquals(Database.getAllocatedCount(), trend.values().stream().mapToInt(v -> v[0]).sum());
    }

    @Test
    void backupProducesAReadableCopy() throws Exception {
        File copy = tmp.resolve("backup.db").toFile();
        assertTrue(Database.backupTo(copy).startsWith("Success"));
        assertTrue(Files.size(copy.toPath()) > 0);
        Database.useDatabaseFile(copy.getAbsolutePath());
        assertEquals(100, Database.getTotalRoomsCount());
    }

    @Test
    void swapIntoMaintenanceRoomIsRefused() {
        String a = studentIn("NB-101", "Bi-Semester"), b = studentIn("NB-105", "Bi-Semester");
        Database.toggleMaintenance("NB-105");
        String result = Database.executeRoomSwap(a, b);
        assertTrue(result.startsWith("Error") && result.contains("maintenance"), result);
        assertEquals("NB-101", Database.findRoomOf(a));
    }

    @Test
    void occupancyNeverPassesHundredPercentDuringMaintenance() {
        for (int i = 101; i <= 130; i++) Database.toggleMaintenance("NB-" + i); // 30 full rooms out of service
        assertEquals(70 * Room.CAPACITY, Database.getTotalSeatsCount());
        assertEquals(60 * Room.CAPACITY, Database.getOccupiedSeatsCount());
        assertEquals(10 * Room.CAPACITY, Database.getAvailableSeatsCount());
    }

    @Test
    void failedCheckoutChangesNothing() throws Exception {
        String id = firstStudentIn("NB-101");
        // Make the last delete of the checkout fail, after the archive row was already written
        runSql("CREATE TRIGGER block_delete BEFORE DELETE ON students BEGIN SELECT RAISE(ABORT, 'blocked'); END");
        assertFalse(Database.checkoutStudent(id, "Other").startsWith("Success"));
        assertEquals("NB-101", Database.findRoomOf(id));
        assertNotNull(Database.findStudent(id));
        assertTrue(Database.getHistoricalRecords().isEmpty(), "the archive row must be rolled back");
    }

    @Test
    void restartNeverAddsDemoDataToAnExistingHostel() throws Exception {
        runSql("DELETE FROM allocations");
        runSql("DELETE FROM rooms");
        runSql("DELETE FROM students WHERE student_id <> '251-15-1000'");
        Database.createTables(); // what happens on the next start
        assertEquals(1, Database.getTotalStudentsCount());
        assertEquals(0, Database.getTotalRoomsCount());
    }

    @Test
    void unreadableDatabaseIsReportedAndLeftAlone() throws Exception {
        Path broken = tmp.resolve("broken.db");
        String content = "this is not a database ".repeat(100);
        Files.writeString(broken, content);
        Database.useDatabaseFile(broken.toString());
        assertThrows(IllegalStateException.class, Database::createTables);
        assertEquals(content, Files.readString(broken));
    }

    @Test
    void backupOntoTheOpenDatabaseIsRefused() {
        String result = Database.backupTo(tmp.resolve("test.db").toFile());
        assertTrue(result.startsWith("Error"), result);
        assertEquals(94 * Room.CAPACITY, Database.getTotalStudentsCount(), "the live data must survive");
    }

    @Test
    void newBackupReplacesAnOlderOne() throws Exception {
        Path copy = tmp.resolve("backup.db");
        Files.writeString(copy, "older backup");
        assertTrue(Database.backupTo(copy.toFile()).startsWith("Success"));
        Database.useDatabaseFile(copy.toString());
        assertEquals(94 * Room.CAPACITY, Database.getTotalStudentsCount());
        try (var files = Files.list(tmp)) {
            assertTrue(files.noneMatch(f -> f.toString().endsWith(".tmp")), "no temporary file may be left behind");
        }
    }

    @Test
    void everyWayOfStartingUsesTheSameDatabaseFile() {
        File project = new File("project").getAbsoluteFile(), elsewhere = new File("elsewhere").getAbsoluteFile();
        File expected = new File(project, "hostel.db");
        assertEquals(expected, Database.databaseFileFor(new File(project, "target/classes"), elsewhere), "IDE or mvn javafx:run");
        assertEquals(expected, Database.databaseFileFor(new File(project, "target/DIU-Hostel-OS.jar"), elsewhere), "double-clicked jar");
        assertEquals(new File(elsewhere, "hostel.db"), Database.databaseFileFor(new File(elsewhere, "DIU-Hostel-OS.jar"), project), "copied jar");
    }

    @Test
    void loginReturnsTheUserOrNull() {
        User user = Database.login("admin", "1234");
        assertEquals("System Admin (admin)", user.toString());
        assertNull(Database.login("admin", "wrong"));
        assertNull(Database.login("nobody", "1234"));
    }

    // --- helpers ---
    private static void runSql(String sql) throws Exception {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) { ps.executeUpdate(); }
    }

    private static String statusOf(String room) {
        return Database.getRooms().stream().filter(r -> r.getRoomNumber().equals(room)).findFirst().orElseThrow().getStatus();
    }

    private static String firstStudentIn(String room) {
        return Database.getAllocatedRecords().stream().filter(r -> r.getRoomNumber().equals(room)).findFirst().orElseThrow().getStudentId();
    }

    private static String studentIn(String room, String semester) {
        Map<String, String> roomOf = Database.getStudentRoomMap();
        return Database.getStudents().stream()
                .filter(s -> room.equals(roomOf.get(s.getStudentId())) && s.getSemesterType().equals(semester))
                .findFirst().orElseThrow().getStudentId();
    }
}
