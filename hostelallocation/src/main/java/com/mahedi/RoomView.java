package com.mahedi;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class RoomView {

    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Room & Hall Management");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        HBox topRow = new HBox(15);
        
        TextField roomInput = new TextField();
        roomInput.setPromptText("Room Number (e.g., NB-211)");
        roomInput.setPrefWidth(200);

        ComboBox<String> hallCombo = new ComboBox<>();
        hallCombo.getItems().addAll(
            "Yunus Khan Scholar Garden-1 (Boys)",
            "Yunus Khan Scholar Garden-2 (Boys)",
            "Yunus Khan Scholar Garden-3 (Boys)",
            "Rowshan Ara Scholar Garden-1 (Girls)",
            "Rowshan Ara Scholar Garden-2 (Girls)"
        );
        hallCombo.setPromptText("Select DIU Hall");
        hallCombo.setPrefWidth(300);

        Button btnAdd = new Button("Add Room");
        btnAdd.getStyleClass().add("accent-button");

        topRow.getChildren().addAll(roomInput, hallCombo, btnAdd);

        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-font-weight: bold;");

        TableView<Room> table = new TableView<>();
        table.setPlaceholder(new Label("No rooms added yet."));
        
        ObservableList<Room> roomList = Database.getRooms();
        table.setItems(roomList);

        TableColumn<Room, String> roomCol = new TableColumn<>("Room Number");
        roomCol.setCellValueFactory(new PropertyValueFactory<>("roomNumber"));
        roomCol.setPrefWidth(150);

        TableColumn<Room, String> hallCol = new TableColumn<>("Hall Name");
        hallCol.setCellValueFactory(new PropertyValueFactory<>("hallName"));
        hallCol.setPrefWidth(300);

        TableColumn<Room, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(150);

        table.getColumns().addAll(roomCol, hallCol, statusCol);

        btnAdd.setOnAction(e -> {
            String rNum = roomInput.getText().trim();
            String hall = hallCombo.getValue();

            if (rNum.isEmpty() || hall == null) {
                messageLabel.setText("Error: Room Number and Hall must be selected.");
                messageLabel.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            Database.insertRoom(new Room(rNum, hall, "Available"));
            roomList.setAll(Database.getRooms());
            
            messageLabel.setText("Success: Room registered into system.");
            messageLabel.setStyle("-fx-text-fill: #22c55e;");
            roomInput.clear();
            hallCombo.setValue(null);
        });

        layout.getChildren().addAll(title, topRow, messageLabel, table);
        return layout;
    }
}