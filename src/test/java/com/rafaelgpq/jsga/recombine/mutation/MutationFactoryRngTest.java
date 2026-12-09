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

/**
 * Verifies random-generator forwarding by mutation factories and direct constructors, including exact scripted draws, legacy reseeding, state restoration and injected-stream isolation. Shared global RNG tests restore prior state.
 */
class MutationFactoryRngTest {

    /**
     * Common mutation rate for the route-comparison matrix.
     */
    private static final double RATE = 0.4;
    /**
     * Logical width of the comparison fixture.
     */
    private static final int LENGTH = 13;
    /**
     * Fixed valid 13-bit packed parent.
     */
    private static final byte[] PARENT_GENE = {0x55, 0x05};
    /**
     * Seed for the injected reference stream.
     */
    private static final long REFERENCE_SEED = 1001L;
    /**
     * Target seed for global reseeding.
     */
    private static final long RESEED_TARGET = 2002L;
    /**
     * Seed used to construct a replacement global snapshot.
     */
    private static final long REPLACEMENT_SOURCE_SEED = 3003L;
    /**
     * Number of uniform draws before taking the replacement snapshot.
     */
    private static final int ADVANCE_DRAWS = 25;
    /**
     * First seed for legacy replay comparisons.
     */
    private static final long LEGACY_SEED_A = 4004L;
    /**
     * Second seed for legacy replay comparisons.
     */
    private static final long LEGACY_SEED_B = 5005L;
    /**
     * Seed used to produce a checkpoint with a pending Gaussian partner.
     */
    private static final long CHECKPOINT_SEED = 6006L;

    /**
     * Construction route for testing equivalent random ownership.
     */
    private enum Route { /**
  * Construct the mutation implementation directly.
  */
    DIRECT, /**
  * Construct through the mutation factory.
  */
    FACTORY }

    /**
     * Ways to replace the global random stream after construction.
     */
    private enum Replacement { /**
  * Replace with a freshly seeded stream.
  */
    RESEED, /**
  * Restore an already advanced stream state.
  */
    RESTORE }

    /**
     * Operator type and adaptive-enable flag used by the fixture matrix.
     * @param type configured mutation operator name
     * @param adaptive whether adaptive mutation is enabled
     */
    private record Variant(String type, boolean adaptive) {
    }

    /**
     * Five variants covering ordinary bit flip, enabled and disabled adaptive bit flip, swap and Gaussian mutation.
     */
    private static final List<Variant> VARIANTS = List.of(
            new Variant("bitflip", false),
            new Variant("adaptivebitflip", true),
            new Variant("adaptivebitflip", false),
            new Variant("swap", false),
            new Variant("gaussian", false));

    /**
     * Checks normalized bit-flip factory name, exact 13 scripted uniforms and packed result 55 15 at rate 0.5.
     */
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

    /**
     * Compares enabled adaptive behavior with ordinary bit flip; requires the extra rate-amplification draw only for the enabled case and checks the literal output.
     */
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

