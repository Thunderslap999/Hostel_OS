package com.mahedi;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

/** The app's logo: a six-petal daffodil drawn from plain shapes, which can bloom open. */
public class BrandMark extends StackPane {
    private static final int PETALS = 6;
    private static final Color GOLD = Color.web("#d9ad45");
    private final Scale[] petalScales = new Scale[PETALS];

    public BrandMark(double size) {
        double r = size / 2;
        // Invisible circle that keeps the logo's size fixed while the petals grow
        Group flower = new Group(new Circle(r, Color.TRANSPARENT));
        for (int i = 0; i < PETALS; i++) {
            Ellipse petal = new Ellipse(0, -r * 0.58, r * 0.25, r * 0.42);
            petal.setFill(GOLD); // the style sheet replaces this with the theme's accent colour
            petal.getStyleClass().add("petal");
            petalScales[i] = new Scale(1, 1, 0, 0);
            petal.getTransforms().addAll(new Rotate(i * 360.0 / PETALS, 0, 0), petalScales[i]);
            flower.getChildren().add(petal);
        }
        Circle heart = new Circle(r * 0.24);
        heart.setFill(GOLD.deriveColor(0, 1, 0.62, 1));
        heart.getStyleClass().add("petal-heart");
        flower.getChildren().add(heart);
        getChildren().add(flower);
        setMinSize(size, size);
        setMaxSize(size, size);
    }

    /** The logo on a dark tile, for the taskbar and window switcher. */
    public static Image icon(int size) {
        Rectangle tile = new Rectangle(size, size, Color.web("#0d1613"));
        tile.setArcWidth(size * 0.4);
        tile.setArcHeight(size * 0.4);
        StackPane picture = new StackPane(tile, new BrandMark(size * 0.92));
        new Scene(picture, size, size, Color.TRANSPARENT);
        SnapshotParameters settings = new SnapshotParameters();
        settings.setFill(Color.TRANSPARENT);
        return picture.snapshot(settings, null);
    }

    /** Petals open one after another. */
    public void bloom() {
        if (!Motion.isEnabled()) return;
        for (int i = 0; i < PETALS; i++) {
            Scale s = petalScales[i];
            s.setX(0);
            s.setY(0);
            Timeline open = new Timeline(new KeyFrame(Duration.millis(900),
                new KeyValue(s.xProperty(), 1, Motion.EASE_OUT),
                new KeyValue(s.yProperty(), 1, Motion.EASE_OUT)));
            open.setDelay(Duration.millis(150 + i * 90));
            open.play();
        }
    }
}
