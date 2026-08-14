package com.mahedi;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;

public class DashboardView {
    
    private static int currentImageIndex = 0;

    public static ScrollPane getView() {
        VBox layout = new VBox(25);
        layout.setPadding(new Insets(30, 30, 60, 30));
        layout.setStyle("-fx-background-color: transparent;");

        Pane imageContainer = new Pane();
        imageContainer.setMinSize(750, 130);
        imageContainer.setMaxSize(750, 130); 
        
        String[] imagePaths = {"/images/yksg1.jpg", "/images/yksg2.jpg", "/images/yksg3.jpg", "/images/rasg1.jpg", "/images/rasg2.jpg"};
        List<ImageView> validImages = new ArrayList<>();
        
        for (String path : imagePaths) {
            try {
                Image img = new Image(DashboardView.class.getResource(path).toExternalForm());
                if (!img.isError()) {
                    ImageView iv = new ImageView(img);
                    iv.setFitWidth(800); iv.setPreserveRatio(true); iv.setLayoutY(-50); 
                    iv.setScaleX(1.8); iv.setScaleY(1.8);
                    iv.setOpacity(validImages.isEmpty() ? 1.0 : 0.0); 
                    validImages.add(iv); imageContainer.getChildren().add(iv);
                }
            } catch (Exception e) {}
        }

        Text textMask = new Text("DIU HOSTELS");
        textMask.setFont(Font.font("Segoe UI", FontWeight.BLACK, 110)); 
        textMask.setTextOrigin(VPos.TOP); textMask.setLayoutX(35); 
        imageContainer.setClip(textMask);

        if (!validImages.isEmpty()) {
            ScaleTransition firstZoom = new ScaleTransition(Duration.seconds(7), validImages.get(0));
            firstZoom.setFromX(1.8); firstZoom.setFromY(1.8); firstZoom.setToX(1.0); firstZoom.setToY(1.0); firstZoom.play();

            Timeline slideShow = new Timeline(new KeyFrame(Duration.seconds(7), event -> {
                int nextIndex = (currentImageIndex + 1) % validImages.size();
                ImageView currentImg = validImages.get(currentImageIndex);
                ImageView nextImg = validImages.get(nextIndex);
                
                FadeTransition fadeOut = new FadeTransition(Duration.seconds(1.5), currentImg); fadeOut.setToValue(0.0);
                nextImg.setScaleX(1.8); nextImg.setScaleY(1.8);
                FadeTransition fadeIn = new FadeTransition(Duration.seconds(1.5), nextImg); fadeIn.setToValue(1.0);
                
                ScaleTransition zoomOut = new ScaleTransition(Duration.seconds(7), nextImg);
                zoomOut.setFromX(1.8); zoomOut.setFromY(1.8); zoomOut.setToX(1.0); zoomOut.setToY(1.0);
                
                fadeOut.play(); fadeIn.play(); zoomOut.play();
                currentImageIndex = nextIndex;
            }));
            slideShow.setCycleCount(Timeline.INDEFINITE); slideShow.play();
        }

        Label title = new Label("Central Office Control Panel");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        FlowPane statsRow = new FlowPane(15, 15);
        statsRow.getChildren().addAll(
            createStatCard("Total Students", String.valueOf(Database.getTotalStudentsCount()), "#3b82f6"),
            createStatCard("Total Rooms", String.valueOf(Database.getTotalRoomsCount()), "#8b5cf6"),
            createStatCard("Occupied Rooms", String.valueOf(Database.getOccupiedRoomsCount()), "#22c55e"),
            createStatCard("Available Seats", String.valueOf(Database.getAvailableSeatsCount()), "#ec4899"),
            createStatCard("System Admins", String.valueOf(Database.getTotalAdminsCount()), "#f59e0b")
        );

        HBox splitSection = new HBox(20);
        splitSection.setPrefHeight(320);
        splitSection.setMinHeight(320);
        
        VBox graphArea = new VBox(10);
        graphArea.setPadding(new Insets(20));
        graphArea.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        graphArea.setPrefWidth(400);

        Label graphTitle = new Label("Live Capacity (Pie)");
        graphTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -fx-button-color;");

        int avail = Database.getAvailableSeatsCount();
        int occ = Database.getOccupiedSeatsCount();
        
        PieChart capacityChart = new PieChart();
        if (avail == 0 && occ == 0) capacityChart.setData(FXCollections.observableArrayList(new PieChart.Data("Empty", 1)));
        else capacityChart.setData(FXCollections.observableArrayList(new PieChart.Data("Occupied", occ), new PieChart.Data("Available", avail)));
        capacityChart.setLegendVisible(true);
        capacityChart.setLabelsVisible(false); 
        capacityChart.setMaxHeight(220); 
        graphArea.getChildren().addAll(graphTitle, capacityChart);

        VBox todoArea = new VBox(10);
        todoArea.setPadding(new Insets(20));
        todoArea.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        HBox.setHgrow(todoArea, Priority.ALWAYS); 

        Label todoTitle = new Label("Actionable To-Do & Alerts");
        todoTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -fx-button-color;");

        VBox todoListContainer = new VBox(10);
        for (String task : Database.generateSmartToDos()) {
            Label taskLabel = new Label(task);
            taskLabel.setWrapText(true);
            taskLabel.setStyle("-fx-text-fill: -fx-font-color; -fx-font-size: 13px; -fx-padding: 8px; -fx-background-color: rgba(128,128,128,0.1); -fx-background-radius: 6px;");
            todoListContainer.getChildren().add(taskLabel);
        }

        ScrollPane scrollableTodos = new ScrollPane(todoListContainer);
        scrollableTodos.setFitToWidth(true);
        scrollableTodos.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        VBox.setVgrow(scrollableTodos, Priority.ALWAYS);
        todoArea.getChildren().addAll(todoTitle, scrollableTodos);
        splitSection.getChildren().addAll(graphArea, todoArea);

        // --- NEW LINE GRAPH FORMATTING ---
        VBox lineChartArea = new VBox(10);
        lineChartArea.setPadding(new Insets(20));
        lineChartArea.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        
        Label lineTitle = new Label("Application Pipeline Trends");
        lineTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -fx-button-color;");

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Timeline (Month & Year)"); // Labels the bottom correctly
        
        NumberAxis yAxis = new NumberAxis();
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis, null, null) {
            @Override public String toString(Number object) { return String.format("%d", object.intValue()); }
        });

        LineChart<String, Number> lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setLegendVisible(true);
        lineChart.setPrefHeight(270);

        XYChart.Series<String, Number> applied = new XYChart.Series<>(); applied.setName("Total Registered");
        XYChart.Series<String, Number> allocated = new XYChart.Series<>(); allocated.setName("Successfully Placed");

        int tStuds = Database.getTotalStudentsCount();
        int tAlloc = tStuds - Database.getUnallocatedStudents().size();
        
        // Simulating the curve leading up to August 2026
        String[] months = {"Mar 2026", "Apr 2026", "May 2026", "Jun 2026", "Jul 2026", "Aug 2026"};
        
        applied.getData().add(new XYChart.Data<>(months[0], (int)(tStuds * 0.1)));
        applied.getData().add(new XYChart.Data<>(months[1], (int)(tStuds * 0.3)));
        applied.getData().add(new XYChart.Data<>(months[2], (int)(tStuds * 0.5)));
        applied.getData().add(new XYChart.Data<>(months[3], (int)(tStuds * 0.75)));
        applied.getData().add(new XYChart.Data<>(months[4], (int)(tStuds * 0.9)));
        applied.getData().add(new XYChart.Data<>(months[5], tStuds));

        allocated.getData().add(new XYChart.Data<>(months[0], (int)(tAlloc * 0.05)));
        allocated.getData().add(new XYChart.Data<>(months[1], (int)(tAlloc * 0.2)));
        allocated.getData().add(new XYChart.Data<>(months[2], (int)(tAlloc * 0.4)));
        allocated.getData().add(new XYChart.Data<>(months[3], (int)(tAlloc * 0.7)));
        allocated.getData().add(new XYChart.Data<>(months[4], (int)(tAlloc * 0.85)));
        allocated.getData().add(new XYChart.Data<>(months[5], tAlloc));

        lineChart.getData().addAll(applied, allocated);
        lineChartArea.getChildren().addAll(lineTitle, lineChart);

        layout.getChildren().addAll(imageContainer, title, statsRow, splitSection, lineChartArea);

        ScrollPane mainScroller = new ScrollPane(layout);
        mainScroller.setFitToWidth(true);
        mainScroller.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        return mainScroller;
    }

    private static VBox createStatCard(String titleText, String valueText, String colorHex) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(15, 20, 15, 20)); card.setPrefWidth(180); 
        card.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        Label lblTitle = new Label(titleText); lblTitle.setStyle("-fx-text-fill: -fx-muted-color; -fx-font-size: 13px; -fx-font-weight: bold;");
        Label lblValue = new Label(valueText); lblValue.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 32px; -fx-font-weight: bold;");
        card.getChildren().addAll(lblTitle, lblValue); return card;
    }
}