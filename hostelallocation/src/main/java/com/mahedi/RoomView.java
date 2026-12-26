package com.mahedi;

import java.util.List;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class RoomView {

    public static final List<String> ALL_HALLS = List.of(
        "Yunus Khan Scholar Garden-1 (Boys)",
        "Yunus Khan Scholar Garden-2 (Boys)",
        "Yunus Khan Scholar Garden-3 (Boys)",
        "Rowshan Ara Scholar Garden-1 (Girls)",
        "Rowshan Ara Scholar Garden-2 (Girls)"
    );

    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Rooms", "Add rooms and manage the halls. Double-click a room to see who lives there.");

        TextField roomInput = new TextField();
        roomInput.setPromptText("NB-211");

        ComboBox<String> hallCombo = new ComboBox<>();
        hallCombo.getItems().addAll(ALL_HALLS);
        hallCombo.setPromptText("Select a hall");

        Button btnAdd = Ui.button("Add Room", "accent-button");
        btnAdd.setDefaultButton(true);

        HBox topRow = new HBox(16, Ui.field("Room number", roomInput), Ui.field("Hall", hallCombo), btnAdd);
        topRow.setAlignment(Pos.BOTTOM_LEFT);
        topRow.getStyleClass().add("card");

        Label messageLabel = Ui.statusLabel();

        ObservableList<Room> roomList = Database.getRooms();
        FilteredList<Room> filtered = new FilteredList<>(roomList, r -> true);
        SortedList<Room> sorted = new SortedList<>(filtered);
        TableView<Room> table = new TableView<>(sorted);
        sorted.comparatorProperty().bind(table.comparatorProperty()); // click a header to sort
        table.setPlaceholder(new Label("No rooms match."));
        VBox.setVgrow(table, Priority.ALWAYS);
        Ui.fitColumns(table);

        TableColumn<Room, String> statusCol = Ui.column("Status", "status", 130);
        Ui.showAsTag(statusCol, status -> switch (status) {
            case "Occupied" -> Ui.ERROR;
            case "Maintenance" -> Ui.WARNING;
            default -> Ui.SUCCESS;
        });
        TableColumn<Room, String> bedsCol = Ui.column("Beds Used", "occupancyText", 150);
        bedsCol.setCellFactory(col -> new BedsCell());

        table.getColumns().addAll(List.of(
            Ui.<Room, String>column("Room Number", "roomNumber", 140),
            Ui.<Room, String>column("Hall Name", "hallName", 300),
            bedsCol,
            statusCol));

        TextField search = Ui.searchField("Search room number");
        ComboBox<String> hallFilter = new ComboBox<>();
        hallFilter.getItems().add("All halls");
        hallFilter.getItems().addAll(ALL_HALLS);
        hallFilter.setValue("All halls");
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Any status", "Available", "Occupied", "Maintenance");
        statusFilter.setValue("Any status");
        Label countLabel = Ui.subtitle("");

        Runnable applyFilter = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            filtered.setPredicate(r ->
                (q.isEmpty() || Ui.containsIgnoreCase(r.getRoomNumber(), q))
                && ("All halls".equals(hallFilter.getValue()) || r.getHallName().equals(hallFilter.getValue()))
                && ("Any status".equals(statusFilter.getValue()) || r.getStatus().equals(statusFilter.getValue())));
            countLabel.setText(filtered.size() + " of " + roomList.size() + " rooms");
        };
        search.textProperty().addListener((o, a, b) -> applyFilter.run());
        hallFilter.setOnAction(e -> applyFilter.run());
        statusFilter.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        Runnable reload = () -> { roomList.setAll(Database.getRooms()); applyFilter.run(); };

        Button btnMembers = Ui.button("Who lives here?", "ghost-button");
        Button btnMaint = Ui.button("Toggle Maintenance", "ghost-button");
        Button btnDelete = Ui.button("Delete Room", "danger-ghost");
        for (Button b : List.of(btnMembers, btnMaint, btnDelete)) b.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        // The people in the selected room, as faces that fan out
        AvatarStack residents = new AvatarStack();
        table.getSelectionModel().selectedItemProperty().addListener((o, before, room) -> residents.setPeople(
            room == null ? List.of() : Database.getRoomMembers(room.getRoomNumber())));

        btnMembers.setOnAction(e -> {
            Room r = table.getSelectionModel().getSelectedItem();
            List<String> members = Database.getRoomMembers(r.getRoomNumber());
            Ui.info(table, "Room " + r.getRoomNumber() + ", " + r.getHallName(),
                    members.isEmpty() ? "Nobody lives here yet." : String.join("\n", members));
        });
        btnMaint.setOnAction(e -> {
            Room r = table.getSelectionModel().getSelectedItem();
            if (Ui.showResult(messageLabel, Database.toggleMaintenance(r.getRoomNumber()))) reload.run();
        });
        btnDelete.setOnAction(e -> {
            Room r = table.getSelectionModel().getSelectedItem();
            if (!Ui.confirm(table, "Delete room " + r.getRoomNumber() + "?", "Only an empty room can be deleted.")) return;
            if (Ui.showResult(messageLabel, Database.deleteRoom(r.getRoomNumber()))) reload.run();
        });
        table.setRowFactory(tv -> {
            TableRow<Room> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) btnMembers.fire(); });
            return row;
        });

        search.setPrefWidth(220);
        statusFilter.setPrefWidth(150);
        HBox filters = new HBox(8, search, hallFilter, statusFilter, countLabel);
        filters.setAlignment(Pos.CENTER_LEFT);
        Label hint = Ui.subtitle("Select a room, then:");
        HBox actions = new HBox(8, hint, btnMembers, btnMaint, btnDelete, residents);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox toolbar = new VBox(8, filters, actions);

        btnAdd.setOnAction(e -> {
            String rNum = roomInput.getText().trim().toUpperCase();
            String hall = hallCombo.getValue();

            if (rNum.isEmpty() || hall == null) {
                Ui.error(messageLabel, "Error: Room Number and Hall must be selected.");
                return;
            }
            if (!Validator.isValidRoomNumber(rNum)) {
                Ui.error(messageLabel, "Error: Room number may use letters, digits and one hyphen, e.g. NB-211.");
                return;
            }
            if (!Database.insertRoom(new Room(rNum, hall, "Available"))) {
                Ui.error(messageLabel, "Error: Room " + rNum + " already exists.");
                return;
            }
            reload.run();
            Ui.success(messageLabel, "Success: Room " + rNum + " added to " + hall + " (" + Room.CAPACITY + " beds).");
            roomInput.clear();
            hallCombo.setValue(null);
        });

        layout.getChildren().addAll(title, topRow, messageLabel, toolbar, table);
        return layout;
    }

    /** Shows "3 / 4" with one dot per bed; the dots of taken beds are filled. */
    private static class BedsCell extends TableCell<Room, String> {
        private final HBox dots = new HBox(4);

        BedsCell() {
            for (int i = 0; i < Room.CAPACITY; i++) {
                Region dot = new Region();
                dot.getStyleClass().add("bed");
                dots.getChildren().add(dot);
            }
            dots.setAlignment(Pos.CENTER_LEFT);
            setGraphicTextGap(12);
        }

        @Override protected void updateItem(String text, boolean empty) {
            super.updateItem(text, empty);
            setText(empty ? null : text);
            setGraphic(empty ? null : dots);
            if (empty || getTableRow() == null || getTableRow().getItem() == null) return;
            int taken = getTableRow().getItem().getOccupancy();
            for (int i = 0; i < Room.CAPACITY; i++) {
                var classes = dots.getChildren().get(i).getStyleClass();
                classes.remove("taken");
                if (i < taken) classes.add("taken");
            }
        }
    }
}
