package com.rafaelgpq.jsga.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Lightweight Java Properties file loader and typed accessors. Loading merges properties into the existing map, so absent keys from a later file do not clear earlier values. Unlike FlagConfigurator, this class does not implement simulator-wide setting validation.
 */
public class InputParser {

    /**
     * Live mutable properties map shared by the accessors.
     */
    private final Properties config = new Properties();

    /**
     * Loads and merges a Java properties stream, closing the file even on failure. Java Properties input-stream encoding and escaping rules apply.
     * @param path input filename
     * @throws IOException if file access fails
     */
    public void load(String path) throws IOException {
        try (FileInputStream in = new FileInputStream(path)) {
            config.load(in);
        }
    }

    /**
     * Returns the stored string or null for an absent key.
     * @param key property name
     * @return stored value or null
     */
    public String get(String key) {
        return config.getProperty(key);
    }

    /**
     * Returns a string with an absent-key fallback.
     * @param key property name
     * @param defaultValue fallback
     * @return configured or default value
     */
    public String getOrDefault(String key, String defaultValue) {
        return config.getProperty(key, defaultValue);
    }

    /**
     * Parses a configured decimal integer or the supplied default if missing. Invalid present values throw rather than using the fallback.
     * @param key property name
     * @param defaultValue absent-key fallback
     * @return parsed integer
     * @throws NumberFormatException for invalid integer
     */
    public int getInt(String key, int defaultValue) {
        return Integer.parseInt(config.getProperty(key, String.valueOf(defaultValue)));
    }

    /**
     * Parses a Java double, including nonfinite literals accepted by Double.parseDouble; no range check is performed.
     * @param key property name
     * @param defaultValue absent-key fallback
     * @return parsed double
     * @throws NumberFormatException for invalid number
     */
    public double getDouble(String key, double defaultValue) {
        return Double.parseDouble(config.getProperty(key, String.valueOf(defaultValue)));
    }

    /**
     * Uses Boolean.parseBoolean: only case-insensitive true is true; an invalid present string yields false.
     * @param key property name
     * @param defaultValue absent-key fallback
     * @return parsed Boolean
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(config.getProperty(key, String.valueOf(defaultValue)));
    }

    /**
     * Exposes the backing map directly, not a snapshot. Changes affect subsequent reads.
     * @return live Properties object
     */
    public Properties getProperties() {
        return config;
    }
}

