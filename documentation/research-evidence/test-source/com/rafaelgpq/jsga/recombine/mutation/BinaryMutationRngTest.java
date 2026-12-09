package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BinaryMutationRngTest {

    @Test
    void bitFlipUsesOneDoublePerBitAndStrictlyLessThanRate() {
        Individual parent = individual(13, new byte[]{0, 0});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{
                0.1, 0.9, 0.49, 0.5, 0.0, 0.999, 0.25,
                0.75, 0.1, 0.6, 0.2, 0.8, 0.3}, new int[0]);

        Individual mutated = new BitFlipMutation(0.5, 13, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x55, (byte) 0x15);
        random.assertDoubleConsumption(13);
        random.assertIntConsumption(0);
        assertThat(mutated.needsEvaluation()).isTrue();
        assertThat(parent.getGene()).containsExactly((byte) 0, (byte) 0);
        assertThat(parent.needsEvaluation()).isFalse();
    }

    @Test
    void bitFlipRateZeroConsumesNoRandomness() {
        Individual parent = individual(13, new byte[]{0x12, 0x03});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);

        Individual mutated = new BitFlipMutation(0.0, 13, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x12, (byte) 0x03);
        assertThat(mutated.needsEvaluation()).isFalse();
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    @Test
    void bitFlipRateOneStillConsumesOneDoublePerBit() {
        Individual parent = individual(13, new byte[]{0, 0});
        double[] script = new double[13];
        Arrays.fill(script, 0.99);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(script, new int[0]);

        Individual mutated = new BitFlipMutation(1.0, 13, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0xff, (byte) 0x1f);
        random.assertDoubleConsumption(13);
    }

    @Test
    void adaptiveBitFlipAdjustsRateThenFlipsBits() {
        Individual parent = individual(4, new byte[]{0});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[]{0.5, 0.4374, 0.4375, 0.1, 0.9}, new int[0]);

        Individual mutated = new AdaptiveBitFlipMutation(0.25, 4, true, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x05);
        random.assertDoubleConsumption(5);
        random.assertIntConsumption(0);
    }

    @Test
    void adaptiveBitFlipDisabledUsesNoAdaptationDraw() {
        Individual parent = individual(4, new byte[]{0});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[]{0.2, 0.9, 0.9, 0.9}, new int[0]);

        Individual mutated = new AdaptiveBitFlipMutation(0.25, 4, false, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x01);
        random.assertDoubleConsumption(4);
    }

    @Test
    void adaptiveBitFlipClampsAdjustedRateToOneWithoutSkippingBitDraws() {
        Individual parent = individual(4, new byte[]{0});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[]{1.0, 0.999, 0.999, 0.999, 0.999}, new int[0]);

        Individual mutated = new AdaptiveBitFlipMutation(1.0, 4, true, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x0f);
        random.assertDoubleConsumption(5);
    }

    @Test
    void adaptiveBitFlipBaseRateZeroConsumesNoRandomness() {
        Individual parent = individual(4, new byte[]{0x0a});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);

        Individual mutated = new AdaptiveBitFlipMutation(0.0, 4, true, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x0a);
        random.assertDoubleConsumption(0);
    }

    @Test
    void swapMovesBitsToScriptedPositionsAndKeepsOrderedDraws() {
        Individual parent = individual(13, new byte[]{0x01, 0x00});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1}, new int[]{0, 11});

        Individual mutated = new SwapMutation(0.5, 13, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x00, (byte) 0x10);
        random.assertDoubleConsumption(1);
        random.assertIntConsumption(2);
        random.assertRequestedBounds(13, 12);
    }

    @Test
    void swapGateEqualityRejectsWithoutIntegerDraws() {
        Individual parent = individual(13, new byte[]{0x01, 0x00});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.5}, new int[0]);

        Individual mutated = new SwapMutation(0.5, 13, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x01, (byte) 0x00);
        assertThat(mutated.needsEvaluation()).isFalse();
        random.assertDoubleConsumption(1);
        random.assertIntConsumption(0);
    }

    @Test
    void swapRawSecondPositionBelowFirstIsUsedAsIs() {
        Individual parent = individual(13, new byte[]{0x01, 0x00});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1}, new int[]{5, 2});

        Individual mutated = new SwapMutation(0.5, 13, random).mutate(parent);

        // position 5 and raw 2 (below 5, so not incremented): bits 2 and 5 are both zero, so no change
        assertThat(mutated.getGene()).containsExactly((byte) 0x01, (byte) 0x00);
        random.assertRequestedBounds(13, 12);
    }

    @Test
    void swapIdenticalBitValuesLeaveCleanCloneWithoutGenotypeChange() {
        Individual parent = individual(13, new byte[]{0x00, 0x00});
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1}, new int[]{0, 11});

        Individual mutated = new SwapMutation(0.5, 13, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x00, (byte) 0x00);
        assertThat(mutated.getGene()).isNotSameAs(parent.getGene());
        random.assertIntConsumption(2);
    }

    @Test
    void swapRateZeroAndSingletonConsumeNoRandomness() {
        Individual parent = individual(13, new byte[]{0x01, 0x00});
        ScriptedRandomGenerator rateZero = new ScriptedRandomGenerator(new double[0], new int[0]);
        assertThat(new SwapMutation(0.0, 13, rateZero).mutate(parent).getGene())
                .containsExactly((byte) 0x01, (byte) 0x00);
        rateZero.assertDoubleConsumption(0);
        rateZero.assertIntConsumption(0);

        Individual singleton = individual(1, new byte[]{0x01});
        ScriptedRandomGenerator single = new ScriptedRandomGenerator(new double[0], new int[0]);
        assertThat(new SwapMutation(1.0, 1, single).mutate(singleton).getGene())
                .containsExactly((byte) 0x01);
        single.assertDoubleConsumption(0);
        single.assertIntConsumption(0);
    }

    @Test
    void injectedOperatorsRejectInvalidInputsBeforeConsumingRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        Individual parent = individual(13, new byte[]{0, 0});
        Individual wrongLength = individual(5, new byte[]{0});

        assertThatThrownBy(() -> new BitFlipMutation(0.5, 13, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new SwapMutation(0.5, 13, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new AdaptiveBitFlipMutation(0.5, 13, true, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new SwapMutation(0.0, 13, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BitFlipMutation(-0.1, 13, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BitFlipMutation(1.1, 13, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SwapMutation(Double.NaN, 13, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AdaptiveBitFlipMutation(Double.POSITIVE_INFINITY, 13, true, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BitFlipMutation(0.5, 0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SwapMutation(0.5, 13, random).mutate(wrongLength))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AdaptiveBitFlipMutation(0.5, 13, true, random).mutate(null))
                .isInstanceOf(NullPointerException.class);

        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void injectedBitFlipIgnoresGlobalStateAndLegacyBitFlipFollowsGlobalStream() {
        long[] before = RandomUtils.snapshot();
        try {
            Individual parent = individual(13, new byte[]{0, 0});
            BitFlipMutation legacy = new BitFlipMutation(0.5, 13);
            RandomUtils.initialize(123L);
            StatefulRandom reference = new StatefulRandom(123L);
            byte[] expected = new byte[2];
            for (int bit = 0; bit < 13; bit++) {
                if (reference.nextDouble() < 0.5) {
                    expected[bit / 8] |= (byte) (1 << (bit % 8));
                }
            }
            assertThat(legacy.mutate(parent).getGene()).containsExactly(expected);
            assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());

            long[] globalBefore = RandomUtils.snapshot();
            double[] allBelowRate = new double[13];
            Arrays.fill(allBelowRate, 0.0);
            ScriptedRandomGenerator injected = new ScriptedRandomGenerator(allBelowRate, new int[0]);
            Individual fromInjected = new BitFlipMutation(0.5, 13, injected).mutate(parent);

            assertThat(fromInjected.getGene()).containsExactly((byte) 0xff, (byte) 0x1f);
            injected.assertDoubleConsumption(13);
            assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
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
