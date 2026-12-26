package com.mahedi;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

/** Campus photos with a dark shade over them and white text on top. It looks the same in every theme. */
public class PhotoPanel extends StackPane {
    private double cornerRadius = 0;

    public PhotoPanel(Node text, String... photos) {
        Region shade = new Region(); // darkens the photo so white text stays readable
        shade.getStyleClass().add("photo-shade");
        getStyleClass().add("photo-panel");
        getChildren().addAll(new Slideshow(photos), shade, text);
        setAlignment(text, Pos.BOTTOM_LEFT);

        Rectangle edges = new Rectangle(); // the photos zoom, so cut off what leaves the panel
        edges.widthProperty().bind(widthProperty());
        edges.heightProperty().bind(heightProperty());
        setClip(edges);
    }

    /** Rounds the corners by drawing over them in the page colour, which is far quicker than a rounded clip. */
    public PhotoPanel rounded() {
        Region frame = new Region();
        frame.getStyleClass().add("photo-corners");
        frame.setMouseTransparent(true);
        getChildren().add(frame);
        cornerRadius = 16;
        return this;
    }

    public double getCornerRadius() { return cornerRadius; }
}
