package com.mahedi;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * A list whose rows can be dragged into another order. The row being dragged lifts off the
 * page and the others move apart to show where it will land. Alt+Up and Alt+Down do the same.
 */
public class DragList extends VBox {
    private Runnable onReorder = () -> {};
    private double grabY;
    private boolean settling;

    /** The task runs after every change of order, e.g. to save it. */
    public void setOnReorder(Runnable task) { onReorder = task; }

    public void addRow(Region row) {
        row.setFocusTraversable(true);
        row.setOnMousePressed(e -> {
            row.requestFocus();
            grabY = e.getSceneY();
        });
        row.setOnMouseDragged(e -> {
            if (settling || e.getButton() != MouseButton.PRIMARY) return;
            if (!row.getStyleClass().contains("lifted")) {
                row.getStyleClass().add("lifted");
                row.setViewOrder(-1); // draw it above the other rows
                if (Motion.isEnabled()) Motion.move(row.rotateProperty(), 1.2, 150);
            }
            row.setTranslateY(e.getSceneY() - grabY);
            for (Node other : getChildren()) if (other != row) Motion.move(other.translateYProperty(), shiftOf(other, row), 160);
        });
        row.setOnMouseReleased(e -> { if (row.getStyleClass().contains("lifted")) drop(row); });
        row.setOnKeyPressed(e -> {
            int from = getChildren().indexOf(row);
            int to = from + (e.getCode() == KeyCode.UP ? -1 : e.getCode() == KeyCode.DOWN ? 1 : 0);
            if (!e.isAltDown() || to == from) return;
            e.consume();
            if (to >= 0 && to < getChildren().size()) moveRow(row, to);
        });
        getChildren().add(row);
    }

    // How far another row must move to make room: one row height up, down, or not at all.
    // A row gives way once the front edge of the dragged row has passed its middle.
    private double shiftOf(Node other, Region dragged) {
        double top = dragged.getLayoutY() + dragged.getTranslateY();
        double otherMiddle = other.getLayoutY() + other.getLayoutBounds().getHeight() / 2;
        boolean below = other.getLayoutY() > dragged.getLayoutY();
        if (below && top + dragged.getHeight() > otherMiddle) return -dragged.getHeight();
        if (!below && top < otherMiddle) return dragged.getHeight();
        return 0;
    }

    private void drop(Region row) {
        int target = getChildren().indexOf(row);
        double landing = 0; // where the free gap is, measured from the row's old place
        for (Node other : getChildren()) {
            double shift = other == row ? 0 : shiftOf(other, row);
            if (shift == 0) continue;
            target += shift < 0 ? 1 : -1;
            landing += Math.copySign(other.getLayoutBounds().getHeight(), -shift);
        }
        int index = target;
        settling = true;
        Motion.move(row.rotateProperty(), 0, 200);
        Motion.move(row.translateYProperty(), landing, 200, () -> {
            for (Node n : getChildren()) n.setTranslateY(0);
            row.getStyleClass().remove("lifted");
            row.setViewOrder(0);
            settling = false;
            moveRow(row, index);
        });
    }

    private void moveRow(Region row, int index) {
        if (getChildren().indexOf(row) == index) return;
        List<Node> order = new ArrayList<>(getChildren());
        order.remove(row);
        order.add(index, row);
        getChildren().setAll(order);
        row.requestFocus();
        onReorder.run();
    }
}
