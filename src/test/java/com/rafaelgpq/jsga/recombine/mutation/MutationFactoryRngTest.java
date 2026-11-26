package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.List;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MutationFactoryRngTest {

    private static final double RATE = 0.4;
    private static final int LENGTH = 13;
    private static final byte[] PARENT_GENE = {0x55, 0x05};
    private static final long REFERENCE_SEED = 1001L;
    private static final long RESEED_TARGET = 2002L;
    private static final long REPLACEMENT_SOURCE_SEED = 3003L;
    private static final int ADVANCE_DRAWS = 25;
    private static final long LEGACY_SEED_A = 4004L;
    private static final long LEGACY_SEED_B = 5005L;
    private static final long CHECKPOINT_SEED = 6006L;

    private enum Route { DIRECT, FACTORY }

    private enum Replacement { RESEED, RESTORE }

    private record Variant(String type, boolean adaptive) {
    }

    private static final List<Variant> VARIANTS = List.of(
            new Variant("bitflip", false),
            new Variant("adaptivebitflip", true),
            new Variant("adaptivebitflip", false),
            new Variant("swap", false),
            new Variant("gaussian", false));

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
    void injectedInstancesIgnoreLaterGlobalReplacement() {
        long[] globalBefore = RandomUtils.snapshot();
        try {
            for (Variant variant : VARIANTS) {
                for (Route route : Route.values()) {
                    for (Replacement replacement : Replacement.values()) {
                        String diagnostic = describe(variant, route, replacement.name());

                        StatefulRandom referenceRandom = new StatefulRandom(REFERENCE_SEED);
                        Individual expected = build(variant, route, referenceRandom)
                                .mutate(individual(PARENT_GENE));
                        long[] expectedState = referenceRandom.snapshot();

                        StatefulRandom suppliedRandom = new StatefulRandom(REFERENCE_SEED);
                        Mutation mutation = build(variant, route, suppliedRandom);
                        replaceGlobal(replacement);
                        long[] globalBeforeMutation = RandomUtils.snapshot();

                        Individual parent = individual(PARENT_GENE);
                        Individual actual = mutation.mutate(parent);

                        assertThat(actual.getGene()).as(diagnostic).containsExactly(expected.getGene());
                        assertThat(actual.needsEvaluation()).as(diagnostic).isEqualTo(expected.needsEvaluation());
                        assertThat(suppliedRandom.snapshot()).as(diagnostic).containsExactly(expectedState);
                        assertThat(RandomUtils.snapshot()).as(diagnostic).containsExactly(globalBeforeMutation);
                        assertParentUnchanged(parent, PARENT_GENE, diagnostic);
                    }
                }
            }
        } finally {
            RandomUtils.restore(globalBefore);
        }
    }

    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void legacyInstancesFollowReseedsAndUseRestoredStateWithoutReinitializing() {
        long[] globalBefore = RandomUtils.snapshot();
        try {
            for (Variant variant : VARIANTS) {
                for (Route route : Route.values()) {
                    String diagnostic = describe(variant, route, "legacy");
                    Mutation legacy = build(variant, route, null);

                    RandomUtils.initialize(LEGACY_SEED_A);
                    assertLegacyMatchesSeed(variant, route, legacy, LEGACY_SEED_A, diagnostic + " reseed A");

                    RandomUtils.initialize(LEGACY_SEED_B);
                    assertLegacyMatchesSeed(variant, route, legacy, LEGACY_SEED_B, diagnostic + " reseed B");

                    long[] checkpoint = checkpointSnapshot();
                    StatefulRandom referenceRandom = StatefulRandom.restore(checkpoint);
                    Individual expected = build(variant, route, referenceRandom).mutate(individual(PARENT_GENE));
                    long[] expectedState = referenceRandom.snapshot();

                    RandomUtils.initialize(REPLACEMENT_SOURCE_SEED);
                    RandomUtils.restore(checkpoint);

                    Individual parent = individual(PARENT_GENE);
                    Individual actual = legacy.mutate(parent);

                    assertThat(actual.getGene()).as(diagnostic + " restored").containsExactly(expected.getGene());
                    assertThat(actual.needsEvaluation()).as(diagnostic + " restored")
                            .isEqualTo(expected.needsEvaluation());
                    assertThat(RandomUtils.snapshot()).as(diagnostic + " restored").containsExactly(expectedState);
                    assertParentUnchanged(parent, PARENT_GENE, diagnostic + " restored");
                }
            }
        } finally {
            RandomUtils.restore(globalBefore);
        }
    }

    private static void assertLegacyMatchesSeed(Variant variant, Route route, Mutation legacy,
                                                long seed, String diagnostic) {
        StatefulRandom referenceRandom = new StatefulRandom(seed);
        Individual expected = build(variant, route, referenceRandom).mutate(individual(PARENT_GENE));
        Individual actual = legacy.mutate(individual(PARENT_GENE));

        assertThat(actual.getGene()).as(diagnostic).containsExactly(expected.getGene());
        assertThat(actual.needsEvaluation()).as(diagnostic).isEqualTo(expected.needsEvaluation());
        assertThat(RandomUtils.snapshot()).as(diagnostic).containsExactly(referenceRandom.snapshot());
    }

    private static void replaceGlobal(Replacement replacement) {
        if (replacement == Replacement.RESEED) {
            RandomUtils.initialize(RESEED_TARGET);
            return;
        }
        StatefulRandom advanced = new StatefulRandom(REPLACEMENT_SOURCE_SEED);
        for (int draw = 0; draw < ADVANCE_DRAWS; draw++) {
            advanced.nextDouble();
        }
        RandomUtils.restore(advanced.snapshot());
    }

    /** Snapshot with a pending Gaussian partner, so restoring it exercises cache continuation. */
    private static long[] checkpointSnapshot() {
        StatefulRandom checkpoint = new StatefulRandom(CHECKPOINT_SEED);
        checkpoint.nextGaussian();
        checkpoint.nextDouble();
        long[] state = checkpoint.snapshot();
        assertThat(state[2]).as("pending Gaussian partner").isEqualTo(1L);
        return state;
    }

    /** Builds a mutation; a null random selects the legacy global-source constructor. */
    private static Mutation build(Variant variant, Route route, RandomGenerator random) {
        if (route == Route.FACTORY) {
            return random == null
                    ? MutationFactory.create(variant.type(), RATE, LENGTH, variant.adaptive())
                    : MutationFactory.create(variant.type(), RATE, LENGTH, variant.adaptive(), random);
        }
        return switch (variant.type()) {
            case "bitflip" -> random == null
                    ? new BitFlipMutation(RATE, LENGTH)
                    : new BitFlipMutation(RATE, LENGTH, random);
            case "adaptivebitflip" -> random == null
                    ? new AdaptiveBitFlipMutation(RATE, LENGTH, variant.adaptive())
                    : new AdaptiveBitFlipMutation(RATE, LENGTH, variant.adaptive(), random);
            case "swap" -> random == null
                    ? new SwapMutation(RATE, LENGTH)
                    : new SwapMutation(RATE, LENGTH, random);
            case "gaussian" -> random == null
                    ? new GaussianMutation(RATE, LENGTH)
                    : new GaussianMutation(RATE, LENGTH, random);
            default -> throw new IllegalArgumentException("Unknown variant: " + variant.type());
        };
    }

    private static String describe(Variant variant, Route route, String mode) {
        return String.format("type=%s adaptive=%s path=%s mode=%s",
                variant.type(), variant.adaptive(), route, mode);
    }

    private static void assertParentUnchanged(Individual parent, byte[] gene, String diagnostic) {
        assertThat(parent.getGene()).as(diagnostic).containsExactly(gene);
        assertThat(parent.needsEvaluation()).as(diagnostic).isFalse();
    }

    private static Individual individual(byte[] gene) {
        return individual(LENGTH, gene);
    }

    private static Individual individual(int geneLength, byte[] gene) {
        Individual individual = PopulationFactory.create(1, geneLength).get(0);
        individual.setGene(gene.clone());
        individual.setFitness(-2.0);
        individual.setNeedsEvaluation(false);
        return individual;
    }
}
