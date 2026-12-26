package com.mahedi;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Data-access layer: the only class that talks SQL. Views call these methods and
 * never build queries themselves. Multi-step changes run inside one transaction,
 * so a failure half way never leaves the hostel in a broken state.
 */
public class Database {
    public static final String DEFAULT_ADMIN_USER = "admin";
    public static final String DEFAULT_ADMIN_PASS = "1234";

    public static final String[] HALLS = {
        "Yunus Khan Scholar Garden-1 (Boys)",
        "Yunus Khan Scholar Garden-2 (Boys)",
        "Rowshan Ara Scholar Garden-1 (Girls)",
        "Rowshan Ara Scholar Garden-2 (Girls)"
    };

    // Override with -Dhostel.db=path/to/file.db ; tests point this at a temp file
    private static File file = new File(System.getProperty("hostel.db", defaultFile().getPath()));

    public static void useDatabaseFile(String path) {
        file = new File(path);
    }

    /** Full path of the open database, shown on the login and Settings pages. */
    public static String getFilePath() { return file.getAbsolutePath(); }

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file.getPath());
    }

    // The IDE, Maven and the jar all start in different folders. The database is therefore
    // found from where the program is, not from where it was started, so all of them share one file.
    private static File defaultFile() {
        File workingDir = new File(System.getProperty("user.dir"));
        try {
            File code = new File(Database.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return databaseFileFor(code, workingDir);
        } catch (Exception e) {
            return new File(workingDir, "hostel.db");
        }
    }

    /** code = the running jar, or the folder holding the compiled classes. */
    static File databaseFileFor(File code, File workingDir) {
        File folder = code.getParentFile();
        // Maven build: use the project folder, because "mvn clean" deletes target/
        if (folder != null && folder.getName().equals("target")) return new File(folder.getParentFile(), "hostel.db");
        // The jar was copied somewhere else: keep the database beside it
        if (code.getName().endsWith(".jar")) return new File(folder, "hostel.db");
        return new File(workingDir, "hostel.db");
    }

    private static void log(String where, SQLException e) {
        System.err.println("[Database] " + where + ": " + e.getMessage());
    }

    // =========================================================
    // SCHEMA & STARTUP
    // =========================================================
    /**
     * Opens the database, creating the tables if needed. Everything runs in one transaction:
     * either the file is ready to use or it is left exactly as it was and an exception is thrown.
     */
    public static void createTables() {
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS students (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id TEXT NOT NULL UNIQUE, name TEXT NOT NULL, department TEXT NOT NULL, gender TEXT NOT NULL, credits_completed INTEGER NOT NULL, semester_type TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS rooms (id INTEGER PRIMARY KEY AUTOINCREMENT, room_number TEXT NOT NULL UNIQUE, hall_name TEXT NOT NULL, status TEXT DEFAULT 'Available')",
            "CREATE TABLE IF NOT EXISTS allocations (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id TEXT NOT NULL UNIQUE, room_number TEXT NOT NULL, allocation_date TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS admins (id INTEGER PRIMARY KEY AUTOINCREMENT, full_name TEXT NOT NULL, phone TEXT NOT NULL, username TEXT NOT NULL UNIQUE, password TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS notices (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, tag TEXT, message TEXT, post_date TEXT)",
            "CREATE TABLE IF NOT EXISTS allocation_history (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id TEXT NOT NULL, student_name TEXT NOT NULL, room_number TEXT NOT NULL, hall_name TEXT NOT NULL, allocation_date TEXT NOT NULL, removal_date TEXT NOT NULL, reason TEXT NOT NULL)",
            "CREATE INDEX IF NOT EXISTS idx_alloc_room ON allocations(room_number)"
        };
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                // Demo data is only for a brand-new file. An existing hostel with no rooms must stay as it is.
                boolean newFile = countIn(conn, "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'rooms'") == 0;
                for (String sql : ddl) stmt.execute(sql);
                if (newFile) insertDemoData(conn);
                // Somebody must be able to sign in, so seed admin/1234 (hashed) when no admin exists
                if (countIn(conn, "SELECT COUNT(*) FROM admins") == 0)
                    insertAdmin(conn, "Default Admin", "N/A", DEFAULT_ADMIN_USER, DEFAULT_ADMIN_PASS);
                conn.commit();
            } catch (SQLException e) { conn.rollback(); throw e; }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot open the database " + getFilePath() + "\n" + e.getMessage(), e);
        }
        syncAllRoomStatuses();
    }

    private static final String STATUS_FROM_COUNT = "CASE WHEN status = '" + Room.MAINTENANCE + "' THEN status "
            + "WHEN (SELECT COUNT(*) FROM allocations a WHERE a.room_number = rooms.room_number) >= " + Room.CAPACITY
            + " THEN 'Occupied' ELSE 'Available' END";

    // Re-derives every room's status from its real head-count; Maintenance is kept as set by the admin
    public static void syncAllRoomStatuses() {
        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            // Students deleted while still allocated leave dangling rows; clear them first
            stmt.executeUpdate("DELETE FROM allocations WHERE student_id NOT IN (SELECT student_id FROM students)");
            stmt.executeUpdate("UPDATE rooms SET status = " + STATUS_FROM_COUNT);
        } catch (SQLException e) { log("syncAllRoomStatuses", e); }
    }

    private static void refreshRoomStatus(Connection conn, String roomNumber) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE rooms SET status = " + STATUS_FROM_COUNT + " WHERE room_number = ?")) {
            ps.setString(1, roomNumber);
            ps.executeUpdate();
        }
    }

    // =========================================================
    // DEMO DATA (first run, when the database file is new)
    // =========================================================
    private static void insertDemoData(Connection conn) throws SQLException {
        String[] boys = {"Tanvir", "Rafi", "Sakib", "Arif", "Nayeem", "Imran", "Fahim", "Rakib", "Shuvo", "Mahin", "Tahmid", "Sabbir", "Rifat", "Zubair", "Asif", "Nahid"};
        String[] girls = {"Nusrat", "Tasnim", "Farzana", "Sumaiya", "Mim", "Raisa", "Anika", "Lamia", "Sadia", "Tanjila", "Jannat", "Fariha", "Nabila", "Ishrat", "Maliha", "Afsana"};
        String[] surnames = {"Hossain", "Rahman", "Islam", "Ahmed", "Chowdhury", "Khan", "Hasan", "Akter", "Sarkar", "Uddin", "Karim", "Alam"};
        String[] triDepts = {"CSE", "SWE", "EEE", "CIS", "MCT", "Architecture"};
        String[] biDepts = {"Pharmacy", "Law", "English", "BBA", "JMC", "THM"};
        LocalDate today = LocalDate.now();

        try (PreparedStatement room = conn.prepareStatement("INSERT OR IGNORE INTO rooms(room_number, hall_name, status) VALUES(?,?,'Available')");
             PreparedStatement stu = conn.prepareStatement("INSERT OR IGNORE INTO students(student_id, name, department, gender, credits_completed, semester_type) VALUES(?,?,?,?,?,?)");
             PreparedStatement alloc = conn.prepareStatement("INSERT OR IGNORE INTO allocations(student_id, room_number, allocation_date) VALUES(?,?,?)")) {

            for (int i = 1; i <= 100; i++) {
                room.setString(1, "NB-" + (100 + i));
                room.setString(2, HALLS[i % 4]);
                room.addBatch();
            }
            room.executeBatch();

            int serial = 1000;
            // Rooms 1-90 are full (2 bi + 2 tri each); 16 more students wait for Smart Allocation
            for (int i = 1; i <= 94; i++) {
                boolean male = HALLS[i % 4].contains("Boys");
                for (int s = 1; s <= Room.CAPACITY; s++, serial++) {
                    boolean bi = s % 2 == 0;
                    String first = male ? boys[serial % boys.length] : girls[serial % girls.length];
                    String id = "251-15-" + serial;
                    stu.setString(1, id);
                    stu.setString(2, first + " " + surnames[(serial / 3) % surnames.length]);
                    stu.setString(3, bi ? biDepts[serial % biDepts.length] : triDepts[serial % triDepts.length]);
                    stu.setString(4, male ? "Male" : "Female");
                    stu.setInt(5, (serial * 37) % 150);
                    stu.setString(6, bi ? "Bi-Semester" : "Tri-Semester");
                    stu.addBatch();
                    if (i <= 90) {
                        // Spread move-in dates over the last six months so the trend chart has a shape
                        LocalDate moveIn = today.minusMonths(5 - (i * 6 / 91)).withDayOfMonth(1 + (serial % 27));
                        if (moveIn.isAfter(today)) moveIn = today;
                        alloc.setString(1, id);
                        alloc.setString(2, "NB-" + (100 + i));
                        alloc.setString(3, moveIn.toString());
                        alloc.addBatch();
                    }
                }
            }
            stu.executeBatch();
            alloc.executeBatch();
        }
    }

    // =========================================================
    // STUDENTS
    // =========================================================
    private static Student readStudent(ResultSet rs) throws SQLException {
        return new Student(rs.getString("student_id"), rs.getString("name"), rs.getString("department"),
                rs.getString("gender"), rs.getInt("credits_completed"), rs.getString("semester_type"));
    }

    /** Returns false when the ID is already registered. */
    public static boolean insertStudent(Student student) {
        String sql = "INSERT OR IGNORE INTO students(student_id, name, department, gender, credits_completed, semester_type) VALUES(?,?,?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, student.getStudentId()); ps.setString(2, student.getName()); ps.setString(3, student.getDepartment());
            ps.setString(4, student.getGender()); ps.setInt(5, student.getCompletedCredits()); ps.setString(6, student.getSemesterType());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { log("insertStudent", e); return false; }
    }

    public static Student findStudent(String studentId) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM students WHERE student_id = ?")) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return readStudent(rs); }
        } catch (SQLException e) { log("findStudent", e); }
        return null;
    }

    /** Room number of an allocated student, or null. */
    public static String findRoomOf(String studentId) {
        try (Connection conn = connect()) { return findRoomOf(conn, studentId); }
        catch (SQLException e) { log("findRoomOf", e); return null; }
    }

    /** Only students without a room can be deleted; allocated students must check out first. */
    public static String deleteStudent(String studentId) {
        try (Connection conn = connect()) {
            if (findRoomOf(conn, studentId) != null) return "Error: " + studentId + " is allocated to a room. Use Student Checkout instead.";
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM students WHERE student_id = ?")) {
                ps.setString(1, studentId);
                return ps.executeUpdate() == 1 ? "Success: Student " + studentId + " deleted." : "Error: Student not found.";
            }
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    public static ObservableList<Student> getStudents() {
        ObservableList<Student> list = FXCollections.observableArrayList();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM students ORDER BY id DESC")) {
            while (rs.next()) list.add(readStudent(rs));
        } catch (SQLException e) { log("getStudents", e); }
        return list;
    }

    /** student_id -> room number, for every allocated student. */
    public static Map<String, String> getStudentRoomMap() {
        Map<String, String> map = new HashMap<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT student_id, room_number FROM allocations")) {
            while (rs.next()) map.put(rs.getString(1), rs.getString(2));
        } catch (SQLException e) { log("getStudentRoomMap", e); }
        return map;
    }

    public static List<Student> getUnallocatedStudents() {
        List<Student> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM students WHERE student_id NOT IN (SELECT student_id FROM allocations)")) {
            while (rs.next()) list.add(readStudent(rs));
        } catch (SQLException e) { log("getUnallocatedStudents", e); }
        return list;
    }

    // =========================================================
    // ROOMS
    // =========================================================
    /** Returns false when the room number already exists. */
    public static boolean insertRoom(Room room) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("INSERT OR IGNORE INTO rooms(room_number, hall_name, status) VALUES(?,?,?)")) {
            ps.setString(1, room.getRoomNumber()); ps.setString(2, room.getHallName()); ps.setString(3, room.getStatus());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { log("insertRoom", e); return false; }
    }

    public static String deleteRoom(String roomNumber) {
        try (Connection conn = connect()) {
            if (countIn(conn, "SELECT COUNT(*) FROM allocations WHERE room_number = ?", roomNumber) > 0)
                return "Error: Room " + roomNumber + " still has students. Check them out or swap them first.";
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM rooms WHERE room_number = ?")) {
                ps.setString(1, roomNumber);
                return ps.executeUpdate() == 1 ? "Success: Room " + roomNumber + " removed." : "Error: Room not found.";
            }
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    /** Puts a room under maintenance (skipped by allocation) or brings it back into service. */
    public static String toggleMaintenance(String roomNumber) {
        try (Connection conn = connect()) {
            Room room = findRoom(conn, roomNumber);
            if (room == null) return "Error: Room not found.";
            boolean wasMaintenance = room.isUnderMaintenance();
            int residents = countIn(conn, "SELECT COUNT(*) FROM allocations WHERE room_number = ?", roomNumber);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE rooms SET status = ? WHERE room_number = ?")) {
                ps.setString(1, wasMaintenance ? "Available" : Room.MAINTENANCE);
                ps.setString(2, roomNumber);
                ps.executeUpdate();
            }
            refreshRoomStatus(conn, roomNumber);
            return wasMaintenance ? "Success: Room " + roomNumber + " is back in service."
                                  : "Success: Room " + roomNumber + " is under maintenance and takes no new students."
                                    + (residents > 0 ? " Note: " + residents + " student(s) still live there." : "");
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    private static final String ROOMS_WITH_COUNT = "SELECT r.room_number, r.hall_name, r.status, COUNT(a.id) FROM rooms r LEFT JOIN allocations a ON a.room_number = r.room_number ";

    private static List<Room> queryRooms(String tail) {
        List<Room> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(ROOMS_WITH_COUNT + tail)) {
            while (rs.next()) list.add(new Room(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
        } catch (SQLException e) { log("queryRooms", e); }
        return list;
    }

    public static ObservableList<Room> getRooms() {
        return FXCollections.observableArrayList(queryRooms("GROUP BY r.id ORDER BY r.room_number"));
    }

    public static List<Room> getAvailableRooms() {
        return queryRooms("WHERE r.status = 'Available' GROUP BY r.id ORDER BY r.room_number");
    }

    /** Current head-count of every room, split by semester system, in a single query. */
    public static Map<String, RoomState> getRoomStates() {
        Map<String, RoomState> map = new HashMap<>();
        String sql = "SELECT r.room_number, COUNT(a.id), "
                + "SUM(CASE WHEN s.semester_type = 'Bi-Semester' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN s.semester_type = 'Tri-Semester' THEN 1 ELSE 0 END) "
                + "FROM rooms r LEFT JOIN allocations a ON a.room_number = r.room_number "
                + "LEFT JOIN students s ON s.student_id = a.student_id GROUP BY r.room_number";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) map.put(rs.getString(1), new RoomState(rs.getInt(2), rs.getInt(3), rs.getInt(4)));
        } catch (SQLException e) { log("getRoomStates", e); }
        return map;
    }

    public static int getRoomOccupancy(String roomNum) {
        try (Connection conn = connect()) {
            return countIn(conn, "SELECT COUNT(*) FROM allocations WHERE room_number = ?", roomNum);
        } catch (SQLException e) { log("getRoomOccupancy", e); return 0; }
    }

    /** Names of the students living in a room, for the room details popup. */
    public static List<String> getRoomMembers(String roomNumber) {
        List<String> list = new ArrayList<>();
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(
                "SELECT s.name, s.student_id, s.semester_type, a.allocation_date FROM allocations a JOIN students s ON a.student_id = s.student_id WHERE a.room_number = ? ORDER BY s.name")) {
            ps.setString(1, roomNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(rs.getString(1) + "  (" + rs.getString(2) + ", " + rs.getString(3) + ", since " + rs.getString(4) + ")");
            }
        } catch (SQLException e) { log("getRoomMembers", e); }
        return list;
    }

    // =========================================================
    // ALLOCATION
    // =========================================================
    /** Saves every placement of one Smart Allocation run in a single transaction. */
    public static int saveAllocations(List<AllocationEngine.Result> results) {
        int saved = 0;
        String today = LocalDate.now().toString();
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                Set<String> touched = new HashSet<>();
                for (AllocationEngine.Result r : results) {
                    if (!r.isPlaced()) continue;
                    insertAllocation(conn, r.student().getStudentId(), r.room().getRoomNumber(), today);
                    touched.add(r.room().getRoomNumber());
                    saved++;
                }
                for (String room : touched) refreshRoomStatus(conn, room);
                conn.commit();
            } catch (SQLException e) { conn.rollback(); throw e; }
        } catch (SQLException e) { log("saveAllocations", e); return 0; }
        return saved;
    }

    private static void insertAllocation(Connection conn, String studentId, String roomNum, String date) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO allocations(student_id, room_number, allocation_date) VALUES(?,?,?)")) {
            ps.setString(1, studentId); ps.setString(2, roomNum); ps.setString(3, date);
            ps.executeUpdate();
        }
    }

    private static String findRoomOf(Connection conn, String studentId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT room_number FROM allocations WHERE student_id = ?")) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    private static Room findRoom(Connection conn, String roomNumber) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT room_number, hall_name, status FROM rooms WHERE room_number = ?")) {
            ps.setString(1, roomNumber);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? new Room(rs.getString(1), rs.getString(2), rs.getString(3)) : null; }
        }
    }

    private static int countIn(Connection conn, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    public static ObservableList<AllocationRecord> getAllocatedRecords() {
        ObservableList<AllocationRecord> records = FXCollections.observableArrayList();
        String sql = "SELECT s.name, s.student_id, s.gender, r.room_number, r.hall_name, a.allocation_date FROM allocations a "
                + "JOIN students s ON a.student_id = s.student_id JOIN rooms r ON a.room_number = r.room_number ORDER BY r.room_number, s.name";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) records.add(new AllocationRecord(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
        } catch (SQLException e) { log("getAllocatedRecords", e); }
        return records;
    }

    // =========================================================
    // ROOM SWAP
    // =========================================================
    public static String executeRoomSwap(String id1, String id2) {
        if (id1.equals(id2)) return "Error: Enter two different students.";
        try (Connection conn = connect()) {
            Student s1 = findStudent(id1), s2 = findStudent(id2);
            if (s1 == null || s2 == null) return "Error: " + (s1 == null ? id1 : id2) + " is not a registered student.";

            String room1 = findRoomOf(conn, id1), room2 = findRoomOf(conn, id2);
            if (room1 == null || room2 == null) return "Error: " + (room1 == null ? s1.getName() : s2.getName()) + " is not allocated to a room.";
            if (room1.equals(room2)) return "Error: Students are already in the same room.";

            Room r1 = findRoom(conn, room1), r2 = findRoom(conn, room2);
            // The same rule objects that place students also decide whether a swap is allowed
            Map<String, RoomState> states = getRoomStates();
            String refusal = new AllocationEngine().checkSwap(s1, r1, states.get(room1), s2, r2, states.get(room2));
            if (refusal != null) return "Error: Swap refused. " + refusal;

            conn.setAutoCommit(false);
            try (PreparedStatement up = conn.prepareStatement("UPDATE allocations SET room_number = ? WHERE student_id = ?")) {
                up.setString(1, room2); up.setString(2, id1); up.executeUpdate();
                up.setString(1, room1); up.setString(2, id2); up.executeUpdate();
                conn.commit();
            } catch (SQLException e) { conn.rollback(); throw e; }
            return "Success: " + s1.getName() + " moved to " + room2 + " and " + s2.getName() + " moved to " + room1 + ".";
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    // =========================================================
    // CHECKOUT / REMOVAL
    // =========================================================
    /**
     * Archives the stay, frees the bed and removes the student record, all in one
     * transaction. Removing the record matters: otherwise the next Smart Allocation
     * run would see the student as "unallocated" and give them a room again.
     */
    public static String checkoutStudent(String studentId, String reason) {
        String findSql = "SELECT a.room_number, a.allocation_date, s.name, r.hall_name FROM allocations a "
                + "JOIN students s ON a.student_id = s.student_id JOIN rooms r ON a.room_number = r.room_number WHERE a.student_id = ?";
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                String roomNumber, name, hall, moveIn;
                try (PreparedStatement find = conn.prepareStatement(findSql)) {
                    find.setString(1, studentId);
                    try (ResultSet rs = find.executeQuery()) {
                        if (!rs.next()) { conn.rollback(); return "Error: Student ID not found in active allocations."; }
                        roomNumber = rs.getString("room_number");
                        name = rs.getString("name");
                        hall = rs.getString("hall_name");
                        moveIn = rs.getString("allocation_date");
                    }
                }
                try (PreparedStatement archive = conn.prepareStatement("INSERT INTO allocation_history (student_id, student_name, room_number, hall_name, allocation_date, removal_date, reason) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    archive.setString(1, studentId);
                    archive.setString(2, name);
                    archive.setString(3, roomNumber);
                    archive.setString(4, hall);
                    archive.setString(5, moveIn);
                    archive.setString(6, LocalDate.now().toString());
                    archive.setString(7, reason);
                    archive.executeUpdate();
                }
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM allocations WHERE student_id = ?")) {
                    del.setString(1, studentId); del.executeUpdate();
                }
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM students WHERE student_id = ?")) {
                    del.setString(1, studentId); del.executeUpdate();
                }
                refreshRoomStatus(conn, roomNumber);
                conn.commit();
                return "Success: " + name + " checked out. A bed in " + roomNumber + " is now open.";
            } catch (SQLException e) { conn.rollback(); throw e; }
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    public static ObservableList<HistoryRecord> getHistoricalRecords() {
        ObservableList<HistoryRecord> list = FXCollections.observableArrayList();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM allocation_history ORDER BY id DESC")) {
            while (rs.next()) list.add(new HistoryRecord(rs.getString("student_name"), rs.getString("student_id"), rs.getString("hall_name"),
                    rs.getString("room_number"), rs.getString("allocation_date"), rs.getString("removal_date"), rs.getString("reason")));
        } catch (SQLException e) { log("getHistoricalRecords", e); }
        return list;
    }

    // =========================================================
    // NOTICES
    // =========================================================
    public static boolean insertNotice(String title, String tag, String message) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("INSERT INTO notices (title, tag, message, post_date) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, title); ps.setString(2, tag); ps.setString(3, message); ps.setString(4, LocalDate.now().toString());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { log("insertNotice", e); return false; }
    }

    public static List<Notice> getNotices() {
        List<Notice> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM notices ORDER BY id DESC")) {
            while (rs.next()) list.add(new Notice(rs.getInt("id"), rs.getString("title"), rs.getString("tag"), rs.getString("message"), rs.getString("post_date")));
        } catch (SQLException e) { log("getNotices", e); }
        return list;
    }

    public static void deleteNotice(int id) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("DELETE FROM notices WHERE id = ?")) {
            ps.setInt(1, id); ps.executeUpdate();
        } catch (SQLException e) { log("deleteNotice", e); }
    }

    // =========================================================
    // COUNTS & DASHBOARD DATA
    // =========================================================
    private static int count(String sql) {
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) { log("count", e); return 0; }
    }

    public static int getTotalStudentsCount() { return count("SELECT COUNT(*) FROM students"); }
    public static int getTotalRoomsCount() { return count("SELECT COUNT(*) FROM rooms"); }
    public static int getOccupiedRoomsCount() { return count("SELECT COUNT(*) FROM rooms WHERE status = 'Occupied'"); }
    public static int getMaintenanceRoomsCount() { return count("SELECT COUNT(*) FROM rooms WHERE status = 'Maintenance'"); }
    public static int getAllocatedCount() { return count("SELECT COUNT(*) FROM allocations"); }
    public static int getTotalAdminsCount() { return count("SELECT COUNT(*) FROM admins"); }
    public static int getCheckoutCount() { return count("SELECT COUNT(*) FROM allocation_history"); }

    // Beds in rooms that take students (rooms under maintenance are out of service)
    public static int getTotalSeatsCount() { return count("SELECT COUNT(*) FROM rooms WHERE status != 'Maintenance'") * Room.CAPACITY; }
    public static int getAvailableSeatsCount() {
        return Math.max(0, getTotalSeatsCount() - getOccupiedSeatsCount());
    }
    // Counts the same rooms as getTotalSeatsCount, so occupancy can never go above 100%
    public static int getOccupiedSeatsCount() {
        return count("SELECT COUNT(*) FROM allocations a JOIN rooms r ON a.room_number = r.room_number WHERE r.status != 'Maintenance'");
    }

    /** Move-ins and move-outs for each of the last N months, oldest first: label -> {in, out}. */
    public static Map<String, int[]> getMonthlyTrend(int months) {
        Map<String, int[]> trend = new LinkedHashMap<>();
        Map<String, int[]> byKey = new HashMap<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        YearMonth now = YearMonth.now();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            int[] cell = new int[2];
            trend.put(ym.format(fmt), cell);
            byKey.put(ym.toString(), cell);
        }
        String sql = "SELECT substr(d, 1, 7) AS ym, SUM(kind = 0), SUM(kind = 1) FROM ("
                + " SELECT allocation_date AS d, 0 AS kind FROM allocations"
                + " UNION ALL SELECT allocation_date, 0 FROM allocation_history"
                + " UNION ALL SELECT removal_date, 1 FROM allocation_history) GROUP BY ym";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int[] cell = byKey.get(rs.getString(1));
                if (cell != null) { cell[0] = rs.getInt(2); cell[1] = rs.getInt(3); }
            }
        } catch (SQLException e) { log("getMonthlyTrend", e); }
        return trend;
    }

    /** Occupied beds per hall: hall -> {used, total}. */
    public static Map<String, int[]> getHallOccupancy() {
        Map<String, int[]> map = new LinkedHashMap<>();
        String sql = "SELECT r.hall_name, COUNT(DISTINCT r.id), COUNT(a.id) FROM rooms r LEFT JOIN allocations a ON a.room_number = r.room_number GROUP BY r.hall_name ORDER BY r.hall_name";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) map.put(rs.getString(1), new int[]{rs.getInt(3), rs.getInt(2) * Room.CAPACITY});
        } catch (SQLException e) { log("getHallOccupancy", e); }
        return map;
    }

    // =========================================================
    // ADMINS
    // =========================================================
    public static Admin findAdmin(String username) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("SELECT username, full_name, phone, password FROM admins WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new Admin(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4));
            }
        } catch (SQLException e) { log("findAdmin", e); }
        return null;
    }

    /**
     * Returns the signed-in user, or null when the username or password is wrong.
     * Accounts still holding a plain-text password are upgraded to a hash here.
     */
    public static User login(String username, String password) {
        Admin admin = findAdmin(username);
        if (admin == null || !admin.authenticate(username, password)) return null;
        if (!PasswordHasher.isHashed(admin.getPasswordHash())) setPassword(username, password);
        return admin;
    }

    public static boolean verifyAdmin(String username, String password) {
        return login(username, password) != null;
    }

    public static boolean registerAdmin(String fullName, String phone, String username, String password) {
        try (Connection conn = connect()) {
            insertAdmin(conn, fullName, phone, username, password);
            return true;
        } catch (SQLException e) { return false; }
    }

    private static void insertAdmin(Connection conn, String fullName, String phone, String username, String password) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO admins(full_name, phone, username, password) VALUES(?,?,?,?)")) {
            ps.setString(1, fullName); ps.setString(2, phone); ps.setString(3, username); ps.setString(4, PasswordHasher.hash(password));
            ps.executeUpdate();
        }
    }

    public static List<Admin> getAdmins() {
        List<Admin> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT username, full_name, phone, password FROM admins ORDER BY id")) {
            while (rs.next()) list.add(new Admin(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)));
        } catch (SQLException e) { log("getAdmins", e); }
        return list;
    }

    /** Removes another admin's account. The signed-in admin and the last admin can never be removed. */
    public static String deleteAdmin(String username, String requestedBy) {
        if (username.equals(requestedBy)) return "Error: You cannot delete the account you are signed in with.";
        if (getTotalAdminsCount() <= 1) return "Error: The system needs at least one admin.";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("DELETE FROM admins WHERE username = ?")) {
            ps.setString(1, username);
            return ps.executeUpdate() == 1 ? "Success: Admin '" + username + "' removed." : "Error: Admin not found.";
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    /** Writes a consistent copy of the whole database to the given file (SQLite VACUUM INTO). */
    public static String backupTo(File target) {
        File temp = null;
        try {
            if (target.exists() && Files.isSameFile(target.toPath(), file.toPath()))
                return "Error: That is the database in use. Choose another name for the backup.";
            // Write to a temporary file first, so an older backup is only replaced by a finished new one
            temp = File.createTempFile("hostel-backup", ".tmp", target.getAbsoluteFile().getParentFile());
            try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("VACUUM INTO ?")) {
                ps.setString(1, temp.getPath());
                ps.execute();
            }
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return "Success: Backup saved to " + target.getAbsolutePath();
        } catch (SQLException | IOException e) {
            if (temp != null) temp.delete();
            return "Error: Backup failed. " + e.getMessage();
        }
    }

    public static String[] getAdminDetails(String username) {
        Admin a = findAdmin(username);
        return a == null ? new String[]{"Default Admin", "N/A"} : new String[]{a.getFullName(), a.getPhone()};
    }

    public static boolean updateAdminProfile(String username, String newName, String newPhone) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("UPDATE admins SET full_name = ?, phone = ? WHERE username = ?")) {
            ps.setString(1, newName); ps.setString(2, newPhone); ps.setString(3, username);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { log("updateAdminProfile", e); return false; }
    }

    /** Changes a password only after the current one is confirmed. */
    public static boolean changePassword(String username, String currentPassword, String newPassword) {
        return verifyAdmin(username, currentPassword) && setPassword(username, newPassword);
    }

    private static boolean setPassword(String username, String password) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("UPDATE admins SET password = ? WHERE username = ?")) {
            ps.setString(1, PasswordHasher.hash(password)); ps.setString(2, username);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { log("setPassword", e); return false; }
    }

    // =========================================================
    // SMART TO-DO LIST
    // =========================================================
    public static List<String> generateSmartToDos() {
        List<String> todos = new ArrayList<>();
        List<Student> unallocated = getUnallocatedStudents();
        int availableSeats = getAvailableSeatsCount();
        int totalRooms = getTotalRoomsCount();
        int totalStudents = getTotalStudentsCount();

        if (totalRooms == 0 && totalStudents == 0) todos.add("Setup Required: Your database is entirely empty. Add your first Hall & Room.");
        if (totalRooms > 0 && totalStudents == 0) todos.add("Open Registration: Rooms are prepped. You can now start registering students.");
        if (totalRooms == 0 && totalStudents > 0) todos.add("Critical Error: You have students waiting but ZERO rooms exist. Add rooms immediately!");
        if (!unallocated.isEmpty() && availableSeats > 0) todos.add("Action Required: " + unallocated.size() + " student(s) waiting, starting with " + AllocationEngine.prioritize(unallocated).get(0).getName() + ". Run Smart Allocation.");
        if (unallocated.size() > availableSeats && availableSeats > 0) todos.add("Imbalance: " + unallocated.size() + " students waiting, but only " + availableSeats + " seats.");
        if (!unallocated.isEmpty() && availableSeats == 0) todos.add("Gridlock: " + unallocated.size() + " students unallocated and 0 seats available.");
        if (getTotalAdminsCount() == 1) todos.add("Security Alert: You only have 1 System Admin. Register a backup admin.");
        Admin def = findAdmin(DEFAULT_ADMIN_USER);
        if (def != null && def.authenticate(DEFAULT_ADMIN_USER, DEFAULT_ADMIN_PASS)) todos.add("Default Password: The 'admin' account still uses the default password. Change it in Settings.");

        int boys = 0, girls = 0, seniors = 0, freshmen = 0, bi = 0, tri = 0;
        for (Student s : unallocated) {
            if (s.isMale()) boys++; else girls++;
            if (s.isSenior()) seniors++;
            if (s.getCompletedCredits() < 30) freshmen++;
            if (s.getSemesterType().equalsIgnoreCase("Bi-Semester")) bi++; else tri++;
        }
        if (boys > 5) todos.add("High Boys Demand: " + boys + " male students waiting.");
        if (girls > 5) todos.add("High Girls Demand: " + girls + " female students waiting.");
        if (seniors > 0) todos.add("Priority Allocation: " + seniors + " senior student(s) unallocated. Smart Allocation places them first.");
        if (freshmen > 0) todos.add("Welcome Freshmen: " + freshmen + " new student(s) waiting.");
        if (bi > tri + 3) todos.add("Algorithm Warning: Queue is heavy on Bi-Semester students; the balance rule may leave some unplaced.");

        int empty = 0, partial = 0;
        for (Room r : getAvailableRooms()) {
            if (r.getOccupancy() == 0) empty++; else if (r.getOccupancy() < Room.CAPACITY) partial++;
        }
        int maintenance = getMaintenanceRoomsCount();
        if (maintenance > 0) todos.add("Maintenance: " + maintenance + " room(s) are out of service.");
        if (empty > 0 && unallocated.isEmpty()) todos.add("Efficiency: You have " + empty + " completely empty room(s).");
        if (partial > 0) todos.add("Optimization: " + partial + " room(s) are partially filled.");
        if (unallocated.isEmpty() && totalStudents > 0) todos.add("System Optimized: All students are housed.");
        return todos;
    }
}
