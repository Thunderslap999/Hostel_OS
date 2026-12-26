package com.mahedi;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

/** A ring that sweeps round to the share of beds in use, with the percentage in the middle. */
public class OccupancyRing extends StackPane {

    public OccupancyRing(int percent, double radius) {
        Circle track = new Circle(radius);
        track.getStyleClass().add("ring-track");

        Arc value = new Arc(0, 0, radius, radius, 90, 0); // starts at 12 o'clock
        value.setType(ArcType.OPEN);
        value.getStyleClass().add("ring-value");

        Odometer number = new Odometer(percent, "%", "ring-number");
        number.setAlignment(Pos.CENTER);
        Label caption = new Label("of beds in use");
        caption.getStyleClass().add("muted");
        VBox middle = new VBox(number, caption);
        middle.setAlignment(Pos.CENTER);

        getChildren().addAll(new Group(track, value), middle);

        double sweep = -3.6 * Math.min(percent, 100); // negative = clockwise
        if (Motion.isEnabled())
            new Timeline(new KeyFrame(Duration.millis(1300), new KeyValue(value.lengthProperty(), sweep, Motion.EASE_OUT))).play();
        else value.setLength(sweep);
    }
}
