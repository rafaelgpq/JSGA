package com.rafaelgpq.jsga.optimization.problems;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Characterizes the legacy list-based TSP local-search policy, exact distance fixtures, ownership and seeded random traces.
 */
class TspProblemLocalSearchTest {

    /**
     * Four cities at the corners of a 4-by-3 rectangle.
     */
    private static final List<TspProblem.City> RECTANGLE = List.of(
            new TspProblem.City(0, 0), new TspProblem.City(4, 0),
            new TspProblem.City(4, 3), new TspProblem.City(0, 3));
    /**
     * Crossing tour with length 16.
     */
    private static final List<Integer> CROSSING = List.of(0, 2, 1, 3);
    /**
     * Perimeter tour with length 14.
     */
    private static final List<Integer> PERIMETER = List.of(0, 1, 2, 3);
    /**
     * Second parent order used by the variation fixtures.
     */
    private static final List<Integer> SECOND = List.of(3, 1, 2, 0);

    /**
     * Requires both the default constructor and explicit TWO_OPT to transform the crossing tour to the perimeter.
     */
    @Test
    void defaultConstructorAndExplicitTwoOptApplyTwoOpt() {
        assertThat(new TspProblem(RECTANGLE).applyLocalSearch(CROSSING)).isEqualTo(PERIMETER);
        assertThat(new TspProblem(RECTANGLE, TspProblem.LocalSearch.TWO_OPT).applyLocalSearch(CROSSING))
                .isEqualTo(PERIMETER);
    }

    /**
     * Requires NONE to retain the order of both supplied tours.
     */
    @Test
    void noneLeavesTourOrderUnchanged() {
        TspProblem none = new TspProblem(RECTANGLE, TspProblem.LocalSearch.NONE);
        assertThat(none.applyLocalSearch(CROSSING)).isEqualTo(CROSSING);
        assertThat(none.applyLocalSearch(PERIMETER)).isEqualTo(PERIMETER);
    }

    /**
     * Checks non-increasing length and idempotence of a second local-search application on the improved fixture.
     */
    @Test
    void twoOptIsNonWorseAndIdempotentOnFixture() {
        TspProblem tsp = new TspProblem(RECTANGLE, TspProblem.LocalSearch.TWO_OPT);
        List<Integer> improved = tsp.applyLocalSearch(CROSSING);
        assertThat(tsp.evaluate(improved)).isLessThanOrEqualTo(tsp.evaluate(CROSSING));
        assertThat(tsp.applyLocalSearch(improved)).isEqualTo(improved);
    }

    /**
     * Checks crossing length 16, unchanged crossing input and perimeter length 14.
     */
    @Test
    void evaluationMatchesFixtureDistances() {
        TspProblem tsp = new TspProblem(RECTANGLE, TspProblem.LocalSearch.NONE);
        assertThat(tsp.evaluate(CROSSING)).isEqualTo(16.0);
        assertThat(CROSSING).containsExactly(0, 2, 1, 3);
        assertThat(tsp.evaluate(PERIMETER)).isEqualTo(14.0);
    }

    /**
     * Replays frozen sequences of initialization, crossover and mutation plus the subsequent long RNG sentinel for seeds 42 and 991 under default and explicit TWO_OPT.
     */
    @Test
    void frozenTracesAndSentinelsMatchForDefaultAndExplicitTwoOpt() {
        for (long seed : new long[]{42L, 991L}) {
            Trace expected = seed == 42L
                    ? new Trace(List.of(List.of(3, 1, 0, 2), List.of(3, 2, 1, 0), List.of(3, 2, 1, 0),
                    List.of(3, 2, 1, 0), List.of(3, 2, 1, 0)), -4613416830416070574L)
                    : new Trace(List.of(List.of(0, 1, 3, 2), List.of(3, 2, 1, 0), List.of(3, 2, 1, 0),
                    List.of(3, 2, 1, 0), List.of(3, 2, 1, 0)), 7317037728611446644L);
            assertThat(trace(new TspProblem(RECTANGLE), seed)).isEqualTo(expected);
            assertThat(trace(new TspProblem(RECTANGLE, TspProblem.LocalSearch.TWO_OPT), seed))
                    .isEqualTo(expected);
            assertThat(new TspProblem(RECTANGLE, TspProblem.LocalSearch.NONE)
                    .randomSolution(new Random(seed))).isEqualTo(expected.entries().get(0));
        }
    }

