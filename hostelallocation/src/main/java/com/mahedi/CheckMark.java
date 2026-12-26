package com.mahedi;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Polyline;
import javafx.util.Duration;

/** A tick that draws itself: first the circle closes, then the tick is written inside it. */
public class CheckMark extends StackPane {

    public CheckMark(double size) {
        double r = size / 2;
        Arc circle = new Arc(r, r, r, r, 90, -360);
        circle.setType(ArcType.OPEN);
        circle.getStyleClass().add("check-mark");

        Polyline tick = new Polyline(size * 0.29, size * 0.52, size * 0.44, size * 0.67, size * 0.72, size * 0.36);
        tick.getStyleClass().add("check-mark");

        getChildren().add(new Group(circle, tick));
        setMinSize(size + 4, size + 4);
        setMaxSize(size + 4, size + 4);
        if (!Motion.isEnabled()) return;

        // The tick is one dash as long as itself; moving the dash along the line "draws" it
        double length = size;
        tick.getStrokeDashArray().setAll(length, length);
        tick.setStrokeDashOffset(length);
        tick.setVisible(false);
        circle.setLength(0);
        new Timeline(
            new KeyFrame(Duration.millis(380), new KeyValue(circle.lengthProperty(), -360, Motion.EASE_OUT)),
            new KeyFrame(Duration.millis(320), new KeyValue(tick.visibleProperty(), true), new KeyValue(tick.strokeDashOffsetProperty(), length)),
            new KeyFrame(Duration.millis(620), new KeyValue(tick.strokeDashOffsetProperty(), 0, Motion.EASE_OUT))).play();
    }
}
