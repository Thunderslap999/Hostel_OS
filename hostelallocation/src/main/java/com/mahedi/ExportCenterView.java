package com.mahedi;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.File;
import java.io.PrintWriter;
import java.sql.*;

public class ExportCenterView {
    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("1-Click Export Center");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        VBox card = new VBox(20);
        card.setPadding(new Insets(30));
        card.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        card.setMaxWidth(500);

        Label info = new Label("Generate standardized CSV reports for offline record keeping or sharing with university administration.");
        info.setStyle("-fx-text-fill: -fx-muted-color; -fx-wrap-text: true;");

        Button btnExportActive = new Button("📥 Export Active Allocations (CSV)");
        btnExportActive.getStyleClass().add("accent-button");
        btnExportActive.setPrefWidth(Double.MAX_VALUE);

        Button btnExportHistory = new Button("📋 Export Historical / Checkouts Report (CSV)");
        btnExportHistory.setStyle("-fx-background-color: #8b5cf6; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10px; -fx-cursor: hand; -fx-background-radius: 6px;");
        btnExportHistory.setPrefWidth(Double.MAX_VALUE);

        Label status = new Label();
        status.setStyle("-fx-font-weight: bold;");

        btnExportActive.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Active Allocations");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fileChooser.setInitialFileName("Active_Allocations.csv");
            
            File file = fileChooser.showSaveDialog(null);
            if (file != null) {
                try (PrintWriter pw = new PrintWriter(file);
                     Connection conn = Database.connect(); 
                     Statement stmt = conn.createStatement(); 
                     ResultSet rs = stmt.executeQuery("SELECT s.name, s.student_id, r.hall_name, r.room_number, a.allocation_date FROM allocations a JOIN students s ON a.student_id = s.student_id JOIN rooms r ON a.room_number = r.room_number")) {
                    
                    pw.println("Student Name,Student ID,Hall Name,Room Number,Allocation Date");
                    while(rs.next()) {
                        pw.println(rs.getString("name") + "," + rs.getString("student_id") + "," + rs.getString("hall_name") + "," + rs.getString("room_number") + "," + rs.getString("allocation_date"));
                    }
                    status.setText("Success: Active allocations exported!");
                    status.setStyle("-fx-text-fill: #22c55e;");
                } catch (Exception ex) {
                    status.setText("Error: Could not write file.");
                    status.setStyle("-fx-text-fill: #ef4444;");
                }
            }
        });

        btnExportHistory.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Checkout History");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fileChooser.setInitialFileName("Checkout_History.csv");
            
            File file = fileChooser.showSaveDialog(null);
            if (file != null) {
                try (PrintWriter pw = new PrintWriter(file)) {
                    pw.println("Student Name,Student ID,Hall,Room,Move-In Date,Move-Out Date,Reason for Leaving");
                    for (String[] record : Database.getHistoricalRecords()) {
                        pw.println(record[0] + "," + record[1] + "," + record[2] + "," + record[3] + "," + record[4] + "," + record[5] + "," + record[6]);
                    }
                    status.setText("Success: Historical checkout report exported!");
                    status.setStyle("-fx-text-fill: #22c55e;");
                } catch (Exception ex) {
                    status.setText("Error: Could not write file.");
                    status.setStyle("-fx-text-fill: #ef4444;");
                }
            }
        });

        card.getChildren().addAll(info, btnExportActive, btnExportHistory, status);
        layout.getChildren().addAll(title, card);
        return layout;
    }
}