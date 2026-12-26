package com.mahedi;

import java.util.ArrayList;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Success messages in the bottom right corner. Several messages wait as a pile with the
 * newest in front; pointing at the pile spreads it out and stops the countdown.
 */
public class ToastStack extends StackPane {
    private static final int MAX = 4;
    private static final double GAP = 8;
    private final List<Toast> toasts = new ArrayList<>(); // oldest first
    private final PauseTransition closeDelay = new PauseTransition(Duration.millis(250));
    private boolean open;

    public ToastStack() {
        setPadding(new Insets(24));
        setPickOnBounds(false); // clicks beside a message still reach the page
        // The short delay lets the mouse cross the gap between two messages
        closeDelay.setOnFinished(e -> setOpen(false));
        setOnMouseEntered(e -> { closeDelay.stop(); setOpen(true); });
        setOnMouseExited(e -> closeDelay.playFromStart());
    }

    public void show(String message) {
        Toast toast = new Toast(message);
        toasts.add(toast);
        getChildren().add(toast);
        if (toasts.size() > MAX) remove(toasts.get(0));
        applyCss();
        layout(); // gives the new message its size before the pile is arranged
        if (Motion.isEnabled()) toast.setTranslateY(toast.getHeight() + 24);
        arrange();
        if (!open) toast.countdown.play();
    }

    private void setOpen(boolean open) {
        this.open = open;
        for (Toast t : toasts) if (open) t.countdown.pause(); else t.countdown.play();
        arrange();
    }

    private void remove(Toast toast) {
        toast.countdown.stop();
        toasts.remove(toast);
        toast.setMouseTransparent(true);
        Motion.move(toast.opacityProperty(), 0, 200, () -> getChildren().remove(toast));
        arrange();
    }

    // Moves every message to its place, in the pile or in the opened list
    private void arrange() {
        double y = 0;
        for (int behind = 0; behind < toasts.size(); behind++) {
            Toast t = toasts.get(toasts.size() - 1 - behind); // start with the newest
            double scale = open ? 1 : 1 - 0.05 * behind;
            Motion.move(t.translateYProperty(), open ? -y : -10 * behind, 280);
            Motion.move(t.scaleXProperty(), scale, 280);
            Motion.move(t.scaleYProperty(), scale, 280);
            // Text of a covered message would show above the front one
            for (Node part : t.getChildren()) Motion.move(part.opacityProperty(), open || behind == 0 ? 1 : 0, 200);
            y += t.getHeight() + GAP;
        }
    }

    private class Toast extends HBox {
        final PauseTransition countdown = new PauseTransition(Duration.seconds(6));

        Toast(String message) {
            super(12);
            Label text = new Label(message);
            text.setWrapText(true);
            text.setMaxWidth(300);
            text.setMinHeight(Region.USE_PREF_SIZE);
            getChildren().addAll(new CheckMark(20), text);
            getStyleClass().add("toast");
            setAlignment(Pos.CENTER_LEFT);
            setMinWidth(360);
            setMaxSize(360, Region.USE_PREF_SIZE);
            StackPane.setAlignment(this, Pos.BOTTOM_RIGHT);
            countdown.setOnFinished(e -> remove(this));
            setOnMouseClicked(e -> remove(this));
        }
    }
}
