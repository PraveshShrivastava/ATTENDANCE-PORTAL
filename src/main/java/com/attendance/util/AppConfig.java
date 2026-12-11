package com.attendance.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Reads settings from config.properties (inside the app), then from
 * config.local.properties in the working folder (for private keys),
 * then from -Dkey=value system properties.
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in != null) {
                PROPS.load(in);
            }
            // Private settings: config.local.properties in the data folder (or the current folder)
            for (Path local : new Path[]{Paths.get(dataDir(), "config.local.properties"), Paths.get("config.local.properties")}) {
                if (Files.exists(local)) {
                    try (Reader r = Files.newBufferedReader(local, StandardCharsets.UTF_8)) {
                        PROPS.load(r);
                    }
                    break;
                }
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private AppConfig() { }

    /**
     * Folder for the database, reports and private settings.
     * Default: <user home>/attendance-portal, which is always writable, even when
     * Tomcat is installed in Program Files.
     */
    public static String dataDir() {
        String dir = System.getProperty("app.home");
        if (dir == null) {
            dir = PROPS.getProperty("app.home", "${user.home}/attendance-portal");
        }
        dir = dir.trim().replace("${user.home}", System.getProperty("user.home"));
        return dir.replace('\\', '/');
    }

    public static String get(String key, String def) {
        String value = System.getProperty(key);
        if (value == null) {
            value = PROPS.getProperty(key);
        }
        if (value == null) {
            return def;
        }
        return value.trim()
                .replace("${app.home}", dataDir())
                .replace("${user.home}", System.getProperty("user.home").replace('\\', '/'));
    }

    public static double getDouble(String key, double def) {
        try {
            return Double.parseDouble(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static boolean getBoolean(String key, boolean def) {
        return Boolean.parseBoolean(get(key, String.valueOf(def)));
    }
}
