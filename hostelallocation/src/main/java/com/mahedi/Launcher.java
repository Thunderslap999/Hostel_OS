package com.mahedi;

/**
 * Entry point for the runnable jar. A class that extends Application cannot be the
 * jar's main class when JavaFX is bundled on the classpath, so this one starts it.
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
