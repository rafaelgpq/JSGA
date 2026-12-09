package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.representation.Permutation;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression tests for ordered crossover using literal offspring, a finite exhaustive grid, ownership checks and scripted cut sampling. The grid verifies cyclic donor order rather than just permutation validity.
 */
class OrderedCrossoverTest {

    /**
     * First seven-identifier parent fixture.
     */
    private static final int[] SEVEN_A = {3, 5, 7, 2, 1, 4, 6};
    /**
     * Second fixture with the same universe and a different order.
     */
    private static final int[] SEVEN_B = {1, 3, 2, 6, 7, 5, 4};

    /**
     * Stateless ordered crossover under test.
     */
    private final OrderedCrossover ox = new OrderedCrossover();

    /**
     * Checks eight explicit-cut oracles, including swapped parent roles, edge and singleton intervals, extreme integer identifiers and a two-element universe.
     */
    @Test
    void explicitCutsProduceExactCyclicOffspring() {
        assertChild(SEVEN_A, SEVEN_B, 2, 5, new int[] {3, 6, 7, 2, 1, 5, 4});
        assertChild(SEVEN_B, SEVEN_A, 2, 5, new int[] {5, 1, 2, 6, 7, 4, 3});
        assertChild(SEVEN_A, SEVEN_B, 0, 1, new int[] {3, 2, 6, 7, 5, 4, 1});
        assertChild(SEVEN_A, SEVEN_B, 6, 7, new int[] {1, 3, 2, 7, 5, 4, 6});
        assertChild(SEVEN_A, SEVEN_B, 2, 3, new int[] {3, 2, 7, 6, 5, 4, 1});
        assertChild(new int[] {1, 2, 3, 4, 5, 6, 7, 8}, new int[] {3, 7, 5, 1, 6, 8, 2, 4},
                2, 6, new int[] {1, 8, 3, 4, 5, 6, 2, 7});
        assertChild(new int[] {Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE},
                new int[] {0, Integer.MIN_VALUE, Integer.MAX_VALUE, -1},
                1, 3, new int[] {Integer.MAX_VALUE, -1, 0, Integer.MIN_VALUE});
        assertChild(new int[] {2, 1}, new int[] {1, 2}, 0, 1, new int[] {2, 1});
    }

