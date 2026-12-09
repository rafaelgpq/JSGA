package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.representation.Permutation;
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
 * Tests permutation swap mutation using literal swaps, strict gate boundaries, exact random-event ordering, immutability and exhaustive three-identifier fixtures.
 */
class SwapMutationTest {

    /**
     * Seven-identifier input fixture.
     */
    private static final int[] SEVEN_A = {3, 5, 7, 2, 1, 4, 6};
    /**
     * Configured probability for intermediate-rate tests.
     */
    private static final double RATE = 0.25;
    /**
     * Scripted uniform gate below the configured probability.
     */
    private static final double GATE = 0.1;

    /**
     * Stateless swap operator under test.
     */
    private final SwapMutation swap = new SwapMutation();

    /**
     * Checks four fixed swap oracles and the event order: uniform gate, bounded index of size seven, then bounded index of size six with remapping to a distinct position.
     */
    @Test
    void fixedSwapsUseExactPositionsEventOrderAndBounds() {
        assertMutation(SEVEN_A, RATE, GATE, new int[] {1, 4}, new int[] {3, 4, 7, 2, 1, 5, 6},
                "D", "I(7)", "I(6)");
        assertMutation(SEVEN_A, RATE, GATE, new int[] {5, 1}, new int[] {3, 4, 7, 2, 1, 5, 6},
                "D", "I(7)", "I(6)");
        assertMutation(SEVEN_A, RATE, GATE, new int[] {2, 2}, new int[] {3, 5, 2, 7, 1, 4, 6},
                "D", "I(7)", "I(6)");
        assertMutation(SEVEN_A, RATE, GATE, new int[] {0, 5}, new int[] {6, 5, 7, 2, 1, 4, 3},
                "D", "I(7)", "I(6)");
    }

    /**
     * Requires a gate equal to the configured rate to leave the input unchanged, consuming only the gate.
     */
    @Test
    void gateAtRateIsRejectedAndOnlyTheGateIsDrawn() {
        assertMutation(SEVEN_A, RATE, RATE, new int[] {}, SEVEN_A, "D");
    }

    /**
     * Checks nextDown(rate) triggers the swap and nextUp(rate) leaves the permutation unchanged, with corresponding event traces.
     */
    @Test
    void gateJustBelowRateSwapsAndJustAboveRateDoesNot() {
        assertMutation(SEVEN_A, RATE, Math.nextDown(RATE), new int[] {2, 2},
                new int[] {3, 5, 2, 7, 1, 4, 6}, "D", "I(7)", "I(6)");
        assertMutation(SEVEN_A, RATE, Math.nextUp(RATE), new int[] {}, SEVEN_A, "D");
    }

    /**
     * Requires a successful rate-one gate to swap two positions in two- and four-element permutations, including extreme signed identifiers.
     */
    @Test
    void rateOneAlwaysSwapsWhileStillDrawingTheGate() {
        assertMutation(new int[] {2, 1}, 1.0, Math.nextDown(1.0), new int[] {0, 0},
                new int[] {1, 2}, "D", "I(2)", "I(1)");
        assertMutation(new int[] {Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE}, 1.0, 0.0,
                new int[] {0, 2}, new int[] {Integer.MAX_VALUE, -1, 0, Integer.MIN_VALUE},
                "D", "I(4)", "I(3)");
    }

    /**
     * Exercises the generic mutation interface with a literal offspring oracle and exact three-event trace.
     */
    @Test
    void typedReferenceExecutesSuccessfulOracle() {
        MutationOperator<Permutation> operator = swap;
        ScriptedRandom random = new ScriptedRandom(GATE, 2, 2);
        Permutation child = operator.mutate(Permutation.of(SEVEN_A), RATE, random);
        assertThat(child).isEqualTo(Permutation.of(3, 5, 2, 7, 1, 4, 6));
        random.assertEvents("D", "I(7)", "I(6)");
    }

