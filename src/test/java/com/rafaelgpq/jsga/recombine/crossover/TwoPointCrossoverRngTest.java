package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exact packed two-point crossover regression with scripted boundaries, padding, parent ownership and stream isolation.
 */
class TwoPointCrossoverRngTest {

    /**
     * Thirteen logical bits, requiring two bytes with three unused bits.
     */
    private static final int GENE_LENGTH = 13;

    /**
     * Checks literal segment exchange, bounds and two integer draws on distinct parent genomes, without modifying parents.
     */
    @Test
    void injectedGeneratorDeterminesSegmentOffspringAndDrawConsumption() {
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
        byte[] originalFirst = parents.get(0).getGene().clone();
        byte[] originalSecond = parents.get(1).getGene().clone();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{3, 8});

        Individual[] children = new TwoPointCrossover(GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertRequestedBounds(14, 13);
        random.assertIntConsumption(2);
        random.assertDoubleConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0xf8, (byte) 0x01);
        assertThat(children[1].getGene()).containsExactly((byte) 0x07, (byte) 0x1e);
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
     * Checks reversed and equal raw draw mappings produce the expected ordered segment without resampling.
     */
    @Test
    void reversedAndEqualRawDrawsMapToTheSameOrderedSegment() {
        // x2 < x1: segment is [2, 6)
        Population reversed = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
        ScriptedRandomGenerator reversedRandom = new ScriptedRandomGenerator(new double[0], new int[]{6, 2});
        Individual[] reversedChildren = new TwoPointCrossover(GENE_LENGTH, reversedRandom)
                .crossover(reversed.get(0), reversed.get(1));
        reversedRandom.assertRequestedBounds(14, 13);
        assertThat(reversedChildren[0].getGene()).containsExactly((byte) 0x3c, (byte) 0x00);
        assertThat(reversedChildren[1].getGene()).containsExactly((byte) 0xc3, (byte) 0x1f);

        // x2 == x1 before adjustment: x2 becomes x1 + 1, so segment is [4, 5)
        Population equal = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
        ScriptedRandomGenerator equalRandom = new ScriptedRandomGenerator(new double[0], new int[]{4, 4});
        Individual[] equalChildren = new TwoPointCrossover(GENE_LENGTH, equalRandom)
                .crossover(equal.get(0), equal.get(1));
        equalRandom.assertRequestedBounds(14, 13);
        assertThat(equalChildren[0].getGene()).containsExactly((byte) 0x10, (byte) 0x00);
        assertThat(equalChildren[1].getGene()).containsExactly((byte) 0xef, (byte) 0x1f);
    }

