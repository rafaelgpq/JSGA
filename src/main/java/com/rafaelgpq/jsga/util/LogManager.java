package com.rafaelgpq.jsga.util;

/**
 * Process-wide console logging controls backed by static mutable flags, with no synchronization or per-run isolation. Quiet mode suppresses informational, warning, error and trace messages, but not fatal exceptions.
 */
public class LogManager {

    /**
     * Global trace-output toggle, initially false.
     */
    private static boolean traceEnabled = false;
    /**
     * Global suppression toggle, initially false.
     */
    private static boolean quietMode = false;

    /**
     * Enables trace logging subject to quiet mode.
     */
    public static void enableTrace() {
        traceEnabled = true;
    }

    /**
     * Disables trace logging.
     */
    public static void disableTrace() {
        traceEnabled = false;
    }

    /**
     * Sets global suppression of console messages other than fatal exceptions.
     * @param quiet true to suppress output
     */
    public static void setQuietMode(boolean quiet) {
        quietMode = quiet;
    }

    /**
     * Throws RuntimeException with a fatal prefix; does not print or terminate the process directly.
     * @param message diagnostic text
     * @throws RuntimeException always
     */
    public static void fatal(String message) {
        throw new RuntimeException("[FATAL] " + message);
    }

    /**
     * Writes a warning to standard error unless quiet mode is enabled.
     * @param message diagnostic text
     */
    public static void warn(String message) {
        if (!quietMode) System.err.println("[WARNING] " + message);
    }

    /**
     * Writes an error to standard error unless quiet mode is enabled; does not throw.
     * @param message diagnostic text
     */
    public static void error(String message) {
        if (!quietMode) System.err.println("[ERROR] " + message);
    }

    /**
     * Writes an informational message to standard output unless quiet mode is enabled.
     * @param message diagnostic text
     */
    public static void info(String message) {
        if (!quietMode) System.out.println("[INFO] " + message);
    }

    /**
     * Writes a trace message to standard output only if tracing is enabled and quiet mode is disabled.
     * @param message diagnostic text
     */
    public static void trace(String message) {
        if (traceEnabled && !quietMode) {
            System.out.println("[TRACE] " + message);
        }
    }

    /**
     * Replaces both global flags using the trace and quiet properties with false defaults. Boolean parsing recognizes only case-insensitive true.
     * @param props source properties
     */
    public static void configureFromProperties(java.util.Properties props) {
        traceEnabled = Boolean.parseBoolean(props.getProperty("trace", "false"));
        quietMode = Boolean.parseBoolean(props.getProperty("quiet", "false"));
    }
}
