package com.mahedi;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class RoomSwapView {
    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Room Swap Engine");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        VBox card = new VBox(15);
        card.setPadding(new Insets(30));
        card.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        card.setMaxWidth(500);

        TextField id1 = new TextField(); id1.setPromptText("Enter First Student ID (e.g. 251-15-1000)");
        TextField id2 = new TextField(); id2.setPromptText("Enter Second Student ID (e.g. 251-15-1001)");

        Button btnSwap = new Button("Execute Mutual Swap");
        btnSwap.getStyleClass().add("accent-button");

        Label status = new Label("Note: Both students must already be allocated to a room.");
        status.setStyle("-fx-text-fill: -fx-muted-color; -fx-wrap-text: true;");

        btnSwap.setOnAction(e -> {
            if (id1.getText().trim().isEmpty() || id2.getText().trim().isEmpty()) {
                status.setText("Error: Provide both Student IDs.");
                status.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold;");
                return;
            }
            String result = Database.executeRoomSwap(id1.getText().trim(), id2.getText().trim());
            status.setText(result);
            if (result.startsWith("Success")) {
                status.setStyle("-fx-text-fill: #22c55e; -fx-font-weight: bold;");
                id1.clear(); id2.clear();
            } else {
                status.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold;");
            }
        });

        card.getChildren().addAll(new Label("Student 1 ID"), id1, new Label("Student 2 ID"), id2, btnSwap, status);
        layout.getChildren().addAll(title, card);
        return layout;
    }
}