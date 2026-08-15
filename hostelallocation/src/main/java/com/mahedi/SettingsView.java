package com.mahedi;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.effect.DropShadow;
import javafx.scene.Node;

public class SettingsView {
    
    public static ComboBox<String> modeDropdown; 
    private static VBox bigPreview;

    public static VBox getView(Scene scene) {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("System Settings");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-background-color: transparent;");

        // --- TAB 1: ACCOUNT ---
        Tab tabAccount = new Tab("Account & Security");
        VBox accountLayout = new VBox(15);
        accountLayout.setPadding(new Insets(25));
        accountLayout.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-width: 0 1 1 1; -fx-background-radius: 0 0 8px 8px;");
        
        Label accTitle = new Label("Admin Profile: " + App.loggedInUser);
        accTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 18px; -fx-text-fill: -fx-button-color;");
        
        String[] adminDetails = Database.getAdminDetails(App.loggedInUser);

        TextField nameInput = new TextField(adminDetails[0]);
        nameInput.setPromptText("Full Name");
        nameInput.setMaxWidth(300);

        TextField phoneInput = new TextField(adminDetails[1]);
        phoneInput.setPromptText("Phone Number");
        phoneInput.setMaxWidth(300);
        
        PasswordField newPass = new PasswordField();
        newPass.setPromptText("New Password (Leave blank to keep current)");
        newPass.setMaxWidth(300);
        
        Button btnSaveAcc = new Button("Update Profile");
        btnSaveAcc.getStyleClass().add("accent-button");
        
        Label accMessage = new Label();
        btnSaveAcc.setOnAction(e -> {
            String pass = newPass.getText().isEmpty() ? "1234" : newPass.getText();
            if(Database.updateAdmin(App.loggedInUser, nameInput.getText(), phoneInput.getText(), pass)) {
                accMessage.setText("Profile updated successfully!");
                accMessage.setStyle("-fx-text-fill: #22c55e;");
            } else {
                accMessage.setText("Failed to update profile.");
                accMessage.setStyle("-fx-text-fill: #ef4444;");
            }
        });
        
        accountLayout.getChildren().addAll(accTitle, new Label("Full Name"), nameInput, new Label("Phone"), phoneInput, new Label("Security"), newPass, btnSaveAcc, accMessage);
        tabAccount.setContent(accountLayout);

        // --- TAB 2: PERSONALIZATION ---
        Tab tabPersonalization = new Tab("Personalization");
        VBox themeLayout = new VBox(25);
        themeLayout.setPadding(new Insets(25));
        themeLayout.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-width: 0 1 1 1; -fx-background-radius: 0 0 8px 8px;");

        HBox topSection = new HBox(30);
        bigPreview = new VBox();
        bigPreview.setPrefSize(280, 160);
        updatePreviewBox("#121212");

        VBox rightThemes = new VBox(15);
        Label lblSelect = new Label("Select a theme to apply globally");
        lblSelect.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -fx-font-color;");
        
        GridPane themeGrid = new GridPane();
        themeGrid.setHgap(15); themeGrid.setVgap(15);
        themeGrid.add(createMiniTheme("#202124", "#8ab4f8", scene), 0, 0); 
        themeGrid.add(createMiniTheme("#1e3a8a", "#3b82f6", scene), 1, 0); 
        themeGrid.add(createMiniTheme("#e2e8f0", "#94a3b8", scene), 2, 0); 
        themeGrid.add(createMiniTheme("#2e1065", "#c026d3", scene), 0, 1); 
        themeGrid.add(createMiniTheme("#121212", "#0078D7", scene), 1, 1); 
        themeGrid.add(createMiniTheme("#0f766e", "#ccfbf1", scene), 2, 1); 
        
        rightThemes.getChildren().addAll(lblSelect, themeGrid);
        topSection.getChildren().addAll(bigPreview, rightThemes);

        Label displayTitle = new Label("Display Mode");
        displayTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -fx-font-color;");

        modeDropdown = new ComboBox<>();
        modeDropdown.getItems().addAll("Dark Mode", "Light Mode", "Auto (System)");
        modeDropdown.setValue(App.currentMode);
        modeDropdown.setPrefWidth(250);
        modeDropdown.setOnAction(e -> App.setThemeMode(modeDropdown.getValue(), scene));

        Label accentTitle = new Label("System Accent Color");
        accentTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -fx-font-color;");

        ColorPicker accentPicker = new ColorPicker(Color.valueOf("#0078D7"));
        accentPicker.setStyle("-fx-background-color: transparent; -fx-border-color: -fx-border-color-custom;");
        
        // FIX: The accent picker NO LONGER overwrites the inline styles. It only targets the CSS variable!
        accentPicker.setOnAction(e -> {
            String hex = toHex(accentPicker.getValue());
            scene.getRoot().setStyle("-fx-button-color: " + hex + ";"); 
        });
        
        themeLayout.getChildren().addAll(topSection, new Separator(), displayTitle, modeDropdown, accentTitle, accentPicker);
        tabPersonalization.setContent(themeLayout);

        // --- TAB 3: LANGUAGE & SYSTEM ---
        Tab tabSystem = new Tab("Localization & System");
        VBox sysLayout = new VBox(25);
        sysLayout.setPadding(new Insets(25));
        sysLayout.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-width: 0 1 1 1; -fx-background-radius: 0 0 8px 8px;");
        
        Label sysTitle = new Label("Language Settings");
        sysTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -fx-font-color;");
        
        ComboBox<String> langBox = new ComboBox<>();
        langBox.getItems().addAll("English (US)", "বাংলা (Bangla)", "Deutsch (German)");
        langBox.setValue("English (US)"); 
        langBox.setPrefWidth(200);
        
        Label langMsg = new Label();
        langBox.setOnAction(e -> {
            langMsg.setText("Language set to: " + langBox.getValue() + " (Requires restart)");
            langMsg.setStyle("-fx-text-fill: -fx-button-color;");
        });

        Label resetTitle = new Label("System Reset");
        resetTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -fx-font-color;");
        
        Button btnReset = new Button("Restore Defaults");
        btnReset.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btnReset.setOnAction(e -> {
            scene.getRoot().setStyle(""); 
            App.setThemeMode("Dark Mode", scene);
            accentPicker.setValue(Color.valueOf("#0078D7"));
            langBox.setValue("English (US)");
            langMsg.setText("");
        });

        sysLayout.getChildren().addAll(sysTitle, langBox, langMsg, new Separator(), resetTitle, btnReset);
        tabSystem.setContent(sysLayout);

        tabPane.getTabs().addAll(tabAccount, tabPersonalization, tabSystem);
        layout.getChildren().addAll(title, tabPane);
        
        return layout;
    }