    /**
     * Requires null candidate or generator rejection before any random draws, including degenerate inputs and zero rates.
     */
    @Test
    void nullSolutionOrRandomIsRejectedBeforeAnyRandomness() {
        ScriptedRandom noDraws = new ScriptedRandom();
        assertThatThrownBy(() -> swap.mutate(null, RATE, noDraws))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> swap.mutate(null, 0.0, noDraws))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> swap.mutate(Permutation.of(), 0.0, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> swap.mutate(Permutation.of(7), 0.25, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> swap.mutate(Permutation.of(SEVEN_A), 0.0, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> swap.mutate(Permutation.of(SEVEN_A), RATE, null))
                .isInstanceOf(NullPointerException.class);
        assertThat(noDraws.events()).isEmpty();
    }

    /**
     * Rejects nonfinite, negative and greater-than-one probabilities without consuming randomness.
     */
    @Test
    void invalidRatesAreRejectedWithoutDraws() {
        double[] invalidRates = {
                Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.1,
                -Double.MIN_VALUE, Math.nextUp(1.0)
        };
        for (double rate : invalidRates) {
            ScriptedRandom random = new ScriptedRandom();
            assertThatThrownBy(() -> swap.mutate(Permutation.of(SEVEN_A), rate, random))
                    .as("ordinary rate %s", rate)
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> swap.mutate(Permutation.of(), rate, random))
                    .as("empty rate %s", rate)
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> swap.mutate(Permutation.of(7), rate, random))
                    .as("singleton rate %s", rate)
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(random.events()).isEmpty();
        }
    }

    /**
     * Requires zero rate and sizes zero or one to return the identical immutable input reference without drawing.
     */
    @Test
    void zeroRateAndDegenerateSizesReturnEqualValuesWithoutDraws() {
        ScriptedRandom random = new ScriptedRandom();
        Permutation empty = Permutation.of();
        Permutation singleton = Permutation.of(Integer.MIN_VALUE);
        for (double rate : new double[] {0.0, RATE, 1.0}) {
            assertThat(swap.mutate(empty, rate, random)).isSameAs(empty);
            assertThat(swap.mutate(singleton, rate, random)).isSameAs(singleton);
        }
        Permutation seven = Permutation.of(SEVEN_A);
        assertThat(swap.mutate(seven, 0.0, random)).isSameAs(seven);
        assertThat(swap.mutate(seven, -0.0, random)).isSameAs(seven);
        assertThat(random.events()).isEmpty();
    }

    /**
     * Mutates the exported child array and requires unchanged child value, input order and input hash.
     */
    @Test
    void inputIsNeverChangedAndExportedChildCannotAliasState() {
        Permutation input = Permutation.of(SEVEN_A);
        int hashBefore = input.hashCode();
        Permutation child = swap.mutate(input, RATE, new ScriptedRandom(GATE, 2, 2));
        int[] exported = child.toArray();
        exported[0] = 999;
        assertThat(child).isEqualTo(Permutation.of(3, 5, 2, 7, 1, 4, 6));
        assertThat(input).isEqualTo(Permutation.of(SEVEN_A));
        assertThat(input.hashCode()).isEqualTo(hashBefore);
        assertThat(input.toArray()).containsExactly(SEVEN_A);
    }

    /**
     * Compares twenty consecutive outputs from two fresh seed-seven streams.
     */
    @Test
    void freshEqualSeedsProduceEqualRepeatedSequences() {
        Permutation parent = Permutation.of(SEVEN_A);
        assertThat(sequence(new Random(7L), parent, 20))
                .isEqualTo(sequence(new Random(7L), parent, 20));
    }

    /**
     * Requires interleaved calls on one operator using seeds 11 and 22 to match each caller's independent 15-result sequence.
     */
    @Test
    void interleavedCallersOnSharedOperatorMatchTheirStandaloneSequences() {
        Permutation parent = Permutation.of(SEVEN_A);
        List<Permutation> firstAlone = sequence(new Random(11L), parent, 15);
        List<Permutation> secondAlone = sequence(new Random(22L), parent, 15);

        Random first = new Random(11L);
        Random second = new Random(22L);
        List<Permutation> firstInterleaved = new ArrayList<>();
        List<Permutation> secondInterleaved = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            firstInterleaved.add(swap.mutate(parent, 0.5, first));
            secondInterleaved.add(swap.mutate(parent, 0.5, second));
        }
        assertThat(firstInterleaved).isEqualTo(firstAlone);
        assertThat(secondInterleaved).isEqualTo(secondAlone);
    }

    /**
     * Enumerates six permutations of three identifiers and all six ordered distinct-position choices; checks the event trace, exact exchange and preservation of the universe.
     */
    @Test
    void finiteGridSwapsExactlyTwoDistinctPositionsForEveryScriptedCase() {
        int[][] permutations = {
                {0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}
        };
        int cases = 0;
        for (int[] values : permutations) {
            Permutation input = Permutation.of(values);
            for (int first = 0; first < 3; first++) {
                for (int rawSecond = 0; rawSecond < 2; rawSecond++) {
                    ScriptedRandom random = new ScriptedRandom(0.0, first, rawSecond);
                    Permutation child = swap.mutate(input, 1.0, random);
                    random.assertEvents("D", "I(3)", "I(2)");
                    assertThat(child.size()).isEqualTo(3);
                    assertThat(child.hasSameElementsAs(input)).isTrue();
                    assertThat(input.toArray()).containsExactly(values);
                    List<Integer> changed = new ArrayList<>();
                    for (int i = 0; i < 3; i++) {
                        if (child.get(i) != values[i]) {
                            changed.add(i);
                        }
                    }
                    assertThat(changed).hasSize(2);
                    int a = changed.get(0);
                    int b = changed.get(1);
                    assertThat(child.get(a)).isEqualTo(values[b]);
                    assertThat(child.get(b)).isEqualTo(values[a]);
                    cases++;
                }
            }
        }
        assertThat(cases).isEqualTo(36);
    }

    /**
     * Uses a scripted gate and indices, then checks the exact resulting permutation and all random events.
     * @param input input identifiers
     * @param rate mutation probability
     * @param gate scripted uniform
     * @param ints scripted bounded indices
     * @param expected expected identifiers
     * @param events expected random events
     */
    private void assertMutation(int[] input, double rate, double gate, int[] ints,
            int[] expected, String... events) {
        ScriptedRandom random = new ScriptedRandom(gate, ints);
        Permutation child = swap.mutate(Permutation.of(input), rate, random);
        assertThat(child).isEqualTo(Permutation.of(expected));
        random.assertEvents(events);
    }

    /**
     * Returns repeated mutations of the same immutable parent at rate 0.5.
     * @param random caller stream
     * @param parent unchanged input
     * @param count number of calls
     * @return results in call order
     */
    private List<Permutation> sequence(Random random, Permutation parent, int count) {
        List<Permutation> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            results.add(swap.mutate(parent, 0.5, random));
        }
        return results;
    }

    /**
     * Test double permitting at most one configured gate and a finite script of bounded indices.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Serialization identifier; this is not a persistence test fixture.
         */
        private static final long serialVersionUID = 1L;

        /**
         * Remaining bounded index values.
         */
        private final transient Deque<Integer> script = new ArrayDeque<>();
        /**
         * Chronological gate and bounded-index event trace.
         */
        private final transient List<String> events = new ArrayList<>();
        /**
         * Configured gate value.
         */
        private final double gate;
        /**
         * Whether a gate is permitted by the constructor.
         */
        private final boolean gateAllowed;
        /**
         * Whether the gate has already been consumed.
         */
        private boolean gateUsed;

        /**
         * Constructs a fixture forbidding any gate or integer draw.
         */
        ScriptedRandom() {
            super(0L);
            this.gate = 0.0;
            this.gateAllowed = false;
        }

        /**
         * Constructs a one-gate fixture with supplied bounded indices.
         * @param gate uniform gate value
         * @param values bounded index script
         */
        ScriptedRandom(double gate, int... values) {
            super(0L);
            this.gate = gate;
            this.gateAllowed = true;
            for (int value : values) {
                script.add(value);
            }
        }

        /**
         * Consumes the single allowed gate and records D; rejects missing or repeated gates.
         * @return configured gate
         * @throws AssertionError on unexpected draw
         */
        @Override
        public double nextDouble() {
            if (!gateAllowed || gateUsed) {
                throw new AssertionError("Unexpected gate draw");
            }
            gateUsed = true;
            events.add("D");
            return gate;
        }

        /**
         * Records the bound and consumes a valid scripted integer, rejecting exhaustion or invalid range.
         * @param bound exclusive upper limit
         * @return scripted index
         * @throws AssertionError on unexpected or invalid draw
         */
        @Override
        public int nextInt(int bound) {
            events.add("I(" + bound + ")");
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
         * Rejects inherited unbounded primitive draws.
         * @param bits unused bit count
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("Unexpected unbounded draw");
        }

        /**
         * Returns the live event list for inspection.
         * @return chronological events
         */
        List<String> events() {
            return events;
        }

        /**
         * Checks exact event sequence and exhaustion of the bounded-index script.
         * @param expected expected events
         */
        void assertEvents(String... expected) {
            assertThat(events).containsExactly(expected);
            assertThat(script).isEmpty();
        }
    }
}
