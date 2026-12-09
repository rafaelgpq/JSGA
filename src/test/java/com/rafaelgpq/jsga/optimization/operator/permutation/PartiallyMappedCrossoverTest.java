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
 * Regression tests for partially mapped crossover, including literal mapping-chain oracles, exhaustive finite invariants, ownership and scripted cut consumption.
 */
class PartiallyMappedCrossoverTest {

    /**
     * First seven-identifier parent fixture.
     */
    private static final int[] SEVEN_A = {3, 5, 7, 2, 1, 4, 6};
    /**
     * Second parent using the identical identifier universe in another order.
     */
    private static final int[] SEVEN_B = {1, 3, 2, 6, 7, 5, 4};

    /**
     * Stateless partially mapped crossover under test.
     */
    private final PartiallyMappedCrossover pmx = new PartiallyMappedCrossover();

    /**
     * Checks literal offspring for explicit intervals, including multi-step conflict mapping, edge cuts and reversed parent roles.
     */
    @Test
    void explicitCutsProduceExactOffspringIncludingMappingChains() {
        assertChild(SEVEN_A, SEVEN_B, 2, 5, new int[] {6, 3, 7, 2, 1, 5, 4});
        assertChild(SEVEN_B, SEVEN_A, 2, 5, new int[] {3, 5, 2, 6, 7, 4, 1});
        assertChild(SEVEN_A, SEVEN_B, 0, 1, new int[] {3, 1, 2, 6, 7, 5, 4});
        assertChild(SEVEN_A, SEVEN_B, 6, 7, new int[] {1, 3, 2, 4, 7, 5, 6});
        assertChild(new int[] {1, 2, 3, 4, 5, 6, 7, 8}, new int[] {3, 7, 5, 1, 6, 8, 2, 4},
                2, 6, new int[] {8, 7, 3, 4, 5, 6, 2, 1});
        assertChild(new int[] {Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE},
                new int[] {0, Integer.MIN_VALUE, Integer.MAX_VALUE, -1},
                1, 3, new int[] {Integer.MAX_VALUE, -1, 0, Integer.MIN_VALUE});
    }

    /**
     * Requires empty intervals to produce the second parent and the full interval to produce the first, including degenerate sizes.
     */
    @Test
    void emptyAndFullIntervalsReturnSecondAndFirstParents() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        assertThat(pmx.crossover(first, second, 3, 3)).isEqualTo(second);
        assertThat(pmx.crossover(first, second, 0, 0)).isEqualTo(second);
        assertThat(pmx.crossover(first, second, 7, 7)).isEqualTo(second);
        assertThat(pmx.crossover(first, second, 0, 7)).isEqualTo(first);

        Permutation empty = Permutation.of();
        assertThat(pmx.crossover(empty, empty, 0, 0)).isEqualTo(empty);

