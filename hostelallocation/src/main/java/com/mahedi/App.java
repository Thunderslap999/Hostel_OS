package com.mahedi;

import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class App extends Application {
    private static final double NAV_HEIGHT = 44;
    private static final double NAV_GAP = 2;

    // Remembers theme choices between runs (Java Preferences: the registry on Windows)
    private static final Preferences PREFS = Preferences.userNodeForPackage(App.class);

    private static App instance;
    private Stage primaryStage;
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Region navHighlight = new Region();
    private StackPane contentArea;
    private ToastStack toasts;
    private BorderPane currentRoot;

    // Held as the abstract User type: the app does not care which kind of user signed in
    private static User currentUser;
    public static String currentMode = PREFS.get("mode", "Dark Mode");
    // The theme chosen last. Its partner is shown when the mode (light or dark) asks for it.
    private static Theme theme = savedTheme();

    private static Runnable onThemeChange = () -> {};

    private double xOffset = 0;
    private double yOffset = 0;

    private boolean isMaximized = false;
    private double restoreX, restoreY, restoreW, restoreH;
    private static Button btnThemeToggle;

    @Override
    public void start(Stage stage) {
        instance = this;
        this.primaryStage = stage;
        // Not TRANSPARENT: JavaFX copies every frame of a see-through window through memory, which made all motion lag
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setTitle("DIU Hostel OS");
        try {
            for (int size : new int[]{16, 32, 48, 256}) stage.getIcons().add(BrandMark.icon(size));
        } catch (Exception ignored) {}
        try {
            Database.createTables();
        } catch (IllegalStateException e) {
            Ui.info(null, "The database could not be opened", e.getMessage());
            return; // no window is open, so the program ends here
        }
        showLoginScene();
    }

    public static User getCurrentUser() { return currentUser; }

    private void signIn(User user) {
        currentUser = user;
        showMainDashboard();
    }

    private void signOut() {
        currentUser = null;
        showLoginScene();
    }

    /** Opens a page by its sidebar name, e.g. from a button on the dashboard. */
    public static void openPage(String name) { instance.navButtons.get(name).fire(); }

    /** Shows a success message in the corner of the main window. */
    public static void toast(String message) { instance.toasts.show(message); }

    public void showLoginScene() {
        showScreen(LoginView.getView(this::signIn), "Sign in", 1000, 640, 860, 600);
    }

    public void showMainDashboard() {
        BorderPane mainLayout = new BorderPane();
        contentArea = new StackPane();
        toasts = new ToastStack();
        mainLayout.setCenter(new StackPane(contentArea, toasts));
        Scene scene = showScreen(mainLayout, "Central Office", 1240, 800, 1060, 660);

        // --- ROUTING: each sidebar entry builds a fresh view, so it always shows current data ---
        Map<String, Supplier<Region>> routes = new LinkedHashMap<>();
        routes.put("Dashboard", DashboardView::getView);
        routes.put("Manage Students", StudentView::getView);
        routes.put("Manage Rooms", RoomView::getView);
        routes.put("Smart Allocation", SmartAllocationView::getView);
        routes.put("View Allocations", AllocationReportView::getView);
        routes.put("Room Swap Engine", RoomSwapView::getView);
        routes.put("Student Checkout", StudentCheckoutView::getView);
        routes.put("Notice Board", NoticeBoardView::getView);
        routes.put("Export Reports", ExportCenterView::getView);
        routes.put("Settings", () -> SettingsView.getView(scene));

        mainLayout.setLeft(buildSidebar(routes, scene));
        openPage("Dashboard");
    }

    private VBox buildSidebar(Map<String, Supplier<Region>> routes, Scene scene) {
        BrandMark mark = new BrandMark(34);
        Label name = new Label("DIU Hostel OS");
        name.getStyleClass().add("brand-name");
        name.setMinWidth(Region.USE_PREF_SIZE);
        HBox brand = new HBox(12, mark, name);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 8, 16, 8));

        VBox buttons = new VBox(NAV_GAP);
        navButtons.clear();
        int index = 0;
        for (Map.Entry<String, Supplier<Region>> route : routes.entrySet()) {
            Button btn = createSidebarButton(route.getKey());
            double highlightY = index * (NAV_HEIGHT + NAV_GAP);
            btn.setOnAction(e -> {
                setActiveButton(btn, highlightY);
                showPage(route.getValue().get());
            });
            navButtons.put(route.getKey(), btn);
            buttons.getChildren().add(btn);
            index++;
            // Ctrl+1 ... Ctrl+9 jump straight to a page
            if (index <= 9) {
                KeyCombination combo = new KeyCodeCombination(KeyCode.valueOf("DIGIT" + index), KeyCombination.SHORTCUT_DOWN);
                scene.getAccelerators().put(combo, btn::fire);
            }
        }
        // One highlight sits behind the buttons and slides to the page that is open
        navHighlight.getStyleClass().setAll("nav-highlight");
        navHighlight.setMinHeight(NAV_HEIGHT);
        navHighlight.setMaxHeight(NAV_HEIGHT);
        navHighlight.setTranslateY(0);
        StackPane nav = new StackPane(navHighlight, buttons);
        nav.setAlignment(Pos.TOP_LEFT);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label who = new Label(currentUser.toString());
        who.getStyleClass().addAll("muted", "small");
        who.setPadding(new Insets(0, 12, 4, 12));
        Button btnLogout = createSidebarButton("Logout");
        btnLogout.setOnAction(e -> signOut());

        VBox sidebar = new VBox(brand, nav, spacer, who, btnLogout);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setMinWidth(222);
        sidebar.setPrefWidth(222);
        mark.bloom();
        return sidebar;
    }

    // Swaps the page and lets its parts settle in one after another
    private void showPage(Region page) {
        contentArea.getChildren().setAll(page);
        Node body = page instanceof ScrollPane scroller ? scroller.getContent() : page;
        if (body instanceof Pane pane) Motion.stagger(pane.getChildren(), 0, 55);
    }

    // Puts a screen (login or main window) inside the window frame and sizes the window for it
    private Scene showScreen(Region content, String title, double width, double height, double minWidth, double minHeight) {
        if (isMaximized) restoreFromMaximized();
        // Emptying the old screen stops its photo slideshow
        if (currentRoot != null) currentRoot.setCenter(null);

        BorderPane root = wrapWithTitleBar(content, title);
        setupResizer(primaryStage, root, minWidth, minHeight);
        // Never larger than the screen, so the app also fits a small projector
        javafx.geometry.Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        width = Math.min(width, screen.getWidth());
        height = Math.min(height, screen.getHeight());
        Scene scene = new Scene(root, width, height);
        scene.setFill(Color.web(getTheme().getBackground())); // seen for a moment while the window is resized
        scene.getStylesheets().add(App.class.getResource("/style.css").toExternalForm());
        applyThemeMode(scene);

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(Math.min(minWidth, screen.getWidth()));
        primaryStage.setMinHeight(Math.min(minHeight, screen.getHeight()));
        primaryStage.setWidth(width);
        primaryStage.setHeight(height);
        primaryStage.centerOnScreen();
        primaryStage.show();
        return scene;
    }

    private BorderPane wrapWithTitleBar(Region content, String titleText) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("window");

        currentRoot = root;
        applyRootStyle();

        HBox titleBar = new HBox(2);
        titleBar.getStyleClass().add("title-bar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(titleText);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnThemeToggle = windowButton("Sun", "Switch between light and dark");
        btnThemeToggle.setOnAction(e -> ThemeWipe.play(btnThemeToggle, () ->
            setThemeMode(isLightMode() ? "Dark Mode" : "Light Mode", root.getScene())));
        Button btnMin = windowButton("Minimize", "Minimize");
        btnMin.setOnAction(e -> primaryStage.setIconified(true));
        Button btnMax = windowButton("Maximize", "Maximize or restore");
        btnMax.setOnAction(e -> toggleMaximize());
        Button btnClose = windowButton("Close", "Close");
        btnClose.getStyleClass().add("close");
        btnClose.setOnAction(e -> primaryStage.close());

        titleBar.getChildren().addAll(title, spacer, btnThemeToggle, btnMin, btnMax, btnClose);

        titleBar.setOnMousePressed(event -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });
        titleBar.setOnMouseDragged(event -> {
            if (!isMaximized) {
                primaryStage.setX(event.getScreenX() - xOffset);
                primaryStage.setY(event.getScreenY() - yOffset);
            }
        });
        // Double-clicking the title bar maximises, like a normal window
        titleBar.setOnMouseClicked(event -> { if (event.getClickCount() == 2) toggleMaximize(); });

        root.setTop(titleBar);
        root.setCenter(content);
        return root;
    }

    private Button windowButton(String icon, String tip) {
        Button b = new Button(null, Icons.of(icon));
        b.getStyleClass().add("window-button");
        b.setFocusTraversable(false);
        b.setAccessibleText(tip);
        b.setTooltip(new Tooltip(tip));
        return b;
    }

    private void toggleMaximize() {
        if (isMaximized) {
            restoreFromMaximized();
            return;
        }
        javafx.geometry.Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        restoreX = primaryStage.getX(); restoreY = primaryStage.getY();
        restoreW = primaryStage.getWidth(); restoreH = primaryStage.getHeight();
        primaryStage.setX(bounds.getMinX()); primaryStage.setY(bounds.getMinY());
        primaryStage.setWidth(bounds.getWidth()); primaryStage.setHeight(bounds.getHeight());
        isMaximized = true;
        applyRootStyle();
    }

    private void restoreFromMaximized() {
        primaryStage.setX(restoreX); primaryStage.setY(restoreY);
        primaryStage.setWidth(restoreW); primaryStage.setHeight(restoreH);
        isMaximized = false;
        applyRootStyle();
    }

    // Window chrome + the admin's colour choices, combined so neither one wipes the other
    private void applyRootStyle() {
        if (currentRoot != null) {
            currentRoot.setStyle(getColorVars());
            currentRoot.getStyleClass().remove("maximized");
            if (isMaximized) currentRoot.getStyleClass().add("maximized");
            if (currentRoot.getScene() != null) currentRoot.getScene().setFill(Color.web(getTheme().getBackground()));
        }
    }

    private void setupResizer(Stage stage, Region root, double minW, double minH) {
        final int margin = 8;
        root.setOnMouseMoved(e -> {
            if (isMaximized) { root.setCursor(Cursor.DEFAULT); return; }
            double x = e.getX(), y = e.getY(), w = root.getWidth(), h = root.getHeight();
            if (x < margin && y < margin) root.setCursor(Cursor.NW_RESIZE);
            else if (x > w - margin && y < margin) root.setCursor(Cursor.NE_RESIZE);
            else if (x < margin && y > h - margin) root.setCursor(Cursor.SW_RESIZE);
            else if (x > w - margin && y > h - margin) root.setCursor(Cursor.SE_RESIZE);
            else if (x < margin) root.setCursor(Cursor.W_RESIZE);
            else if (x > w - margin) root.setCursor(Cursor.E_RESIZE);
            else if (y < margin) root.setCursor(Cursor.N_RESIZE);
            else if (y > h - margin) root.setCursor(Cursor.S_RESIZE);
            else root.setCursor(Cursor.DEFAULT);
        });

        final double[] start = new double[2];
        final double[] bounds = new double[4];
        final Cursor[] cursor = new Cursor[1];

        root.setOnMousePressed(e -> {
            start[0] = e.getScreenX(); start[1] = e.getScreenY();
            bounds[0] = stage.getX(); bounds[1] = stage.getY();
            bounds[2] = stage.getWidth(); bounds[3] = stage.getHeight();
            cursor[0] = root.getCursor();
        });

        root.setOnMouseDragged(e -> {
            if (isMaximized || cursor[0] == null || cursor[0] == Cursor.DEFAULT) return;
            double dx = e.getScreenX() - start[0];
            double dy = e.getScreenY() - start[1];

            if (cursor[0] == Cursor.E_RESIZE || cursor[0] == Cursor.NE_RESIZE || cursor[0] == Cursor.SE_RESIZE) {
                if (bounds[2] + dx >= minW) stage.setWidth(bounds[2] + dx);
            }
            if (cursor[0] == Cursor.W_RESIZE || cursor[0] == Cursor.NW_RESIZE || cursor[0] == Cursor.SW_RESIZE) {
                if (bounds[2] - dx >= minW) { stage.setX(bounds[0] + dx); stage.setWidth(bounds[2] - dx); }
            }
            if (cursor[0] == Cursor.S_RESIZE || cursor[0] == Cursor.SW_RESIZE || cursor[0] == Cursor.SE_RESIZE) {
                if (bounds[3] + dy >= minH) stage.setHeight(bounds[3] + dy);
            }
            if (cursor[0] == Cursor.N_RESIZE || cursor[0] == Cursor.NW_RESIZE || cursor[0] == Cursor.NE_RESIZE) {
                if (bounds[3] - dy >= minH) { stage.setY(bounds[1] + dy); stage.setHeight(bounds[3] - dy); }
            }
        });
    }

    private Button createSidebarButton(String text) {
        Button btn = new Button(text, Icons.of(text));
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setMinHeight(NAV_HEIGHT);
        btn.setMaxHeight(NAV_HEIGHT);
        return btn;
    }

    private void setActiveButton(Button newActive, double highlightY) {
        for (Button b : navButtons.values()) b.getStyleClass().remove("active");
        newActive.getStyleClass().add("active");
        Motion.slideTo(navHighlight, highlightY);
    }

    // =========================================================
    // THEMING
    // =========================================================
    public static boolean isLightMode() {
        return currentMode.equals("Light Mode") || (currentMode.startsWith("Auto") && systemPrefersLight());
    }

    public static void setThemeMode(String mode, Scene scene) {
        currentMode = mode;
        PREFS.put("mode", mode);
        if (scene != null) applyThemeMode(scene);
        instance.applyRootStyle();
        onThemeChange.run();
    }

    private static void applyThemeMode(Scene scene) {
        List<String> classes = scene.getRoot().getStyleClass();
        classes.removeIf("light-theme"::equals);
        if (isLightMode()) classes.add("light-theme");
        if (btnThemeToggle != null) btnThemeToggle.setGraphic(Icons.of(isLightMode() ? "Moon" : "Sun"));
    }

    /** The Settings page uses this to keep its controls up to date. */
    public static void setOnThemeChange(Runnable task) { onThemeChange = task; }

    /** The theme on screen now: the chosen one, or its partner when the mode is the other one. */
    public static Theme getTheme() { return theme.isDark() == isLightMode() ? theme.partner() : theme; }

    /** Chooses a theme and switches to light or dark mode to match it. */
    public static void useTheme(Theme chosen, Scene scene) {
        theme = chosen;
        PREFS.put("theme", chosen.name());
        for (Theme t : Theme.values()) PREFS.remove("accent." + t.name());
        setThemeMode(chosen.isDark() ? "Dark Mode" : "Light Mode", scene);
    }

    /** The accent colour in use: the admin's own for this theme, or the theme's. */
    public static String getAccent() { return PREFS.get("accent." + getTheme().name(), getTheme().getAccent()); }

    /** Saved per theme, so an accent picked for a dark theme never ends up unreadable on a light one. */
    public static void setAccent(String hex) {
        PREFS.put("accent." + getTheme().name(), hex);
        instance.applyRootStyle();
    }

    /** The two colours that every other colour in style.css is worked out from. */
    public static String getColorVars() {
        return "-fx-bg-color: " + getTheme().getBackground() + "; -fx-button-color: " + getAccent() + ";";
    }

    private static Theme savedTheme() {
        try {
            return Theme.valueOf(PREFS.get("theme", "EVERGREEN"));
        } catch (IllegalArgumentException e) {
            return Theme.EVERGREEN; // the saved name is from another version
        }
    }

    private static Boolean cachedSystemLight;

    // "Auto (System)": follows the Windows app theme; other systems fall back to dark
    private static boolean systemPrefersLight() {
        if (cachedSystemLight != null) return cachedSystemLight;
        cachedSystemLight = false;
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            try {
                Process p = new ProcessBuilder("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize", "/v", "AppsUseLightTheme").redirectErrorStream(true).start();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        if (line.contains("AppsUseLightTheme")) cachedSystemLight = line.trim().endsWith("0x1");
                    }
                }
            } catch (Exception ignored) {}
        }
        return cachedSystemLight;
    }

    public static void main(String[] args) {
        // JavaFX normally draws letters from small ready-made pictures with jagged curves and coloured edges.
        // Above this size it draws the real outline of the letter instead; 1 means that all text is smooth.
        System.setProperty("prism.fontSizeLimit", "1");
        // JavaFX draws 60 frames a second unless told otherwise; follow the screen's own speed instead
        int hertz = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDisplayMode().getRefreshRate();
        if (hertz > 60) {
            System.setProperty("javafx.animation.pulse", String.valueOf(Math.min(hertz, 240)));
            // Waiting for the screen as well made every second frame late; Windows already prevents torn frames
            System.setProperty("prism.vsync", "false");
        }
        launch(App.class, args);
    }
}