    /**
     * Uses scripted cuts at zero and three; requires the perimeter for enabled search and the crossing order for NONE.
     */
    @Test
    void legacyCrossoverUsesInclusiveFullSpanCutsForEachPolicy() {
        assertCrossover(new TspProblem(RECTANGLE), PERIMETER);
        assertCrossover(new TspProblem(RECTANGLE, TspProblem.LocalSearch.TWO_OPT), PERIMETER);
        assertCrossover(new TspProblem(RECTANGLE, TspProblem.LocalSearch.NONE), CROSSING);
    }

    /**
     * Requires four uniform draws at rate zero for the four-city fixture; enabled local search still improves the tour even without swaps.
     */
    @Test
    void legacyRateZeroMutationDrawsFourDoublesForEachPolicy() {
        assertMutation(new TspProblem(RECTANGLE), PERIMETER);
        assertMutation(new TspProblem(RECTANGLE, TspProblem.LocalSearch.TWO_OPT), PERIMETER);
        assertMutation(new TspProblem(RECTANGLE, TspProblem.LocalSearch.NONE), CROSSING);
    }

    /**
     * Checks caller list preservation, independence from subsequent mutation of the input and unmodifiable result structure.
     */
    @Test
    void inputAndResultOwnershipIsIndependent() {
        TspProblem tsp = new TspProblem(RECTANGLE, TspProblem.LocalSearch.TWO_OPT);
        List<Integer> mutable = new ArrayList<>(CROSSING);
        List<Integer> result = tsp.applyLocalSearch(mutable);
        assertThat(mutable).containsExactly(0, 2, 1, 3);
        mutable.set(0, 3);
        assertThat(result).isEqualTo(PERIMETER);
        assertThatThrownBy(() -> result.set(0, 3)).isInstanceOf(UnsupportedOperationException.class);

        TspProblem none = new TspProblem(RECTANGLE, TspProblem.LocalSearch.NONE);
        List<Integer> unchanged = none.applyLocalSearch(new ArrayList<>(CROSSING));
        assertThatThrownBy(() -> unchanged.add(0)).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * Rejects null policy and invalid city lists, including a list shorter than three.
     */
    @Test
    void nullPolicyAndCitiesAreRejected() {
        assertThatThrownBy(() -> new TspProblem(RECTANGLE, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new TspProblem(null, TspProblem.LocalSearch.NONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TspProblem(RECTANGLE.subList(0, 2), TspProblem.LocalSearch.NONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TspProblem(Arrays.asList(RECTANGLE.get(0), null, RECTANGLE.get(2)),
                TspProblem.LocalSearch.TWO_OPT)).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Checks both policies reject malformed tours rather than silently repairing them.
     */
    @Test
    void invalidToursAreRejectedByBothPolicies() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            TspProblem tsp = new TspProblem(RECTANGLE, policy);
            assertThatThrownBy(() -> tsp.applyLocalSearch(null)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> tsp.applyLocalSearch(List.of(0, 1, 2)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> tsp.applyLocalSearch(List.of(0, 0, 2, 3)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> tsp.applyLocalSearch(List.of(0, 1, 2, 4)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> tsp.applyLocalSearch(List.of(0, 1, 2, -1)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> tsp.applyLocalSearch(Arrays.asList(0, null, 2, 3)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    /**
     * Scripts both endpoint draws, checks exact resulting order, two bounds of four and exhausted script.
     * @param tsp policy under test
     * @param expected expected tour
     */
    private static void assertCrossover(TspProblem tsp, List<Integer> expected) {
        ScriptedRandom random = new ScriptedRandom(List.of(), List.of(0, 3));
        assertThat(tsp.crossover(CROSSING, SECOND, random)).isEqualTo(expected);
        assertThat(random.bounds).containsExactly(4, 4);
        random.assertExhausted();
    }

    /**
     * Scripts four uniform draws and no integer draws; checks the result and exhausted script.
     * @param tsp policy under test
     * @param expected expected tour
     */
    private static void assertMutation(TspProblem tsp, List<Integer> expected) {
        ScriptedRandom random = new ScriptedRandom(List.of(0.1, 0.25, 0.5, 0.75), List.of());
        assertThat(tsp.mutate(CROSSING, 0.0, random)).isEqualTo(expected);
        assertThat(random.doubleCalls).isEqualTo(4);
        assertThat(random.bounds).isEmpty();
        random.assertExhausted();
    }

    /**
     * Records initialized tour and two crossover/mutation rounds at mutation rate 0.35, followed by the next long RNG value.
     * @param tsp problem under test
     * @param seed initial seed
     * @return ordered trace and sentinel
     */
    private static Trace trace(TspProblem tsp, long seed) {
        Random random = new Random(seed);
        List<List<Integer>> entries = new ArrayList<>();
        List<Integer> tour = tsp.randomSolution(random);
        entries.add(tour);
        for (int round = 0; round < 2; round++) {
            tour = tsp.crossover(tour, SECOND, random);
            entries.add(tour);
            tour = tsp.mutate(tour, 0.35, random);
            entries.add(tour);
        }
        return new Trace(entries, random.nextLong());
    }

    /**
     * Frozen test oracle containing the successive tours and the next RNG value.
     * @param entries tour snapshots
     * @param sentinel next long draw
     */
    private record Trace(List<List<Integer>> entries, long sentinel) {
    }

    /**
     * Random fixture that permits only explicitly scripted uniform and bounded integer draws.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Remaining uniform values in draw order.
         */
        private final Deque<Double> doubles;
        /**
         * Remaining bounded integer values in draw order.
         */
        private final Deque<Integer> ints;
        /**
         * Recorded requested integer bounds.
         */
        private final List<Integer> bounds = new ArrayList<>();
        /**
         * Number of uniform draw requests.
         */
        private int doubleCalls;

        /**
         * Copies both scripts into FIFO queues.
         * @param doubles uniform values
         * @param ints bounded integer values
         */
        ScriptedRandom(List<Double> doubles, List<Integer> ints) {
            super(0L);
            this.doubles = new ArrayDeque<>(doubles);
            this.ints = new ArrayDeque<>(ints);
        }

        /**
         * Counts the request, fails if the script is empty and removes the next value.
         * @return scripted uniform value
         */
        @Override
        public double nextDouble() {
            doubleCalls++;
            if (doubles.isEmpty()) throw new AssertionError("unexpected nextDouble()");
            return doubles.removeFirst();
        }

        /**
         * Records the bound and checks both script availability and range.
         * @param bound exclusive upper bound
         * @return scripted bounded value
         */
        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            if (ints.isEmpty()) throw new AssertionError("unexpected nextInt(" + bound + ")");
            int value = ints.removeFirst();
            if (value < 0 || value >= bound) throw new AssertionError("scripted value " + value + " outside " + bound);
            return value;
        }

        /**
         * Fails on any unexpected inherited primitive RNG draw.
         * @param bits requested width
         * @return never returns normally
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("unexpected next(" + bits + ")");
        }

        /**
         * Requires both scripted queues to be empty.
         */
        void assertExhausted() {
            assertThat(doubles).isEmpty();
            assertThat(ints).isEmpty();
        }
    }
}
