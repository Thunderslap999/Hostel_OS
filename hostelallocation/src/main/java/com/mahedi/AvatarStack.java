package com.mahedi;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

/** People as overlapping circles with their initials. Pointing at them fans the circles out; each shows its full name. */
public class AvatarStack extends Pane {
    private static final int SHOWN = 4;
    private static final double SIZE = 36, CLOSED_STEP = 28, OPEN_STEP = 38;

    public AvatarStack() {
        setMinHeight(SIZE + 4);
        setMaxHeight(SIZE + 4);
        setOnMouseEntered(e -> spread(OPEN_STEP));
        setOnMouseExited(e -> spread(CLOSED_STEP));
    }

    public void setPeople(List<String> names) {
        getChildren().clear();
        for (String name : names.subList(0, Math.min(SHOWN, names.size()))) add(initials(name), name);
        if (names.size() > SHOWN) add("+" + (names.size() - SHOWN), String.join("\n", names.subList(SHOWN, Math.min(names.size(), SHOWN + 12))));
        // Only the closed size is reserved: the fan opens over the free space beside it, so nothing moves
        double width = getChildren().isEmpty() ? 0 : SIZE + (getChildren().size() - 1) * CLOSED_STEP;
        setMinWidth(width);
        setMaxWidth(width);
        setAccessibleText(String.join(", ", names));
    }

    private void add(String text, String tip) {
        Label face = new Label(text);
        face.getStyleClass().add("avatar");
        face.setAlignment(Pos.CENTER);
        face.setMinSize(SIZE, SIZE);
        face.setMaxSize(SIZE, SIZE);
        face.setLayoutY(4);
        int index = getChildren().size();
        face.setTranslateX(index * CLOSED_STEP);
        face.setViewOrder(index); // the first person lies on top
        Tooltip tooltip = new Tooltip(tip);
        tooltip.setShowDelay(Duration.millis(150));
        face.setTooltip(tooltip);
        Motion.liftOnHover(face);
        getChildren().add(face);
    }

    private void spread(double step) {
        for (int i = 0; i < getChildren().size(); i++) Motion.move(getChildren().get(i).translateXProperty(), i * step, 280);
    }

    static String initials(String name) {
        // "Md Rahim Uddin  (251-15-577, ...)" keeps only the name
        String[] parts = name.split("\\(")[0].trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        return (parts.length == 1 ? first : first + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}
