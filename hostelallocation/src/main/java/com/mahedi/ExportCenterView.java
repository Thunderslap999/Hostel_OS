package com.mahedi;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

public class ExportCenterView {
    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Export Reports", "CSV files for record keeping or the university administration. They open in Excel and Google Sheets.");
        Label status = Ui.statusLabel();
        String today = LocalDate.now().toString();

        VBox active = exportCard("Active allocations", "Who lives where today, with move-in dates.", status,
            "Active_Allocations_" + today + ".csv",
            new String[]{"Student Name", "Student ID", "Gender", "Hall Name", "Room Number", "Allocation Date"},
            () -> {
                List<String[]> rows = new ArrayList<>();
                for (AllocationRecord r : Database.getAllocatedRecords())
                    rows.add(new String[]{r.getStudentName(), r.getStudentId(), r.getGender(), r.getHallName(), r.getRoomNumber(), r.getAllocationDate()});
                return rows;
            });

        VBox history = exportCard("Checkout history", "Past stays with move-out dates and reasons.", status,
            "Checkout_History_" + today + ".csv",
            new String[]{"Student Name", "Student ID", "Hall", "Room", "Move-In Date", "Move-Out Date", "Reason for Leaving"},
            () -> {
                List<String[]> rows = new ArrayList<>();
                for (HistoryRecord h : Database.getHistoricalRecords())
                    rows.add(new String[]{h.getStudentName(), h.getStudentId(), h.getHallName(), h.getRoomNumber(), h.getMoveInDate(), h.getMoveOutDate(), h.getReason()});
                return rows;
            });

        VBox students = exportCard("Student register", "Every registered student, housed or waiting.", status,
            "Student_Register_" + today + ".csv",
            new String[]{"Student ID", "Name", "Department", "Gender", "Credits Completed", "Semester Type", "Room"},
            () -> {
                var roomOf = Database.getStudentRoomMap();
                List<String[]> rows = new ArrayList<>();
                for (Student s : Database.getStudents())
                    rows.add(new String[]{s.getStudentId(), s.getName(), s.getDepartment(), s.getGender(), String.valueOf(s.getCompletedCredits()), s.getSemesterType(), roomOf.getOrDefault(s.getStudentId(), "Waiting")});
                return rows;
            });

        VBox rooms = exportCard("Room occupancy", "Beds used and status for every room.", status,
            "Room_Occupancy_" + today + ".csv",
            new String[]{"Room Number", "Hall Name", "Beds Used", "Capacity", "Status"},
            () -> {
                List<String[]> rows = new ArrayList<>();
                for (Room r : Database.getRooms())
                    rows.add(new String[]{r.getRoomNumber(), r.getHallName(), String.valueOf(r.getOccupancy()), String.valueOf(Room.CAPACITY), r.getStatus()});
                return rows;
            });

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints half = new ColumnConstraints();
            half.setPercentWidth(50);
            grid.getColumnConstraints().add(half);
        }
        grid.add(active, 0, 0);
        grid.add(history, 1, 0);
        grid.add(students, 0, 1);
        grid.add(rooms, 1, 1);
        layout.getChildren().addAll(title, grid, status);
        return layout;
    }

    private static VBox exportCard(String name, String description, Label status, String fileName, String[] header, Supplier<List<String[]>> rows) {
        Button btn = Ui.button("Save as CSV", "ghost-button");
        btn.setGraphic(Icons.of("Export Reports"));
        VBox card = Ui.card(8);
        card.getChildren().addAll(Ui.sectionTitle(name), Ui.subtitle(description), btn);
        VBox.setMargin(btn, new Insets(8, 0, 0, 0));
        card.getStyleClass().add("stat-tile");
        btn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Report");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            chooser.setInitialFileName(fileName);
            File file = chooser.showSaveDialog(btn.getScene().getWindow());
            if (file == null) return;
            try {
                List<String[]> data = rows.get();
                Csv.write(file, header, data);
                Ui.success(status, "Success: " + data.size() + " rows exported to " + file.getName());
            } catch (Exception ex) {
                Ui.error(status, "Error: Could not write file (" + ex.getMessage() + "). Is it open in Excel?");
            }
        });
        return card;
    }
}
