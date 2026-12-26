package com.mahedi;

import java.util.List;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class AllocationReportView {

    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Allocations", "Every student who has a room, with their hall and move-in date.");

        ObservableList<AllocationRecord> records = Database.getAllocatedRecords();
        FilteredList<AllocationRecord> filtered = new FilteredList<>(records, r -> true);
        SortedList<AllocationRecord> sorted = new SortedList<>(filtered);

        TableView<AllocationRecord> table = new TableView<>(sorted);
        sorted.comparatorProperty().bind(table.comparatorProperty()); // click a header to sort
        table.setPlaceholder(new Label("No allocations match."));
        VBox.setVgrow(table, Priority.ALWAYS);
        Ui.fitColumns(table);

        table.getColumns().addAll(List.of(
            Ui.<AllocationRecord, String>column("Student Name", "studentName", 180),
            Ui.<AllocationRecord, String>column("Student ID", "studentId", 130),
            Ui.<AllocationRecord, String>column("Gender", "gender", 90),
            Ui.<AllocationRecord, String>column("Assigned Hall", "hallName", 260),
            Ui.<AllocationRecord, String>column("Assigned Room", "roomNumber", 120),
            Ui.<AllocationRecord, String>column("Move-in Date", "allocationDate", 120)));

        TextField search = Ui.searchField("Search by name, ID or room");
        ComboBox<String> hallFilter = new ComboBox<>();
        hallFilter.getItems().add("All halls");
        hallFilter.getItems().addAll(RoomView.ALL_HALLS);
        hallFilter.setValue("All halls");
        Label countLabel = Ui.subtitle("");

        Runnable applyFilter = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String hall = hallFilter.getValue();
            filtered.setPredicate(r -> ("All halls".equals(hall) || r.getHallName().equals(hall))
                && (q.isEmpty() || Ui.containsIgnoreCase(r.getStudentName(), q) || Ui.containsIgnoreCase(r.getStudentId(), q) || Ui.containsIgnoreCase(r.getRoomNumber(), q)));
            countLabel.setText(filtered.size() + " of " + records.size() + " housed students");
        };
        search.textProperty().addListener((o, a, b) -> applyFilter.run());
        hallFilter.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        HBox toolbar = new HBox(12, search, hallFilter, countLabel);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        layout.getChildren().addAll(title, toolbar, table);
        return layout;
    }
}
