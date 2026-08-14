package com.mahedi;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class StudentView {

    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Student Registration & Management");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        HBox row1 = new HBox(15);
        TextField idInput = new TextField();
        idInput.setPromptText("Student ID (e.g. 251-15-577)");
        idInput.setPrefWidth(220);

        TextField nameInput = new TextField();
        nameInput.setPromptText("Full Name");
        nameInput.setPrefWidth(220);

        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("Male", "Female");
        genderCombo.setPromptText("Gender");

        row1.getChildren().addAll(idInput, nameInput, genderCombo);

        HBox row2 = new HBox(15);
        
        ComboBox<String> semesterCombo = new ComboBox<>();
        semesterCombo.getItems().addAll("Bi-Semester", "Tri-Semester");
        semesterCombo.setPromptText("Semester Type");

        ComboBox<String> courseCombo = new ComboBox<>();
        courseCombo.setPromptText("Department / Course");
        courseCombo.setPrefWidth(220);

        // DAFFODIL DEPARTMENT MAPPING
        semesterCombo.setOnAction(e -> {
            courseCombo.getItems().clear();
            if ("Bi-Semester".equals(semesterCombo.getValue())) {
                courseCombo.getItems().addAll("Pharmacy", "Law", "English", "BBA", "JMC", "THM");
            } else if ("Tri-Semester".equals(semesterCombo.getValue())) {
                courseCombo.getItems().addAll("CSE", "SWE", "EEE", "CIS", "MCT", "Architecture");
            }
        });

        TextField creditsInput = new TextField();
        creditsInput.setPromptText("Credits Completed");
        creditsInput.setPrefWidth(160);

        row2.getChildren().addAll(semesterCombo, courseCombo, creditsInput);

        Button btnAdd = new Button("Register Student");
        btnAdd.getStyleClass().add("accent-button");

        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-font-weight: bold;");

        // --- DATA TABLE ---
        TableView<Student> table = new TableView<>();
        table.setPlaceholder(new Label("No students registered yet."));
        
        // Pulls students directly using your Database.getStudents() method
        ObservableList<Student> studentList = Database.getStudents();
        table.setItems(studentList);
        
        TableColumn<Student, String> idCol = new TableColumn<>("Student ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        idCol.setPrefWidth(120);

        TableColumn<Student, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(180);

        TableColumn<Student, String> deptCol = new TableColumn<>("Department");
        deptCol.setCellValueFactory(new PropertyValueFactory<>("department"));
        deptCol.setPrefWidth(120);

        TableColumn<Student, String> genderCol = new TableColumn<>("Gender");
        genderCol.setCellValueFactory(new PropertyValueFactory<>("gender"));
        
        TableColumn<Student, Integer> creditsCol = new TableColumn<>("Credits");
        creditsCol.setCellValueFactory(new PropertyValueFactory<>("completedCredits"));
        
        TableColumn<Student, String> semCol = new TableColumn<>("Semester");
        semCol.setCellValueFactory(new PropertyValueFactory<>("semesterType"));

        table.getColumns().addAll(idCol, nameCol, deptCol, genderCol, creditsCol, semCol);

        // --- VALIDATION & INSERTION LOGIC ---
        btnAdd.setOnAction(e -> {
            String id = idInput.getText().trim();
            String name = nameInput.getText().trim();
            String gender = genderCombo.getValue();
            String semester = semesterCombo.getValue();
            String course = courseCombo.getValue();
            String creditsStr = creditsInput.getText().trim();

            if (id.isEmpty() || name.isEmpty() || gender == null || semester == null || course == null || creditsStr.isEmpty()) {
                messageLabel.setText("Error: Please fill in all fields.");
                messageLabel.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            if (!id.matches("^\\d{3}-\\d{2}-\\d{3}$")) {
                messageLabel.setText("Error: ID must match format 251-15-577");
                messageLabel.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            if (!name.matches("^[A-Za-z\\s]+$")) {
                messageLabel.setText("Error: Name can only contain letters (no numbers).");
                messageLabel.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            int credits = 0;
            try {
                credits = Integer.parseInt(creditsStr);
                if (credits < 0 || credits > 200) {
                    messageLabel.setText("Error: Credits must be between 0 and 200.");
                    messageLabel.setStyle("-fx-text-fill: #ef4444;");
                    return;
                }
            } catch (NumberFormatException ex) {
                messageLabel.setText("Error: Credits must be a valid number.");
                messageLabel.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            // Uses your Database.insertStudent method directly!
            Student newStudent = new Student(id, name, course, gender, credits, semester);
            Database.insertStudent(newStudent);
            
            // Refresh table view immediately
            studentList.setAll(Database.getStudents());
            
            messageLabel.setText("Success: Student Registered and Saved!");
            messageLabel.setStyle("-fx-text-fill: #22c55e;");
            
            idInput.clear();
            nameInput.clear();
            creditsInput.clear();
            genderCombo.setValue(null);
            semesterCombo.setValue(null);
            courseCombo.setValue(null);
        });

        layout.getChildren().addAll(title, row1, row2, btnAdd, messageLabel, table);
        return layout;
    }
}