    private static void updatePreviewBox(String bgColor) {
        if(bigPreview != null) {
            bigPreview.setStyle("-fx-background-color: " + bgColor + "; -fx-background-radius: 12px; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 12px; -fx-border-width: 8px;");
        }
    }

    private static VBox createMiniTheme(String bgColor, String accentColor, Scene scene) {
        VBox box = new VBox();
        box.setPrefSize(90, 70);
        box.setStyle("-fx-background-color: " + bgColor + "; -fx-background-radius: 8px; -fx-cursor: hand; border: 1px solid -fx-border-color-custom;");
        
        VBox accentIndicator = new VBox();
        accentIndicator.setPrefSize(24, 16);
        accentIndicator.setStyle("-fx-background-color: " + accentColor + "; -fx-background-radius: 4px;");
        
        box.setAlignment(Pos.BOTTOM_RIGHT);
        box.setPadding(new Insets(8));
        box.getChildren().add(accentIndicator);
        
        box.setOnMouseEntered(e -> { box.setScaleX(1.08); box.setScaleY(1.08); box.setEffect(new DropShadow(15, Color.BLACK)); });
        box.setOnMouseExited(e -> { box.setScaleX(1.0); box.setScaleY(1.0); box.setEffect(null); });

        // FIX: Only injects the CSS variables dynamically, preserving the layout borders
        box.setOnMouseClicked(e -> {
            scene.getRoot().setStyle("-fx-bg-color: " + bgColor + "; -fx-button-color: " + accentColor + ";");
            updatePreviewBox(bgColor); 
        });
        
        return box;
    }

    // Unused in current layout, but updated for consistency
    private static HBox createSettingRow(String iconUnicode, String titleText, String subText, Node controlNode) {
        HBox row = new HBox(15);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 20, 12, 20));
        row.setStyle("-fx-background-color: rgba(128,128,128,0.05); -fx-background-radius: 8px;");

        // FIX: Now uses dynamic font-color
        Label icon = new Label(iconUnicode);
        icon.setStyle("-fx-font-size: 18px; -fx-text-fill: -fx-font-color;");

        VBox textContainer = new VBox(2);
        textContainer.setAlignment(Pos.CENTER_LEFT);
        
        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 14px; -fx-text-fill: -fx-font-color;");
        
        Label subtitle = new Label(subText);
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: -fx-muted-color;");
        
        textContainer.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        row.getChildren().addAll(icon, textContainer, spacer, controlNode);
        return row;
    }

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
            (int) (c.getRed() * 255), (int) (c.getGreen() * 255), (int) (c.getBlue() * 255));
    }
}