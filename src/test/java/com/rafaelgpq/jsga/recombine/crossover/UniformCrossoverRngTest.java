package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression fixture for packed uniform crossover. Checks strict probability boundary, draw accounting, parent isolation, detached storage, canonical padding and reproducible global and injected streams.
 */
class UniformCrossoverRngTest {

    /**
     * Thirteen logical bits in two bytes with three unused high bits.
     */
    private static final int GENE_LENGTH = 13;
    /**
     * Scripted per-locus doubles spanning both sides of 0.5, including exact equality and zero.
     */
    private static final double[] SCRIPT = {
            0.1, 0.9, 0.49, 0.5, 0.0, 0.999, 0.25,
            0.75, 0.1, 0.6, 0.2, 0.8, 0.3
    };

    /**
     * Uses complementary 13-bit parents and the fixed script to require children 55 15 and AA 0A, 13 double draws and no integers. Checks unchanged clean parents, detached offspring storage, dirty children and zero padding.
     */
    @Test
    void injectedGeneratorDeterminesSwapsOffspringAndDrawConsumption() {
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
        byte[] originalFirst = parents.get(0).getGene().clone();
        byte[] originalSecond = parents.get(1).getGene().clone();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(SCRIPT, new int[0]);

        Individual[] children = new UniformCrossover(GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertDoubleConsumption(13);
        random.assertIntConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0x55, (byte) 0x15);
        assertThat(children[1].getGene()).containsExactly((byte) 0xaa, (byte) 0x0a);
        assertThat(parents.get(0).getGene()).containsExactly(originalFirst);
        assertThat(parents.get(1).getGene()).containsExactly(originalSecond);
        assertThat(parents.get(0).needsEvaluation()).isFalse();
        assertThat(parents.get(1).needsEvaluation()).isFalse();
        assertThat(children[0]).isNotSameAs(parents.get(0));
        assertThat(children[0].getGene()).isNotSameAs(parents.get(0).getGene());
        assertThat(children[1].getGene()).isNotSameAs(parents.get(1).getGene());
        assertThat(children[0].needsEvaluation()).isTrue();
        assertThat(children[1].needsEvaluation()).isTrue();
        assertThat(children[0].getGene()[1] & 0b11100000).isZero();
        assertThat(children[1].getGene()[1] & 0b11100000).isZero();
    }

    /**
     * Uses one-bit complementary parents and a draw of exactly 0.5; asserts no bit exchange and one double consumed.
     */
    @Test
    void drawEqualToHalfRetainsTheBit() {
        Population parents = parents(1, new byte[]{0b1}, new byte[]{0b0});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.5}, new int[0]);

        Individual[] children = new UniformCrossover(1, random).crossover(parents.get(0), parents.get(1));

        random.assertDoubleConsumption(1);
        assertThat(children[0].getGene()).containsExactly((byte) 0b1);
        assertThat(children[1].getGene()).containsExactly((byte) 0b0);
    }

    /**
     * Requires all 13 double draws even for identical parents and no integer draws; both output genomes remain unchanged.
     */
    @Test
    void identicalParentsStillConsumeOneDrawPerBit() {
        Population parents = parents(GENE_LENGTH, new byte[]{0x2a, 0x01}, new byte[]{0x2a, 0x01});
        double[] allSwap = new double[GENE_LENGTH];
        java.util.Arrays.fill(allSwap, 0.0);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(allSwap, new int[0]);

        Individual[] children = new UniformCrossover(GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertDoubleConsumption(GENE_LENGTH);
        random.assertIntConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0x2a, (byte) 0x01);
        assertThat(children[1].getGene()).containsExactly((byte) 0x2a, (byte) 0x01);
    }

    /**
     * Checks null RNG and nonpositive lengths are rejected at construction without consuming scripted draws.
     */
    @Test
    void invalidInputsAreRejectedWithoutConsumingRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1}, new int[0]);

        assertThatThrownBy(() -> new UniformCrossover(1, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new UniformCrossover(0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UniformCrossover(-3, random))
                .isInstanceOf(IllegalArgumentException.class);

        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Repeats the same scripted crossover under two different global seeds. Asserts the global snapshot is unchanged and first offspring bytes match both expected values and each other; restores original state.
     */
    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void injectedPathIgnoresGlobalGeneratorState() {
        byte[] first = null;
        for (long globalSeed : new long[]{1001L, 2002L}) {
            long[] before = RandomUtils.snapshot();
            try {
                RandomUtils.initialize(globalSeed);
                Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
                UniformCrossover crossover = new UniformCrossover(GENE_LENGTH,
                        new ScriptedRandomGenerator(SCRIPT, new int[0]));
                long[] globalBefore = RandomUtils.snapshot();

                Individual[] children = crossover.crossover(parents.get(0), parents.get(1));

                assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
                assertThat(children[0].getGene()).containsExactly((byte) 0x55, (byte) 0x15);
                if (first == null) {
                    first = children[0].getGene();
                } else {
                    assertThat(children[0].getGene()).containsExactly(first);
                }
            } finally {
                RandomUtils.restore(before);
            }
        }
    }

    /**
     * Constructs the legacy operator once, reseeds before each use, independently builds a swap mask for seeds 7 and 8, and compares both offspring and complete global random state.
     */
    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns() {
        long[] before = RandomUtils.snapshot();
        try {
            Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
            UniformCrossover legacy = new UniformCrossover(GENE_LENGTH);

            for (long seed : new long[]{7L, 8L}) {
                RandomUtils.initialize(seed);
                StatefulRandom reference = new StatefulRandom(seed);
                boolean[] swap = new boolean[GENE_LENGTH];
                for (int bit = 0; bit < GENE_LENGTH; bit++) {
                    swap[bit] = reference.nextDouble() < 0.5;
                }

                Individual[] children = legacy.crossover(parents.get(0), parents.get(1));

                assertThat(children[0].getGene()).containsExactly(
                        childGene(new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f}, swap));
                assertThat(children[1].getGene()).containsExactly(
                        childGene(new byte[]{(byte) 0xff, 0x1f}, new byte[]{0x00, 0x00}, swap));
                assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());
            }
        } finally {
            RandomUtils.restore(before);
        }
    }

    /**
     * Independent per-locus reference assembly selecting the source from a supplied boolean swap mask.
     * @param head original first source bytes
     * @param tail alternate source bytes
     * @param fromTail true where the alternate source is used
     * @return canonical two-byte child genome
     */
    private static byte[] childGene(byte[] head, byte[] tail, boolean[] fromTail) {
        byte[] child = new byte[(GENE_LENGTH + 7) / 8];
        for (int bit = 0; bit < GENE_LENGTH; bit++) {
            byte[] source = fromTail[bit] ? tail : head;
            int value = (source[bit / 8] >>> (bit % 8)) & 1;
            child[bit / 8] |= (byte) (value << (bit % 8));
        }
        return child;
    }

    /**
     * Creates two clean fixture parents with the supplied genome bytes.
     * @param geneLength logical bit count
     * @param first first genome
     * @param second second genome
     * @return two-slot population
     */
    private static Population parents(int geneLength, byte[] first, byte[] second) {
        Population population = PopulationFactory.create(2, geneLength);
        setIndividual(population.get(0), first);
        setIndividual(population.get(1), second);
        return population;
    }

    /**
     * Assigns fixture genome and zero cached fitness, then marks the individual clean.
     * @param individual existing fixture slot
     * @param gene packed genome
     */
    private static void setIndividual(Individual individual, byte[] gene) {
        individual.setGene(gene);
        individual.setFitness(0.0);
        individual.setNeedsEvaluation(false);
    }
}
