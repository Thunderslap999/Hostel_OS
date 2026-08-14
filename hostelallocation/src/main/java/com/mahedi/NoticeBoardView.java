package com.mahedi;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.List;

public class NoticeBoardView {
    public static VBox getView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: transparent;");

        Label title = new Label("Notice Board & Broadcast Feed");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");

        HBox splitLayout = new HBox(30);

        // --- LEFT SIDE: FORM ---
        VBox formArea = new VBox(15);
        formArea.setPrefWidth(350);
        formArea.setPadding(new Insets(20));
        formArea.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");

        TextField titleInput = new TextField(); titleInput.setPromptText("Notice Title");
        ComboBox<String> tagCombo = new ComboBox<>(); tagCombo.getItems().addAll("Urgent", "Event", "Maintenance", "General");
        tagCombo.setPromptText("Select Tag");
        TextArea msgInput = new TextArea(); msgInput.setPromptText("Type your announcement here..."); msgInput.setPrefHeight(150);

        Button btnPost = new Button("Broadcast Notice");
        btnPost.getStyleClass().add("accent-button");

        Label status = new Label();
        status.setStyle("-fx-font-weight: bold;");
        formArea.getChildren().addAll(new Label("Create Announcement"), titleInput, tagCombo, msgInput, btnPost, status);

        // --- RIGHT SIDE: FEED ---
        VBox feedArea = new VBox(15);
        ScrollPane scroller = new ScrollPane(feedArea);
        scroller.setFitToWidth(true);
        scroller.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        HBox.setHgrow(scroller, Priority.ALWAYS);

        Runnable refreshFeed = () -> {
            feedArea.getChildren().clear();
            List<String[]> notices = Database.getNotices();
            if(notices.isEmpty()) feedArea.getChildren().add(new Label("No announcements posted yet."));
            for(String[] n : notices) {
                VBox card = new VBox(8);
                card.setPadding(new Insets(15));
                card.setStyle("-fx-background-color: -fx-secondary-bg; -fx-border-color: -fx-border-color-custom; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                
                Label badge = new Label(n[1]);
                badge.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-padding: 3 8; -fx-background-radius: 4px; -fx-font-size: 11px;");
                if(n[1].equals("Urgent")) badge.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-padding: 3 8; -fx-background-radius: 4px; -fx-font-size: 11px;");
                
                Label nTitle = new Label(n[0]);
                nTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -fx-font-color;");
                
                Label nDate = new Label("Posted: " + n[3]);
                nDate.setStyle("-fx-font-size: 11px; -fx-text-fill: -fx-muted-color;");

                Label nMsg = new Label(n[2]);
                nMsg.setWrapText(true);
                nMsg.setStyle("-fx-text-fill: -fx-font-color;");
                
                card.getChildren().addAll(new HBox(10, badge, nDate), nTitle, nMsg);
                feedArea.getChildren().add(card);
            }
        };

        btnPost.setOnAction(e -> {
            if(titleInput.getText().isEmpty() || tagCombo.getValue() == null || msgInput.getText().isEmpty()){
                status.setText("Error: Fill all fields."); status.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold;"); return;
            }
            Database.insertNotice(titleInput.getText(), tagCombo.getValue(), msgInput.getText());
            titleInput.clear(); tagCombo.setValue(null); msgInput.clear();
            status.setText("Notice broadcasted!"); status.setStyle("-fx-text-fill: #22c55e; -fx-font-weight: bold;");
            refreshFeed.run();
        });

        refreshFeed.run(); 
        splitLayout.getChildren().addAll(formArea, scroller);
        layout.getChildren().addAll(title, splitLayout);
        return layout;
    }
}