    /**
     * Requires swap to consume one gate and two bounded integer draws and move the set bit to the final logical locus.
     */
    @Test
    void swapForwardsSuppliedGeneratorToIntegerDraws() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1}, new int[]{0, 11});

        Individual mutated = MutationFactory.create("SWAP", 0.5, 13, false, random)
                .mutate(individual(13, new byte[]{0x01, 0x00}));

        assertThat(mutated.getGene()).containsExactly((byte) 0x00, (byte) 0x10);
        random.assertDoubleConsumption(1);
        random.assertIntConsumption(2);
    }

    /**
     * Requires Gaussian draws in the specified order, with conditional uniforms only for eligible magnitudes, producing packed byte 08.
     */
    @Test
    void gaussianForwardsSuppliedGeneratorToGaussianDraws() {
        GaussianMutationRngTest.RecordingGaussianRandom random = new GaussianMutationRngTest.RecordingGaussianRandom(
                new double[]{0.0, 0.5, -0.5, 1.0, -2.0}, new double[]{0.39, 0.4});

        Individual mutated = MutationFactory.create("gaussian", 0.4, 5, false, random)
                .mutate(individual(5, new byte[]{0}));

        assertThat(mutated.getGene()).containsExactly((byte) 0x08);
        assertThat(random.events()).containsExactly("G", "G", "G", "G", "D", "G", "D");
    }

    /**
     * Requires invalid factory arguments to be rejected without consuming the supplied stream.
     */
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

    /**
     * Across five variants, both routes and both global replacement modes, compares injected operators with independent reference streams while preserving global state.
     */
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

    /**
     * Checks previously constructed legacy operators follow subsequent global reseeding and restored state, including pending Gaussian variates.
     */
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

    /**
     * Compares a legacy mutation with a newly seeded injected reference, including genome, dirty flag and resulting RNG state.
     * @param variant operator settings
     * @param route construction path
     * @param legacy operator under test
     * @param seed reference seed
     * @param diagnostic assertion context
     */
    private static void assertLegacyMatchesSeed(Variant variant, Route route, Mutation legacy,
                                                long seed, String diagnostic) {
        StatefulRandom referenceRandom = new StatefulRandom(seed);
        Individual expected = build(variant, route, referenceRandom).mutate(individual(PARENT_GENE));
        Individual actual = legacy.mutate(individual(PARENT_GENE));

        assertThat(actual.getGene()).as(diagnostic).containsExactly(expected.getGene());
        assertThat(actual.needsEvaluation()).as(diagnostic).isEqualTo(expected.needsEvaluation());
        assertThat(RandomUtils.snapshot()).as(diagnostic).containsExactly(referenceRandom.snapshot());
    }

    /**
     * Reseeds the global stream or restores a reference stream advanced by 25 uniforms.
     * @param replacement chosen global replacement mode
     */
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

    /**
     * Constructs a checkpoint after a Gaussian and a uniform draw, asserting a pending Gaussian partner.
     * @return four-word RNG state snapshot
     */
    private static long[] checkpointSnapshot() {
        StatefulRandom checkpoint = new StatefulRandom(CHECKPOINT_SEED);
        checkpoint.nextGaussian();
        checkpoint.nextDouble();
        long[] state = checkpoint.snapshot();
        assertThat(state[2]).as("pending Gaussian partner").isEqualTo(1L);
        return state;
    }

    /**
     * Constructs the requested mutation via factory or direct constructor, with null selecting the legacy global-stream overload.
     * @param variant operator settings
     * @param route construction path
     * @param random optional injected source
     * @return configured mutation
     */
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

    /**
     * Formats the operator, adaptive flag, route and mode for assertions.
     * @param variant operator settings
     * @param route construction path
     * @param mode comparison mode
     * @return diagnostic label
     */
    private static String describe(Variant variant, Route route, String mode) {
        return String.format("type=%s adaptive=%s path=%s mode=%s",
                variant.type(), variant.adaptive(), route, mode);
    }

    /**
     * Checks the parent genome and clean evaluation flag.
     * @param parent source individual
     * @param gene expected packed bytes
     * @param diagnostic assertion context
     */
    private static void assertParentUnchanged(Individual parent, byte[] gene, String diagnostic) {
        assertThat(parent.getGene()).as(diagnostic).containsExactly(gene);
        assertThat(parent.needsEvaluation()).as(diagnostic).isFalse();
    }

    /**
     * Builds a clean 13-bit individual from supplied packed bytes.
     * @param gene packed bytes
     * @return fixture individual
     */
    private static Individual individual(byte[] gene) {
        return individual(LENGTH, gene);
    }

    /**
     * Creates a one-member population and installs a cloned genome, cached fitness -2 and clean flag.
     * @param geneLength logical width
     * @param gene packed bytes
     * @return fixture individual
     */
    private static Individual individual(int geneLength, byte[] gene) {
        Individual individual = PopulationFactory.create(1, geneLength).get(0);
        individual.setGene(gene.clone());
        individual.setFitness(-2.0);
        individual.setNeedsEvaluation(false);
        return individual;
    }
}
