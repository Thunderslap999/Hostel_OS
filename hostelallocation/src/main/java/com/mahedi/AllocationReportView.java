package com.mahedi;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

public class AllocationReportView {

    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Final Allocation Master List");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        TableView<AllocationRecord> table = new TableView<>();
        table.setPlaceholder(new Label("No allocations have been made yet."));
        
        ObservableList<AllocationRecord> records = Database.getAllocatedRecords();
        table.setItems(records);

        TableColumn<AllocationRecord, String> nameCol = new TableColumn<>("Student Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        nameCol.setPrefWidth(180);

        TableColumn<AllocationRecord, String> idCol = new TableColumn<>("Student ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        idCol.setPrefWidth(150);

        TableColumn<AllocationRecord, String> genderCol = new TableColumn<>("Gender");
        genderCol.setCellValueFactory(new PropertyValueFactory<>("gender"));
        genderCol.setPrefWidth(120);

        // THE FIX: Now calls "hallName" to match our updated database strings!
        TableColumn<AllocationRecord, String> hallCol = new TableColumn<>("Assigned Hall");
        hallCol.setCellValueFactory(new PropertyValueFactory<>("hallName"));
        hallCol.setPrefWidth(250);

        TableColumn<AllocationRecord, String> roomCol = new TableColumn<>("Assigned Room");
        roomCol.setCellValueFactory(new PropertyValueFactory<>("roomNumber"));
        roomCol.setPrefWidth(150);

        table.getColumns().addAll(nameCol, idCol, genderCol, hallCol, roomCol);

        layout.getChildren().addAll(title, table);
        return layout;
    }
}