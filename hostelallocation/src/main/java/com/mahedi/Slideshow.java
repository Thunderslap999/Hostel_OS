package com.mahedi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

/** Campus photos that fill the pane, slowly zoom, and cross-fade. Used by the login page and the dashboard. */
public class Slideshow extends Pane {
    private static final double SECONDS_PER_PHOTO = 7;
    private static final double MAX_ZOOM = 1.18;

    // Reading a photo from disk is slow, so each one is read once and then shared
    private static final Map<String, Image> LOADED = new HashMap<>();

    private final List<ImageView> photos = new ArrayList<>();
    private int current = 0;
    private Timeline zoom;

    public Slideshow(String... names) {
        for (String name : names) {
            ImageView view = new ImageView(LOADED.computeIfAbsent(name, Slideshow::load));
            view.setPreserveRatio(true);
            view.setOpacity(photos.isEmpty() ? 1 : 0);
            photos.add(view);
        }
        getChildren().addAll(photos);
        if (photos.isEmpty() || !Motion.isEnabled()) return;

        zoom(photos.get(0));
        Timeline timer = new Timeline(new KeyFrame(Duration.seconds(SECONDS_PER_PHOTO), e -> showNext()));
        timer.setCycleCount(Animation.INDEFINITE);
        timer.play();
        sceneProperty().addListener((obs, before, now) -> {
            if (now == null) { timer.stop(); zoom.stop(); }
        });
    }

    private static Image load(String name) { return new Image(Slideshow.class.getResource("/images/" + name).toExternalForm()); }

    private void showNext() {
        ImageView before = photos.get(current);
        current = (current + 1) % photos.size();
        ImageView next = photos.get(current);
        zoom(next);
        new Timeline(new KeyFrame(Duration.seconds(1.6),
            new KeyValue(before.opacityProperty(), 0, Interpolator.EASE_BOTH),
            new KeyValue(next.opacityProperty(), 1, Interpolator.EASE_BOTH))).play();
    }

    private void zoom(ImageView photo) {
        photo.setScaleX(MAX_ZOOM);
        photo.setScaleY(MAX_ZOOM);
        zoom = new Timeline(new KeyFrame(Duration.seconds(SECONDS_PER_PHOTO + 1.6),
            new KeyValue(photo.scaleXProperty(), 1, Interpolator.EASE_OUT),
            new KeyValue(photo.scaleYProperty(), 1, Interpolator.EASE_OUT)));
        zoom.play();
    }

    // Like "cover" on a web page: fill the pane completely and crop what does not fit
    @Override
    protected void layoutChildren() {
        double w = getWidth(), h = getHeight();
        for (ImageView photo : photos) {
            double ratio = photo.getImage().getWidth() / photo.getImage().getHeight();
            double width = Math.max(w, h * ratio), height = width / ratio;
            photo.setFitWidth(width);
            photo.relocate((w - width) / 2, (h - height) / 2);
        }
    }
}
