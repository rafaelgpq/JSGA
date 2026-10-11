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
 * - Locale.US is the canonical human-readable format; the fixture is authored in it
 * - Locale.GERMANY is a hostile regression environment only, not a supported output format
 * - Fixture corruption (field changes) causes test failure
 */
@ResourceLock(Resources.LOCALE)
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class GoldenRunSphereTest {

    private static final String FIXTURE_CLASSPATH = "/gaucsd/golden-run-sphere-seed-42.txt";

    /**
     * Main regression test: the complete production output must equal the fixture, and a
     * German-environment run must produce exactly the same output as the US run.
     *
     * Locale.US is the canonical human-readable format, and the fixture is authored in it.
     * Locale.GERMANY is a hostile regression environment only; it is not a supported output format.
     *
     * Each run executes the real MainSimulator with the golden configuration and captures the
     * complete System.out stream. The default locale and System.out are restored in finally blocks.
     */
    @Test
    void goldenRunProducesExactFixtureOutputInUsAndGermanLocales(@TempDir Path tempDir) throws Exception {
        String expectedCanonical = readFixture();
        assertThat(expectedCanonical)
                .as("golden fixture from classpath")
                .isNotEmpty();

        String usCanonical = runMainSimulatorAndCaptureCanonical(Locale.US, tempDir.resolve("us"));
        String germanCanonical = runMainSimulatorAndCaptureCanonical(Locale.GERMANY, tempDir.resolve("germany"));

        assertThat(germanCanonical)
                .as("complete output under a German environment must equal complete output under Locale.US")
                .isEqualTo(usCanonical);
        assertThat(usCanonical)
                .as("complete output under Locale.US matches the golden fixture exactly")
                .isEqualTo(expectedCanonical);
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

    private String runMainSimulatorAndCaptureCanonical(Locale locale, Path runDir) throws Exception {
        Files.createDirectories(runDir);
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

        Path configFile = runDir.resolve("golden-run.properties");
        try (var writer = Files.newBufferedWriter(configFile)) {
            config.store(writer, "Golden run configuration");
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Locale previousLocale = Locale.getDefault();
        PrintStream oldOut = System.out;
        try {
            Locale.setDefault(locale);
            System.setOut(new PrintStream(baos, true, StandardCharsets.UTF_8));
            com.rafaelgpq.jsga.MainSimulator.main(new String[]{configFile.toString()});
        } finally {
            System.setOut(oldOut);
            Locale.setDefault(previousLocale);
        }

        String output = baos.toString(StandardCharsets.UTF_8);
        return output.replace("\r\n", "\n");  // Normalize line endings
    }
}
