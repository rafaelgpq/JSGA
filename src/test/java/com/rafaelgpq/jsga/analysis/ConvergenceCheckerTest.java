package com.rafaelgpq.jsga.analysis;

import com.rafaelgpq.jsga.makers.SimplePopulationMaker;
import com.rafaelgpq.jsga.model.Population;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests allele-level convergence, majority frequency, disabled and empty analysis, configuration validation and fitness-stagnation termination separately.
 */
class ConvergenceCheckerTest {

    /**
     * For three specified eight-bit genomes requires exactly one fixed and one converged locus, with bias in the unit interval.
     */
    @Test
    void analyze_ShouldIdentifyLostAndConvergedBits() {
        // Bit 0 is fixed at 1; each other bit occurs as both 0 and 1.
        byte[] gene1 = {(byte) 0b00000001};
        byte[] gene2 = {(byte) 0b11111111};
        byte[] gene3 = {(byte) 0b01010101};
        Population population = SimplePopulationMaker.createPopulationWithGenes(List.of(gene1, gene2, gene3));

        ConvergenceChecker checker = new ConvergenceChecker(8, 0, true, 5);
        checker.analyze(population);

        assertThat(checker.getLostBits()).isEqualTo(1);
        assertThat(checker.getConvergedBits()).isEqualTo(1);
        assertThat(checker.getBias()).isBetween(0.0, 1.0);
    }

    /**
     * For three identical all-one genomes requires eight lost and eight converged loci and bias one.
     */
    @Test
    void analyze_ShouldHandleFullyConvergedPopulation() {
        byte[] gene = {(byte) 0b11111111}; // All bits 1
        Population population = SimplePopulationMaker.createPopulationWithGenes(List.of(gene, gene, gene));

        ConvergenceChecker checker = new ConvergenceChecker(8, 1, true, 5);
        checker.analyze(population);

        assertThat(checker.getLostBits()).isEqualTo(8); // All bits converged
        assertThat(checker.getConvergedBits()).isEqualTo(8);
        assertThat(checker.getBias()).isEqualTo(1.0);
    }

    /**
     * For complementary all-zero and all-one genomes requires no lost or converged loci and majority frequency 0.5.
     */
    @Test
    void analyze_ShouldHandleNoConvergence() {
        byte[] gene1 = {(byte) 0b00000000};
        byte[] gene2 = {(byte) 0b11111111};
        Population population = SimplePopulationMaker.createPopulationWithGenes(List.of(gene1, gene2));

        ConvergenceChecker checker = new ConvergenceChecker(8, 0, true, 5);
        checker.analyze(population);

        assertThat(checker.getLostBits()).isEqualTo(0);
        assertThat(checker.getConvergedBits()).isEqualTo(0);
        assertThat(checker.getBias()).isEqualTo(0.5);
    }

    /**
     * Disables analysis on identical members and requires zero lost/converged counts and zero bias.
     */
    @Test
    void analyze_ShouldSkipIfDisabled() {
        byte[] gene = {(byte) 0b11111111};
        Population population = SimplePopulationMaker.createPopulationWithGenes(List.of(gene, gene));

        ConvergenceChecker checker = new ConvergenceChecker(8, 1, false, 5);
        checker.analyze(population);

        assertThat(checker.getLostBits()).isEqualTo(0);
        assertThat(checker.getConvergedBits()).isEqualTo(0);
        assertThat(checker.getBias()).isEqualTo(0.0);
    }

