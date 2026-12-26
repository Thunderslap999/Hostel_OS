package com.mahedi;

import java.util.List;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class StudentCheckoutView {
    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Checkout", "Archives the stay below, frees the bed and removes the student from the active list.");

        VBox card = Ui.card(8);

        TextField idInput = new TextField();
        idInput.setPromptText("251-15-1000");
        Label who = Ui.subtitle(" ");
        idInput.textProperty().addListener((o, a, b) -> {
            String id = b.trim();
            if (!Validator.isValidStudentId(id)) { who.setText(" "); return; }
            Student s = Database.findStudent(id);
            String room = s == null ? null : Database.findRoomOf(id);
            who.setText(s == null ? "No student with this ID." : room == null ? s.getName() + " has no room (delete them in Manage Students)." : s.getName() + " · Room " + room);
        });

        ComboBox<String> reasonCombo = new ComboBox<>();
        reasonCombo.getItems().addAll(
            "Graduated / Alumni",
            "Personal Choice / Relocated",
            "Disciplinary Action",
            "Financial / Dues Unpaid",
            "Medical Leave",
            "Other"
        );
        reasonCombo.setPromptText("Select a reason");

        Button btnRemove = Ui.button("Confirm Removal", "danger-button");

        Label status = Ui.statusLabel();

        // --- HISTORY ARCHIVE ---
        ObservableList<HistoryRecord> history = Database.getHistoricalRecords();
        TableView<HistoryRecord> table = new TableView<>(history);
        table.setPlaceholder(new Label("Nobody has checked out yet."));
        VBox.setVgrow(table, Priority.ALWAYS);
        Ui.fitColumns(table);
        table.getColumns().addAll(List.of(
            Ui.<HistoryRecord, String>column("Student", "studentName", 140),
            Ui.<HistoryRecord, String>column("Student ID", "studentId", 130),
            Ui.<HistoryRecord, String>column("Hall", "hallName", 200),
            Ui.<HistoryRecord, String>column("Room", "roomNumber", 90),
            Ui.<HistoryRecord, String>column("Moved In", "moveInDate", 115),
            Ui.<HistoryRecord, String>column("Moved Out", "moveOutDate", 125),
            Ui.<HistoryRecord, String>column("Reason", "reason", 160)));

        Label historyTitle = Ui.sectionTitle("Checkout History (" + history.size() + ")");

        btnRemove.setOnAction(e -> {
            String studentId = idInput.getText().trim();
            String reason = reasonCombo.getValue();

            if (studentId.isEmpty() || reason == null) {
                Ui.error(status, "Error: Provide Student ID and select a reason.");
                return;
            }
            if (!Ui.confirm(card, "Check out " + studentId + "?", who.getText() + "\nReason: " + reason + "\n\nThis cannot be undone.")) return;

            if (Ui.showResult(status, Database.checkoutStudent(studentId, reason))) {
                idInput.clear();
                reasonCombo.setValue(null);
                history.setAll(Database.getHistoricalRecords());
                historyTitle.setText("Checkout History (" + history.size() + ")");
            }
        });

        HBox row = new HBox(16, Ui.field("Student ID", idInput), Ui.field("Reason", reasonCombo), btnRemove);
        row.setAlignment(Pos.BOTTOM_LEFT);
        card.getChildren().addAll(row, who, status);
        layout.getChildren().addAll(title, card, historyTitle, table);
        return layout;
    }
}
