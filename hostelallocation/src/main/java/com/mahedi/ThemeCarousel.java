package com.mahedi;

import java.util.List;
import java.util.function.BiConsumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/** Themes side by side with depth: the middle card is sharp, the others are smaller and blurred. */
public class ThemeCarousel extends VBox {
    private final List<Theme> themes = List.of(Theme.values());
    private final StackPane cards = new StackPane();
    private final Button btnUse = Ui.button("", "accent-button");
    private int current;
    private int inUse;

    public ThemeCarousel(BiConsumer<Theme, Node> onUse) {
        super(16);
        inUse = App.getTheme().ordinal();
        current = inUse;

        for (int i = 0; i < themes.size(); i++) {
            Region card = buildCard(themes.get(i));
            int index = i;
            card.setOnMouseClicked(e -> show(index));
            cards.getChildren().add(card);
        }
        cards.setMinSize(640, 176);
        cards.setMaxSize(640, 176);
        cards.setClip(new Rectangle(640, 176));

        Button previous = arrow("Previous", -1);
        Button next = arrow("Next", 1);
        HBox row = new HBox(8, previous, cards, next);
        row.setAlignment(Pos.CENTER);
        btnUse.setMinWidth(220);
        btnUse.setOnAction(e -> {
            onUse.accept(themes.get(current), btnUse);
        });
        setAlignment(Pos.CENTER);
        setMaxWidth(744);
        getChildren().addAll(row, btnUse);

        setOnKeyPressed(e -> {
            if (e.getCode() != KeyCode.LEFT && e.getCode() != KeyCode.RIGHT) return;
            show(current + (e.getCode() == KeyCode.LEFT ? -1 : 1));
            e.consume();
        });
        for (int i = 0; i < themes.size(); i++) place(i, 0);
        updateButton();
    }

    /** Brings the theme that is in use to the middle, e.g. after the light/dark button was pressed. */
    public void refresh() {
        inUse = App.getTheme().ordinal();
        show(inUse);
    }

    private void show(int index) {
        int[] before = new int[themes.size()];
        for (int i = 0; i < before.length; i++) before[i] = offset(i);
        current = Math.floorMod(index, themes.size());
        for (int i = 0; i < before.length; i++) {
            // A card that leaves on one side comes back on the other, unseen
            if (before[i] * offset(i) < 0 && Math.abs(before[i] - offset(i)) > 2) {
                Node card = cards.getChildren().get(i);
                card.setOpacity(0);
                card.setTranslateX(Integer.signum(offset(i)) * 354);
            }
            place(i, 320);
        }
        updateButton();
    }

    // 0 = in the middle, -1 = one to the left, 1 = one to the right ... going round in a circle
    private int offset(int index) {
        int half = themes.size() / 2;
        return Math.floorMod(index - current + half, themes.size()) - half;
    }

    private void place(int index, double ms) {
        Node card = cards.getChildren().get(index);
        int offset = offset(index);
        int depth = Math.abs(offset);
        double scale = 1 - 0.16 * depth;
        card.setViewOrder(depth);
        card.setMouseTransparent(depth > 2);
        Motion.move(card.translateXProperty(), offset * 118, ms);
        Motion.move(card.scaleXProperty(), scale, ms);
        Motion.move(card.scaleYProperty(), scale, ms);
        Motion.move(card.opacityProperty(), depth > 2 ? 0 : 1 - 0.2 * depth, ms);
        Motion.move(((GaussianBlur) card.getEffect()).radiusProperty(), depth * 4, ms);
    }

    private void updateButton() {
        btnUse.setText(current == inUse ? themes.get(current).getLabel() + " is in use" : "Use " + themes.get(current).getLabel());
        btnUse.setDisable(current == inUse);
    }

    private Button arrow(String name, int step) {
        Button b = new Button(null, Icons.of(name));
        b.getStyleClass().add("round-button");
        b.setAccessibleText(name + " theme");
        b.setOnAction(e -> show(current + step));
        return b;
    }

    // A small picture of the theme: its name, a line of text and a button in its accent colour
    private static Region buildCard(Theme theme) {
        Label name = new Label(theme.getLabel());
        name.getStyleClass().add("theme-name");
        name.setStyle("-fx-text-fill: ladder(" + theme.getBackground() + ", #f1f3ec 49%, #14231c 50%);");
        Region line = new Region();
        line.setMaxSize(88, 6);
        line.setMinHeight(6);
        line.setStyle("-fx-background-color: rgba(128, 128, 128, 0.5); -fx-background-radius: 3px;");
        Region chip = new Region();
        chip.setMaxSize(56, 20);
        chip.setMinHeight(20);
        chip.setStyle("-fx-background-color: " + theme.getAccent() + "; -fx-background-radius: 6px;");
        VBox card = new VBox(12, name, line, chip);
        card.setAlignment(Pos.BOTTOM_LEFT);
        card.setPadding(new Insets(16));
        card.setMinSize(216, 144);
        card.setMaxSize(216, 144);
        card.getStyleClass().add("theme-card");
        card.setStyle("-fx-background-color: " + theme.getBackground() + ";");
        card.setEffect(new GaussianBlur(0));
        return card;
    }
}
