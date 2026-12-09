package com.rafaelgpq.jsga.optimization.selection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Characterizes generic tournament sampling with replacement, objective direction, tie rules, snapshot ownership and exact RNG consumption.
 */
class TournamentParentSelectionTest {

    /**
     * Rejects tournament sizes zero and negative.
     */
    @Test
    void constructorRejectsNonPositiveTournamentSizes() {
        assertThatThrownBy(() -> new TournamentParentSelection(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TournamentParentSelection(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Requires argument validation even with zero requested selections, including invalid score lists and direction.
     */
    @Test
    void prepareRejectsInvalidArgumentsEvenWithZeroBudget() {
        ParentSelection policy = new TournamentParentSelection(2);
        List<Double> valid = List.of(1.0, 2.0);

        assertThatThrownBy(() -> policy.prepare(null, ObjectiveDirection.MINIMIZE, 0L))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.prepare(valid, null, 0L))
                .isInstanceOf(NullPointerException.class);
        List<Double> withNull = new ArrayList<>();
        withNull.add(1.0);
        withNull.add(null);
        assertThatThrownBy(() -> policy.prepare(withNull, ObjectiveDirection.MINIMIZE, 0L))
                .isInstanceOf(NullPointerException.class);

        assertThatThrownBy(() -> policy.prepare(List.of(), ObjectiveDirection.MINIMIZE, 0L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> policy.prepare(List.of(Double.NaN, 1.0), ObjectiveDirection.MINIMIZE, 0L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> policy.prepare(List.of(Double.POSITIVE_INFINITY, 1.0),
                ObjectiveDirection.MINIMIZE, 0L)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> policy.prepare(List.of(Double.NEGATIVE_INFINITY, 1.0),
                ObjectiveDirection.MINIMIZE, 0L)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> policy.prepare(valid, ObjectiveDirection.MINIMIZE, -1L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TournamentParentSelection(3).prepare(valid, ObjectiveDirection.MINIMIZE, 0L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Uses scripted repeated and distinct indices to verify literal minimizing and maximizing winners and one population-sized bound per draw.
     */
    @Test
    void scriptedMinimizeAndMaximizeChooseLiteralIndicesWithDrawCounts() {
        assertScripted(List.of(1.0, 2.0, 3.0, 4.0), 3, ObjectiveDirection.MINIMIZE,
                new int[] {0, 0, 3}, 0, new int[] {4, 4, 4});
        assertScripted(List.of(1.0, 2.0, 3.0, 4.0), 3, ObjectiveDirection.MAXIMIZE,
                new int[] {0, 0, 3}, 3, new int[] {4, 4, 4});
        assertScripted(List.of(1.0, 2.0, 3.0, 4.0), 3, ObjectiveDirection.MINIMIZE,
                new int[] {3, 3, 0}, 0, new int[] {4, 4, 4});
        assertScripted(List.of(1.0, 2.0, 3.0, 4.0), 3, ObjectiveDirection.MAXIMIZE,
                new int[] {3, 3, 0}, 3, new int[] {4, 4, 4});
        assertScripted(List.of(-Double.MAX_VALUE, 0.0, Double.MAX_VALUE), 3, ObjectiveDirection.MINIMIZE,
                new int[] {2, 0, 1}, 0, new int[] {3, 3, 3});
        assertScripted(List.of(-Double.MAX_VALUE, 0.0, Double.MAX_VALUE), 3, ObjectiveDirection.MAXIMIZE,
                new int[] {2, 0, 1}, 2, new int[] {3, 3, 3});
        assertScripted(List.of(42.0), 1, ObjectiveDirection.MINIMIZE, new int[] {0}, 0, new int[] {1});
        assertScripted(List.of(42.0), 1, ObjectiveDirection.MAXIMIZE, new int[] {0}, 0, new int[] {1});
    }

    /**
     * Checks signed-zero ties retain the first sampled winner and distinguishes nonzero subnormal scores from zero.
     */
    @Test
    void signedZeroTieKeepsFirstSampledWinnerAndSubnormalIsNotZero() {
        assertScripted(List.of(0.0, -0.0, 4.0, 4.0), 3, ObjectiveDirection.MINIMIZE,
                new int[] {1, 0, 1}, 1, new int[] {4, 4, 4});
        assertScripted(List.of(0.0, -0.0, 4.0, 4.0), 3, ObjectiveDirection.MAXIMIZE,
                new int[] {1, 0, 1}, 1, new int[] {4, 4, 4});
        assertScripted(List.of(0.0, Double.MIN_VALUE, Double.MAX_VALUE), 2, ObjectiveDirection.MINIMIZE,
                new int[] {1, 0}, 0, new int[] {3, 3});
        assertScripted(List.of(0.0, Double.MIN_VALUE, Double.MAX_VALUE), 2, ObjectiveDirection.MAXIMIZE,
                new int[] {0, 1}, 1, new int[] {3, 3});
    }

    /**
     * Prepares from a mutable linked list and verifies subsequent list edits cannot affect the captured selection scores.
     */
    @Test
    void prepareCopiesScoresSoMutatingTheSourceListHasNoEffect() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            List<Double> source = new LinkedList<>(List.of(1.0, 2.0, 3.0));
            ParentSampler sampler = new TournamentParentSelection(2)
                    .prepare(source, direction, 2L);
            assertThat(source).containsExactly(1.0, 2.0, 3.0);
            ScriptedRandom random = new ScriptedRandom(new int[] {2, 0, 1, 2});

            source.set(0, 100.0);
            assertThat(sampler.select(random))
                    .isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 0 : 2);
            source.clear();
            source.add(-9.0);
            assertThat(sampler.select(random))
                    .isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1 : 2);
            assertThat(random.bounds).containsExactly(3, 3, 3, 3);
            random.assertExhausted();
        }
    }

    /**
     * Checks independently prepared samplers exhaust their budgets separately.
     */
    @Test
    void separatePreparationsHaveIndependentBudgets() {
        TournamentParentSelection policy = new TournamentParentSelection(1);
        List<Double> fitness = List.of(1.0, 2.0);
        ParentSampler first = policy.prepare(fitness, ObjectiveDirection.MINIMIZE, 1L);
        ParentSampler second = policy.prepare(fitness, ObjectiveDirection.MINIMIZE, 1L);
        assertThat(second).isNotSameAs(first);
        ScriptedRandom firstRandom = new ScriptedRandom(new int[] {1});
        ScriptedRandom secondRandom = new ScriptedRandom(new int[] {0});

        assertThat(first.select(firstRandom)).isEqualTo(1);
        assertThatThrownBy(() -> first.select(firstRandom)).isInstanceOf(IllegalStateException.class);
        assertThat(firstRandom.bounds).containsExactly(2);
        firstRandom.assertExhausted();
        assertThat(second.select(secondRandom)).isZero();
        assertThatThrownBy(() -> second.select(secondRandom)).isInstanceOf(IllegalStateException.class);
        assertThat(secondRandom.bounds).containsExactly(2);
        secondRandom.assertExhausted();
    }

    /**
     * Replays four selections from equal seeds and checks exhausted and zero-budget selections do not draw.
     */
    @Test
    void sameSeedReplaysAndExhaustedZeroBudgetDoesNotDraw() {
        ParentSelection policy = new TournamentParentSelection(2);
        List<Double> fitness = List.of(5.0, 1.0, 9.0);
        Random first = new Random(99L);
        Random second = new Random(99L);
        ParentSampler a = policy.prepare(fitness, ObjectiveDirection.MAXIMIZE, 4L);
        ParentSampler b = policy.prepare(fitness, ObjectiveDirection.MAXIMIZE, 4L);
        for (int i = 0; i < 4; i++) {
            assertThat(a.select(first)).isEqualTo(b.select(second));
        }
        assertThat(first.nextLong()).isEqualTo(second.nextLong());

        Random unused = new Random(3L);
        ParentSampler zero = policy.prepare(fitness, ObjectiveDirection.MAXIMIZE, 0L);
        assertThatThrownBy(() -> zero.select(unused)).isInstanceOf(IllegalStateException.class);
        assertThat(unused.nextLong()).isEqualTo(new Random(3L).nextLong());
    }

    /**
     * Requires null RNG rejection without consuming the one available selection.
     */
    @Test
    void nullRandomIsRejectedWithoutConsumingBudget() {
        ParentSampler sampler = new TournamentParentSelection(1)
                .prepare(List.of(1.0, 2.0), ObjectiveDirection.MINIMIZE, 1L);

        assertThatThrownBy(() -> sampler.select(null)).isInstanceOf(NullPointerException.class);
        assertThat(sampler.select(new Random(5L))).isBetween(0, 1);
        assertThatThrownBy(() -> sampler.select(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> sampler.select(new Random(5L))).isInstanceOf(IllegalStateException.class);
    }

    /**
     * Prepares a singleton with Long.MAX_VALUE budget and verifies three valid draws without count-sized allocation.
     */
    @Test
    void largeBudgetAcceptsSamplesWithoutCountBasedAllocation() {
        ParentSampler sampler = new TournamentParentSelection(1)
                .prepare(List.of(42.0), ObjectiveDirection.MINIMIZE, Long.MAX_VALUE);
        ScriptedRandom random = new ScriptedRandom(new int[] {0, 0, 0});

        for (int i = 0; i < 3; i++) {
            assertThat(sampler.select(random)).isZero();
        }
        assertThat(random.bounds).containsExactly(1, 1, 1);
        random.assertExhausted();
    }

    /**
     * Checks frozen six-parent traces under seed 42 with interleaved nonselection draws for both directions.
     */
    @Test
    void seededInterleavedTraceMatchesAcceptedRunnerParentIds() {
        assertInterleavedTrace(ObjectiveDirection.MINIMIZE, new int[] {0, 0, 0, 1, 1, 0});
        assertInterleavedTrace(ObjectiveDirection.MAXIMIZE, new int[] {2, 3, 3, 1, 3, 3});
    }

    /**
     * Samples six parent slots in three pairs, with interleaved draws, and compares the expected trace.
     * @param direction comparison direction
     * @param expected selected indices
     */
    private static void assertInterleavedTrace(ObjectiveDirection direction, int[] expected) {
        ParentSampler sampler = new TournamentParentSelection(3)
                .prepare(List.of(1.0, 2.0, 3.0, 4.0), direction, 6L);
        Random random = new Random(42L);
        List<Integer> actual = new ArrayList<>();
        for (int child = 0; child < 3; child++) {
            actual.add(sampler.select(random));
            actual.add(sampler.select(random));
            random.nextDouble();
        }

        assertThat(actual).containsExactly(toBoxed(expected));
        assertThat(random.nextLong()).isEqualTo(-4613416830416070574L);
    }

    /**
     * Runs one scripted tournament and checks its winner, requested bounds and exhaustion.
     * @param fitness input scores
     * @param tournamentSize draws per tournament
     * @param direction objective direction
     * @param script integer draws
     * @param expectedIndex winning index
     * @param expectedBounds expected bound sequence
     */
    private static void assertScripted(List<Double> fitness, int tournamentSize, ObjectiveDirection direction,
                                       int[] script, int expectedIndex, int[] expectedBounds) {
        ScriptedRandom random = new ScriptedRandom(script);
        ParentSampler sampler = new TournamentParentSelection(tournamentSize)
                .prepare(fitness, direction, 1L);

        assertThat(sampler.select(random)).isEqualTo(expectedIndex);
        assertThat(random.bounds).containsExactly(toBoxed(expectedBounds));
        random.assertExhausted();
    }

    /**
     * Boxes the primitive integer array in its original order.
     * @param values integer sequence
     * @return boxed sequence
     */
    private static Integer[] toBoxed(int[] values) {
        Integer[] boxed = new Integer[values.length];
        for (int i = 0; i < values.length; i++) {
            boxed[i] = values[i];
        }
        return boxed;
    }

    /**
     * Bounded-integer-only random fixture that records requests and rejects unexpected calls.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Supplied scripted values; retained by reference for this test fixture.
         */
        private final int[] script;
        /**
         * Requested bounds in call order.
         */
        private final List<Integer> bounds = new ArrayList<>();
        /**
         * Index of the next scripted value.
         */
        private int next;

        /**
         * Stores the script and seeds the unused superclass stream.
         * @param script integer draws
         */
        ScriptedRandom(int[] script) {
            super(0L);
            this.script = script;
        }

        /**
         * Records positive bounds and returns the next scripted value after checking range and availability.
         * @param bound exclusive upper limit
         * @return scripted index
         */
        @Override
        public int nextInt(int bound) {
            if (bound <= 0) {
                throw new AssertionError("Unexpected non-positive bound: " + bound);
            }
            bounds.add(bound);
            if (next >= script.length) {
                throw new AssertionError("Unexpected extra draw.");
            }
            int value = script[next++];
            if (value < 0 || value >= bound) {
                throw new AssertionError("Scripted value outside bound: " + value + " / " + bound);
            }
            return value;
        }

        /**
         * Fails on unexpected inherited primitive calls.
         * @param bits requested width
         * @return never returns normally
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("Unexpected inherited RNG draw (bits=" + bits + ").");
        }

        /**
         * Requires exact consumption of the integer script.
         */
        void assertExhausted() {
            assertThat(next).as("script consumed").isEqualTo(script.length);
        }
    }
}