    /**
     * Requires empty intervals at zero, three and seven to equal the second parent and the full interval to equal the first parent.
     */
    @Test
    void emptyAndFullIntervalsReturnSecondAndFirstParents() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        assertThat(ox.crossover(first, second, 0, 0)).isEqualTo(second);
        assertThat(ox.crossover(first, second, 3, 3)).isEqualTo(second);
        assertThat(ox.crossover(first, second, 7, 7)).isEqualTo(second);
        assertThat(ox.crossover(first, second, 0, 7)).isEqualTo(first);
    }

    /**
     * Checks explicit cuts on an empty permutation and a singleton containing Integer.MIN_VALUE.
     */
    @Test
    void explicitEmptyAndSingletonIntervalsReturnEqualValidPermutations() {
        Permutation empty = Permutation.of();
        assertThat(ox.crossover(empty, empty, 0, 0)).isEqualTo(empty);

        Permutation singleton = Permutation.of(Integer.MIN_VALUE);
        assertThat(ox.crossover(singleton, singleton, 0, 0)).isEqualTo(singleton);
        assertThat(ox.crossover(singleton, singleton, 1, 1)).isEqualTo(singleton);
        assertThat(ox.crossover(singleton, singleton, 0, 1)).isEqualTo(singleton);
    }

    /**
     * Checks the sampled interval and exact child for four scripted cut pairs, including reversed boundary order, adjacent boundaries and the entire parent.
     */
    @Test
    void randomizedCallsUseTwoBoundedDrawsAndSampleExpectedIntervals() {
        assertRandomChild(new int[] {2, 4}, new int[] {3, 6, 7, 2, 1, 5, 4});
        assertRandomChild(new int[] {5, 2}, new int[] {3, 6, 7, 2, 1, 5, 4});
        assertRandomChild(new int[] {2, 2}, new int[] {3, 2, 7, 6, 5, 4, 1});
        assertRandomChild(new int[] {0, 6}, SEVEN_A);
    }

    /**
     * Requires a two-element call with draws zero and zero to return [2, 1] and request bounds three and two.
     */
    @Test
    void randomizedSizeTwoParentsUseExactBoundsAndCount() {
        ScriptedRandom random = new ScriptedRandom(0, 0);
        assertThat(ox.crossover(Permutation.of(2, 1), Permutation.of(1, 2), random))
                .isEqualTo(Permutation.of(2, 1));
        random.assertExhaustedWithBounds(3, 2);
    }

    /**
     * Exercises the generic crossover interface with the same exact child oracle and bounds eight and seven.
     */
    @Test
    void typedReferenceDelegatesToRandomizedCrossover() {
        CrossoverOperator<Permutation> operator = ox;
        ScriptedRandom random = new ScriptedRandom(2, 4);
        Permutation child = operator.crossover(Permutation.of(SEVEN_A), Permutation.of(SEVEN_B),
                random);
        assertThat(child).isEqualTo(Permutation.of(3, 6, 7, 2, 1, 5, 4));
        random.assertExhaustedWithBounds(8, 7);
    }

    /**
     * Requires equal empty and singleton outputs without any bounded draws.
     */
    @Test
    void emptyAndSingletonRandomizedCallsReturnEqualParentsWithoutDraws() {
        ScriptedRandom random = new ScriptedRandom();
        assertThat(ox.crossover(Permutation.of(), Permutation.of(), random))
                .isEqualTo(Permutation.of());
        assertThat(ox.crossover(Permutation.of(-7), Permutation.of(-7), random))
                .isEqualTo(Permutation.of(-7));
        assertThat(random.bounds()).isEmpty();
    }

    /**
     * Requires two draws even for identical seven-element parents, with their original order preserved.
     */
    @Test
    void identicalParentsStillMakeTwoDrawsAndReturnTheSameOrder() {
        Permutation parent = Permutation.of(SEVEN_A);
        ScriptedRandom random = new ScriptedRandom(1, 3);
        assertThat(ox.crossover(parent, parent, random)).isEqualTo(parent);
        random.assertExhaustedWithBounds(8, 7);
    }

    /**
     * Checks both overloads reject either null parent, and the random overload consumes no draws.
     */
    @Test
    void nullParentsAreRejectedOnBothOverloads() {
        Permutation seven = Permutation.of(SEVEN_A);
        ScriptedRandom noDraws = new ScriptedRandom();
        assertThatThrownBy(() -> ox.crossover(null, seven, noDraws))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ox.crossover(seven, null, noDraws))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ox.crossover(null, seven, 0, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ox.crossover(seven, null, 0, 1))
                .isInstanceOf(NullPointerException.class);
        assertThat(noDraws.bounds()).isEmpty();
    }

    /**
     * Requires null generator rejection for ordinary, empty and singleton parents.
     */
    @Test
    void nullRandomIsRejectedForOrdinaryEmptyAndSingletonParents() {
        assertThatThrownBy(() -> ox.crossover(Permutation.of(SEVEN_A), Permutation.of(SEVEN_B),
                null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ox.crossover(Permutation.of(), Permutation.of(), null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ox.crossover(Permutation.of(4), Permutation.of(4), null))
                .isInstanceOf(NullPointerException.class);
    }

    /**
     * Requires size or identifier-universe mismatches to be rejected before randomness, on both overloads.
     */
    @Test
    void mismatchedUniverseIsRejectedBeforeAnyDrawOnBothOverloads() {
        Permutation seven = Permutation.of(SEVEN_A);
        ScriptedRandom noDraws = new ScriptedRandom();
        assertThatThrownBy(() -> ox.crossover(seven, Permutation.of(1, 3), noDraws))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, Permutation.of(1, 2, 3, 4, 5, 6, 8), noDraws))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, Permutation.of(1, 3), 0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, Permutation.of(1, 2, 3, 4, 5, 6, 8), 0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(noDraws.bounds()).isEmpty();
    }

    /**
     * Rejects negative, reversed or out-of-range cut boundaries.
     */
    @Test
    void invalidCutsAreRejected() {
        Permutation seven = Permutation.of(SEVEN_A);
        Permutation other = Permutation.of(SEVEN_B);
        assertThatThrownBy(() -> ox.crossover(seven, other, -1, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, other, 2, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, other, 4, 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, other, 2, 8))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ox.crossover(seven, other, 8, 8))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Repeats boundary and full-interval oracles, and requires identical-parent inputs to retain order for representative intervals.
     */
    @Test
    void emptyIntervalsAtBoundariesAndFullIntervalReturnExpectedParents() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        assertThat(ox.crossover(first, second, 0, 0)).isEqualTo(second);
        assertThat(ox.crossover(first, second, 3, 3)).isEqualTo(second);
        assertThat(ox.crossover(first, second, 7, 7)).isEqualTo(second);
        assertThat(ox.crossover(first, second, 0, 7)).isEqualTo(first);
        assertThat(ox.crossover(first, first, 0, 0)).isEqualTo(first);
        assertThat(ox.crossover(first, first, 2, 5)).isEqualTo(first);
        assertThat(ox.crossover(first, first, 0, 7)).isEqualTo(first);
    }

    /**
     * Mutates an exported child array and checks child value, parent values, parent hash codes and repeat output remain unchanged.
     */
    @Test
    void parentsAndHashCodesAreUnchangedAndOutputCannotAliasState() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        int firstHash = first.hashCode();
        int secondHash = second.hashCode();

        Permutation child = ox.crossover(first, second, 2, 5);
        int[] exported = child.toArray();
        exported[0] = Integer.MIN_VALUE;

        assertThat(child).isEqualTo(Permutation.of(3, 6, 7, 2, 1, 5, 4));
        assertThat(first).isEqualTo(Permutation.of(SEVEN_A));
        assertThat(second).isEqualTo(Permutation.of(SEVEN_B));
        assertThat(first.hashCode()).isEqualTo(firstHash);
        assertThat(second.hashCode()).isEqualTo(secondHash);
        assertThat(ox.crossover(first, second, 2, 5)).isEqualTo(child);
    }

    /**
     * Checks ten children from seed 42 repeat exactly, differ from seed seven and match standalone sequences when both caller streams are interleaved.
     */
    @Test
    void equalSeedsProduceIdenticalSequencesAndOperatorReuseDoesNotShareRandomness() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        List<Permutation> seed42 = childSequence(first, second, new Random(42L));
        List<Permutation> seed7 = childSequence(first, second, new Random(7L));

        assertThat(childSequence(first, second, new Random(42L))).isEqualTo(seed42);
        assertThat(seed7).isNotEqualTo(seed42);

        Random left = new Random(42L);
        Random right = new Random(7L);
        List<Permutation> leftInterleaved = new ArrayList<>();
        List<Permutation> rightInterleaved = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            leftInterleaved.add(ox.crossover(first, second, left));
            rightInterleaved.add(ox.crossover(first, second, right));
        }
        assertThat(leftInterleaved).isEqualTo(seed42);
        assertThat(rightInterleaved).isEqualTo(seed7);
    }

    /**
     * Enumerates all six permutations of three identifiers for both parents and all ten legal half-open intervals, checking 360 cases.
     */
    @Test
    void smallExhaustiveGridPreservesUniverseSegmentAndCyclicOutsideOrder() {
        int[][] permutations = {
                {0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}
        };
        int cases = 0;
        for (int[] firstValues : permutations) {
            for (int[] secondValues : permutations) {
                for (int from = 0; from <= 3; from++) {
                    for (int to = from; to <= 3; to++) {
                        Permutation child = ox.crossover(Permutation.of(firstValues),
                                Permutation.of(secondValues), from, to);
                        assertGridInvariants(firstValues, secondValues, from, to, child);
                        cases++;
                    }
                }
            }
        }
        assertThat(cases).isEqualTo(360);
    }

    /**
     * Checks child length, identifier universe, exact copied segment and cyclic order of donor identifiers outside that segment.
     * @param firstValues segment donor
     * @param secondValues order donor
     * @param from inclusive cut start
     * @param to exclusive cut end
     * @param child produced permutation
     */
    private static void assertGridInvariants(int[] firstValues, int[] secondValues,
                                             int from, int to, Permutation child) {
        int size = firstValues.length;
        assertThat(child.size()).isEqualTo(size);
        assertThat(child.hasSameElementsAs(Permutation.of(secondValues))).isTrue();

        Set<Integer> copied = new HashSet<>();
        for (int i = from; i < to; i++) {
            assertThat(child.get(i)).isEqualTo(firstValues[i]);
            copied.add(firstValues[i]);
        }

        List<Integer> expectedOutsideOrder = new ArrayList<>();
        List<Integer> actualOutsideOrder = new ArrayList<>();
        for (int offset = 0; offset < size; offset++) {
            int secondValue = secondValues[(to + offset) % size];
            if (!copied.contains(secondValue)) {
                expectedOutsideOrder.add(secondValue);
            }
            int position = (to + offset) % size;
            if (position < from || position >= to) {
                actualOutsideOrder.add(child.get(position));
            }
        }
        assertThat(actualOutsideOrder).isEqualTo(expectedOutsideOrder);
    }

    /**
     * Runs ten crossovers using the supplied stream and fixed parents.
     * @param first first parent
     * @param second second parent
     * @param random caller-owned seeded stream
     * @return children in generation order
     */
    private List<Permutation> childSequence(Permutation first, Permutation second, Random random) {
        List<Permutation> children = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            children.add(ox.crossover(first, second, random));
        }
        return children;
    }

    /**
     * Asserts exact offspring for explicit half-open cut boundaries.
     * @param first first parent identifiers
     * @param second second parent identifiers
     * @param from inclusive cut start
     * @param to exclusive cut end
     * @param expected expected child identifiers
     */
    private void assertChild(int[] first, int[] second, int from, int to, int[] expected) {
        assertThat(ox.crossover(Permutation.of(first), Permutation.of(second), from, to))
                .isEqualTo(Permutation.of(expected));
    }

    /**
     * Checks the child against a literal oracle and requires exactly two bounded draws with bounds eight and seven.
     * @param draws scripted bounded integers
     * @param expected expected child identifiers
     */
    private void assertRandomChild(int[] draws, int[] expected) {
        ScriptedRandom random = new ScriptedRandom(draws);
        Permutation child = ox.crossover(Permutation.of(SEVEN_A), Permutation.of(SEVEN_B), random);
        assertThat(child).isEqualTo(Permutation.of(expected));
        random.assertExhaustedWithBounds(8, 7);
    }

    /**
     * Test double accepting only scripted bounded integer draws; unexpected inherited draws fail immediately.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Serialization identifier; the transient script and bounds are not a persistence fixture.
         */
        private static final long serialVersionUID = 1L;

        /**
         * Remaining scripted integer values in FIFO order.
         */
        private final transient Deque<Integer> script = new ArrayDeque<>();
        /**
         * Recorded bounds in chronological order, including a failed request.
         */
        private final transient List<Integer> bounds = new ArrayList<>();

        /**
         * Initializes the bounded-draw script in order.
         * @param values scripted integers
         */
        ScriptedRandom(int... values) {
            super(0L);
            for (int value : values) {
                script.add(value);
            }
        }

        /**
         * Records the requested bound and consumes a valid scripted value, rejecting exhaustion or out-of-range values.
         * @param bound exclusive upper limit
         * @return next scripted integer
         * @throws AssertionError for an unexpected or invalid draw
         */
        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            if (script.isEmpty()) {
                throw new AssertionError("Unexpected draw with bound " + bound);
            }
            int value = script.removeFirst();
            if (value < 0 || value >= bound) {
                throw new AssertionError("Scripted value " + value + " outside bound " + bound);
            }
            return value;
        }

        /**
         * Rejects calls to the inherited primitive generator.
         * @param bits ignored bit count
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("Unexpected unbounded draw");
        }

        /**
         * Returns the live bounds list for test inspection.
         * @return requested bounds
         */
        List<Integer> bounds() {
            return bounds;
        }

        /**
         * Checks the exact requested bounds and absence of remaining scripted values.
         * @param expected expected bounds in chronological order
         */
        void assertExhaustedWithBounds(int... expected) {
            assertThat(bounds).containsExactly(Arrays.stream(expected).boxed()
                    .toArray(Integer[]::new));
            assertThat(script).isEmpty();
        }
    }
}