    /**
     * Exercises extreme endpoint cuts and one-locus crossover with exact integer bounds and two draws.
     */
    @Test
    void endpointCutsAndSingletonUseExactBoundsAndTwoDraws() {
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});

        // Empty prefix: x1 = 0, x2 = 1 -> segment [0, 1) is the only swap.
        ScriptedRandomGenerator lowEnd = new ScriptedRandomGenerator(new double[0], new int[]{0, 0});
        Individual[] low = new TwoPointCrossover(GENE_LENGTH, lowEnd).crossover(parents.get(0), parents.get(1));
        lowEnd.assertRequestedBounds(14, 13);
        assertThat(low[0].getGene()).containsExactly((byte) 0x01, (byte) 0x00);
        assertThat(low[1].getGene()).containsExactly((byte) 0xfe, (byte) 0x1f);

        // Full span: x1 = 0, raw x2 = 12 >= x1 so it increments to 13, giving segment [0, 13).
        ScriptedRandomGenerator fullSpan = new ScriptedRandomGenerator(new double[0], new int[]{0, 12});
        Individual[] full = new TwoPointCrossover(GENE_LENGTH, fullSpan).crossover(parents.get(0), parents.get(1));
        fullSpan.assertRequestedBounds(14, 13);
        assertThat(full[0].getGene()).containsExactly((byte) 0xff, (byte) 0x1f);
        assertThat(full[1].getGene()).containsExactly((byte) 0x00, (byte) 0x00);

        Population single = parents(1, new byte[]{0b1}, new byte[]{0b0});
        ScriptedRandomGenerator singleton = new ScriptedRandomGenerator(new double[0], new int[]{1, 0});
        Individual[] one = new TwoPointCrossover(1, singleton).crossover(single.get(0), single.get(1));
        singleton.assertRequestedBounds(2, 1);
        singleton.assertIntConsumption(2);
        assertThat(one[0].getGene()).containsExactly((byte) 0b0);
        assertThat(one[1].getGene()).containsExactly((byte) 0b1);
    }

    /**
     * Rejects null streams, invalid lengths and malformed parents before consuming randomness.
     */
    @Test
    void invalidInputsAreRejectedWithoutConsumingRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{0, 0});

        assertThatThrownBy(() -> new TwoPointCrossover(1, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new TwoPointCrossover(0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TwoPointCrossover(-3, random))
                .isInstanceOf(IllegalArgumentException.class);

        random.assertIntConsumption(0);
        random.assertDoubleConsumption(0);
    }

    /**
     * Runs the injected path under different global seeds, compares offspring and checks global state isolation; restores prior global state.
     */
    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void injectedPathIgnoresGlobalGeneratorState() {
        List<byte[]> firstGenes = new ArrayList<>();
        for (long globalSeed : new long[]{1001L, 2002L}) {
            long[] before = RandomUtils.snapshot();
            try {
                RandomUtils.initialize(globalSeed);
                Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
                TwoPointCrossover crossover = new TwoPointCrossover(GENE_LENGTH,
                        new ScriptedRandomGenerator(new double[0], new int[]{3, 8}));
                long[] globalBefore = RandomUtils.snapshot();

                Individual[] children = crossover.crossover(parents.get(0), parents.get(1));

                assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
                assertThat(children[0].getGene()).containsExactly((byte) 0xf8, (byte) 0x01);
                firstGenes.add(children[0].getGene());
            } finally {
                RandomUtils.restore(before);
            }
        }
        assertThat(firstGenes.get(0)).containsExactly(firstGenes.get(1));
    }

    /**
     * Creates a legacy operator before reseeding and compares each subsequent run against an independent seeded stream.
     */
    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns() {
        long[] before = RandomUtils.snapshot();
        try {
            Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
            TwoPointCrossover legacy = new TwoPointCrossover(GENE_LENGTH);

            for (long seed : new long[]{7L, 8L}) {
                RandomUtils.initialize(seed);
                StatefulRandom reference = new StatefulRandom(seed);
                int x1 = reference.nextInt(GENE_LENGTH + 1);
                int x2 = reference.nextInt(GENE_LENGTH);
                if (x2 >= x1) {
                    x2++;
                }
                int start = Math.min(x1, x2);
                int end = Math.max(x1, x2);

                Individual[] children = legacy.crossover(parents.get(0), parents.get(1));

                assertThat(children[0].getGene()).containsExactly(
                        childGene(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f},
                                i -> i >= start && i < end));
                assertThat(children[1].getGene()).containsExactly(
                        childGene(GENE_LENGTH, new byte[]{(byte) 0xff, 0x1f}, new byte[]{0x00, 0x00},
                                i -> i >= start && i < end));
                assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());
            }
        } finally {
            RandomUtils.restore(before);
        }
    }

    /**
     * Constructs an independent bitwise oracle selecting the tail source only for matching logical indices.
     * @param geneLength logical width
     * @param head first source bytes
     * @param tail second source bytes
     * @param fromTail source-selection predicate
     * @return packed expected offspring
     */
    static byte[] childGene(int geneLength, byte[] head, byte[] tail, java.util.function.IntPredicate fromTail) {
        byte[] child = new byte[(geneLength + 7) / 8];
        for (int bit = 0; bit < geneLength; bit++) {
            byte[] source = fromTail.test(bit) ? tail : head;
            int value = (source[bit / 8] >>> (bit % 8)) & 1;
            child[bit / 8] |= (byte) (value << (bit % 8));
        }
        return child;
    }

    /**
     * Creates a two-member population with the supplied packed genomes.
     * @param geneLength logical width
     * @param first first genome
     * @param second second genome
     * @return parent fixture
     */
    private static Population parents(int geneLength, byte[] first, byte[] second) {
        Population population = PopulationFactory.create(2, geneLength);
        setIndividual(population.get(0), first);
        setIndividual(population.get(1), second);
        return population;
    }

    /**
     * Assigns genome and clean zero fitness for a parent.
     * @param individual fixture member
     * @param gene packed bytes
     */
    private static void setIndividual(Individual individual, byte[] gene) {
        individual.setGene(gene);
        individual.setFitness(0.0);
        individual.setNeedsEvaluation(false);
    }
}
