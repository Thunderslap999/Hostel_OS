package com.mahedi;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

/** A card that slides left, by dragging or with toggle(), while its action buttons stretch in behind it. */
public class SwipeCard extends StackPane {
    private static final double GAP = 8;
    private final Region front;
    private final double openAt;
    private double grabX;

    public SwipeCard(Region front, Button... actions) {
        this.front = front;
        openAt = -(actions.length * 96 + GAP);

        HBox behind = new HBox(GAP, actions);
        for (Button b : actions) {
            b.setMinWidth(0);
            b.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            b.setTextOverrun(OverrunStyle.CLIP);
            b.setPrefWidth(96);
            HBox.setHgrow(b, Priority.ALWAYS);
        }
        // The buttons are always exactly as wide as the space the card has uncovered
        var uncovered = Bindings.max(0, front.translateXProperty().negate().subtract(GAP));
        behind.minWidthProperty().bind(uncovered);
        behind.maxWidthProperty().bind(uncovered);
        behind.visibleProperty().bind(uncovered.greaterThan(1)); // hidden buttons cannot be reached with Tab
        StackPane.setAlignment(behind, Pos.CENTER_RIGHT);
        getChildren().addAll(behind, front);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

        front.setOnMousePressed(e -> grabX = e.getSceneX() - front.getTranslateX());
        front.setOnMouseDragged(e -> {
            double x = Math.min(0, e.getSceneX() - grabX);
            if (x < openAt) x = openAt + (x - openAt) * 0.3; // past the end it follows more slowly
            front.setTranslateX(x);
        });
        front.setOnMouseReleased(e -> setOpen(front.getTranslateX() < openAt / 2));
    }

    public void toggle() { setOpen(front.getTranslateX() > openAt / 2); }

    private void setOpen(boolean open) { Motion.move(front.translateXProperty(), open ? openAt : 0, 280); }
}
