package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MutationFactoryRngTest {

    @Test
    void bitFlipForwardsSuppliedGeneratorAndDrawsPerBit() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{
                0.1, 0.9, 0.49, 0.5, 0.0, 0.999, 0.25,
                0.75, 0.1, 0.6, 0.2, 0.8, 0.3}, new int[0]);

        Individual mutated = MutationFactory.create(" BitFlip ", 0.5, 13, false, random)
                .mutate(individual(13, new byte[]{0, 0}));

        assertThat(mutated.getGene()).containsExactly((byte) 0x55, (byte) 0x15);
        random.assertDoubleConsumption(13);
        random.assertIntConsumption(0);
    }

    @Test
    void adaptiveFlagSelectsAdaptiveAndPlainBitFlipBehavior() {
        ScriptedRandomGenerator adaptive = new ScriptedRandomGenerator(
                new double[]{0.5, 0.4374, 0.4375, 0.1, 0.9}, new int[0]);
        Individual adaptiveResult = MutationFactory.create("adaptiveBitFlip", 0.25, 4, true, adaptive)
                .mutate(individual(4, new byte[]{0}));
        assertThat(adaptiveResult.getGene()).containsExactly((byte) 0x05);
        adaptive.assertDoubleConsumption(5);

        ScriptedRandomGenerator plain = new ScriptedRandomGenerator(
                new double[]{0.2, 0.9, 0.9, 0.9}, new int[0]);
        Individual plainResult = MutationFactory.create("adaptivebitflip", 0.25, 4, false, plain)
                .mutate(individual(4, new byte[]{0}));
        assertThat(plainResult.getGene()).containsExactly((byte) 0x01);
        plain.assertDoubleConsumption(4);
    }

    @Test
    void swapForwardsSuppliedGeneratorToIntegerDraws() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1}, new int[]{0, 11});

        Individual mutated = MutationFactory.create("SWAP", 0.5, 13, false, random)
                .mutate(individual(13, new byte[]{0x01, 0x00}));

        assertThat(mutated.getGene()).containsExactly((byte) 0x00, (byte) 0x10);
        random.assertDoubleConsumption(1);
        random.assertIntConsumption(2);
    }

    @Test
    void gaussianForwardsSuppliedGeneratorToGaussianDraws() {
        GaussianMutationRngTest.RecordingGaussianRandom random = new GaussianMutationRngTest.RecordingGaussianRandom(
                new double[]{0.0, 0.5, -0.5, 1.0, -2.0}, new double[]{0.39, 0.4});

        Individual mutated = MutationFactory.create("gaussian", 0.4, 5, false, random)
                .mutate(individual(5, new byte[]{0}));

        assertThat(mutated.getGene()).containsExactly((byte) 0x08);
        assertThat(random.events()).containsExactly("G", "G", "G", "G", "D", "G", "D");
    }

    @Test
    void invalidArgumentsRejectWithoutDrawingFromSuppliedGenerator() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);

        assertThatThrownBy(() -> MutationFactory.create("bitflip", 0.5, 13, false, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> MutationFactory.create(null, 0.5, 13, false, random))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> MutationFactory.create("unknown", 0.5, 13, false, random))
                .isInstanceOf(IllegalArgumentException.class);
        for (double badRate : new double[]{-0.1, 1.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThatThrownBy(() -> MutationFactory.create("swap", badRate, 13, false, random))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> MutationFactory.create("gaussian", 0.5, 0, false, random))
                .isInstanceOf(IllegalArgumentException.class);

        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void legacyFactoryOverloadIsLateBoundAcrossReseedAndRestore() {
        long[] before = RandomUtils.snapshot();
        try {
            Individual parent = individual(13, new byte[]{0, 0});
            Mutation legacy = MutationFactory.create("bitflip", 0.5, 13, false);

            RandomUtils.initialize(555L);
            StatefulRandom reference = new StatefulRandom(555L);
            byte[] expected = new byte[2];
            for (int bit = 0; bit < 13; bit++) {
                if (reference.nextDouble() < 0.5) {
                    expected[bit / 8] |= (byte) (1 << (bit % 8));
                }
            }
            assertThat(legacy.mutate(parent).getGene()).containsExactly(expected);
            assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());

            long[] afterRun = RandomUtils.snapshot();
            RandomUtils.restore(before);
            RandomUtils.initialize(555L);
            assertThat(legacy.mutate(parent).getGene()).containsExactly(expected);
            RandomUtils.restore(afterRun);
        } finally {
            RandomUtils.restore(before);
        }
    }

    private static Individual individual(int geneLength, byte[] gene) {
        Individual individual = PopulationFactory.create(1, geneLength).get(0);
        individual.setGene(gene);
        individual.setFitness(-2.0);
        individual.setNeedsEvaluation(false);
        return individual;
    }
}