    /**
     * Requires empty-population metrics zero and 128 lost loci for two identical 128-bit zero genomes.
     */
    @Test
    void analyze_ShouldHandleEdgeCases() {
        // An empty population has no measured or converged loci.
        ConvergenceChecker checker = new ConvergenceChecker(8, 1, true, 5);
        Population emptyPopulation = SimplePopulationMaker.createPopulationWithGenes(List.of());
        checker.analyze(emptyPopulation);
        assertThat(checker.getLostBits()).isEqualTo(0);
        assertThat(checker.getConvergedBits()).isEqualTo(0);
        assertThat(checker.getBias()).isEqualTo(0.0);

        // Edge case: Large gene length
        byte[] largeGene = new byte[16]; // 128 bits, all 0
        Population largeGenePopulation = SimplePopulationMaker.createPopulationWithGenes(List.of(largeGene, largeGene));
        ConvergenceChecker largeChecker = new ConvergenceChecker(128, 1, true, 5);
        largeChecker.analyze(largeGenePopulation);
        assertThat(largeChecker.getLostBits()).isEqualTo(128);
    }

    /**
     * Requires a nine-bit checker to reject a one-byte member, with diagnostic identifying configured width.
     */
    @Test
    void analyzeRejectsPopulationWithGenesShorterThanConfiguredLength() {
        Population population = SimplePopulationMaker.createPopulationWithGenes(
                List.of(new byte[]{0}));
        ConvergenceChecker checker = new ConvergenceChecker(9, 0, true, 0);

        assertThatThrownBy(() -> checker.analyze(population))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("configured gene length 9");
    }

    /**
     * Rejects zero logical width, negative few threshold and negative minimum generations.
     */
    @Test
    void constructorRejectsInvalidConfiguration() {
        assertThatThrownBy(() -> new ConvergenceChecker(0, 0, true, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Gene length");
        assertThatThrownBy(() -> new ConvergenceChecker(8, -1, true, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Few threshold");
        assertThatThrownBy(() -> new ConvergenceChecker(8, 0, true, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Minimum generations");
    }

    /**
     * Requires null-population rejection with population diagnostic.
     */
    @Test
    void analyzeRejectsNullPopulation() {
        ConvergenceChecker checker = new ConvergenceChecker(8, 0, true, 0);

        assertThatThrownBy(() -> checker.analyze(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population");
    }

    /**
     * With constant fitness and threshold two stagnant generations requires false at generations zero and one, true at two; zero stagnation limit disables this termination path.
     */
    @Test
    void configuredStagnationThresholdControlsConvergenceAndZeroDisablesIt() {
        Population population = SimplePopulationMaker.createPopulationWithGenes(
                List.of(new byte[]{0}, new byte[]{0}));
        ConvergenceChecker checker = new ConvergenceChecker(8, 0, true, 0, 0.01, 2);

        assertThat(checker.hasConverged(population, 0)).isFalse();
        assertThat(checker.hasConverged(population, 1)).isFalse();
        assertThat(checker.hasConverged(population, 2)).isTrue();

        ConvergenceChecker disabled = new ConvergenceChecker(8, 0, true, 0, 0.01, 0);
        assertThat(disabled.hasConverged(population, 10)).isFalse();
    }

    /**
     * Rejects negative or NaN fitness threshold, negative stagnation limit, negative generation, null population and nonfinite fitness.
     */
    @Test
    void rejectsInvalidThresholdsGenerationsAndPopulationFitness() {
        assertThatThrownBy(() -> new ConvergenceChecker(8, 0, true, 0, -0.1, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("threshold");
        assertThatThrownBy(() -> new ConvergenceChecker(8, 0, true, 0, Double.NaN, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("threshold");
        assertThatThrownBy(() -> new ConvergenceChecker(8, 0, true, 0, 0.1, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("stagnant");
        ConvergenceChecker checker = new ConvergenceChecker(8, 0, true, 0, 0.1, 1);
        assertThatThrownBy(() -> checker.hasConverged(
                SimplePopulationMaker.createPopulationWithGenes(List.of(new byte[]{0})), -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Generation");
        assertThatThrownBy(() -> checker.hasConverged(null, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population");

        Population invalidFitness = SimplePopulationMaker.createPopulationWithGenes(List.of(new byte[]{0}));
        invalidFitness.get(0).setFitness(Double.NaN);
        assertThatThrownBy(() -> checker.hasConverged(invalidFitness, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
    }
}
