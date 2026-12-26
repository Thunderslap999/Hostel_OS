package com.mahedi;

import java.io.File;
import java.time.LocalDate;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

public class SettingsView {

    public static VBox getView(Scene scene) {
        VBox layout = Ui.page();

        VBox title = Ui.header("Settings", "Your account, other admins, appearance and backups.");

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        tabPane.getTabs().addAll(accountTab(), adminsTab(), personalizationTab(scene), systemTab(scene));
        layout.getChildren().addAll(title, tabPane);
        return layout;
    }

    // --- TAB 1: ACCOUNT ---
    private static Tab accountTab() {
        Tab tab = new Tab("Account & Security");
        VBox box = new VBox(12);
        box.getStyleClass().add("tab-body");

        Label accTitle = Ui.sectionTitle("Admin Profile: " + App.getCurrentUser().getUsername());

        String[] adminDetails = Database.getAdminDetails(App.getCurrentUser().getUsername());
        TextField nameInput = new TextField(adminDetails[0]);
        TextField phoneInput = new TextField(adminDetails[1]);

        Button btnSaveAcc = Ui.button("Update Profile", "accent-button");
        Label accMessage = Ui.statusLabel();
        btnSaveAcc.setOnAction(e -> {
            String name = nameInput.getText().trim(), phone = phoneInput.getText().trim();
            if (!Validator.isValidName(name)) { Ui.error(accMessage, "Enter a valid full name."); return; }
            if (!phone.equals("N/A") && !Validator.isValidPhone(phone)) { Ui.error(accMessage, "Enter a Bangladeshi mobile number, e.g. 01712345678."); return; }
            if (Database.updateAdminProfile(App.getCurrentUser().getUsername(), name, phone)) Ui.success(accMessage, "Profile updated successfully!");
            else Ui.error(accMessage, "Failed to update profile.");
        });

        PasswordField current = new PasswordField();
        PasswordField newPass = new PasswordField();
        PasswordField confirm = new PasswordField();
        Button btnPass = Ui.button("Change Password", "ghost-button");
        Label passMessage = Ui.statusLabel();
        btnPass.setOnAction(e -> {
            if (!Validator.isStrongEnough(newPass.getText())) { Ui.error(passMessage, "The new password needs at least 6 characters."); return; }
            if (!newPass.getText().equals(confirm.getText())) { Ui.error(passMessage, "The new passwords do not match."); return; }
            if (Database.changePassword(App.getCurrentUser().getUsername(), current.getText(), newPass.getText())) {
                Ui.success(passMessage, "Password changed. Use it next time you sign in.");
                current.clear(); newPass.clear(); confirm.clear();
            } else {
                Ui.error(passMessage, "The current password is wrong.");
            }
        });

        box.getChildren().addAll(accTitle, Ui.field("Full name", nameInput), Ui.field("Phone", phoneInput), btnSaveAcc, accMessage,
                new Separator(), Ui.sectionTitle("Change Password"), Ui.field("Current password", current),
                Ui.field("New password (at least 6 characters)", newPass), Ui.field("New password again", confirm), btnPass, passMessage);
        for (Node n : box.getChildren()) if (n instanceof VBox field) field.setMaxWidth(320);
        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        tab.setContent(sp);
        return tab;
    }

    // --- TAB 2: ADMIN ACCOUNTS (only signed-in admins can create new ones) ---
    private static Tab adminsTab() {
        Tab tab = new Tab("Admin Accounts");
        HBox box = new HBox(32);
        box.getStyleClass().add("tab-body");

        ListView<String> list = new ListView<>();
        list.setPrefWidth(320);
        Runnable reload = () -> {
            list.getItems().clear();
            for (Admin a : Database.getAdmins())
                list.getItems().add(a.getUsername() + "  ·  " + a.getFullName() + (a.getUsername().equals(App.getCurrentUser().getUsername()) ? "  (you)" : ""));
        };
        reload.run();

        Label listMsg = Ui.statusLabel();
        Button btnRemove = Ui.button("Remove Selected Admin", "danger-ghost");
        btnRemove.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
        btnRemove.setOnAction(e -> {
            String username = list.getSelectionModel().getSelectedItem().split("  ")[0];
            if (!Ui.confirm(list, "Remove admin '" + username + "'?", "They will no longer be able to sign in.")) return;
            if (Ui.showResult(listMsg, Database.deleteAdmin(username, App.getCurrentUser().getUsername()))) reload.run();
        });
        VBox left = new VBox(12, Ui.sectionTitle("Existing Admins"), list, btnRemove, listMsg);

        TextField fullName = new TextField(); fullName.setPromptText("Md Rahim Uddin");
        TextField phone = new TextField(); phone.setPromptText("01712345678");
        TextField username = new TextField(); username.setPromptText("letters, digits, _ or .");
        PasswordField pass = new PasswordField();
        PasswordField confirm = new PasswordField();
        Button btnCreate = Ui.button("Register Admin", "accent-button");
        Label createMsg = Ui.statusLabel();
        btnCreate.setOnAction(e -> {
            String n = fullName.getText().trim(), ph = phone.getText().trim(), u = username.getText().trim();
            if (n.isEmpty() || ph.isEmpty() || u.isEmpty() || pass.getText().isEmpty()) { Ui.error(createMsg, "Please fill in all fields."); return; }
            if (!Validator.isValidName(n)) { Ui.error(createMsg, "Enter a valid full name."); return; }
            if (!Validator.isValidPhone(ph)) { Ui.error(createMsg, "Enter a Bangladeshi mobile number, e.g. 01712345678."); return; }
            if (!Validator.isValidUsername(u)) { Ui.error(createMsg, "Username: 3-30 letters, digits, _ or ."); return; }
            if (!Validator.isStrongEnough(pass.getText())) { Ui.error(createMsg, "Password needs at least 6 characters."); return; }
            if (!pass.getText().equals(confirm.getText())) { Ui.error(createMsg, "Passwords do not match!"); return; }
            if (Database.registerAdmin(n, ph, u, pass.getText())) {
                Ui.success(createMsg, "Admin '" + u + "' created. They can sign in now.");
                fullName.clear(); phone.clear(); username.clear(); pass.clear(); confirm.clear();
                reload.run();
            } else {
                Ui.error(createMsg, "Username already taken!");
            }
        });
        VBox right = new VBox(12, Ui.sectionTitle("Register New Admin"), Ui.field("Full name", fullName), Ui.field("Phone", phone),
            Ui.field("Username", username), Ui.field("Password (at least 6 characters)", pass), Ui.field("Password again", confirm), btnCreate, createMsg);
        right.setPrefWidth(320);

        box.getChildren().addAll(left, right);
        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        tab.setContent(sp);
        return tab;
    }

