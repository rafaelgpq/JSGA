package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.track.BestSetManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks human-readable packed-genome, population and archive diagnostics, including empty structures.
 */
@ResourceLock(Resources.SYSTEM_OUT)
class DebugUtilsTest {

    /**
     * Requires correct logical-width rendering for partial and multiple bytes and checks comparison and generation output fragments for known scores.
     */
    @Test
    void rendersLogicalBitsAndPrintsGenerationComparisons() {
        Population previous = population(new byte[]{(byte) 0b10000101}, 3.0);
        Population next = population(new byte[]{0b00000011}, -1.0);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            DebugUtils.compareGenerations(previous, next);
            DebugUtils.printPopulation(previous, 7);
        } finally {
            System.setOut(original);
        }

        assertThat(DebugUtils.toBinaryString(new byte[]{(byte) 0b10000101}, 3)).isEqualTo("101");
        assertThat(DebugUtils.toBinaryString(new byte[]{0b00000001, 0b00000001}, 9))
                .isEqualTo("100000001");
        String report = output.toString(StandardCharsets.UTF_8);
        assertThat(report).contains("FROM 101 → TO 110", "fit: 3.00 → -1.00",
                "Generation 7 population", "[0] 101  Fitness: 3.00");
    }

    /**
     * Captures empty-population comparison and print calls and requires the report headings without failure.
     */
    @Test
    void handlesEmptyPopulationWhenPrintingOrComparing() {
        Population empty = PopulationFactory.create(0, 8);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            DebugUtils.compareGenerations(empty, empty);
            DebugUtils.printPopulation(empty, 0);
        } finally {
            System.setOut(original);
        }

        assertThat(output.toString(StandardCharsets.UTF_8))
                .contains("Comparison of Populations", "Generation 0 population");
    }

    /**
     * Saves candidates at scores -2 and -5 with known generation/trial provenance and checks the ranked report and overall best line.
     */
    @Test
    void printBestSetRendersRankedArchiveAndOverallChampion() {
        BestSetManager bestSet = new BestSetManager(5, true);
        Individual worse = individual(new byte[]{0b00000011}, -2.0);
        Individual better = individual(new byte[]{(byte) 0b10000101}, -5.0);
        bestSet.trySave(worse, 0, 10);
        bestSet.trySave(better, 1, 20);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            DebugUtils.printBestSet(bestSet);
        } finally {
            System.setOut(original);
        }

        String report = output.toString(StandardCharsets.UTF_8);
        assertThat(report).contains("BEST SOLUTIONS FOUND",
                "#1  101  Fitness: -5.000000  (generation 1, trial 20)",
                "#2  110  Fitness: -2.000000  (generation 0, trial 10)",
                "Overall best: 101  Fitness: -5.000000  (found at generation 1, trial 20)");
    }

    /**
     * Requires the archive heading and no-individuals message for an empty archive.
     */
    @Test
    void printBestSetHandlesAnEmptyArchive() {
        BestSetManager bestSet = new BestSetManager(5, true);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            DebugUtils.printBestSet(bestSet);
        } finally {
            System.setOut(original);
        }

        assertThat(output.toString(StandardCharsets.UTF_8))
                .contains("BEST SOLUTIONS FOUND", "(no individuals were recorded)");
    }

    /**
     * Builds a single-member population of logical width three with supplied packed bytes and fitness.
     * @param gene packed fixture
     * @param fitness adjusted score
     * @return test population
     */
    private static Population population(byte[] gene, double fitness) {
        Population population = PopulationFactory.create(1, 3);
        population.get(0).setGene(gene);
        population.get(0).setFitness(fitness);
        return population;
    }

    /**
     * Returns the member of a newly constructed one-member fixture.
     * @param gene packed fixture
     * @param fitness adjusted score
     * @return test individual
     */
    private static Individual individual(byte[] gene, double fitness) {
        Population population = population(gene, fitness);
        return population.get(0);
    }
}
