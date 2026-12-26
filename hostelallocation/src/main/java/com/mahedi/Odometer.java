package com.mahedi;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.util.Duration;

/**
 * A number whose digits roll into place one by one, like the distance counter in a car.
 * The finished number is there from the start, only hidden, so nothing around it moves when the digits stop.
 */
public class Odometer extends StackPane {
    private static final Interpolator ROLL = Interpolator.SPLINE(0.3, 0.9, 0.4, 1);

    private final Label number;
    private final Pane wheels = new Pane();

    public Odometer(int value, String suffix, String styleClass) {
        String text = String.format("%,d", value) + suffix;
        setAccessibleText(text);
        setAlignment(Pos.CENTER_LEFT);
        number = label(text, styleClass);
        getChildren().add(number);
        if (!Motion.isEnabled()) return;

        number.setVisible(false);
        wheels.setManaged(false); // layoutChildren puts them exactly over the number
        getChildren().add(wheels);
        Timeline roll = new Timeline();
        int count = 0;
        for (char c : text.toCharArray()) {
            if (!Character.isDigit(c)) {
                wheels.getChildren().add(label(String.valueOf(c), styleClass));
                continue;
            }
            Wheel wheel = new Wheel(styleClass);
            wheels.getChildren().add(wheel);
            // One full turn first, so a 0 rolls too; digits on the right stop last
            roll.getKeyFrames().add(new KeyFrame(Duration.millis(800 + 130 * count++),
                new KeyValue(wheel.position, 10 + (c - '0'), ROLL)));
        }
        roll.setOnFinished(e -> {
            getChildren().remove(wheels);
            number.setVisible(true);
        });
        roll.setDelay(Duration.millis(120));
        roll.play();
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        // Each wheel stands exactly where its digit is in the finished number, so nothing jumps at the end
        String text = number.getText();
        for (int i = 0; i < wheels.getChildren().size(); i++) {
            Node wheel = wheels.getChildren().get(i);
            double x = width(text.substring(0, i + 1)) - width(text.substring(i, i + 1));
            wheel.resizeRelocate(number.getLayoutX() + x, number.getLayoutY(), wheel.prefWidth(-1), wheel.prefHeight(-1));
        }
    }

    private double width(String part) {
        Text measure = new Text(part);
        measure.setFont(number.getFont());
        return measure.getLayoutBounds().getWidth();
    }

    private static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        l.setMinWidth(USE_PREF_SIZE);
        return l;
    }

    /** One digit: a column of numbers sliding behind an opening that is one number high. */
    private static class Wheel extends Region {
        private static final int LINES = 20;
        private final Text column = new Text("0\n1\n2\n3\n4\n5\n6\n7\n8\n9\n0\n1\n2\n3\n4\n5\n6\n7\n8\n9");
        private final DoubleProperty position = new SimpleDoubleProperty(); // the number that is showing

        Wheel(String styleClass) {
            column.getStyleClass().add(styleClass);
            column.setTextOrigin(VPos.TOP);
            getChildren().add(column);
            column.translateYProperty().bind(position.multiply(heightProperty()).negate());
            Rectangle opening = new Rectangle();
            opening.widthProperty().bind(widthProperty());
            opening.heightProperty().bind(heightProperty());
            setClip(opening);
        }

        @Override protected double computePrefWidth(double height) { return column.getLayoutBounds().getWidth(); }
        @Override protected double computePrefHeight(double width) { return column.getLayoutBounds().getHeight() / LINES; }
        @Override protected double computeMinWidth(double height) { return computePrefWidth(height); }
        @Override protected double computeMinHeight(double width) { return computePrefHeight(width); }
        @Override protected double computeMaxHeight(double width) { return computePrefHeight(width); }
    }
}
