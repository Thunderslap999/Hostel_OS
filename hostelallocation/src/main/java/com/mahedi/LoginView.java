package com.mahedi;

import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class LoginView {

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCKOUT_MS = 30_000;
    private static int failedAttempts = 0;
    private static long lockedUntil = 0;

    public static Region getView(Consumer<User> onLoginSuccess) {
        TextField userInput = new TextField();
        PasswordField passInput = new PasswordField();

        Button btnLogin = Ui.button("Secure Login", "accent-button");
        btnLogin.setMaxWidth(Double.MAX_VALUE);
        btnLogin.setDefaultButton(true); // Enter key logs in

        Label messageLabel = Ui.statusLabel();

        // Only shown while the seeded account still has its factory password
        Admin def = Database.findAdmin(Database.DEFAULT_ADMIN_USER);
        boolean firstRun = def != null && def.authenticate(Database.DEFAULT_ADMIN_USER, Database.DEFAULT_ADMIN_PASS);
        Label note = Ui.subtitle(firstRun
            ? "First run? Sign in with admin / 1234, then change the password in Settings."
            : "Need an account? An existing admin can create one in Settings, under Admin Accounts.");
        note.getStyleClass().add("small");

        // Makes it obvious which data is open when there is more than one hostel.db
        Label dbLabel = Ui.subtitle("Database: " + Database.getFilePath());
        dbLabel.getStyleClass().add("small");

        BrandMark mark = new BrandMark(62);
        VBox form = new VBox(16, mark, Ui.header("Welcome back", "Sign in to the central office portal."),
            Ui.field("Username", userInput), Ui.field("Password", passInput), btnLogin, messageLabel, note, dbLabel);
        form.getStyleClass().add("login-form");
        form.setMinWidth(430);
        form.setPrefWidth(430);
        Motion.stagger(form.getChildren().subList(1, form.getChildren().size()), 250, 70);
        mark.bloom();

        btnLogin.setOnAction(e -> {
            String u = userInput.getText().trim();
            String p = passInput.getText();

            long now = System.currentTimeMillis();
            if (now < lockedUntil) {
                refuse(form, messageLabel, "Too many failed attempts. Try again in " + ((lockedUntil - now) / 1000 + 1) + " s.");
                return;
            }
            if (u.isEmpty() || p.isEmpty()) {
                refuse(form, messageLabel, "Enter your username and password.");
                return;
            }

            User user = Database.login(u, p);
            if (user != null) {
                failedAttempts = 0;
                messageLabel.setText("");
                onLoginSuccess.accept(user);
            } else {
                failedAttempts++;
                passInput.clear();
                if (failedAttempts >= MAX_ATTEMPTS) {
                    failedAttempts = 0;
                    lockedUntil = now + LOCKOUT_MS;
                    refuse(form, messageLabel, "Too many failed attempts. Login locked for 30 seconds.");
                } else {
                    refuse(form, messageLabel, "Wrong username or password. " + (MAX_ATTEMPTS - failedAttempts) + " attempts left.");
                }
            }
        });

        HBox layout = new HBox(buildPhotoSide(), form);
        return layout;
    }

    // Campus photos with the headline over them
    private static PhotoPanel buildPhotoSide() {
        Label caption = new Label("Hostel allocation for Daffodil International University");
        caption.getStyleClass().add("login-caption");
        VBox text = new VBox(8, Motion.words("Every student, a place to call home.", "login-headline", 500), caption);
        text.setAlignment(Pos.BOTTOM_LEFT);
        text.setPadding(new Insets(0, 40, 40, 40));
        Motion.fadeUp(caption, 1100);

        PhotoPanel side = new PhotoPanel(text, "yksg2.jpg", "yksg1.jpg", "rasg1.jpg", "yksg3.jpg");
        side.setMinWidth(0);
        HBox.setHgrow(side, Priority.ALWAYS);
        return side;
    }

    private static void refuse(Region form, Label messageLabel, String message) {
        Ui.error(messageLabel, message);
        Motion.shake(form);
    }
}