        Permutation singleton = Permutation.of(Integer.MIN_VALUE);
        assertThat(pmx.crossover(singleton, singleton, 0, 0)).isEqualTo(singleton);
        assertThat(pmx.crossover(singleton, singleton, 1, 1)).isEqualTo(singleton);
        assertThat(pmx.crossover(singleton, singleton, 0, 1)).isEqualTo(singleton);
    }

    /**
     * Checks four scripted cut pairs and exact offspring, including reversed boundaries, adjacent boundaries and a full interval.
     */
    @Test
    void randomizedCallUsesTwoBoundedDrawsAndSamplesExpectedIntervals() {
        assertRandomChild(new int[] {2, 4}, new int[] {6, 3, 7, 2, 1, 5, 4});
        assertRandomChild(new int[] {5, 2}, new int[] {6, 3, 7, 2, 1, 5, 4});
        assertRandomChild(new int[] {2, 2}, new int[] {1, 3, 7, 6, 2, 5, 4});
        assertRandomChild(new int[] {0, 6}, SEVEN_A);
    }

    /**
     * Exercises the generic crossover interface with exact result [6, 3, 7, 2, 1, 5, 4] and bounds eight and seven.
     */
    @Test
    void typedReferenceDelegatesToRandomizedCrossover() {
        CrossoverOperator<Permutation> operator = pmx;
        ScriptedRandom random = new ScriptedRandom(2, 4);
        Permutation child = operator.crossover(Permutation.of(SEVEN_A), Permutation.of(SEVEN_B),
                random);
        assertThat(child).isEqualTo(Permutation.of(6, 3, 7, 2, 1, 5, 4));
        random.assertExhaustedWithBounds(8, 7);
    }

    /**
     * Rejects null parents and incompatible universes before any bounded draws; also checks explicit-cut validation.
     */
    @Test
    void invalidParentsAreRejectedBeforeAnyDraw() {
        Permutation seven = Permutation.of(SEVEN_A);
        ScriptedRandom noDraws = new ScriptedRandom();
        assertThatThrownBy(() -> pmx.crossover(null, seven, noDraws))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, null, noDraws))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, Permutation.of(1, 3), noDraws))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, Permutation.of(1, 2, 3, 4, 5, 6, 8), noDraws))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pmx.crossover(null, seven, 0, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, Permutation.of(1, 2, 3, 4, 5, 6, 8), 0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(noDraws.bounds()).isEmpty();
    }

    /**
     * Requires null generator rejection even for empty and singleton parents.
     */
    @Test
    void nullRandomIsRejectedEvenForEmptyAndSingletonParents() {
        assertThatThrownBy(() -> pmx.crossover(Permutation.of(), Permutation.of(), null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> pmx.crossover(Permutation.of(4), Permutation.of(4), null))
                .isInstanceOf(NullPointerException.class);
    }

    /**
     * Rejects negative, reversed or out-of-range explicit cuts.
     */
    @Test
    void invalidCutsAreRejected() {
        Permutation seven = Permutation.of(SEVEN_A);
        Permutation other = Permutation.of(SEVEN_B);
        assertThatThrownBy(() -> pmx.crossover(seven, other, -1, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, other, 2, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, other, 4, 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, other, 2, 8))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pmx.crossover(seven, other, 8, 8))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Requires empty and singleton outputs to remain equal to the parent without bounded draws.
     */
    @Test
    void emptyAndSingletonRandomizedCallsReturnEqualParentsWithoutDraws() {
        ScriptedRandom random = new ScriptedRandom();
        assertThat(pmx.crossover(Permutation.of(), Permutation.of(), random))
                .isEqualTo(Permutation.of());
        assertThat(pmx.crossover(Permutation.of(-7), Permutation.of(-7), random))
                .isEqualTo(Permutation.of(-7));
        assertThat(random.bounds()).isEmpty();
    }

    /**
     * Requires two bounded draws for identical parents of lengths seven and two, preserving their order.
     */
    @Test
    void identicalParentsStillMakeTwoDrawsAndReturnTheSameOrder() {
        Permutation parent = Permutation.of(SEVEN_A);
        ScriptedRandom random = new ScriptedRandom(1, 3);
        assertThat(pmx.crossover(parent, parent, random)).isEqualTo(parent);
        random.assertExhaustedWithBounds(8, 7);

        Permutation pair = Permutation.of(2, 1);
        ScriptedRandom pairRandom = new ScriptedRandom(0, 0);
        assertThat(pmx.crossover(pair, pair, pairRandom)).isEqualTo(pair);
        pairRandom.assertExhaustedWithBounds(3, 2);
    }

    /**
     * Modifies an exported child array and verifies both parent values and hashes, child value and repeat output remain unchanged.
     */
    @Test
    void parentsAndHashCodesAreUnchangedAndOutputCannotAliasState() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        int firstHash = first.hashCode();
        int secondHash = second.hashCode();

        Permutation child = pmx.crossover(first, second, 2, 5);
        int[] exported = child.toArray();
        exported[0] = Integer.MIN_VALUE;

        assertThat(child).isEqualTo(Permutation.of(6, 3, 7, 2, 1, 5, 4));
        assertThat(first).isEqualTo(Permutation.of(SEVEN_A));
        assertThat(second).isEqualTo(Permutation.of(SEVEN_B));
        assertThat(first.hashCode()).isEqualTo(firstHash);
        assertThat(second.hashCode()).isEqualTo(secondHash);
        assertThat(pmx.crossover(first, second, 2, 5)).isEqualTo(child);
    }

    /**
     * Compares ten seeded outputs, requiring equal seeds to repeat and the selected different seed to produce a different sequence.
     */
    @Test
    void equalSeedsProduceIdenticalSequencesAndStatelessOperatorDoesNotShareRandomness() {
        Permutation first = Permutation.of(SEVEN_A);
        Permutation second = Permutation.of(SEVEN_B);
        List<Permutation> firstRun = childSequence(first, second, new Random(42L));
        List<Permutation> secondRun = childSequence(first, second, new Random(42L));
        assertThat(firstRun).containsExactlyElementsOf(secondRun);
        assertThat(childSequence(first, second, new Random(7L)))
                .isNotEqualTo(firstRun);
    }

    /**
     * Enumerates six permutations of three identifiers for each parent and ten cut intervals, checking 360 cases.
     */
    @Test
    void smallExhaustiveGridPreservesUniverseSegmentAndOutsideIdentifiers() {
        int[][] permutations = {
                {0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}
        };
        int cases = 0;
        for (int[] firstValues : permutations) {
            for (int[] secondValues : permutations) {
                for (int from = 0; from <= 3; from++) {
                    for (int to = from; to <= 3; to++) {
                        Permutation first = Permutation.of(firstValues);
                        Permutation second = Permutation.of(secondValues);
                        Permutation child = pmx.crossover(first, second, from, to);
                        assertGridInvariants(firstValues, secondValues, from, to, child);
                        cases++;
                    }
                }
            }
        }
        assertThat(cases).isEqualTo(360);
    }

    /**
     * Checks universe preservation, exact copied segment and retention of nonconflicting second-parent identifiers at their original outside positions.
     * @param firstValues segment donor
     * @param secondValues outside-position donor
     * @param from inclusive cut start
     * @param to exclusive cut end
     * @param child produced permutation
     */
    private static void assertGridInvariants(int[] firstValues, int[] secondValues,
                                             int from, int to, Permutation child) {
        assertThat(child.size()).isEqualTo(3);
        assertThat(child.hasSameElementsAs(Permutation.of(secondValues))).isTrue();
        Set<Integer> segment = new HashSet<>();
        for (int i = from; i < to; i++) {
            segment.add(firstValues[i]);
            assertThat(child.get(i)).isEqualTo(firstValues[i]);
        }
        for (int i = 0; i < 3; i++) {
            if (i < from || i >= to) {
                if (!segment.contains(secondValues[i])) {
                    assertThat(child.get(i)).isEqualTo(secondValues[i]);
                }
            }
        }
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
            children.add(pmx.crossover(first, second, random));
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
        assertThat(pmx.crossover(Permutation.of(first), Permutation.of(second), from, to))
                .isEqualTo(Permutation.of(expected));
    }

    /**
     * Checks the child against a literal oracle and requires exactly two bounded draws with bounds eight and seven.
     * @param draws scripted bounded integers
     * @param expected expected child identifiers
     */
    private void assertRandomChild(int[] draws, int[] expected) {
        ScriptedRandom random = new ScriptedRandom(draws);
        Permutation child = pmx.crossover(Permutation.of(SEVEN_A), Permutation.of(SEVEN_B), random);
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
