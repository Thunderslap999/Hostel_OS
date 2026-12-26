package com.mahedi;

import java.util.List;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;

public class NoticeBoardView {
    private static final int MAX_TITLE = 80;
    private static final int MAX_MESSAGE = 1000;
    private static final Map<String, String> TAG_COLORS = Map.of(
        "Urgent", Ui.ERROR, "Event", Ui.SUCCESS, "Maintenance", Ui.WARNING, "General", Ui.INFO);

    public static VBox getView() {
        VBox layout = Ui.page();

        VBox title = Ui.header("Notice Board", "Write an announcement on the left. The newest notices appear first.");

        HBox splitLayout = new HBox(24);
        VBox.setVgrow(splitLayout, Priority.ALWAYS);

        // --- LEFT SIDE: FORM ---
        VBox formArea = Ui.card(16);
        formArea.setPrefWidth(350);
        formArea.setMinWidth(320);

        TextField titleInput = new TextField(); titleInput.setPromptText("Water supply on Friday");
        ComboBox<String> tagCombo = new ComboBox<>(); tagCombo.getItems().addAll("Urgent", "Event", "Maintenance", "General");
        tagCombo.setPromptText("Select a tag");
        TextArea msgInput = new TextArea(); msgInput.setPromptText("Type your announcement here..."); msgInput.setPrefHeight(150); msgInput.setWrapText(true);
        Label charCount = Ui.subtitle("0 / " + MAX_MESSAGE);
        msgInput.textProperty().addListener((o, a, b) -> {
            if (b.length() > MAX_MESSAGE) msgInput.setText(b.substring(0, MAX_MESSAGE));
            charCount.setText(msgInput.getText().length() + " / " + MAX_MESSAGE);
        });

        Button btnPost = Ui.button("Broadcast Notice", "accent-button");

        Label status = Ui.statusLabel();
        formArea.getChildren().addAll(Ui.sectionTitle("Create Announcement"), Ui.field("Title", titleInput), Ui.field("Tag", tagCombo), Ui.field("Message", msgInput), charCount, btnPost, status);

        // --- RIGHT SIDE: FEED ---
        VBox feedArea = new VBox(16);
        ScrollPane scroller = new ScrollPane(feedArea);
        scroller.setFitToWidth(true);
        HBox.setHgrow(scroller, Priority.ALWAYS);

        Runnable[] refreshFeed = new Runnable[1];
        refreshFeed[0] = () -> {
            feedArea.getChildren().clear();
            List<Notice> notices = Database.getNotices();
            if (notices.isEmpty()) feedArea.getChildren().add(Ui.subtitle("No announcements posted yet."));
            for (Notice n : notices) {
                VBox card = Ui.card(8);

                Label badge = new Label(n.getTag());
                badge.getStyleClass().add("tag");
                badge.setStyle("-fx-text-fill: " + TAG_COLORS.getOrDefault(n.getTag(), Ui.INFO) + ";");

                Label nDate = new Label("Posted: " + n.getPostDate());
                nDate.getStyleClass().addAll("muted", "small");

                Region grow = new Region();
                HBox.setHgrow(grow, Priority.ALWAYS);
                Button btnMore = new Button(null, Icons.of("More"));
                btnMore.getStyleClass().addAll("window-button", "more-button");
                btnMore.setAccessibleText("Copy or delete this notice");
                btnMore.setTooltip(new Tooltip("Copy or delete (or drag the card left)"));
                HBox header = new HBox(8, badge, nDate, grow, btnMore);
                header.setAlignment(Pos.CENTER_LEFT);

                Label nTitle = new Label(n.getTitle());
                nTitle.setWrapText(true);
                nTitle.getStyleClass().add("section-title");

                Label nMsg = new Label(n.getMessage());
                nMsg.setWrapText(true);

                card.getChildren().addAll(header, nTitle, nMsg);

                Button btnCopy = Ui.button("Copy", "ghost-button");
                Button btnDelete = Ui.button("Delete", "danger-button");
                SwipeCard swipe = new SwipeCard(card, btnCopy, btnDelete);
                btnMore.setOnAction(e -> swipe.toggle());
                btnCopy.setOnAction(e -> {
                    ClipboardContent text = new ClipboardContent();
                    text.putString(n.getTitle() + "\n" + n.getMessage());
                    Clipboard.getSystemClipboard().setContent(text);
                    swipe.toggle();
                    App.toast("Notice copied. Paste it into a chat or an email.");
                });
                btnDelete.setOnAction(e -> {
                    if (!Ui.confirm(card, "Delete notice?", "\"" + n.getTitle() + "\" will be removed from the board.")) return;
                    Database.deleteNotice(n.getId());
                    Motion.collapse(swipe, feedArea.getSpacing(), () -> {
                        feedArea.getChildren().remove(swipe);
                        if (feedArea.getChildren().isEmpty()) refreshFeed[0].run(); // shows the "none yet" text
                    });
                });
                feedArea.getChildren().add(swipe);
            }
            Motion.stagger(feedArea.getChildren().subList(0, Math.min(6, feedArea.getChildren().size())), 150, 70);
        };

        btnPost.setOnAction(e -> {
            String t = titleInput.getText().trim(), m = msgInput.getText().trim();
            if (t.isEmpty() || tagCombo.getValue() == null || m.isEmpty()) {
                Ui.error(status, "Error: Fill all fields.");
                return;
            }
            if (t.length() > MAX_TITLE) {
                Ui.error(status, "Error: Keep the title under " + MAX_TITLE + " characters.");
                return;
            }
            if (!Database.insertNotice(t, tagCombo.getValue(), m)) {
                Ui.error(status, "Error: The notice could not be saved.");
                return;
            }
            titleInput.clear(); tagCombo.setValue(null); msgInput.clear();
            Ui.success(status, "Notice posted.");
            refreshFeed[0].run();
        });

        refreshFeed[0].run();
        splitLayout.getChildren().addAll(formArea, scroller);
        layout.getChildren().addAll(title, splitLayout);
        return layout;
    }
}
