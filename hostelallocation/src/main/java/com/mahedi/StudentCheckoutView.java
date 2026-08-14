package com.mahedi;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class StudentCheckoutView {
    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Student Checkout & Removal");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        VBox card = new VBox(15);
        card.setPadding(new Insets(30));
        card.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        card.setMaxWidth(500);

        Label info = new Label("Removing a student will permanently archive their allocation history and instantly open up a seat in their room.");
        info.setStyle("-fx-text-fill: -fx-muted-color; -fx-wrap-text: true;");

        TextField idInput = new TextField(); 
        idInput.setPromptText("Enter Student ID to Remove (e.g. 251-15-1000)");

        ComboBox<String> reasonCombo = new ComboBox<>();
        reasonCombo.getItems().addAll(
            "Graduated / Alumni",
            "Personal Choice / Relocated",
            "Disciplinary Action",
            "Financial / Dues Unpaid",
            "Medical Leave",
            "Other"
        );
        reasonCombo.setPromptText("Select Reason for Removal");
        reasonCombo.setPrefWidth(Double.MAX_VALUE);

        Button btnRemove = new Button("Confirm Removal");
        btnRemove.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10px; -fx-cursor: hand; -fx-background-radius: 6px;");
        btnRemove.setPrefWidth(Double.MAX_VALUE);

        Label status = new Label();
        status.setStyle("-fx-font-weight: bold;");

        btnRemove.setOnAction(e -> {
            String studentId = idInput.getText().trim();
            String reason = reasonCombo.getValue();
            
            if (studentId.isEmpty() || reason == null) {
                status.setText("Error: Provide Student ID and select a reason.");
                status.setStyle("-fx-text-fill: #ef4444;");
                return;
            }
            
            String result = Database.checkoutStudent(studentId, reason);
            status.setText(result);
            if (result.startsWith("Success")) {
                status.setStyle("-fx-text-fill: #22c55e;");
                idInput.clear();
                reasonCombo.setValue(null);
            } else {
                status.setStyle("-fx-text-fill: #ef4444;");
            }
        });

        card.getChildren().addAll(info, new Label("Student ID"), idInput, new Label("Reason"), reasonCombo, btnRemove, status);
        layout.getChildren().addAll(title, card);
        return layout;
    }
}