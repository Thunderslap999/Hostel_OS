package com.mahedi;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.util.ArrayList;
import java.util.List;

public class App extends Application {
    private Stage primaryStage;
    private List<Button> navButtons = new ArrayList<>();
    private Button activeNavBtn = null; 
    
    public static String loggedInUser = "admin"; 
    public static String currentMode = "Dark Mode"; 
    
    private double xOffset = 0;
    private double yOffset = 0;
    
    private boolean isMaximized = false;
    private double restoreX, restoreY, restoreW, restoreH;
    private static Button btnThemeToggle; 

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.initStyle(StageStyle.TRANSPARENT);
        Database.createTables();
        showLoginScene();
    }

    public void showLoginScene() {
        VBox loginRoot = LoginView.getView(primaryStage, () -> showMainDashboard());
        loginRoot.setStyle("-fx-background-color: transparent;");

        BorderPane root = wrapWithTitleBar(loginRoot, "Hostel System - Login");
        setupResizer(primaryStage, root); 

        Scene loginScene = new Scene(root, 900, 600);
        loginScene.setFill(Color.TRANSPARENT);
        loginScene.getStylesheets().add(App.class.getResource("/style.css").toExternalForm());
        applyThemeMode(loginScene);
        
        primaryStage.setScene(loginScene);
        primaryStage.show();
    }

    public void showMainDashboard() {
        BorderPane mainLayout = new BorderPane();
        
        StackPane contentArea = new StackPane();
        contentArea.setPadding(new Insets(20));
        mainLayout.setCenter(contentArea);
        
        VBox sidebar = new VBox(10); 
        sidebar.setPadding(new Insets(20)); 
        sidebar.setStyle("-fx-background-color: rgba(128, 128, 128, 0.05); -fx-border-color: -fx-border-color-custom; -fx-border-width: 0 1 0 0; -fx-background-radius: 0 0 0 15px;");
        
        Label logo = new Label("\uD83C\uDFDB DIU Hostel OS");
        logo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: -fx-button-color; -fx-padding: 0 0 20 0;");
        
        // --- ALL THE NAVIGATION BUTTONS ---
        Button btnDashboard = createSidebarButton("Dashboard");
        Button btnStudents = createSidebarButton("Manage Students");
        Button btnRooms = createSidebarButton("Manage Rooms");
        Button btnAllocate = createSidebarButton("Smart Allocation"); 
        Button btnReport = createSidebarButton("View Allocations");
        
        Button btnSwap = createSidebarButton("Room Swap Engine"); 
        Button btnCheckout = createSidebarButton("Student Checkout"); 
        Button btnNotices = createSidebarButton("Notice Board"); 
        Button btnExport = createSidebarButton("Export Reports"); 
        
        Button btnSettings = createSidebarButton("Settings"); 
        
        navButtons.clear();
        navButtons.addAll(List.of(btnDashboard, btnStudents, btnRooms, btnAllocate, btnReport, btnSwap, btnCheckout, btnNotices, btnExport, btnSettings));

        Button btnLogout = createSidebarButton("Logout");
        btnLogout.setStyle("-fx-background-color: transparent; -fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-alignment: CENTER_LEFT; -fx-padding: 10 16; -fx-cursor: hand;");

        // Add everything to the sidebar
        sidebar.getChildren().addAll(logo, btnDashboard, btnStudents, btnRooms, btnAllocate, btnReport, btnSwap, btnCheckout, btnNotices, btnExport, btnSettings, new Region(), btnLogout);
        
        // Pushes the logout button to the very bottom
        VBox.setVgrow(sidebar.getChildren().get(11), Priority.ALWAYS); 
        
        mainLayout.setLeft(sidebar);

        BorderPane finalRoot = wrapWithTitleBar(mainLayout, "Central Office Dashboard");
        setupResizer(primaryStage, finalRoot); 

        primaryStage.setMinWidth(1100);
        primaryStage.setMinHeight(750);
        Scene mainScene = new Scene(finalRoot, 1150, 750);
        
        mainScene.setFill(Color.TRANSPARENT); 
        mainScene.getStylesheets().add(App.class.getResource("/style.css").toExternalForm());
        applyThemeMode(mainScene); 
        
        // --- ROUTING: CONNECTING BUTTONS TO VIEWS ---
        btnDashboard.setOnAction(e -> { setActiveButton(btnDashboard); contentArea.getChildren().clear(); contentArea.getChildren().add(DashboardView.getView()); });
        btnStudents.setOnAction(e -> { setActiveButton(btnStudents); contentArea.getChildren().clear(); contentArea.getChildren().add(StudentView.getView()); });
        btnRooms.setOnAction(e -> { setActiveButton(btnRooms); contentArea.getChildren().clear(); contentArea.getChildren().add(RoomView.getView()); });
        btnAllocate.setOnAction(e -> { setActiveButton(btnAllocate); contentArea.getChildren().clear(); contentArea.getChildren().add(SmartAllocationView.getView()); });
        btnReport.setOnAction(e -> { setActiveButton(btnReport); contentArea.getChildren().clear(); contentArea.getChildren().add(AllocationReportView.getView()); });
        
        btnSwap.setOnAction(e -> { setActiveButton(btnSwap); contentArea.getChildren().clear(); contentArea.getChildren().add(RoomSwapView.getView()); });
        btnCheckout.setOnAction(e -> { setActiveButton(btnCheckout); contentArea.getChildren().clear(); contentArea.getChildren().add(StudentCheckoutView.getView()); });
        btnNotices.setOnAction(e -> { setActiveButton(btnNotices); contentArea.getChildren().clear(); contentArea.getChildren().add(NoticeBoardView.getView()); });
        btnExport.setOnAction(e -> { setActiveButton(btnExport); contentArea.getChildren().clear(); contentArea.getChildren().add(ExportCenterView.getView()); });
        
        btnSettings.setOnAction(e -> { setActiveButton(btnSettings); contentArea.getChildren().clear(); contentArea.getChildren().add(SettingsView.getView(mainScene)); });
        
        btnLogout.setOnAction(e -> { App.loggedInUser = ""; showLoginScene(); });

        primaryStage.setScene(mainScene);
        btnDashboard.fire(); 
    }

    private BorderPane wrapWithTitleBar(Region content, String titleText) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: -fx-bg-color; -fx-border-color: #404040; -fx-border-width: 1px; -fx-background-radius: 15px; -fx-border-radius: 15px;");

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(root.widthProperty());
        clip.heightProperty().bind(root.heightProperty());
        clip.setArcWidth(30);
        clip.setArcHeight(30);
        root.setClip(clip);

        HBox titleBar = new HBox(10);
        titleBar.setPadding(new Insets(8, 15, 8, 15));
        titleBar.setStyle("-fx-background-color: rgba(128, 128, 128, 0.1); -fx-border-color: #404040; -fx-border-width: 0 0 1 0; -fx-background-radius: 15px 15px 0 0;");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(titleText);
        title.setStyle("-fx-text-fill: -fx-font-color; -fx-font-size: 12px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnThemeToggle = new Button(currentMode.equals("Light Mode") ? "\uD83C\uDF19" : "\u2600"); 
        btnThemeToggle.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-font-color; -fx-cursor: hand;");
        btnThemeToggle.setOnAction(e -> {
            String newMode = currentMode.equals("Dark Mode") ? "Light Mode" : "Dark Mode";
            setThemeMode(newMode, root.getScene());
        });

        Button btnMin = new Button("\u2014"); 
        btnMin.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-font-color; -fx-cursor: hand;");
        btnMin.setOnAction(e -> primaryStage.setIconified(true));

        Button btnMax = new Button("\u25FB"); 
        btnMax.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-font-color; -fx-cursor: hand;");
        btnMax.setOnAction(e -> {
            javafx.geometry.Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
            if (isMaximized) {
                primaryStage.setX(restoreX); primaryStage.setY(restoreY);
                primaryStage.setWidth(restoreW); primaryStage.setHeight(restoreH);
                root.setStyle("-fx-background-color: -fx-bg-color; -fx-border-color: #404040; -fx-border-width: 1px; -fx-background-radius: 15px; -fx-border-radius: 15px;");
                titleBar.setStyle("-fx-background-color: rgba(128, 128, 128, 0.1); -fx-border-color: #404040; -fx-border-width: 0 0 1 0; -fx-background-radius: 15px 15px 0 0;");
                isMaximized = false;
            } else {
                restoreX = primaryStage.getX(); restoreY = primaryStage.getY();
                restoreW = primaryStage.getWidth(); restoreH = primaryStage.getHeight();
                primaryStage.setX(bounds.getMinX()); primaryStage.setY(bounds.getMinY());
                primaryStage.setWidth(bounds.getWidth()); primaryStage.setHeight(bounds.getHeight());
                root.setStyle("-fx-background-color: -fx-bg-color; -fx-border-width: 0px; -fx-background-radius: 0px;");
                titleBar.setStyle("-fx-background-color: rgba(128, 128, 128, 0.1); -fx-border-color: #404040; -fx-border-width: 0 0 1 0; -fx-background-radius: 0;");
                isMaximized = true;
            }
        });

        Button btnClose = new Button("\u2715"); 
        btnClose.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-font-color; -fx-cursor: hand;");
        btnClose.setOnMouseEntered(e -> btnClose.setStyle("-fx-background-color: #ef4444; -fx-text-fill: #ffffff; -fx-cursor: hand; -fx-background-radius: 0 15px 0 0;"));
        btnClose.setOnMouseExited(e -> btnClose.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-font-color; -fx-cursor: hand;"));
        btnClose.setOnAction(e -> primaryStage.close());

        titleBar.getChildren().addAll(title, spacer, btnThemeToggle, btnMin, btnMax, btnClose);

        titleBar.setOnMousePressed(event -> { 
            xOffset = event.getSceneX(); 
            yOffset = event.getSceneY(); 
        });
        titleBar.setOnMouseDragged(event -> {
            if (!isMaximized) {
                primaryStage.setX(event.getScreenX() - xOffset);
                primaryStage.setY(event.getScreenY() - yOffset);
            }
        });

        root.setTop(titleBar);
        root.setCenter(content);
        return root;
    }

    private void setupResizer(Stage stage, Region root) {
        final int margin = 8;
        root.setOnMouseMoved(e -> {
            if (isMaximized) { root.setCursor(Cursor.DEFAULT); return; }
            double x = e.getX(), y = e.getY(), w = root.getWidth(), h = root.getHeight();
            if (x < margin && y < margin) root.setCursor(Cursor.NW_RESIZE);
            else if (x > w - margin && y < margin) root.setCursor(Cursor.NE_RESIZE);
            else if (x < margin && y > h - margin) root.setCursor(Cursor.SW_RESIZE);
            else if (x > w - margin && y > h - margin) root.setCursor(Cursor.SE_RESIZE);
            else if (x < margin) root.setCursor(Cursor.W_RESIZE);
            else if (x > w - margin) root.setCursor(Cursor.E_RESIZE);
            else if (y < margin) root.setCursor(Cursor.N_RESIZE);
            else if (y > h - margin) root.setCursor(Cursor.S_RESIZE);
            else root.setCursor(Cursor.DEFAULT);
        });

        final double[] start = new double[2];
        final double[] bounds = new double[4]; 
        final Cursor[] cursor = new Cursor[1];

        root.setOnMousePressed(e -> {
            start[0] = e.getScreenX(); start[1] = e.getScreenY();
            bounds[0] = stage.getX(); bounds[1] = stage.getY();
            bounds[2] = stage.getWidth(); bounds[3] = stage.getHeight();
            cursor[0] = root.getCursor();
        });

        root.setOnMouseDragged(e -> {
            if (isMaximized || cursor[0] == Cursor.DEFAULT) return;
            double dx = e.getScreenX() - start[0];
            double dy = e.getScreenY() - start[1];
            double minW = 1100, minH = 750; 

            if (cursor[0] == Cursor.E_RESIZE || cursor[0] == Cursor.NE_RESIZE || cursor[0] == Cursor.SE_RESIZE) {
                if (bounds[2] + dx >= minW) stage.setWidth(bounds[2] + dx);
            }
            if (cursor[0] == Cursor.W_RESIZE || cursor[0] == Cursor.NW_RESIZE || cursor[0] == Cursor.SW_RESIZE) {
                if (bounds[2] - dx >= minW) { stage.setX(bounds[0] + dx); stage.setWidth(bounds[2] - dx); }
            }
            if (cursor[0] == Cursor.S_RESIZE || cursor[0] == Cursor.SW_RESIZE || cursor[0] == Cursor.SE_RESIZE) {
                if (bounds[3] + dy >= minH) stage.setHeight(bounds[3] + dy);
            }
            if (cursor[0] == Cursor.N_RESIZE || cursor[0] == Cursor.NW_RESIZE || cursor[0] == Cursor.NE_RESIZE) {
                if (bounds[3] - dy >= minH) { stage.setY(bounds[1] + dy); stage.setHeight(bounds[3] - dy); }
            }
        });
    }

    private Button createSidebarButton(String text) {
        Button btn = new Button(text);
        btn.setPrefWidth(180); btn.setPrefHeight(40);
        btn.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-muted-color; -fx-font-weight: bold; -fx-alignment: CENTER_LEFT; -fx-padding: 10 16; -fx-cursor: hand;");
        return btn;
    }

    private void setActiveButton(Button newActive) {
        if (activeNavBtn != null && activeNavBtn != newActive) {
            activeNavBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-muted-color; -fx-font-weight: bold; -fx-alignment: CENTER_LEFT; -fx-padding: 10 16; -fx-cursor: hand;");
        }
        activeNavBtn = newActive;
        activeNavBtn.setStyle("-fx-background-color: -fx-button-color; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-alignment: CENTER_LEFT; -fx-padding: 10 16; -fx-cursor: hand; -fx-background-radius: 6px;");
    }

    public static void setThemeMode(String mode, Scene scene) {
        currentMode = mode; applyThemeMode(scene);
        if (SettingsView.modeDropdown != null) SettingsView.modeDropdown.setValue(mode);
    }

    private static void applyThemeMode(Scene scene) {
        if (currentMode.equals("Light Mode")) {
            scene.getRoot().getStyleClass().add("light-theme");
            if (btnThemeToggle != null) btnThemeToggle.setText("\uD83C\uDF19"); 
        } else {
            scene.getRoot().getStyleClass().remove("light-theme");
            if (btnThemeToggle != null) btnThemeToggle.setText("\u2600"); 
        }
    }

    public static void main(String[] args) { launch(); }
}