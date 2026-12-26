package com.mahedi;

/** The colour themes. Each dark theme has a light partner, so switching day/night keeps the same character. */
public enum Theme {
    EVERGREEN("Evergreen", true, "#0d1613", "#d9ad45"),
    MIDNIGHT("Midnight", true, "#0e1424", "#8ab4f8"),
    GRAPHITE("Graphite", true, "#17181a", "#c9ccd1"),
    ROSEWOOD("Rosewood", true, "#1c1014", "#e08a92"),
    PORCELAIN("Porcelain", false, "#f3f6f1", "#1a6a4b"),
    SKYLIGHT("Skylight", false, "#eef3f8", "#2563ab"),
    PEARL("Pearl", false, "#f4f4f2", "#3f4650"),
    BLUSH("Blush", false, "#faf3f3", "#9c3848");

    private final String label;
    private final boolean dark;
    private final String background;
    private final String accent;

    Theme(String label, boolean dark, String background, String accent) {
        this.label = label;
        this.dark = dark;
        this.background = background;
        this.accent = accent;
    }

    public String getLabel() { return label; }
    public boolean isDark() { return dark; }
    public String getBackground() { return background; }
    public String getAccent() { return accent; }

    /** The same theme for the other time of day, e.g. Rosewood and Blush. */
    public Theme partner() {
        return switch (this) {
            case EVERGREEN -> PORCELAIN;
            case MIDNIGHT -> SKYLIGHT;
            case GRAPHITE -> PEARL;
            case ROSEWOOD -> BLUSH;
            case PORCELAIN -> EVERGREEN;
            case SKYLIGHT -> MIDNIGHT;
            case PEARL -> GRAPHITE;
            case BLUSH -> ROSEWOOD;
        };
    }
}
