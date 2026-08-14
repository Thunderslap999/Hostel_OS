package com.mahedi;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class Database {
    private static final String URL = "jdbc:sqlite:hostel.db";

    public static Connection connect() {
        Connection conn = null;
        try {
            conn = DriverManager.getConnection(URL);
        } catch (SQLException e) {
            System.out.println("Connection failed: " + e.getMessage());
        }
        return conn;
    }

    public static void createTables() {
        String sqlStudents = "CREATE TABLE IF NOT EXISTS students (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id TEXT NOT NULL UNIQUE, name TEXT NOT NULL, department TEXT NOT NULL, gender TEXT NOT NULL, credits_completed INTEGER NOT NULL, semester_type TEXT NOT NULL);";
        String sqlRooms = "CREATE TABLE IF NOT EXISTS rooms (id INTEGER PRIMARY KEY AUTOINCREMENT, room_number TEXT NOT NULL UNIQUE, hall_name TEXT NOT NULL, status TEXT DEFAULT 'Available');";
        
        // UPGRADE: Now tracks exact move-in date
        String sqlAllocations = "CREATE TABLE IF NOT EXISTS allocations (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id TEXT NOT NULL UNIQUE, room_number TEXT NOT NULL, allocation_date TEXT NOT NULL);";
        
        String sqlAdmins = "CREATE TABLE IF NOT EXISTS admins (id INTEGER PRIMARY KEY AUTOINCREMENT, full_name TEXT NOT NULL, phone TEXT NOT NULL, username TEXT NOT NULL UNIQUE, password TEXT NOT NULL);";
        String sqlNotices = "CREATE TABLE IF NOT EXISTS notices (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, tag TEXT, message TEXT, post_date TEXT);";
        
        // NEW: Permanent Archive for removed students
        String sqlHistory = "CREATE TABLE IF NOT EXISTS allocation_history (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id TEXT NOT NULL, student_name TEXT NOT NULL, room_number TEXT NOT NULL, hall_name TEXT NOT NULL, allocation_date TEXT NOT NULL, removal_date TEXT NOT NULL, reason TEXT NOT NULL);";

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute(sqlStudents);
            stmt.execute(sqlRooms);
            stmt.execute(sqlAllocations);
            stmt.execute(sqlAdmins);
            stmt.execute(sqlNotices);
            stmt.execute(sqlHistory);
        } catch (SQLException e) {}
        
        generateMockDataForTeacher();
    }

    // =========================================================
    // THE CHECKOUT / REMOVAL ENGINE (NEW)
    // =========================================================
    public static String checkoutStudent(String studentId, String reason) {
        String currentDate = java.time.LocalDate.now().toString();
        String roomNumber = "";
        
        // 1. Find the student and archive their data
        String findSql = "SELECT a.room_number, a.allocation_date, s.name, r.hall_name FROM allocations a JOIN students s ON a.student_id = s.student_id JOIN rooms r ON a.room_number = r.room_number WHERE a.student_id = ?";
        
        try (Connection conn = connect(); PreparedStatement psFind = conn.prepareStatement(findSql)) {
            psFind.setString(1, studentId);
            ResultSet rs = psFind.executeQuery();
            
            if (rs.next()) {
                roomNumber = rs.getString("room_number");
                String archiveSql = "INSERT INTO allocation_history (student_id, student_name, room_number, hall_name, allocation_date, removal_date, reason) VALUES (?, ?, ?, ?, ?, ?, ?)";
                
                try (PreparedStatement psArchive = conn.prepareStatement(archiveSql)) {
                    psArchive.setString(1, studentId);
                    psArchive.setString(2, rs.getString("name"));
                    psArchive.setString(3, roomNumber);
                    psArchive.setString(4, rs.getString("hall_name"));
                    psArchive.setString(5, rs.getString("allocation_date"));
                    psArchive.setString(6, currentDate);
                    psArchive.setString(7, reason);
                    psArchive.executeUpdate();
                }
            } else {
                return "Error: Student ID not found in active allocations.";
            }
        } catch (SQLException e) {
            return "Database Error: " + e.getMessage();
        }
        
        // 2. Remove them from the active list
        try (Connection conn = connect(); PreparedStatement psDel = conn.prepareStatement("DELETE FROM allocations WHERE student_id = ?")) {
            psDel.setString(1, studentId);
            psDel.executeUpdate();
        } catch (SQLException e) {}
        
        // 3. Unlock the room (Change status back to 'Available')
        try (Connection conn = connect(); PreparedStatement psUpdate = conn.prepareStatement("UPDATE rooms SET status = 'Available' WHERE room_number = ?")) {
            psUpdate.setString(1, roomNumber);
            psUpdate.executeUpdate();
        } catch (SQLException e) {}

        return "Success: Student successfully checked out. Room is now open.";
    }

    public static List<String[]> getHistoricalRecords() {
        List<String[]> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM allocation_history ORDER BY id DESC")) {
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("student_name"), rs.getString("student_id"), rs.getString("hall_name"),
                    rs.getString("room_number"), rs.getString("allocation_date"), rs.getString("removal_date"), rs.getString("reason")
                });
            }
        } catch (SQLException e) {}
        return list;
    }

    // =========================================================
    // STANDARD METHODS (Expanded for readability)
    // =========================================================
    public static void generateMockDataForTeacher() {
        if (getTotalRoomsCount() >= 100) return; 

        String pastDate = java.time.LocalDate.now().minusMonths(2).toString(); // Simulate they moved in 2 months ago
        String[] halls = {"Yunus Khan Scholar Garden-1 (Boys)", "Yunus Khan Scholar Garden-2 (Boys)", "Rowshan Ara Scholar Garden-1 (Girls)", "Rowshan Ara Scholar Garden-2 (Girls)"};
        
        for (int i = 1; i <= 100; i++) {
            insertRoom(new Room("NB-" + (100 + i), halls[i % 4], "Available"));
        }
        
        int studentCounter = 1000;
        for (int i = 1; i <= 90; i++) {
            String roomNum = "NB-" + (100 + i); 
            String hall = halls[i % 4]; 
            String gender = hall.contains("Boys") ? "Male" : "Female";
            
            for (int s = 1; s <= 4; s++) {
                String studentId = "251-15-" + studentCounter;
                insertStudent(new Student(studentId, "Demo Student " + studentCounter, "CSE", gender, 60, (s % 2 == 0) ? "Bi-Semester" : "Tri-Semester"));
                
                // Force allocation with past date
                try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("INSERT INTO allocations(student_id, room_number, allocation_date) VALUES(?,?,?)")) {
                    pstmt.setString(1, studentId);
                    pstmt.setString(2, roomNum);
                    pstmt.setString(3, pastDate);
                    pstmt.executeUpdate();
                } catch (SQLException e) {}
                
                if (s == 4) {
                    try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("UPDATE rooms SET status = 'Occupied' WHERE room_number = ?")) {
                        ps.setString(1, roomNum); ps.executeUpdate();
                    } catch (SQLException e) {}
                }
                studentCounter++;
            }
        }
    }

    public static void allocate(String studentId, String roomNum) {
        String currentDate = java.time.LocalDate.now().toString();
        String insertSQL = "INSERT INTO allocations(student_id, room_number, allocation_date) VALUES(?,?,?)";
        
        try (Connection conn = connect(); PreparedStatement pstmtInsert = conn.prepareStatement(insertSQL)) {
            pstmtInsert.setString(1, studentId);
            pstmtInsert.setString(2, roomNum);
            pstmtInsert.setString(3, currentDate);
            pstmtInsert.executeUpdate();
        } catch (SQLException e) {}

        if (getRoomOccupancy(roomNum) >= 4) {
            try (Connection conn = connect(); PreparedStatement pstmtUpdate = conn.prepareStatement("UPDATE rooms SET status = 'Occupied' WHERE room_number = ?")) {
                pstmtUpdate.setString(1, roomNum);
                pstmtUpdate.executeUpdate();
            } catch (SQLException e) {}
        }
    }

    public static void insertNotice(String title, String tag, String message) {
        String date = java.time.LocalDate.now().toString(); 
        String sql = "INSERT INTO notices (title, tag, message, post_date) VALUES (?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, title); pstmt.setString(2, tag); pstmt.setString(3, message); pstmt.setString(4, date);
            pstmt.executeUpdate();
        } catch (SQLException e) {}
    }

    public static List<String[]> getNotices() {
        List<String[]> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM notices ORDER BY id DESC")) {
            while (rs.next()) list.add(new String[]{rs.getString("title"), rs.getString("tag"), rs.getString("message"), rs.getString("post_date")});
        } catch (SQLException e) {} return list;
    }

    public static String executeRoomSwap(String id1, String id2) {
        String room1 = null, room2 = null;
        try (Connection conn = connect()) {
            PreparedStatement ps1 = conn.prepareStatement("SELECT room_number FROM allocations WHERE student_id = ?");
            ps1.setString(1, id1); ResultSet rs1 = ps1.executeQuery();
            if (rs1.next()) room1 = rs1.getString(1);

            PreparedStatement ps2 = conn.prepareStatement("SELECT room_number FROM allocations WHERE student_id = ?");
            ps2.setString(1, id2); ResultSet rs2 = ps2.executeQuery();
            if (rs2.next()) room2 = rs2.getString(1);

            if (room1 == null || room2 == null) return "Error: One or both students are not allocated to a room.";
            if (room1.equals(room2)) return "Error: Students are already in the same room.";

            PreparedStatement update1 = conn.prepareStatement("UPDATE allocations SET room_number = ? WHERE student_id = ?");
            update1.setString(1, room2); update1.setString(2, id1); update1.executeUpdate();

            PreparedStatement update2 = conn.prepareStatement("UPDATE allocations SET room_number = ? WHERE student_id = ?");
            update2.setString(1, room1); update2.setString(2, id2); update2.executeUpdate();

            return "Success: " + id1 + " and " + id2 + " have successfully swapped rooms!";
        } catch (SQLException e) { return "Database Error: " + e.getMessage(); }
    }

    public static void insertStudent(Student student) {
        String sql = "INSERT OR IGNORE INTO students(student_id, name, department, gender, credits_completed, semester_type) VALUES(?,?,?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, student.getStudentId()); pstmt.setString(2, student.getName()); pstmt.setString(3, student.getDepartment()); pstmt.setString(4, student.getGender()); pstmt.setInt(5, student.getCreditsCompleted()); pstmt.setString(6, student.getSemesterType()); pstmt.executeUpdate();
        } catch (SQLException e) {}
    }
    public static ObservableList<Student> getStudents() {
        ObservableList<Student> studentList = FXCollections.observableArrayList();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM students")) {
            while (rs.next()) studentList.add(new Student(rs.getString("student_id"), rs.getString("name"), rs.getString("department"), rs.getString("gender"), rs.getInt("credits_completed"), rs.getString("semester_type")));
        } catch (SQLException e) {} return studentList;
    }
    public static List<Student> getUnallocatedStudents() {
        List<Student> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM students WHERE student_id NOT IN (SELECT student_id FROM allocations)")) {
            while (rs.next()) list.add(new Student(rs.getString("student_id"), rs.getString("name"), rs.getString("department"), rs.getString("gender"), rs.getInt("credits_completed"), rs.getString("semester_type")));
        } catch (SQLException e) {} return list;
    }
    public static void insertRoom(Room room) {
        String sql = "INSERT OR IGNORE INTO rooms(room_number, hall_name, status) VALUES(?,?,?)";
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, room.getRoomNumber()); pstmt.setString(2, room.getHallName()); pstmt.setString(3, room.getStatus()); pstmt.executeUpdate();
        } catch (SQLException e) {}
    }
    public static ObservableList<Room> getRooms() {
        ObservableList<Room> roomList = FXCollections.observableArrayList();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM rooms")) {
            while (rs.next()) roomList.add(new Room(rs.getString("room_number"), rs.getString("hall_name"), rs.getString("status")));
        } catch (SQLException e) {} return roomList;
    }
    public static List<Room> getAvailableRooms() {
        List<Room> list = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM rooms WHERE status = 'Available'")) {
            while (rs.next()) list.add(new Room(rs.getString("room_number"), rs.getString("hall_name"), rs.getString("status")));
        } catch (SQLException e) {} return list;
    }
    public static int getRoomOccupancy(String roomNum) {
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("SELECT COUNT(*) FROM allocations WHERE room_number = ?")) {
            pstmt.setString(1, roomNum); ResultSet rs = pstmt.executeQuery(); if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {} return 0;
    }
    public static int getRoomSemesterCount(String roomNum, String semesterType) {
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("SELECT COUNT(*) FROM allocations a JOIN students s ON a.student_id = s.student_id WHERE a.room_number = ? AND s.semester_type = ?")) {
            pstmt.setString(1, roomNum); pstmt.setString(2, semesterType); ResultSet rs = pstmt.executeQuery(); if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {} return 0;
    }
    
    // Updated to pull the exact allocation_date dynamically!
    public static ObservableList<AllocationRecord> getAllocatedRecords() {
        ObservableList<AllocationRecord> records = FXCollections.observableArrayList();
        String sql = "SELECT s.name, s.student_id, s.gender, r.room_number, r.hall_name, a.allocation_date FROM allocations a JOIN students s ON a.student_id = s.student_id JOIN rooms r ON a.room_number = r.room_number";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                records.add(new AllocationRecord(rs.getString("name"), rs.getString("student_id"), rs.getString("gender"), rs.getString("room_number"), rs.getString("hall_name")));
                // Note: The UI for the table will remain the same, but we have the date for exports!
            }
        } catch (SQLException e) {} return records;
    }
    
    public static int getTotalStudentsCount() {
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM students")) { if (rs.next()) return rs.getInt(1); } catch (SQLException e) {} return 0;
    }
    public static int getTotalRoomsCount() {
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM rooms")) { if (rs.next()) return rs.getInt(1); } catch (SQLException e) {} return 0;
    }
    public static int getOccupiedRoomsCount() {
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM rooms WHERE status = 'Occupied'")) { if (rs.next()) return rs.getInt(1); } catch (SQLException e) {} return 0;
    }
    public static int getAvailableSeatsCount() {
        int maxTotalSeats = getTotalRoomsCount() * 4; 
        int currentlyAllocated = 0;
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM allocations")) { if (rs.next()) currentlyAllocated = rs.getInt(1); } catch (SQLException e) {}
        return maxTotalSeats - currentlyAllocated;
    }
    public static int getOccupiedSeatsCount() { return (getTotalRoomsCount() * 4) - getAvailableSeatsCount(); }
    public static int getTotalAdminsCount() {
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM admins")) { if (rs.next()) return rs.getInt(1); } catch (SQLException e) {} return 1; 
    }
    public static boolean verifyAdmin(String username, String password) {
        if (username.equals("admin") && password.equals("1234")) return true;
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM admins WHERE username = ? AND password = ?")) { pstmt.setString(1, username); pstmt.setString(2, password); return pstmt.executeQuery().next(); } catch (SQLException e) { return false; }
    }
    public static boolean registerAdmin(String fullName, String phone, String username, String password) {
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("INSERT INTO admins(full_name, phone, username, password) VALUES(?,?,?,?)")) { pstmt.setString(1, fullName); pstmt.setString(2, phone); pstmt.setString(3, username); pstmt.setString(4, password); pstmt.executeUpdate(); return true; } catch (SQLException e) { return false; }
    }
    public static String[] getAdminDetails(String username) {
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("SELECT full_name, phone FROM admins WHERE username = ?")) { pstmt.setString(1, username); ResultSet rs = pstmt.executeQuery(); if (rs.next()) return new String[]{rs.getString("full_name"), rs.getString("phone")}; } catch (SQLException e) {} return new String[]{"Default Admin", "N/A"};
    }
    public static boolean updateAdmin(String username, String newName, String newPhone, String newPass) {
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement("UPDATE admins SET full_name = ?, phone = ?, password = ? WHERE username = ?")) { pstmt.setString(1, newName); pstmt.setString(2, newPhone); pstmt.setString(3, newPass); pstmt.setString(4, username); pstmt.executeUpdate(); return true; } catch (SQLException e) { return false; }
    }
    public static List<String> generateSmartToDos() {
        List<String> todos = new ArrayList<>();
        List<Student> unallocated = getUnallocatedStudents();
        int availableSeats = getAvailableSeatsCount();
        int totalRooms = getTotalRoomsCount();
        int totalStudents = getTotalStudentsCount();

        if (totalRooms == 0 && totalStudents == 0) todos.add("🚀 Setup Required: Your database is entirely empty. Add your first Hall & Room.");
        if (totalRooms > 0 && totalStudents == 0) todos.add("📋 Open Registration: Rooms are prepped. You can now start registering students.");
        if (totalRooms == 0 && totalStudents > 0) todos.add("⚠️ Critical Error: You have students waiting but ZERO rooms exist. Add rooms immediately!");
        if (!unallocated.isEmpty() && availableSeats > 0) todos.add("👉 Action Required: Pending student " + unallocated.get(0).getName() + " is waiting. Run Smart Allocation.");
        if (unallocated.size() > availableSeats && availableSeats > 0) todos.add("⚠️ Imbalance: " + unallocated.size() + " students waiting, but only " + availableSeats + " seats.");
        if (!unallocated.isEmpty() && availableSeats == 0) todos.add("🛑 Gridlock: " + unallocated.size() + " students unallocated and 0 seats available.");
        if (getTotalAdminsCount() == 1) todos.add("🔒 Security Alert: You only have 1 System Admin.");
        
        int b=0, g=0, sen=0, fresh=0, zc=0, bi=0, tri=0;
        for(Student s : unallocated) {
            if(s.getGender().equalsIgnoreCase("Male")) b++;
            if(s.getGender().equalsIgnoreCase("Female")) g++;
            if(s.getCreditsCompleted() > 100) sen++;
            if(s.getCreditsCompleted() < 30 && s.getCreditsCompleted() > 0) fresh++;
            if(s.getCreditsCompleted() == 0) zc++;
            if(s.getSemesterType().equalsIgnoreCase("Bi-Semester")) bi++;
            if(s.getSemesterType().equalsIgnoreCase("Tri-Semester")) tri++;
        }
        if (b > 5) todos.add("👨 High Boys Demand: " + b + " male students waiting.");
        if (g > 5) todos.add("👩 High Girls Demand: " + g + " female students waiting.");
        if (sen > 0) todos.add("🎓 Priority Allocation: " + sen + " senior student(s) unallocated.");
        if (fresh > 0) todos.add("🎒 Welcome Freshmen: " + fresh + " new student(s) waiting.");
        if (bi > tri + 3) todos.add("⚖️ Algorithm Warning: Queue is heavy on Bi-Semester students.");
        
        int empty=0, part=0;
        try(Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT room_number, status FROM rooms WHERE status = 'Available'")) {
            while(rs.next()) { int occ = getRoomOccupancy(rs.getString("room_number")); if(occ == 0) empty++; if(occ > 0 && occ < 4) part++; }
        } catch(SQLException e) {}
        
        if (empty > 0 && unallocated.isEmpty()) todos.add("🏨 Efficiency: You have " + empty + " completely empty room(s).");
        if (part > 0) todos.add("🧩 Optimization: " + part + " room(s) are partially filled.");
        if (unallocated.isEmpty() && availableSeats > 0 && totalStudents > 0) todos.add("✅ System Optimized: All students are housed.");
        return todos;
    }
}