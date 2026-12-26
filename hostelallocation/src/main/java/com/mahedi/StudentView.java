package com.mahedi;

import java.util.HashMap;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class StudentView {

    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Students", "Register students and see who has a room. Click a column header to sort.");

        TextField idInput = new TextField();
        idInput.setPromptText("251-15-577");

        TextField nameInput = new TextField();
        nameInput.setPromptText("Md Rahim Uddin");

        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("Male", "Female");
        genderCombo.setPromptText("Select");

        ComboBox<String> semesterCombo = new ComboBox<>();
        semesterCombo.getItems().addAll("Bi-Semester", "Tri-Semester");
        semesterCombo.setPromptText("Select");

        ComboBox<String> courseCombo = new ComboBox<>();
        courseCombo.setPromptText("Pick semester first");

        // DAFFODIL DEPARTMENT MAPPING: the semester system decides which departments apply
        semesterCombo.setOnAction(e -> {
            courseCombo.getItems().clear();
            if ("Bi-Semester".equals(semesterCombo.getValue())) {
                courseCombo.getItems().addAll("Pharmacy", "Law", "English", "BBA", "JMC", "THM");
            } else if ("Tri-Semester".equals(semesterCombo.getValue())) {
                courseCombo.getItems().addAll("CSE", "SWE", "EEE", "CIS", "MCT", "Architecture");
            }
        });

        TextField creditsInput = new TextField();
        creditsInput.setPromptText("0");

        Button btnAdd = Ui.button("Register Student", "accent-button");

        HBox row1 = new HBox(16, Ui.field("Student ID", idInput), Ui.field("Full name", nameInput), Ui.field("Gender", genderCombo));
        HBox row2 = new HBox(16, Ui.field("Semester type", semesterCombo), Ui.field("Department", courseCombo), Ui.field("Credits completed", creditsInput), btnAdd);
        row2.setAlignment(Pos.BOTTOM_LEFT);
        for (HBox row : java.util.List.of(row1, row2))
            for (javafx.scene.Node n : row.getChildren()) if (n instanceof VBox field) field.setPrefWidth(200); // equal shares
        VBox form = Ui.card(12);
        form.getChildren().addAll(row1, row2);

        Label messageLabel = Ui.statusLabel();

        // --- DATA TABLE with live search ---
        ObservableList<Student> studentList = Database.getStudents();
        FilteredList<Student> filtered = new FilteredList<>(studentList, s -> true);
        Map<String, String> rooms = new HashMap<>(Database.getStudentRoomMap());

        SortedList<Student> sorted = new SortedList<>(filtered);
        TableView<Student> table = new TableView<>(sorted);
        sorted.comparatorProperty().bind(table.comparatorProperty()); // click a header to sort
        table.setPlaceholder(new Label("No students match."));
        VBox.setVgrow(table, Priority.ALWAYS);
        Ui.fitColumns(table);

        TableColumn<Student, String> roomCol = new TableColumn<>("Room");
        roomCol.setCellValueFactory(c -> new SimpleStringProperty(rooms.getOrDefault(c.getValue().getStudentId(), "Waiting")));
        roomCol.setPrefWidth(100);
        Ui.showAsTag(roomCol, room -> room.equals("Waiting") ? Ui.WARNING : Ui.SUCCESS);

        table.getColumns().addAll(java.util.List.of(
            Ui.<Student, String>column("Student ID", "studentId", 110),
            Ui.<Student, String>column("Name", "name", 150),
            Ui.<Student, String>column("Department", "department", 120),
            Ui.<Student, String>column("Gender", "gender", 90),
            Ui.<Student, Integer>column("Credits", "completedCredits", 90),
            Ui.<Student, String>column("Semester", "semesterType", 125),
            roomCol));

        TextField search = Ui.searchField("Search by ID, name or department");
        ComboBox<String> show = new ComboBox<>();
        show.getItems().addAll("All students", "Housed", "Waiting for a room");
        show.setValue("All students");
        Label countLabel = Ui.subtitle("");

        Runnable applyFilter = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String mode = show.getValue();
            filtered.setPredicate(s -> {
                boolean housed = rooms.containsKey(s.getStudentId());
                if ("Housed".equals(mode) && !housed) return false;
                if ("Waiting for a room".equals(mode) && housed) return false;
                return q.isEmpty() || Ui.containsIgnoreCase(s.getStudentId(), q) || Ui.containsIgnoreCase(s.getName(), q) || Ui.containsIgnoreCase(s.getDepartment(), q);
            });
            countLabel.setText("Showing " + filtered.size() + " of " + studentList.size() + " students");
        };
        search.textProperty().addListener((o, a, b) -> applyFilter.run());
        show.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        Runnable reload = () -> {
            rooms.clear();
            rooms.putAll(Database.getStudentRoomMap());
            studentList.setAll(Database.getStudents());
            applyFilter.run();
        };

        Button btnDelete = Ui.button("Delete Selected", "danger-ghost");
        btnDelete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        btnDelete.setOnAction(e -> {
            Student s = table.getSelectionModel().getSelectedItem();
            if (s == null) return;
            if (!Ui.confirm(table, "Delete " + s.getName() + "?", "This removes the registration of " + s.getStudentId() + ". Students who have a room must use Student Checkout instead.")) return;
            if (Ui.showResult(messageLabel, Database.deleteStudent(s.getStudentId()))) reload.run();
        });

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox toolbar = new HBox(12, search, show, countLabel, grow, btnDelete);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // --- VALIDATION & INSERTION LOGIC ---
        btnAdd.setOnAction(e -> {
            String id = idInput.getText().trim();
            String name = nameInput.getText().trim().replaceAll("\\s+", " ");
            String gender = genderCombo.getValue();
            String semester = semesterCombo.getValue();
            String course = courseCombo.getValue();
            String creditsStr = creditsInput.getText().trim();

            if (id.isEmpty() || name.isEmpty() || gender == null || semester == null || course == null || creditsStr.isEmpty()) {
                Ui.error(messageLabel, "Error: Please fill in all fields.");
                return;
            }
            if (!Validator.isValidStudentId(id)) {
                Ui.error(messageLabel, "Error: ID must look like 251-15-577 (3 digits - 2 digits - 3 to 5 digits).");
                return;
            }
            if (!Validator.isValidName(name)) {
                Ui.error(messageLabel, "Error: Name may contain only letters, spaces, dots, hyphens and apostrophes.");
                return;
            }
            int credits = Validator.parseCredits(creditsStr);
            if (credits < 0) {
                Ui.error(messageLabel, "Error: Credits must be a whole number between 0 and " + Validator.MAX_CREDITS + ".");
                return;
            }

            if (!Database.insertStudent(new Student(id, name, course, gender, credits, semester))) {
                Ui.error(messageLabel, "Error: A student with ID " + id + " is already registered.");
                return;
            }
            reload.run();
            Ui.success(messageLabel, "Success: " + name + " registered. Run Smart Allocation to give them a room.");

            idInput.clear();
            nameInput.clear();
            creditsInput.clear();
            genderCombo.setValue(null);
            semesterCombo.setValue(null);
            courseCombo.getItems().clear();
            idInput.requestFocus();
        });

        layout.getChildren().addAll(title, form, messageLabel, toolbar, table);
        return layout;
    }
}
