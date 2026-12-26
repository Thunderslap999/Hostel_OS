package com.mahedi;

import java.util.function.Function;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Small factory for the widgets every screen shares, so all pages look the same. */
public final class Ui {
    private Ui() {}

    // Names of colours defined in style.css, so they suit both light and dark mode
    public static final String SUCCESS = "-fx-success";
    public static final String ERROR = "-fx-danger";
    public static final String WARNING = "-fx-warning";
    public static final String INFO = "-fx-info";

    public static VBox page() {
        VBox layout = new VBox(16);
        layout.setPadding(new Insets(24, 32, 24, 32));
        return layout;
    }

    /** Page heading: the title settles out of random letters, with one line of help below it. */
    public static VBox header(String title, String help) { return header(title, subtitle(help)); }

    public static VBox header(String title, Label help) {
        return new VBox(4, Motion.decode(title, "page-title"), help);
    }

    public static Label subtitle(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE); // wrap onto new lines instead of cutting off with "..."
        l.getStyleClass().add("muted");
        return l;
    }

    public static Label sectionTitle(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        return l;
    }

    public static VBox card(double spacing) {
        VBox card = new VBox(spacing);
        card.getStyleClass().add("card");
        return card;
    }

    /** An input with its name above it, so the name stays visible after typing. */
    public static VBox field(String name, Region input) {
        Label l = new Label(name);
        l.getStyleClass().add("field-label");
        l.setLabelFor(input);
        input.setMaxWidth(Double.MAX_VALUE);
        if (input instanceof ComboBox<?> combo) keepPrompt(combo);
        VBox box = new VBox(4, l, input);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    // JavaFX leaves a combo box blank after its value is cleared; this brings the prompt back
    private static <T> void keepPrompt(ComboBox<T> combo) {
        combo.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                boolean nothing = empty || item == null;
                setText(nothing ? combo.getPromptText() : item.toString());
                setStyle(nothing ? "-fx-text-fill: -fx-muted-color;" : "");
            }
        });
    }

    /** Button looks: "accent-button", "ghost-button", "danger-button" or "danger-ghost". */
    public static Button button(String text, String look) {
        Button b = new Button(text);
        b.getStyleClass().add(look);
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    public static Label statusLabel() {
        Label l = new Label();
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.setStyle("-fx-font-weight: bold;");
        // Takes no room on the page until there is a message to show
        l.managedProperty().bind(l.textProperty().isNotEmpty());
        l.visibleProperty().bind(l.textProperty().isNotEmpty());
        return l;
    }

    public static void setStatus(Label label, String message, String color) {
        label.setText(message);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Motion.fadeUp(label, 0);
    }

    /** Good news goes to the corner of the window; errors stay beside the form that needs fixing. */
    public static void success(Label label, String message) {
        label.setText("");
        App.toast(message.replaceFirst("^Success: ", ""));
    }
    public static void error(Label label, String message) { setStatus(label, message, ERROR); }

    /** Shows a Database result message by its "Success"/"Error" prefix. Returns true on success. */
    public static boolean showResult(Label label, String result) {
        boolean ok = result.startsWith("Success");
        if (ok) success(label, result); else error(label, result);
        return ok;
    }

    public static TextField searchField(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.setPrefWidth(300);
        return f;
    }

    public static <S, T> TableColumn<S, T> column(String title, String property, double width) {
        TableColumn<S, T> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(property));
        c.setPrefWidth(width);
        return c;
    }

    /** A column whose text sits in a small coloured label. The function picks the colour for each text. */
    public static <S> void showAsTag(TableColumn<S, String> column, Function<String, String> colour) {
        column.setCellFactory(c -> new TableCell<>() {
            private final Label tag = new Label();
            { tag.getStyleClass().add("tag"); }

            @Override protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                setGraphic(empty || text == null ? null : tag);
                if (empty || text == null) return;
                tag.setText(text);
                tag.setStyle("-fx-text-fill: " + colour.apply(text) + ";");
            }
        });
    }

    /** Columns share the table's width, so no horizontal scrollbar appears. */
    public static void fitColumns(TableView<?> table) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    public static boolean containsIgnoreCase(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase().contains(needle);
    }

    /** Themed yes/no dialog. Returns true only if the admin pressed OK. */
    public static boolean confirm(Node owner, String header, String message) {
        Alert alert = themed(new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL), owner);
        alert.setTitle("Please confirm");
        alert.setHeaderText(header);
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    public static void info(Node owner, String header, String message) {
        Alert alert = themed(new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK), owner);
        alert.setTitle("DIU Hostel OS");
        alert.setHeaderText(header);
        alert.showAndWait();
    }

    private static Alert themed(Alert alert, Node owner) {
        Window w = owner != null && owner.getScene() != null ? owner.getScene().getWindow() : null;
        if (w != null) alert.initOwner(w);
        alert.getDialogPane().getStylesheets().add(Ui.class.getResource("/style.css").toExternalForm());
        alert.getDialogPane().getStyleClass().add("themed-dialog");
        if (App.isLightMode()) alert.getDialogPane().getStyleClass().add("light-theme");
        if (owner != null && owner.getScene() != null) alert.getDialogPane().setStyle(App.getColorVars());
        return alert;
    }
}
