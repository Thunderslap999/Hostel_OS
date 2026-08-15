package com.mahedi;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.util.List;

public class SmartAllocationView {

    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Smart Allocation Engine");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        Button btnAllocate = new Button("Run Auto-Allocation");
        btnAllocate.getStyleClass().add("accent-button");

        Label statusLabel = new Label();
        statusLabel.setStyle("-fx-font-weight: bold;");

        // THE FIX: Changed from TextArea to a ListView so it mimics your dark data tables!
        ListView<String> logArea = new ListView<>();
        logArea.setPrefHeight(400);

        btnAllocate.setOnAction(e -> {
            logArea.getItems().clear();
            List<Student> unallocated = Database.getUnallocatedStudents();
            List<Room> availableRooms = Database.getAvailableRooms();

            if (unallocated.isEmpty()) {
                statusLabel.setText("System: No unallocated students found.");
                statusLabel.setStyle("-fx-text-fill: #3b82f6;");
                return;
            }
            if (availableRooms.isEmpty()) {
                statusLabel.setText("System: Critical Error - No available rooms in the database!");
                statusLabel.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            int successCount = 0;
            logArea.getItems().add("--- Beginning Smart Allocation Run ---");

            for (Student s : unallocated) {
                boolean studentAllocated = false;
                
                for (Room r : availableRooms) {
                    boolean isMale = s.getGender().equalsIgnoreCase("Male");
                    boolean isBoysHall = r.getHallName().contains("Yunus Khan");
                    boolean isGirlsHall = r.getHallName().contains("Rowshan Ara");

                    if ((isMale && isBoysHall) || (!isMale && isGirlsHall)) {
                        
                        int currentOccupants = Database.getRoomOccupancy(r.getRoomNumber());
                        if (currentOccupants < 4) {
                            
                            int semesterCount = Database.getRoomSemesterCount(r.getRoomNumber(), s.getSemesterType());
                            if (semesterCount < 2) {
                                
                                Database.allocate(s.getStudentId(), r.getRoomNumber());
                                logArea.getItems().add("\u2713 Allocated: " + s.getName() + " -> Room " + r.getRoomNumber() + " [" + r.getHallName() + "]");
                                studentAllocated = true;
                                successCount++;
                                break; 
                            }
                        }
                    }
                }
                
                if (!studentAllocated) {
                    logArea.getItems().add("\u2717 Failed: " + s.getName() + " - No eligible rooms available matching gender and semester balance limits.");
                }
            }

            statusLabel.setText("Allocation Complete: " + successCount + " students placed successfully.");
            statusLabel.setStyle("-fx-text-fill: #22c55e;");
            logArea.getItems().add("--- Run Finished ---");
        });

        layout.getChildren().addAll(title, btnAllocate, statusLabel, logArea);
        return layout;
    }
}