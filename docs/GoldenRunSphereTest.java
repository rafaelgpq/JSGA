package com.rafaelgpq.jsga.gaucsdcompat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Golden Run Test for Sphere Problem (Phase 0B Compatibility Baseline).
 *
 * This test executes the actual MainSimulator with deterministic Sphere
 * problem configuration and verifies that the produced canonical state
 * exactly matches the expected fixture.
 *
 * The fixture represents the authoritative production behavior: all future JSGA
 * versions must produce identical output when executed with this configuration.
 *
 * Configuration:
 *  - Problem: Sphere (minimization via DPE)
 *  - Seed: 42 (deterministic)
 *  - Population: 4 individuals
 *  - Genotype: 13 bits
 *  - Generations: 3 (snapshots 0, 1, 2)
 *  - Gap: 0.25 (25% replacement)
 *  - Elitism: enabled
 *  - Selection: Rank
 *  - Mutation rate: 0.01
 *  - Crossover rate: 0.0
 *  - DPE: enabled (positions 7,13; factors 0.1,0.1)
 *
 * Evidence:
 * - Exact byte-for-byte canonical state comparison after normalizing line endings
 * - Production code uses Locale.ROOT for all numeric output (locale stability verified)
 * - Fixture corruption (field changes) causes test failure
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class GoldenRunSphereTest {

    private static final String FIXTURE_CLASSPATH = "/gaucsd/golden-run-sphere-seed-42.txt";

    /**
     * Main regression test: actual production state must exactly equal expected fixture.
     *
     * This is the single authoritative golden run test. It:
     * 1. Loads expected fixture from classpath resource (Locale.ROOT format)
     * 2. Executes real MainSimulator with deterministic config
     * 3. Produces canonical UTF-8 representation of actual state
     * 4. Compares actual == expected with exact equality (after normalizing line endings)
     * 5. Fails if any field is changed
     *
     * This test runs with Locale.ROOT (production uses Locale.ROOT for all output).
     */
    @Test
    void goldenRunProducesExactFixtureOutput(@TempDir Path tempDir) throws Exception {
        String expectedCanonical = readFixture();
        assertThat(expectedCanonical)
                .as("golden fixture from classpath")
                .isNotEmpty();

        Locale previousLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.ROOT);

            String actualCanonical = runMainSimulatorAndCaptureCanonical(tempDir);

            // Exact equality: complete canonical state must match
            assertThat(actualCanonical)
                    .as("actual production canonical state matches expected fixture exactly")
                    .isEqualTo(expectedCanonical);

        } finally {
            Locale.setDefault(previousLocale);
        }
    }

    private String readFixture() throws IOException {
        try (InputStream input = GoldenRunSphereTest.class
                .getResourceAsStream(FIXTURE_CLASSPATH)) {
            assertThat(input)
                    .as("golden fixture from classpath: " + FIXTURE_CLASSPATH)
                    .isNotNull();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("\r\n", "\n");  // Normalize line endings
        }
    }

    private String runMainSimulatorAndCaptureCanonical(Path tempDir) throws Exception {
        Properties config = new Properties();
        config.setProperty("population.size", "4");
        config.setProperty("gene.length", "13");
        config.setProperty("max.generations", "3");
        config.setProperty("seed", "42");
        config.setProperty("problem", "com.rafaelgpq.jsga.problem.SphereProblem");
        config.setProperty("initialization.type", "manual");
        config.setProperty("initialization.genes",
                "0000000000000,1111111111111,0101010101010,1010101010101");
        config.setProperty("selection.type", "rank");
        config.setProperty("mutation.rate", "0.01");
        config.setProperty("crossover.rate", "0.0");
        config.setProperty("gap.size", "0.25");
        config.setProperty("elitism.enabled", "true");
        config.setProperty("convergence.enabled", "false");
        config.setProperty("termination.done.enabled", "false");
        config.setProperty("dpe.enabled", "true");
        config.setProperty("dpe.positions", "7,13");
        config.setProperty("dpe.factors", "0.1,0.1");
        config.setProperty("dpe.bases", "-1,-1");

        Path configFile = tempDir.resolve("golden-run.properties");
        try (var writer = Files.newBufferedWriter(configFile)) {
            config.store(writer, "Golden run configuration");
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;
        System.setOut(new PrintStream(baos, true, StandardCharsets.UTF_8));

        try {
            com.rafaelgpq.jsga.MainSimulator.main(new String[]{configFile.toString()});
        } finally {
            System.setOut(oldOut);
        }

        String output = baos.toString(StandardCharsets.UTF_8);
        return output.replace("\r\n", "\n");  // Normalize line endings
    }
}
