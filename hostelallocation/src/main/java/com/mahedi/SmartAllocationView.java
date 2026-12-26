package com.mahedi;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class SmartAllocationView {

    public static VBox getView() {
        VBox layout = Ui.page();

        Label summary = Ui.subtitle("");
        VBox title = Ui.header("Smart Allocation", summary);

        AllocationEngine engine = new AllocationEngine();

        // Explain the algorithm on screen, straight from the rule objects
        VBox rulesCard = Ui.card(8);
        rulesCard.getChildren().add(Ui.sectionTitle("How students are placed"));
        rulesCard.getChildren().add(new Label("1.  Priority: seniors first (most completed credits), so if beds run out, the newest students wait."));
        rulesCard.getChildren().add(new Label("2.  Best fit: partly-filled rooms are filled before new rooms are opened."));
        int n = 3;
        for (AllocationRule rule : engine.getRules()) rulesCard.getChildren().add(new Label((n++) + ".  Rule: " + rule.getName()));

        Button btnPreview = Ui.button("Preview (dry run)", "ghost-button");
        Button btnAllocate = Ui.button("Run Auto-Allocation", "accent-button");
        btnAllocate.setGraphic(Icons.of("Smart Allocation"));
        HBox buttons = new HBox(12, btnAllocate, btnPreview);
        buttons.setAlignment(Pos.CENTER_LEFT);

        Label statusLabel = Ui.statusLabel();

        ListView<String> logArea = new ListView<>();
        logArea.setPrefHeight(400);
        VBox.setVgrow(logArea, Priority.ALWAYS);
        logArea.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(String line, boolean empty) {
                super.updateItem(line, empty);
                setText(empty ? null : line);
                if (empty || line == null) setStyle("");
                else if (line.startsWith("✓")) setStyle("-fx-text-fill: " + Ui.SUCCESS + ";");
                else if (line.startsWith("✗")) setStyle("-fx-text-fill: " + Ui.WARNING + ";");
                else setStyle("-fx-text-fill: -fx-muted-color;");
            }
        });
        logArea.setPlaceholder(new Label("Press Preview to see the plan, or Run to place everyone."));

        Runnable refreshSummary = () -> summary.setText(Database.getUnallocatedStudents().size() + " student(s) waiting · "
                + Database.getAvailableSeatsCount() + " free bed(s) in " + Database.getAvailableRooms().size() + " open room(s)");
        refreshSummary.run();

        // save = false only shows what would happen
        java.util.function.Consumer<Boolean> run = save -> {
            if (logArea.getUserData() instanceof Timeline previous) previous.stop();
            logArea.getItems().clear();
            List<Student> unallocated = Database.getUnallocatedStudents();
            List<Room> rooms = Database.getRooms(); // the rules decide which rooms are usable

            if (unallocated.isEmpty()) {
                Ui.setStatus(statusLabel, "System: No unallocated students found. Everyone has a room.", Ui.INFO);
                return;
            }
            if (rooms.isEmpty()) {
                Ui.error(statusLabel, "System: Critical Error - There are no rooms in the database!");
                return;
            }

            Map<String, RoomState> states = Database.getRoomStates();
            List<AllocationEngine.Result> results = engine.allocate(unallocated, rooms, states);

            List<String> log = new ArrayList<>();
            log.add(save ? "Placing " + results.size() + " waiting student(s)" : "Preview only: nothing is saved");
            int placed = 0;
            for (AllocationEngine.Result r : results) {
                Student s = r.student();
                String who = s.getName() + " [" + s.getCompletedCredits() + " cr, " + s.getSemesterType() + "]";
                if (r.isPlaced()) {
                    placed++;
                    log.add("✓ " + (save ? "Allocated" : "Would allocate") + ": " + who + " → Room " + r.room().getRoomNumber() + " [" + r.room().getHallName() + "]");
                } else {
                    log.add("✗ Not placed: " + who + " - " + r.reason() + ".");
                }
            }

            if (save) {
                int saved = Database.saveAllocations(results);
                if (saved != placed) {
                    Ui.error(statusLabel, "Error: only " + saved + " of " + placed + " placements could be saved. See the console for details.");
                } else {
                    Ui.success(statusLabel, "Allocation Complete: " + saved + " placed, " + (results.size() - saved) + " still waiting.");
                }
                refreshSummary.run();
            } else {
                Ui.setStatus(statusLabel, "Preview: " + placed + " of " + results.size() + " waiting students can be placed. Press Run to save.", Ui.INFO);
            }
            log.add("Finished");
            showLines(logArea, log);
        };

        btnPreview.setOnAction(e -> run.accept(false));
        btnAllocate.setOnAction(e -> run.accept(true));

        layout.getChildren().addAll(title, rulesCard, buttons, statusLabel, logArea);
        return layout;
    }

    // The work is already done and saved here; the lines only appear one by one so the admin can follow the order
    private static void showLines(ListView<String> list, List<String> lines) {
        if (!Motion.isEnabled()) { list.getItems().setAll(lines); return; }
        double step = Math.min(60, 1500.0 / lines.size()); // long lists still finish in 1.5 seconds
        Timeline t = new Timeline(new KeyFrame(Duration.millis(step), e -> {
            int shown = list.getItems().size();
            if (shown < lines.size()) list.getItems().add(lines.get(shown));
        }));
        t.setCycleCount(lines.size());
        list.setUserData(t);
        t.play();
    }
}
