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

class SwapMutationTest {

    private static final int[] SEVEN_A = {3, 5, 7, 2, 1, 4, 6};
    private static final double RATE = 0.25;
    private static final double GATE = 0.1;

    private final SwapMutation swap = new SwapMutation();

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

    @Test
    void gateAtRateIsRejectedAndOnlyTheGateIsDrawn() {
        assertMutation(SEVEN_A, RATE, RATE, new int[] {}, SEVEN_A, "D");
    }

    @Test
    void gateJustBelowRateSwapsAndJustAboveRateDoesNot() {
        assertMutation(SEVEN_A, RATE, Math.nextDown(RATE), new int[] {2, 2},
                new int[] {3, 5, 2, 7, 1, 4, 6}, "D", "I(7)", "I(6)");
        assertMutation(SEVEN_A, RATE, Math.nextUp(RATE), new int[] {}, SEVEN_A, "D");
    }

    @Test
    void rateOneAlwaysSwapsWhileStillDrawingTheGate() {
        assertMutation(new int[] {2, 1}, 1.0, Math.nextDown(1.0), new int[] {0, 0},
                new int[] {1, 2}, "D", "I(2)", "I(1)");
        assertMutation(new int[] {Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE}, 1.0, 0.0,
                new int[] {0, 2}, new int[] {Integer.MAX_VALUE, -1, 0, Integer.MIN_VALUE},
                "D", "I(4)", "I(3)");
    }

    @Test
    void typedReferenceExecutesSuccessfulOracle() {
        MutationOperator<Permutation> operator = swap;
        ScriptedRandom random = new ScriptedRandom(GATE, 2, 2);
        Permutation child = operator.mutate(Permutation.of(SEVEN_A), RATE, random);
        assertThat(child).isEqualTo(Permutation.of(3, 5, 2, 7, 1, 4, 6));
        random.assertEvents("D", "I(7)", "I(6)");
    }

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

    @Test
    void freshEqualSeedsProduceEqualRepeatedSequences() {
        Permutation parent = Permutation.of(SEVEN_A);
        assertThat(sequence(new Random(7L), parent, 20))
                .isEqualTo(sequence(new Random(7L), parent, 20));
    }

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

    private void assertMutation(int[] input, double rate, double gate, int[] ints,
            int[] expected, String... events) {
        ScriptedRandom random = new ScriptedRandom(gate, ints);
        Permutation child = swap.mutate(Permutation.of(input), rate, random);
        assertThat(child).isEqualTo(Permutation.of(expected));
        random.assertEvents(events);
    }

    private List<Permutation> sequence(Random random, Permutation parent, int count) {
        List<Permutation> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            results.add(swap.mutate(parent, 0.5, random));
        }
        return results;
    }

    private static final class ScriptedRandom extends Random {
        private static final long serialVersionUID = 1L;

        private final transient Deque<Integer> script = new ArrayDeque<>();
        private final transient List<String> events = new ArrayList<>();
        private final double gate;
        private final boolean gateAllowed;
        private boolean gateUsed;

        ScriptedRandom() {
            super(0L);
            this.gate = 0.0;
            this.gateAllowed = false;
        }

        ScriptedRandom(double gate, int... values) {
            super(0L);
            this.gate = gate;
            this.gateAllowed = true;
            for (int value : values) {
                script.add(value);
            }
        }

        @Override
        public double nextDouble() {
            if (!gateAllowed || gateUsed) {
                throw new AssertionError("Unexpected gate draw");
            }
            gateUsed = true;
            events.add("D");
            return gate;
        }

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

        @Override
        protected int next(int bits) {
            throw new AssertionError("Unexpected unbounded draw");
        }

        List<String> events() {
            return events;
        }

        void assertEvents(String... expected) {
            assertThat(events).containsExactly(expected);
            assertThat(script).isEmpty();
        }
    }
}
