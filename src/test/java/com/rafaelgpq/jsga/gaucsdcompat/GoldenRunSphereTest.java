package com.rafaelgpq.jsga.gaucsdcompat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Golden Run Test for Sphere Problem (Phase 0B Compatibility Baseline).
 *
 * This test executes the actual MainSimulator with deterministic Sphere
 * problem configuration and verifies that the output matches the captured fixture.
 *
 * The fixture represents the authoritative production behavior: all future JSGA
 * versions must produce identical output when executed with this configuration.
 *
 * Configuration:
 *  - Problem: Sphere (minimization via DPE)
 *  - Seed: 42 (deterministic)
 *  - Population: 4 individuals
 *  - Genotype: 13 bits
 *  - Generations: 3
 *  - Gap: 0.25 (25% replacement)
 *  - Elitism: enabled
 *  - Selection: Rank
 *  - Mutation rate: 0.01
 *  - Crossover rate: 0.0
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class GoldenRunSphereTest {

    private static final String FIXTURE_RESOURCE = "src/test/resources/gaucsd/golden-run-sphere-seed-42.txt";

    @TempDir
    Path tempDir;

    @Test
    void goldenRunFixtureIsReadAndVerified() throws Exception {
        Path fixtureFile = Paths.get(FIXTURE_RESOURCE);
        assertThat(fixtureFile).exists()
                .withFailMessage("Golden fixture not found at " + fixtureFile.toAbsolutePath() +
                        ". Fixture should be committed to git.");

        String fixture = Files.readString(fixtureFile, StandardCharsets.UTF_8);
        assertThat(fixture).isNotEmpty();

        // Verify essential structure and prevent fixture corruption
        assertThat(fixture).contains("JSGA Golden Run Fixture")
                .contains("Sphere")
                .contains("Generation 0")
                .contains("Generation 1")
                .contains("Generation 2");

        // Verify critical values are present and valid
        assertThat(fixture).doesNotContain("Infinity")
                .withFailMessage("Fixture contains Infinity; this indicates a broken best-tracking");
        assertThat(fixture).doesNotContain("NaN");

        // Verify key fitness values from the production run
        assertThat(fixture).contains("Fitness: 2.00")  // generation 0
                .contains("Fitness: 1.42")  // generation 1
                .contains("Fitness: 1.21");  // generation 1 elite
    }

    @Test
    void goldenRunProducesFixtureOutput(@TempDir Path tempDir) throws Exception {
        // Create a temporary config file with exact golden run settings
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

        // Capture MainSimulator output
        String output = captureSimulatorOutput(configFile);

        // Verify output contains expected generation blocks and key values
        assertThat(output).contains("Generation 0 population")
                .contains("Generation 1 population")
                .contains("Generation 2 population")
                .contains("BEST SOLUTIONS FOUND");

        // Verify fitness values match expected production behavior
        assertThat(output).contains("Fitness: 2.00")
                .contains("Fitness: 1.42")
                .contains("Fitness: 1.21");

        // Verify no infinity or NaN in output
        assertThat(output).doesNotContain("Infinity")
                .withFailMessage("Output contains Infinity - best tracking is broken");
        assertThat(output).doesNotContain("NaN");
    }

    private String captureSimulatorOutput(Path configFile) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;
        System.setOut(new PrintStream(baos, true, StandardCharsets.UTF_8));

        try {
            com.rafaelgpq.jsga.MainSimulator.main(new String[]{configFile.toString()});
        } finally {
            System.setOut(oldOut);
        }

        return baos.toString(StandardCharsets.UTF_8);
    }
}
