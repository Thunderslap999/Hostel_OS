package com.mahedi;

import java.util.Map;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Line icons drawn on a 24 x 24 grid. Being shapes, they follow the theme colours and stay sharp at any zoom. */
public final class Icons {
    private Icons() {}

    private static final Map<String, String> PATHS = Map.ofEntries(
        Map.entry("Dashboard", "M4 4h7v7H4z M14 4h6v4h-6z M14 11h6v9h-6z M4 14h7v6H4z"),
        Map.entry("Manage Students", "M12 4a4 4 0 1 0 0.01 0z M4 20c0-4 3.5-5.5 8-5.5s8 1.5 8 5.5"),
        Map.entry("Manage Rooms", "M3 6v13 M3 15.5h18 M21 19v-5a3 3 0 0 0-3-3h-7v4.5 M7 10a1.7 1.7 0 1 0 0.01 0z"),
        Map.entry("Smart Allocation", "M12 3l2.2 6.8L21 12l-6.8 2.2L12 21l-2.2-6.8L3 12l6.8-2.2z"),
        Map.entry("View Allocations", "M9 6h11 M9 12h11 M9 18h11 M4 6h1 M4 12h1 M4 18h1"),
        Map.entry("Room Swap Engine", "M4 8h15 M15 4l4 4-4 4 M20 16H5 M9 12l-4 4 4 4"),
        Map.entry("Student Checkout", "M4 8h16v11H4z M9 8V5h6v3 M4 13h16"),
        Map.entry("Notice Board", "M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z M10 21h4"),
        Map.entry("Export Reports", "M12 4v11 M7.5 10.5L12 15l4.5-4.5 M4 20h16"),
        Map.entry("Settings", "M4 7h8 M16 7h4 M14 5a2 2 0 1 0 0.01 0z M4 17h2 M10 17h10 M8 15a2 2 0 1 0 0.01 0z"),
        Map.entry("Logout", "M10 4H5v16h5 M15 8l4 4-4 4 M19 12H9"),
        Map.entry("Sun", "M12 8a4 4 0 1 0 0.01 0z M12 2v2 M12 20v2 M2 12h2 M20 12h2 M5 5l1.4 1.4 M17.6 17.6L19 19 M5 19l1.4-1.4 M17.6 6.4L19 5"),
        Map.entry("Moon", "M20 14A8 8 0 1 1 10 4a6.5 6.5 0 0 0 10 10z"),
        Map.entry("Minimize", "M6 12h12"),
        Map.entry("Maximize", "M6 6h12v12H6z"),
        Map.entry("Full", "M12 3a9 9 0 1 0 0.01 0z M8 12.5l3 3 5-6"),
        Map.entry("Bed", "M3 6v13 M3 15.5h18 M21 19v-5a3 3 0 0 0-3-3H3"),
        Map.entry("Admins", "M12 3l7 3v5.5c0 4.5-3 8-7 9.5-4-1.500-7-5-7-9.500V6z M9 12l2.200 2.200L15 10.300"),
        Map.entry("Previous", "M14 6l-6 6 6 6"),
        Map.entry("Next", "M10 6l6 6-6 6"),
        Map.entry("More", "M5 12h0.01 M12 12h0.01 M19 12h0.01"),
        Map.entry("Grip", "M9 6h0.01 M15 6h0.01 M9 12h0.01 M15 12h0.01 M9 18h0.01 M15 18h0.01"),
        Map.entry("Close", "M6 6l12 12 M18 6L6 18"));

    public static StackPane of(String name) {
        SVGPath path = new SVGPath();
        path.setContent(PATHS.get(name));
        path.getStyleClass().add("icon");
        path.setScaleX(0.8);
        path.setScaleY(0.8);
        StackPane box = new StackPane(path);
        box.setMinSize(20, 20);
        box.setMaxSize(20, 20);
        return box;
    }
}
