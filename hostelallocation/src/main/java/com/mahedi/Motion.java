package com.mahedi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.prefs.Preferences;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

/**
 * Every animation in the app, in one place, so all screens move the same way.
 * When the admin turns animations off, each method jumps straight to the end state.
 */
public final class Motion {
    private Motion() {}

    // Starts fast and settles gently
    public static final Interpolator EASE_OUT = Interpolator.SPLINE(0.16, 1, 0.3, 1);

    private static final String NOISE = "ABCDEFGHKLMNPRSTUVXYZabcdeghknopqrsuvxyz0123456789#*+?";
    private static final Random RANDOM = new Random();
    private static final Map<DoubleProperty, Timeline> RUNNING = new HashMap<>();

    private static final Preferences PREFS = Preferences.userNodeForPackage(Motion.class);
    private static boolean enabled = PREFS.getBoolean("animations", true);

    public static boolean isEnabled() { return enabled; }

    public static void setEnabled(boolean on) {
        enabled = on;
        PREFS.putBoolean("animations", on);
    }

    /** The node rises a few pixels into place while it fades in. */
    public static void fadeUp(Node node, double delayMs) {
        if (!enabled) return;
        node.setOpacity(0);
        node.setTranslateY(14);
        Timeline rise = new Timeline(new KeyFrame(Duration.millis(320),
            new KeyValue(node.opacityProperty(), 1, EASE_OUT),
            new KeyValue(node.translateYProperty(), 0, EASE_OUT)));
        node.setCache(true); // draw it once and move that drawing, instead of drawing its text in every frame
        rise.setOnFinished(e -> node.setCache(false));
        rise.setDelay(Duration.millis(delayMs));
        rise.play();
    }

    /** Fades up a list of nodes one after another. */
    public static void stagger(List<? extends Node> nodes, double startMs, double stepMs) {
        for (int i = 0; i < nodes.size(); i++) fadeUp(nodes.get(i), startMs + i * stepMs);
    }

    /** Text animation: the sentence appears word by word. */
    public static FlowPane words(String text, String styleClass, double startMs) {
        FlowPane line = new FlowPane();
        line.getStyleClass().add("word-line");
        for (String word : text.split(" ")) {
            Label l = new Label(word);
            l.getStyleClass().add(styleClass);
            line.getChildren().add(l);
        }
        stagger(line.getChildren(), startMs, 70);
        return line;
    }

    /** Text animation: random letters that settle, from left to right, into the real heading. */
    public static TextFlow decode(String text, String styleClass) {
        Text settled = new Text(text);
        settled.getStyleClass().add(styleClass);
        TextFlow line = new TextFlow(settled);
        line.setAccessibleText(text);
        if (!enabled) return line;

        Text noise = new Text();
        noise.getStyleClass().addAll(styleClass, "decode-noise");
        line.getChildren().add(noise);
        int steps = 16;
        Timeline t = new Timeline();
        for (int i = 0; i <= steps; i++) {
            int done = text.length() * i / steps;
            t.getKeyFrames().add(new KeyFrame(Duration.millis(35 * i), e -> {
                settled.setText(text.substring(0, done));
                noise.setText(scramble(text.substring(done)));
            }));
        }
        settled.setText("");
        noise.setText(scramble(text));
        t.setDelay(Duration.millis(120)); // the page fades in first
        t.play();
        return line;
    }

    // Swaps every letter for a random one and keeps the spaces, so words stay in place
    private static String scramble(String text) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) out.append(c == ' ' ? ' ' : NOISE.charAt(RANDOM.nextInt(NOISE.length())));
        return out.toString();
    }

    /** Moves one property (position, size, opacity ...) smoothly to a new value. */
    public static void move(DoubleProperty property, double to, double ms) { move(property, to, ms, () -> {}); }

    /** Same, and runs a task at the end. A new move replaces one that is still running on that property. */
    public static void move(DoubleProperty property, double to, double ms, Runnable whenDone) {
        Timeline earlier = RUNNING.remove(property);
        if (earlier != null) earlier.stop();
        if (!enabled || ms <= 0) {
            property.set(to);
            whenDone.run();
            return;
        }
        Timeline t = new Timeline(new KeyFrame(Duration.millis(ms), new KeyValue(property, to, EASE_OUT)));
        t.setOnFinished(e -> {
            RUNNING.remove(property);
            whenDone.run();
        });
        RUNNING.put(property, t);
        t.play();
    }

    /** Slides a node to a new vertical position (used by the sidebar highlight). */
    public static void slideTo(Node node, double y) { move(node.translateYProperty(), y, 280); }

    /** A deleted item in a VBox folds away and the items below close the gap. */
    public static void collapse(Region node, double gap, Runnable whenDone) {
        double height = node.getHeight();
        DoubleProperty left = new SimpleDoubleProperty(1); // share of the height that is still there
        left.addListener((obs, before, now) -> {
            double share = now.doubleValue();
            node.setMinHeight(height * share);
            node.setMaxHeight(height * share);
            node.setOpacity(share);
            VBox.setMargin(node, new Insets(0, 0, -gap * (1 - share), 0));
        });
        node.setMouseTransparent(true);
        move(left, 0, 300, whenDone);
    }

    /** A card lifts slightly while the mouse is over it. */
    public static void liftOnHover(Node node) {
        node.setOnMouseEntered(e -> { if (enabled) slideTo(node, -3); });
        node.setOnMouseExited(e -> { if (enabled) slideTo(node, 0); });
    }

    /** Side-to-side shake for a refused sign-in. */
    public static void shake(Node node) {
        if (!enabled) return;
        Timeline t = new Timeline();
        double[] offsets = {-8, 7, -5, 3, 0};
        for (int i = 0; i < offsets.length; i++)
            t.getKeyFrames().add(new KeyFrame(Duration.millis(60 * (i + 1)), new KeyValue(node.translateXProperty(), offsets[i])));
        t.play();
    }
}
