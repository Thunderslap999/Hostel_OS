package com.mahedi;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class RoomSwapView {
    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Room Swap", "Two students trade rooms. Both must already have one, and swaps that break a rule are refused.");

        VBox card = Ui.card(16);
        card.setMaxWidth(860);

        TextField id1 = new TextField(); id1.setPromptText("First student, e.g. 251-15-1000");
        TextField id2 = new TextField(); id2.setPromptText("Second student, e.g. 251-15-1001");
        Label who1 = Ui.subtitle(" ");
        Label who2 = Ui.subtitle(" ");
        // Shows who the ID belongs to and where they live, as the admin types
        id1.textProperty().addListener((o, a, b) -> describe(b, who1));
        id2.textProperty().addListener((o, a, b) -> describe(b, who2));

        Button btnSwap = Ui.button("Execute Mutual Swap", "accent-button");
        btnSwap.setDefaultButton(true);

        Label status = Ui.statusLabel();

        btnSwap.setOnAction(e -> {
            String a = id1.getText().trim(), b = id2.getText().trim();
            if (a.isEmpty() || b.isEmpty()) {
                Ui.error(status, "Error: Provide both Student IDs.");
                return;
            }
            if (!Ui.confirm(card, "Swap these two students?", who1.getText() + "\n⇅\n" + who2.getText())) return;
            if (Ui.showResult(status, Database.executeRoomSwap(a, b))) {
                id1.clear(); id2.clear();
            }
        });

        VBox left = new VBox(8, Ui.field("Student 1 ID", id1), who1);
        VBox right = new VBox(8, Ui.field("Student 2 ID", id2), who2);
        for (VBox side : new VBox[]{left, right}) {
            side.setPrefWidth(300);
            HBox.setHgrow(side, Priority.ALWAYS);
        }
        StackPane arrows = Icons.of("Room Swap Engine");
        HBox.setMargin(arrows, new Insets(31, 0, 0, 0)); // level with the two inputs
        card.getChildren().addAll(new HBox(24, left, arrows, right), btnSwap, status);
        layout.getChildren().addAll(title, card);
        return layout;
    }

    private static void describe(String id, Label target) {
        id = id.trim();
        if (!Validator.isValidStudentId(id)) { target.setText(" "); return; }
        Student s = Database.findStudent(id);
        if (s == null) { target.setText("No student with this ID."); return; }
        String room = Database.findRoomOf(id);
        target.setText(s.getName() + " · " + s.getGender() + " · " + s.getSemesterType() + " · " + (room == null ? "no room yet" : "Room " + room));
    }
}
