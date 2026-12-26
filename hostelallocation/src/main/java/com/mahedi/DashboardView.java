package com.mahedi;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.prefs.Preferences;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;

public class DashboardView {
    private static final Preferences PREFS = Preferences.userNodeForPackage(DashboardView.class);

    public static ScrollPane getView() {
        VBox layout = Ui.page();

        int totalSeats = Database.getTotalSeatsCount();
        int occupiedSeats = Database.getOccupiedSeatsCount();
        int availableSeats = Database.getAvailableSeatsCount();
        int rate = totalSeats == 0 ? 0 : Math.round(occupiedSeats * 100f / totalSeats);

        GridPane middle = columns(3);
        middle.add(buildCapacity(rate, occupiedSeats, availableSeats), 0, 0);
        middle.add(buildTasks(), 1, 0, 2, 1);

        layout.getChildren().addAll(buildWelcome(availableSeats),
            buildStats(availableSeats), middle, buildTrendChart(), buildHallChart());

        ScrollPane scroller = new ScrollPane(layout);
        scroller.setFitToWidth(true);
        return scroller;
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        return hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
    }

    // Campus photos with the greeting and the state of the hostels in one sentence
    private static PhotoPanel buildWelcome(int freeBeds) {
        Label date = new Label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)));
        date.getStyleClass().add("photo-caption");
        String name = Database.getAdminDetails(App.getCurrentUser().getUsername())[0];
        int waiting = Database.getUnallocatedStudents().size();
        Label state = new Label((waiting == 0 ? "Everyone has a room" : waiting == 1 ? "1 student is waiting for a room" : waiting + " students are waiting for a room")
            + (freeBeds == 1 ? ", and 1 bed is free." : ", and " + freeBeds + " beds are free."));
        state.getStyleClass().add("photo-caption");

        VBox text = new VBox(4, date, Motion.decode(greeting() + ", " + name, "photo-title"), state);
        text.setAlignment(Pos.BOTTOM_LEFT);
        text.setPadding(new Insets(24, 32, 24, 32));
        PhotoPanel panel = new PhotoPanel(text, "yksg1.jpg", "yksg2.jpg", "yksg3.jpg", "rasg1.jpg").rounded();
        panel.setMinHeight(232);
        panel.setMaxHeight(232);
        return panel;
    }

    private static GridPane buildStats(int availableSeats) {
        List<Student> queue = AllocationEngine.prioritize(Database.getUnallocatedStudents());
        int waiting = queue.size();
        GridPane grid = columns(4);
        grid.add(statTile("Students", "Manage Students", Database.getTotalStudentsCount(), "housed or waiting"), 0, 0);
        grid.add(statTile("Rooms", "Manage Rooms", Database.getTotalRoomsCount(), Database.getMaintenanceRoomsCount() + " under maintenance"), 1, 0);
        grid.add(statTile("Full rooms", "Full", Database.getOccupiedRoomsCount(), "all " + Room.CAPACITY + " beds taken"), 2, 0);
        grid.add(statTile("Free beds", "Bed", availableSeats, "ready to be assigned"), 3, 0);

        // The waiting list is the one number that needs action, so it gets the space and the button
        Button btnPlace = Ui.button(waiting > 0 ? "Open Smart Allocation" : "View allocations", waiting > 0 ? "accent-button" : "ghost-button");
        btnPlace.setOnAction(e -> App.openPage(waiting > 0 ? "Smart Allocation" : "View Allocations"));
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        VBox text = statText("Waiting list", waiting, waiting > 0 ? "without a room yet" : "everyone has a room");
        text.setMinWidth(120);
        AvatarStack faces = new AvatarStack(); // whoever is next in line comes first
        faces.setPeople(queue.stream().map(Student::getName).toList());
        HBox wide = new HBox(16, text, faces, grow, btnPlace);
        wide.setAlignment(Pos.CENTER_LEFT);
        wide.getStyleClass().addAll("card", "stat-tile");
        grid.add(wide, 0, 1, 3, 1);
        grid.add(statTile("Admins", "Admins", Database.getTotalAdminsCount(), "can sign in"), 3, 1);
        return grid;
    }

    private static VBox statTile(String title, String icon, int value, String note) {
        VBox tile = statText(title, value, note);
        StackPane badge = new StackPane(Icons.of(icon));
        badge.getStyleClass().add("icon-badge");
        badge.setMaxSize(36, 36);
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox top = new HBox(tile.getChildren().get(0), grow, badge);
        top.setAlignment(Pos.CENTER_LEFT);
        tile.getChildren().add(0, top);
        tile.getStyleClass().addAll("card", "stat-tile");
        return tile;
    }

    private static VBox statText(String title, int value, String note) {
        Label small = Ui.subtitle(note);
        small.getStyleClass().add("small");
        return new VBox(new Label(title), new Odometer(value, "", "stat-value"), small);
    }

    private static VBox buildCapacity(int rate, int occupied, int free) {
        VBox card = Ui.card(16);
        OccupancyRing ring = new OccupancyRing(rate, 82);
        VBox.setVgrow(ring, Priority.ALWAYS);
        Label detail = Ui.subtitle(occupied + " occupied, " + free + " free. Rooms under maintenance are not counted.");
        card.getChildren().addAll(Ui.sectionTitle("Bed capacity"), ring, detail);
        return card;
    }

    private static VBox buildTasks() {
        DragList list = new DragList();
        list.setOnReorder(() -> PREFS.put("taskOrder", String.join("\n",
            list.getChildren().stream().map(row -> (String) row.getUserData()).toList())));

        // The admin's own order from last time; a task that is new since then has index -1 and comes first
        List<String> savedOrder = List.of(PREFS.get("taskOrder", "").split("\n"));
        List<String> tasks = new ArrayList<>(Database.generateSmartToDos());
        tasks.sort(Comparator.comparingInt(task -> savedOrder.indexOf(task.split(": ", 2)[0])));
        for (String task : tasks) {
            // Each task reads "Title: what to do"
            String[] parts = task.split(": ", 2);
            Label title = new Label(parts[0]);
            title.getStyleClass().add("task-title");
            VBox text = new VBox(4, title);
            if (parts.length == 2) text.getChildren().add(Ui.subtitle(parts[1]));
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox row = new HBox(8, text, Icons.of("Grip"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("task");
            row.setUserData(parts[0]);
            list.addRow(row);
        }
        Motion.stagger(list.getChildren(), 350, 70);

        ScrollPane scroller = new ScrollPane(list);
        scroller.setFitToWidth(true);
        scroller.setPrefHeight(260);
        VBox.setVgrow(scroller, Priority.ALWAYS);
        VBox card = Ui.card(8);
        card.getChildren().addAll(Ui.sectionTitle("Needs attention"), Ui.subtitle("Drag a row to put your own priorities first."), scroller);
        return card;
    }

    // A grid whose columns share the width equally
    private static GridPane columns(int count) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        for (int i = 0; i < count; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(100.0 / count);
            grid.getColumnConstraints().add(c);
        }
        return grid;
    }

    private static VBox buildTrendChart() {
        VBox area = Ui.card(8);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Students");
        yAxis.setMinorTickVisible(false);
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis, null, null) {
            @Override public String toString(Number object) { return String.format("%d", object.intValue()); }
        });

        LineChart<String, Number> lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setLegendVisible(true);
        lineChart.setPrefHeight(270);
        lineChart.setAnimated(false);

        XYChart.Series<String, Number> moveIns = new XYChart.Series<>(); moveIns.setName("Move-ins");
        XYChart.Series<String, Number> moveOuts = new XYChart.Series<>(); moveOuts.setName("Move-outs");
        for (Map.Entry<String, int[]> month : Database.getMonthlyTrend(6).entrySet()) {
            moveIns.getData().add(new XYChart.Data<>(month.getKey(), month.getValue()[0]));
            moveOuts.getData().add(new XYChart.Data<>(month.getKey(), month.getValue()[1]));
        }
        lineChart.getData().addAll(List.of(moveIns, moveOuts));
        attachTooltips(moveIns);
        attachTooltips(moveOuts);

        area.getChildren().addAll(Ui.sectionTitle("Move-ins and move-outs, last 6 months"), lineChart);
        return area;
    }

    private static VBox buildHallChart() {
        VBox area = Ui.card(10);
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("Beds in use (%)");
        BarChart<String, Number> bar = new BarChart<>(xAxis, yAxis);
        bar.setLegendVisible(false);
        bar.setAnimated(false);
        bar.setPrefHeight(260);
        bar.categoryGapProperty().bind(bar.widthProperty().multiply(0.16)); // slim bars at any window size

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, int[]> hall : Database.getHallOccupancy().entrySet()) {
            int[] v = hall.getValue();
            double pct = v[1] == 0 ? 0 : Math.round(v[0] * 1000.0 / v[1]) / 10.0;
            XYChart.Data<String, Number> d = new XYChart.Data<>(hall.getKey().replace(" Scholar Garden", " SG"), pct);
            series.getData().add(d);
        }
        bar.getData().add(series);
        for (XYChart.Data<String, Number> d : series.getData()) {
            if (d.getNode() != null) Tooltip.install(d.getNode(), new Tooltip(d.getXValue() + ": " + d.getYValue() + "% full"));
        }
        area.getChildren().addAll(Ui.sectionTitle("Occupancy by hall"), bar);
        return area;
    }

    private static void attachTooltips(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> d : series.getData()) {
            if (d.getNode() != null) Tooltip.install(d.getNode(), new Tooltip(series.getName() + "\n" + d.getXValue() + ": " + d.getYValue()));
        }
    }
}
