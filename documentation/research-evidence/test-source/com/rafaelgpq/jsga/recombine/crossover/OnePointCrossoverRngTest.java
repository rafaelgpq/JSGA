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

class OnePointCrossoverRngTest {

    private static final int GENE_LENGTH = 13;

    @Test
    void injectedGeneratorDeterminesCutOffspringAndDrawConsumption() {
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
        byte[] originalFirst = parents.get(0).getGene().clone();
        byte[] originalSecond = parents.get(1).getGene().clone();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{4});

        Individual[] children = new OnePointCrossover(GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertRequestedBounds(12);
        random.assertIntConsumption(1);
        random.assertDoubleConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0xe0, (byte) 0x1f);
        assertThat(children[1].getGene()).containsExactly((byte) 0x1f, (byte) 0x00);
        assertThat(parents.get(0).getGene()).containsExactly(originalFirst);
        assertThat(parents.get(1).getGene()).containsExactly(originalSecond);
        assertThat(parents.get(0).needsEvaluation()).isFalse();
        assertThat(parents.get(1).needsEvaluation()).isFalse();
        assertThat(children[0]).isNotSameAs(parents.get(0));
        assertThat(children[1]).isNotSameAs(parents.get(1));
        assertThat(children[0].getGene()).isNotSameAs(parents.get(0).getGene());
        assertThat(children[1].getGene()).isNotSameAs(parents.get(1).getGene());
        assertThat(children[0].needsEvaluation()).isTrue();
        assertThat(children[1].needsEvaluation()).isTrue();
        assertThat(children[0].getGene()[1] & 0b11100000).isZero();
        assertThat(children[1].getGene()[1] & 0b11100000).isZero();
    }

    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void injectedPathIgnoresGlobalGeneratorState() {
        List<byte[]> firstGenes = new ArrayList<>();
        for (long globalSeed : new long[]{1001L, 2002L}) {
            long[] before = RandomUtils.snapshot();
            try {
                RandomUtils.initialize(globalSeed);
                Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
                OnePointCrossover crossover = new OnePointCrossover(GENE_LENGTH,
                        new ScriptedRandomGenerator(new double[0], new int[]{4}));
                long[] globalBefore = RandomUtils.snapshot();

                Individual[] children = crossover.crossover(parents.get(0), parents.get(1));

                assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
                assertThat(children[0].getGene()).containsExactly((byte) 0xe0, (byte) 0x1f);
                assertThat(children[1].getGene()).containsExactly((byte) 0x1f, (byte) 0x00);
                firstGenes.add(children[0].getGene());
            } finally {
                RandomUtils.restore(before);
            }
        }
        assertThat(firstGenes.get(0)).containsExactly(firstGenes.get(1));
    }

    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns() {
        long[] before = RandomUtils.snapshot();
        try {
            Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
            OnePointCrossover legacy = new OnePointCrossover(GENE_LENGTH);

            for (long seed : new long[]{7L, 8L}) {
                RandomUtils.initialize(seed);
                StatefulRandom reference = new StatefulRandom(seed);
                int cut = 1 + reference.nextInt(GENE_LENGTH - 1);

                Individual[] children = legacy.crossover(parents.get(0), parents.get(1));

                assertThat(children[0].getGene()).containsExactly(expectedChild1(cut));
                assertThat(children[1].getGene()).containsExactly(expectedChild2(cut));
                assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());
            }
        } finally {
            RandomUtils.restore(before);
        }
    }

    @Test
    void singletonLengthReturnsUnchangedCleanOffspringWithoutDraws() {
        Population parents = parents(1, new byte[]{0b1}, new byte[]{0b0});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);

        Individual[] children = new OnePointCrossover(1, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertIntConsumption(0);
        random.assertDoubleConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0b1);
        assertThat(children[1].getGene()).containsExactly((byte) 0b0);
        assertThat(children[0]).isNotSameAs(parents.get(0));
        assertThat(children[0].needsEvaluation()).isFalse();
    }

    @Test
    void lengthTwoAndBoundaryCutsUseExactValidScriptedValues() {
        Population two = parents(2, new byte[]{0b01}, new byte[]{0b10});
        ScriptedRandomGenerator oneBound = new ScriptedRandomGenerator(new double[0], new int[]{0});
        Individual[] twoChildren = new OnePointCrossover(2, oneBound).crossover(two.get(0), two.get(1));
        oneBound.assertRequestedBounds(1);
        assertThat(twoChildren[0].getGene()).containsExactly((byte) 0b11);
        assertThat(twoChildren[1].getGene()).containsExactly((byte) 0b00);

        Population thirteen = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
        ScriptedRandomGenerator lowCut = new ScriptedRandomGenerator(new double[0], new int[]{0});
        Individual[] low = new OnePointCrossover(GENE_LENGTH, lowCut).crossover(thirteen.get(0), thirteen.get(1));
        lowCut.assertRequestedBounds(12);
        assertThat(low[0].getGene()).containsExactly((byte) 0xfe, (byte) 0x1f);
        assertThat(low[1].getGene()).containsExactly((byte) 0x01, (byte) 0x00);

        ScriptedRandomGenerator highCut = new ScriptedRandomGenerator(new double[0], new int[]{11});
        Individual[] high = new OnePointCrossover(GENE_LENGTH, highCut).crossover(thirteen.get(0), thirteen.get(1));
        highCut.assertRequestedBounds(12);
        assertThat(high[0].getGene()).containsExactly((byte) 0x00, (byte) 0x10);
        assertThat(high[1].getGene()).containsExactly((byte) 0xff, (byte) 0x0f);
    }

    @Test
    void invalidInputsAreRejectedWithoutConsumingRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{0});

        assertThatThrownBy(() -> new OnePointCrossover(1, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new OnePointCrossover(0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OnePointCrossover(-3, random))
                .isInstanceOf(IllegalArgumentException.class);

        random.assertIntConsumption(0);
        random.assertDoubleConsumption(0);
    }

    private static byte[] expectedChild1(int cut) {
        return spliceFirstThenSecond(cut, new int[]{0x00, 0x00}, new int[]{0xff, 0x1f});
    }

    private static byte[] expectedChild2(int cut) {
        return spliceFirstThenSecond(cut, new int[]{0xff, 0x1f}, new int[]{0x00, 0x00});
    }

    private static byte[] spliceFirstThenSecond(int cut, int[] head, int[] tail) {
        byte[] child = new byte[2];
        for (int bit = 0; bit < GENE_LENGTH; bit++) {
            int[] source = bit < cut ? head : tail;
            int value = (source[bit / 8] >>> (bit % 8)) & 1;
            child[bit / 8] |= (byte) (value << (bit % 8));
        }
        return child;
    }

    private static Population parents(int geneLength, byte[] first, byte[] second) {
        Population population = PopulationFactory.create(2, geneLength);
        setIndividual(population.get(0), first);
        setIndividual(population.get(1), second);
        return population;
    }

    private static void setIndividual(Individual individual, byte[] gene) {
        individual.setGene(gene);
        individual.setFitness(0.0);
        individual.setNeedsEvaluation(false);
    }
}
