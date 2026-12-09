package com.rafaelgpq.jsga;

import org.assertj.core.util.Lists;
import com.rafaelgpq.jsga.makers.SimpleIndividualMaker;
import com.rafaelgpq.jsga.makers.SimplePopulationMaker;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Packed simulator entry-point regression tests for configuration precedence, termination, objective conventions and invalid inputs. Uses resource locks for stdout and the global RNG.
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class MainSimulatorTest {

    /**
     * Per-test directory for independent configuration fixtures.
     */
    @TempDir
    Path tempDir;

    /**
     * Requires minimization to choose index two from cached scores 10, 5 and 3.
     */
    @Test
    void getBestIndex_ShouldReturnIndexOfLowestFitness() {
        List<SimpleIndividual> individuals = Lists.newArrayList(
                SimpleIndividualMaker.makeSimpleIndividual("1111111111", 10d),
                SimpleIndividualMaker.makeSimpleIndividual("1001001101", 5d),
                SimpleIndividualMaker.makeSimpleIndividual("0100100100", 3d)
        );
        Population population = SimplePopulationMaker.makeSimplePopulation(individuals);
        assertThat(MainSimulator.getBestIndex(population)).isEqualTo(2);
    }

    /**
     * Checks negative population-independent bit count: four set bits in the first byte and two in the second give score minus six.
     */
    @Test
    void countOnes_ShouldReturnNegativeCountOfOnes() {
        byte[] gene = {(byte) 0b11110000, (byte) 0b00000011};
        assertThat(MainSimulator.countOnes(gene)).isEqualTo(-6);
    }

    /**
     * Runs a manual two-member configuration at seed 42, checks the supplied size, width and initial genomes, requires generations zero and one with two evaluations each, and excludes generation two and the default population size.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void mainRunsFromTheSuppliedConfigurationAndHonorsTheGenerationCap() throws Exception {
        Path tempProps = tempDir.resolve("custom.properties");
        try (PrintWriter writer = new PrintWriter(tempProps.toFile())) {
            writer.println("population.size=2");
            writer.println("gene.length=8");
            writer.println("max.generations=2");
            writer.println("mutation.rate=0");
            writer.println("crossover.rate=0.9");
            writer.println("elitism.enabled=true");
            writer.println("seed=42");
            writer.println("initialization.type=manual");
            writer.println("initialization.genes=00000000,11111111");
            writer.println("trace=true");
        }

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try (PrintStream capture = new PrintStream(outContent, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            MainSimulator.main(new String[]{tempProps.toString()});
        } finally {
            System.setOut(originalOut);
        }

        String output = outContent.toString(StandardCharsets.UTF_8);
        assertThat(output)
                .contains("Population Size = 2")
                .contains("Gene Length = 8")
                .contains("Initialization  = manual")
                .contains("[0] 00000000")
                .contains("[1] 11111111")
                .contains("Gen 0, Evaluations 2")
                .contains("Gen 1, Evaluations 2")
                .contains("Random Seed     = 42")
                .doesNotContain("Gen 2,")
                .doesNotContain("Population Size = 50");
    }

    /**
     * Uses a two-evaluation limit and requires termination immediately after the initial generation, without generation one.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void mainStopsAtConfiguredObjectiveEvaluationLimit() throws Exception {
        Path tempProps = tempDir.resolve("trial-limit.properties");
        try (PrintWriter writer = new PrintWriter(tempProps.toFile())) {
            writer.println("population.size=2");
            writer.println("gene.length=8");
            writer.println("max.generations=5");
            writer.println("mutation.rate=0");
            writer.println("crossover.rate=0");
            writer.println("elitism.enabled=false");
            writer.println("selection.type=rank");
            writer.println("initialization.type=manual");
            writer.println("initialization.genes=00000000,11111111");
            writer.println("termination.trial_limit=2");
            writer.println("termination.stagnation.generations=0");
            writer.println("convergence.enabled=false");
            writer.println("trace=true");
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            MainSimulator.main(new String[]{tempProps.toString()});
        } finally {
            System.setOut(originalOut);
        }

        String outputText = output.toString(StandardCharsets.UTF_8);
        assertThat(outputText)
                .contains("Gen 0, Evaluations 2")
                .contains("Done termination condition met at generation 0")
                .doesNotContain("Gen 1,");
    }

    /**
     * Compares identical nonvarying populations with stagnation stopping enabled and disabled: stopping at generation two versus reaching generation four under the cap of five.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void mainStopsAfterConfiguredStagnationAndAllowsDisablingEarlyTermination() throws Exception {
        Path stoppingConfig = tempDir.resolve("stagnation.properties");
        writeTerminationProperties(stoppingConfig, true, 2);
        String stoppingOutput = runAndCapture(stoppingConfig);
        assertThat(stoppingOutput)
                .contains("Done termination condition met at generation 2")
                .doesNotContain("Gen 3,");

        Path nonStoppingConfig = tempDir.resolve("termination-disabled.properties");
        writeTerminationProperties(nonStoppingConfig, false, 2);
        String nonStoppingOutput = runAndCapture(nonStoppingConfig);
        assertThat(nonStoppingOutput)
                .doesNotContain("Done termination condition met")
                .contains("Gen 4, Evaluations 2")
                .doesNotContain("Gen 5,");
    }

    /**
     * Requires a zero-sized population configuration to fail with an explanatory exception before printing any stdout.
     * @throws Exception if fixture I/O fails
     */
    @Test
    void mainRejectsInvalidConfigurationBeforePrintingOrStartingTheRun() throws Exception {
        Path tempProps = tempDir.resolve("invalid.properties");
        try (PrintWriter writer = new PrintWriter(tempProps.toFile())) {
            writer.println("population.size=0");
        }

        PrintStream originalOut = System.out;
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(outContent, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            assertThatThrownBy(() -> MainSimulator.main(new String[]{tempProps.toString()}))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("population.size");
        } finally {
            System.setOut(originalOut);
        }
        assertThat(outContent.toByteArray()).isEmpty();
    }

    /**
     * Requires two configuration path arguments to be rejected with usage guidance.
     */
    @Test
    void mainRejectsMoreThanOneConfigurationPath() {
        assertThatThrownBy(() -> MainSimulator.main(new String[]{"one.properties", "two.properties"}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Usage");
    }

    /**
     * Requires empty or null populations and a NaN cached fitness to be rejected with descriptive validation errors.
     */
    @Test
    void getBestIndexRejectsEmptyAndNullPopulationsAndNonFiniteFitness() {
        Population emptyPopulation = SimplePopulationMaker.makeSimplePopulation(List.of());
        assertThatThrownBy(() -> MainSimulator.getBestIndex(emptyPopulation))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty population");
        assertThatThrownBy(() -> MainSimulator.getBestIndex(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population");

        List<SimpleIndividual> invalidIndividuals = List.of(
                SimpleIndividualMaker.makeSimpleIndividual("00000000", Double.NaN));
        assertThatThrownBy(() -> MainSimulator.getBestIndex(
                SimplePopulationMaker.makeSimplePopulation(invalidIndividuals)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
    }

    /**
     * Requires the only member of a singleton population to occupy the best index zero.
     */
    @Test
    void shouldHandleSingleIndividualPopulation() {
        List<SimpleIndividual> singleIndividual = Lists.newArrayList(
                SimpleIndividualMaker.makeSimpleIndividual("10101010", 7d)
        );
        Population population = SimplePopulationMaker.makeSimplePopulation(singleIndividual);
        assertThat(MainSimulator.getBestIndex(population)).isZero();
    }

    /**
     * Requires the lower negative score minus five to win over minus two at index one.
     */
    @Test
    void getBestIndexShouldSelectTheLowestOfNegativeFitnessValues() {
        List<SimpleIndividual> individualsWithNegativeFitness = Lists.newArrayList(
                SimpleIndividualMaker.makeSimpleIndividual("11110000", -2d),
                SimpleIndividualMaker.makeSimpleIndividual("00001111", -5d)

        );
        Population population = SimplePopulationMaker.makeSimplePopulation(individualsWithNegativeFitness);
        assertThat(MainSimulator.getBestIndex(population)).isEqualTo(1);
    }

    /**
     * Requires null packed genome input to fail with a descriptive illegal-argument exception.
     */
    @Test
    void countOnesRejectsNullGene() {
        assertThatThrownBy(() -> MainSimulator.countOnes(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Gene");
    }

    /**
     * Writes a five-generation manual nonvarying fixture with configurable done and stagnation settings, convergence disabled and tracing enabled.
     * @param path target properties file
     * @param enabled whether done termination is active
     * @param stagnationLimit generation count without improvement
     * @throws Exception if fixture I/O fails
     */
    private void writeTerminationProperties(Path path, boolean enabled, int stagnationLimit) throws Exception {
        try (PrintWriter writer = new PrintWriter(path.toFile())) {
            writer.println("population.size=2");
            writer.println("gene.length=8");
            writer.println("max.generations=5");
            writer.println("mutation.rate=0");
            writer.println("crossover.rate=0");
            writer.println("elitism.enabled=false");
            writer.println("selection.type=rank");
            writer.println("initialization.type=manual");
            writer.println("initialization.genes=00000000,00000000");
            writer.println("termination.done.enabled=" + enabled);
            writer.println("termination.trial_limit=0");
            writer.println("termination.stagnation.generations=" + stagnationLimit);
            writer.println("convergence.enabled=false");
            writer.println("trace=true");
        }
    }

    /**
     * Invokes the simulator and captures UTF-8 stdout, restoring the original stream even on failure.
     * @param configPath configuration to run
     * @return captured output
     * @throws Exception if execution fails
     */
    private String runAndCapture(Path configPath) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            MainSimulator.main(new String[]{configPath.toString()});
        } finally {
            System.setOut(originalOut);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
