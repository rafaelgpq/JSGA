package com.rafaelgpq.jsga.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks log routing, trace gating, quiet mode and fatal exception formatting while protecting shared output streams.
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock(Resources.SYSTEM_ERR)
class LogManagerTest {

    /**
     * Restores default logging settings after each test using empty properties.
     */
    @AfterEach
    void resetLoggingState() {
        LogManager.configureFromProperties(new Properties());
    }

    /**
     * Captures both streams; requires info and enabled trace on stdout, warning and error on stderr, and no disabled trace message.
     */
    @Test
    void writesEnabledMessagesToTheCorrectStreams() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        try (PrintStream captureOut = new PrintStream(output, true, StandardCharsets.UTF_8);
             PrintStream captureErr = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setOut(captureOut);
            System.setErr(captureErr);
            LogManager.disableTrace();
            LogManager.setQuietMode(false);
            LogManager.info("ready");
            LogManager.warn("warning");
            LogManager.error("error");
            LogManager.trace("hidden");
            LogManager.enableTrace();
            LogManager.trace("details");
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }

        assertThat(output.toString(StandardCharsets.UTF_8))
                .contains("[INFO] ready", "[TRACE] details")
                .doesNotContain("hidden");
        assertThat(errors.toString(StandardCharsets.UTF_8))
                .contains("[WARNING] warning", "[ERROR] error");
    }

    /**
     * Configures trace and quiet simultaneously; checks all four message types produce zero bytes on both streams.
     */
    @Test
    void quietModeSuppressesMessagesAndPropertiesConfigureBothFlags() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        try (PrintStream captureOut = new PrintStream(output, true, StandardCharsets.UTF_8);
             PrintStream captureErr = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setOut(captureOut);
            System.setErr(captureErr);
            Properties properties = new Properties();
            properties.setProperty("trace", "true");
            properties.setProperty("quiet", "true");
            LogManager.configureFromProperties(properties);
            LogManager.info("hidden");
            LogManager.warn("hidden");
            LogManager.error("hidden");
            LogManager.trace("hidden");
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }

        assertThat(output.toByteArray()).isEmpty();
        assertThat(errors.toByteArray()).isEmpty();
    }

    /**
     * Requires fatal to throw RuntimeException with exact FATAL-prefixed diagnostic.
     */
    @Test
    void fatalThrowsWithTheFatalPrefix() {
        assertThatThrownBy(() -> LogManager.fatal("broken"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("[FATAL] broken");
    }
}
