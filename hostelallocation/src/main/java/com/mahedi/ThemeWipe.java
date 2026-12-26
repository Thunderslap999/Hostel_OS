package com.mahedi;

import java.util.Random;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Transform;
import javafx.util.Duration;

/**
 * Changes the theme like ink spreading out from the control that was clicked.
 * It lays a picture of the old theme over the window, changes the real window
 * underneath, and then opens a growing hole in the picture.
 */
public final class ThemeWipe {
    private ThemeWipe() {}

    private static Pane cover; // the picture of the old theme, while a wipe is running

    public static void play(Node from, Runnable change) {
        if (!Motion.isEnabled() || from.getScene() == null) {
            change.run();
            return;
        }
        Pane window = (Pane) from.getScene().getRoot();
        window.getChildren().remove(cover); // a second click ends the wipe that is still running

        Bounds origin = from.localToScene(from.getBoundsInLocal());
        double x = origin.getCenterX(), y = origin.getCenterY();
        // Far enough to reach the corner that is furthest from the click
        double reach = Math.hypot(Math.max(x, window.getWidth() - x), Math.max(y, window.getHeight() - y));

        ImageView oldTheme = photograph(window);
        change.run();

        // Only the part of the picture under these shapes is visible: a very thick ring, whose
        // hole grows, and small circles along the edge of the hole that make it look like ink
        Circle ring = new Circle(reach / 2, null);
        ring.setStroke(Color.BLACK);
        ring.setStrokeWidth(reach);
        Group edge = raggedEdge(reach);
        Scale size = new Scale(0, 0, 0, 0);
        edge.getTransforms().add(size);
        Group visible = new Group(ring, edge);
        visible.setTranslateX(x);
        visible.setTranslateY(y);
        oldTheme.setClip(visible);

        Pane picture = new Pane(oldTheme);
        picture.setManaged(false);
        picture.setMouseTransparent(true);
        cover = picture;
        window.getChildren().add(picture);

        double end = 1.12; // a little further than the corner, so the ragged edge leaves the window too
        Timeline spread = new Timeline(new KeyFrame(Duration.millis(650),
            new KeyValue(ring.radiusProperty(), reach / 2 + reach * end, Interpolator.EASE_BOTH),
            new KeyValue(size.xProperty(), end, Interpolator.EASE_BOTH),
            new KeyValue(size.yProperty(), end, Interpolator.EASE_BOTH)));
        reuseDrawing(window, true);
        spread.setOnFinished(e -> {
            window.getChildren().remove(picture);
            reuseDrawing(window, false);
        });
        spread.play();
    }

    // Draws the menu, cards and tables once and reuses that during the wipe, instead of drawing all their text in every frame
    private static void reuseDrawing(Pane window, boolean on) {
        window.lookupAll(".sidebar").forEach(node -> node.setCache(on));
        window.lookupAll(".card").forEach(node -> node.setCache(on));
        window.lookupAll(".table-view").forEach(node -> node.setCache(on));
    }

    // Circles of different sizes around the edge of a hole with this radius
    private static Group raggedEdge(double radius) {
        Group edge = new Group();
        Random random = new Random();
        for (int i = 0; i < 40; i++) {
            double angle = Math.toRadians(i * 9 + random.nextInt(6));
            double size = radius * (0.03 + random.nextDouble() * 0.07);
            edge.getChildren().add(new Circle(Math.cos(angle) * radius, Math.sin(angle) * radius, size));
        }
        return edge;
    }

    // Uses the screen's real pixel density, so the picture is as sharp as the window
    private static ImageView photograph(Pane window) {
        double density = window.getScene().getWindow().getOutputScaleX();
        SnapshotParameters settings = new SnapshotParameters();
        settings.setTransform(Transform.scale(density, density));
        WritableImage picture = window.snapshot(settings, null);
        if (window.lookup(".photo-panel") instanceof PhotoPanel photos) cutOut(photos, picture, density);
        ImageView view = new ImageView(picture);
        view.setFitWidth(window.getWidth());
        view.setFitHeight(window.getHeight());
        return view;
    }

    // Makes the picture see-through where the campus photos are, so the real photos keep moving during the wipe
    private static void cutOut(PhotoPanel photos, WritableImage picture, double density) {
        Point2D corner = photos.localToScene(0, 0);
        double top = 0;
        for (Node n = photos; n != null; n = n.getParent()) // the panel may be scrolled partly out of view
            if (n instanceof ScrollPane) top = Math.max(top, n.localToScene(0, 0).getY());

        double left = corner.getX() * density, width = photos.getWidth() * density;
        double first = corner.getY() * density, height = photos.getHeight() * density;
        double radius = photos.getCornerRadius() * density;
        int[] clear = new int[(int) width + 1];
        for (int row = (int) Math.ceil(Math.max(first, top * density)); row < Math.min(first + height, picture.getHeight()); row++) {
            // Near the top and bottom the row is shorter, which leaves the rounded corners alone
            double fromCorner = Math.max(0, radius - Math.min(row - first, first + height - row));
            double inset = radius - Math.sqrt(radius * radius - fromCorner * fromCorner);
            int start = (int) Math.ceil(left + inset);
            int length = (int) Math.min(left + width - inset, picture.getWidth()) - start;
            if (length > 0) picture.getPixelWriter().setPixels(start, row, length, 1, PixelFormat.getIntArgbInstance(), clear, 0, length);
        }
    }
}
