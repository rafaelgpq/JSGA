package com.rafaelgpq.jsga.track.impl;

import com.rafaelgpq.jsga.model.PopulationFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression fixture for optional CSV statistics logging: tests scalar minimization, accumulated values, disabled-file behavior and reported IO failures. It does not test restartable genetic checkpoints.
 */
class BasicStatsTrackerTest {

    /**
     * JUnit-managed temporary directory for isolated file creation.
     */
    @TempDir
    Path tempDir;

    /**
     * After one trial and offered fitness values 5, 3 and 4, requires best 3 and the exact CSV header and row 1,3.00000,8.00000,3.00000. Also checks output enabled and archival hook disabled.
     * @throws Exception if temporary-file operations fail
     */
    @Test
    void accumulatesBestAndWritesCsvRowsWhenLoggingEnabled() throws Exception {
        Path output = tempDir.resolve("stats.csv");
        BasicStatsTracker tracker = new BasicStatsTracker(true, output.toString());
        tracker.incrementTrials();
        tracker.updateBest(5.0);
        tracker.updateBest(3.0);
        tracker.updateBest(4.0);
        tracker.accumulateOnSum(8.0);
        tracker.accumulateOffSum(3.0);
        tracker.dumpCheckpoint();

        assertThat(tracker.getBest()).isEqualTo(3.0);
        assertThat(tracker.shouldDump()).isTrue();
        assertThat(tracker.shouldSaveBest()).isFalse();
        assertThat(Files.readAllLines(output)).containsExactly(
                "Trial,BestFitness,OnlineSum,OfflineSum", "1,3.00000,8.00000,3.00000");
    }

    /**
     * Requires disabled logging to leave the target absent while the best value still updates to -2. Exercises the no-op candidate-saving hook.
     * @throws Exception if temporary-file operations fail
     */
    @Test
    void disabledLoggingDoesNotCreateFilesOrDumpData() throws Exception {
        Path output = tempDir.resolve("disabled.csv");
        BasicStatsTracker tracker = new BasicStatsTracker(false, output.toString());
        tracker.incrementTrials();
        tracker.updateBest(-2.0);
        tracker.dumpCheckpoint();

        assertThat(tracker.shouldDump()).isFalse();
        assertThat(tracker.getBest()).isEqualTo(-2.0);
        assertThat(Files.exists(output)).isFalse();
        tracker.saveBest(PopulationFactory.create(1, 1).get(0));
    }

    /**
     * Uses a directory as a file destination to provoke both initialization and append failures. Captures standard error and checks both diagnostic messages; restores the original stream in finally.
     * @throws Exception if temporary-directory or capture operations fail
     */
    @Test
    void logsInitializationAndAppendFailuresWithoutThrowing() throws Exception {
        Path directory = Files.createDirectory(tempDir.resolve("is-a-directory"));
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream original = System.err;
        try (PrintStream capture = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            BasicStatsTracker tracker = new BasicStatsTracker(true, directory.toString());
            tracker.dumpCheckpoint();
        } finally {
            System.setErr(original);
        }

        assertThat(errors.toString(StandardCharsets.UTF_8))
                .contains("Failed to initialize output file")
                .contains("Failed to write checkpoint");
    }
}