    // --- TAB 3: PERSONALIZATION ---
    private static Tab personalizationTab(Scene scene) {
        Tab tab = new Tab("Personalization");
        VBox themeLayout = new VBox(16);
        themeLayout.getStyleClass().add("tab-body");

        ComboBox<String> modeDropdown = new ComboBox<>();
        ColorPicker accentPicker = new ColorPicker(Color.web(App.getAccent()));
        ThemeCarousel carousel = new ThemeCarousel((theme, button) -> ThemeWipe.play(button, () -> App.useTheme(theme, scene)));
        // Runs after every change of theme or mode, wherever it was made
        App.setOnThemeChange(() -> {
            modeDropdown.setValue(App.currentMode);
            accentPicker.setValue(Color.web(App.getAccent()));
            carousel.refresh();
        });

        Label displayTitle = Ui.sectionTitle("Display Mode");


        modeDropdown.getItems().addAll("Dark Mode", "Light Mode", "Auto (System)");
        modeDropdown.setValue(App.currentMode);
        modeDropdown.setPrefWidth(250);
        modeDropdown.setOnAction(e -> {
            String mode = modeDropdown.getValue();
            // Also called when the title bar button changes this box; the mode is already set then
            if (!mode.equals(App.currentMode)) ThemeWipe.play(modeDropdown, () -> App.setThemeMode(mode, scene));
        });

        Label accentTitle = Ui.sectionTitle("System Accent Color");

        accentPicker.setOnAction(e -> App.setAccent(toHex(accentPicker.getValue())));

        CheckBox motionBox = new CheckBox("Play animations");
        motionBox.setSelected(Motion.isEnabled());
        motionBox.setOnAction(e -> Motion.setEnabled(motionBox.isSelected()));

        themeLayout.getChildren().addAll(Ui.sectionTitle("Theme"), carousel, new Separator(), displayTitle, modeDropdown,
                accentTitle, accentPicker, new Separator(), Ui.sectionTitle("Motion"), motionBox,
                Ui.subtitle("Turn this off on a slow computer, or if movement is uncomfortable."));
        ScrollPane sp = new ScrollPane(themeLayout);
        sp.setFitToWidth(true);
        tab.setContent(sp);
        return tab;
    }

    // --- TAB 4: BACKUP & SYSTEM ---
    private static Tab systemTab(Scene scene) {
        Tab tab = new Tab("Backup & System");
        VBox sysLayout = new VBox(16);
        sysLayout.getStyleClass().add("tab-body");

        Label backupTitle = Ui.sectionTitle("Database Backup");
        Label backupInfo = Ui.subtitle("Saves a complete copy of every student, room, allocation, notice and admin. Keep one before each semester's allocation run.\nIn use now: " + Database.getFilePath());
        Button btnBackup = Ui.button("Back Up Database", "accent-button");
        Label backupMsg = Ui.statusLabel();
        btnBackup.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Database Backup");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQLite database", "*.db"));
            chooser.setInitialFileName("hostel-backup-" + LocalDate.now() + ".db");
            File file = chooser.showSaveDialog(btnBackup.getScene().getWindow());
            if (file != null) Ui.showResult(backupMsg, Database.backupTo(file));
        });

        Label resetTitle = Ui.sectionTitle("System Reset");
        Button btnReset = Ui.button("Restore Default Appearance", "ghost-button");
        btnReset.setOnAction(e -> ThemeWipe.play(btnReset, () -> App.useTheme(Theme.EVERGREEN, scene)));

        sysLayout.getChildren().addAll(backupTitle, backupInfo, btnBackup, backupMsg,
                new Separator(), resetTitle, Ui.subtitle("Resets colours and display mode. Your data is not touched."), btnReset);
        ScrollPane sp = new ScrollPane(sysLayout);
        sp.setFitToWidth(true);
        tab.setContent(sp);
        return tab;
    }

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
            (int) Math.round(c.getRed() * 255), (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255));
    }
}
