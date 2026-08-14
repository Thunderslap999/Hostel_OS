package com.mahedi;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginView {

    public static VBox getView(Stage stage, Runnable onLoginSuccess) {
        VBox layout = new VBox(12);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: #0f172a;");

        Label title = new Label("Central Office Portal");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #f8fafc;");

        Label subtitle = new Label("Hostel Allocation & Management System");
        subtitle.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");

        // Input Fields
        TextField nameInput = new TextField();
        nameInput.setPromptText("Full Name");
        nameInput.setMaxWidth(300);

        TextField phoneInput = new TextField();
        phoneInput.setPromptText("Phone Number");
        phoneInput.setMaxWidth(300);

        TextField userInput = new TextField();
        userInput.setPromptText("Username");
        userInput.setMaxWidth(300);

        PasswordField passInput = new PasswordField();
        passInput.setPromptText("Password");
        passInput.setMaxWidth(300);

        PasswordField confirmPassInput = new PasswordField();
        confirmPassInput.setPromptText("Confirm Password");
        confirmPassInput.setMaxWidth(300);

        // Hide registration fields by default
        nameInput.setVisible(false);
        nameInput.setManaged(false);
        phoneInput.setVisible(false);
        phoneInput.setManaged(false);
        confirmPassInput.setVisible(false);
        confirmPassInput.setManaged(false);

        Button btnAction = new Button("Secure Login");
        btnAction.getStyleClass().add("accent-button");
        btnAction.setPrefWidth(300);

        Button btnToggle = new Button("Don't have an account? Register Admin");
        btnToggle.setStyle("-fx-background-color: transparent; -fx-text-fill: #38bdf8; -fx-cursor: hand;");

        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-text-fill: #ef4444;");

        final boolean[] isRegistering = {false};

        // Toggle view mode between Login and Registration
        btnToggle.setOnAction(e -> {
            isRegistering[0] = !isRegistering[0];
            if (isRegistering[0]) {
                title.setText("Create Admin Account");
                btnAction.setText("Register Account");
                btnToggle.setText("Already have an account? Login");
                messageLabel.setText("");
                
                nameInput.setVisible(true);
                nameInput.setManaged(true);
                phoneInput.setVisible(true);
                phoneInput.setManaged(true);
                confirmPassInput.setVisible(true);
                confirmPassInput.setManaged(true);
            } else {
                title.setText("Central Office Portal");
                btnAction.setText("Secure Login");
                btnToggle.setText("Don't have an account? Register Admin");
                messageLabel.setText("");
                
                nameInput.setVisible(false);
                nameInput.setManaged(false);
                phoneInput.setVisible(false);
                phoneInput.setManaged(false);
                confirmPassInput.setVisible(false);
                confirmPassInput.setManaged(false);
            }
        });

        // Form submission action handler
        btnAction.setOnAction(e -> {
            String u = userInput.getText().trim();
            String p = passInput.getText();

            if (isRegistering[0]) {
                String fullName = nameInput.getText().trim();
                String phone = phoneInput.getText().trim();
                String cp = confirmPassInput.getText();

                // Validation checks
                if (fullName.isEmpty() || phone.isEmpty() || u.isEmpty() || p.isEmpty() || cp.isEmpty()) {
                    messageLabel.setStyle("-fx-text-fill: #ef4444;");
                    messageLabel.setText("Please fill in all fields.");
                    return;
                }

                // Verify passwords match twice
                if (!p.equals(cp)) {
                    messageLabel.setStyle("-fx-text-fill: #ef4444;");
                    messageLabel.setText("Passwords do not match!");
                    return;
                }

                boolean success = Database.registerAdmin(fullName, phone, u, p);
                if (success) {
                    messageLabel.setStyle("-fx-text-fill: #22c55e;");
                    messageLabel.setText("Account created successfully! Please login.");
                    
                    // Reset back to login mode smoothly
                    isRegistering[0] = false;
                    title.setText("Central Office Portal");
                    btnAction.setText("Secure Login");
                    btnToggle.setText("Don't have an account? Register Admin");
                    nameInput.clear();
                    phoneInput.clear();
                    userInput.clear();
                    passInput.clear();
                    confirmPassInput.clear();
                    
                    nameInput.setVisible(false);
                    nameInput.setManaged(false);
                    phoneInput.setVisible(false);
                    phoneInput.setManaged(false);
                    confirmPassInput.setVisible(false);
                    confirmPassInput.setManaged(false);
                } else {
                    messageLabel.setStyle("-fx-text-fill: #ef4444;");
                    messageLabel.setText("Username already taken!");
                }
            } else {
                if (u.isEmpty() || p.isEmpty()) {
                    messageLabel.setStyle("-fx-text-fill: #ef4444;");
                    messageLabel.setText("Please fill in all fields.");
                    return;
                }

                if (Database.verifyAdmin(u, p)) {
                    messageLabel.setText("");
                    App.loggedInUser = u; // <--- Tracks the user!
                    onLoginSuccess.run();
                } else {
                    messageLabel.setStyle("-fx-text-fill: #ef4444;");
                    messageLabel.setText("Invalid username or password!");
                }
            }
        });

        layout.getChildren().addAll(
            title, subtitle, new VBox(), 
            nameInput, phoneInput, userInput, passInput, confirmPassInput, 
            btnAction, btnToggle, messageLabel
        );
        return layout;
    }
}