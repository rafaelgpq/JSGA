package com.rafaelgpq.jsga.optimization.selection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class StochasticUniversalParentSelectionTest {
    private static final double LAST = Math.nextDown(1.0);

    @Test
    void validatesArgumentsEvenForZeroBudget() {
        ParentSelection policy = new StochasticUniversalParentSelection();
        assertThatThrownBy(() -> policy.prepare(null, ObjectiveDirection.MINIMIZE, 0))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.prepare(List.of(1.0), null, 0))
                .isInstanceOf(NullPointerException.class);
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertThatThrownBy(() -> policy.prepare(Arrays.asList(1.0, null), direction, 0))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> policy.prepare(List.of(), direction, 0))
                    .isInstanceOf(IllegalArgumentException.class);
            for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
                assertThatThrownBy(() -> policy.prepare(List.of(1.0, bad), direction, 0))
                        .isInstanceOf(IllegalArgumentException.class);
            }
            assertThatThrownBy(() -> policy.prepare(List.of(1.0), direction, -1))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void uniformRoundKeepsOnePhaseIncludingTheUpperEndpointNeighbor() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double phase : new double[] {0.0, 0.5, LAST}) {
                assertRound(Collections.nCopies(4, 7.0), direction, phase, 0, 1, 2, 3);
            }
        }
    }

    @Test
    void weightedMinAndMaxProduceLiteralCorrelatedSequences() {
        assertRound(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MINIMIZE, 0.5, 0, 0, 0, 1, 1, 2);
        assertRound(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MAXIMIZE, 0.5, 1, 2, 2, 3, 3, 3);
    }

    @Test
    void sharedMappingHandlesNegativeExtremeAndSubnormalScores() {
        for (List<Double> scores : List.of(List.of(-10.0, 0.0, 10.0),
                List.of(-Double.MAX_VALUE, 0.0, Double.MAX_VALUE))) {
            assertRound(scores, ObjectiveDirection.MINIMIZE, 0.5, 0, 0, 0, 0, 1, 1);
            assertRound(scores, ObjectiveDirection.MAXIMIZE, 0.5, 1, 1, 2, 2, 2, 2);
        }
        List<Double> subnormal = List.of(0.0, Double.MIN_VALUE, Double.MAX_VALUE);
        assertRound(subnormal, ObjectiveDirection.MINIMIZE, 0.5, 0, 0, 1, 1);
        assertRound(subnormal, ObjectiveDirection.MAXIMIZE, 0.5, 2, 2, 2, 2);
    }

    @Test
    void singlePickHonorsExactBoundariesSignedZerosAndEpsilonTail() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (List<Double> scores : List.of(List.of(7.0, 7.0), List.of(0.0, -0.0))) {
                assertRound(scores, direction, 0.0, 0);
                assertRound(scores, direction, Math.nextDown(0.5), 0);
                assertRound(scores, direction, 0.5, 1);
                assertRound(scores, direction, Math.nextUp(0.5), 1);
                assertRound(scores, direction, LAST, 1);
            }
        }
        assertRound(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MAXIMIZE, 0.0, 0);
        assertRound(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MINIMIZE, LAST, 3);
    }

    @Test
    void snapshotSurvivesCallerMutationAndClearingAcrossPicks() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            List<Double> scores = new LinkedList<>(List.of(1.0, 2.0, 3.0, 4.0));
            ParentSampler sampler = new StochasticUniversalParentSelection().prepare(scores, direction, 2);
            assertThat(scores).containsExactly(1.0, 2.0, 3.0, 4.0);
            ScriptedRandom first = new ScriptedRandom(0.5);
            ScriptedRandom later = new ScriptedRandom();
            scores.set(0, 1.0e9);
            assertThat(sampler.select(first)).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 0 : 2);
            scores.clear();
            assertThat(sampler.select(later)).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1 : 3);
            first.assertExhausted(); later.assertExhausted();
        }
    }

    @Test
    void preparationsOwnDifferentWeightsBudgetsAndPhases() {
        ParentSelection policy = new StochasticUniversalParentSelection();
        ParentSampler first = policy.prepare(Collections.nCopies(4, 7.0), ObjectiveDirection.MINIMIZE, 2);
        ParentSampler second = policy.prepare(List.of(7.0, 7.0), ObjectiveDirection.MINIMIZE, 4);
        assertThat(second).isNotSameAs(first);
        assertSampler(first, 0.0, 0, 2);
        assertSampler(second, 0.5, 0, 0, 1, 1);
    }

    @Test
    void nullAndExhaustionNeverDrawOrAdvanceTheRound() {
        ParentSelection policy = new StochasticUniversalParentSelection();
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            ParentSampler zero = policy.prepare(List.of(1.0), direction, 0);
            ScriptedRandom unused = new ScriptedRandom();
            assertThatThrownBy(() -> zero.select(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> zero.select(unused)).isInstanceOf(IllegalStateException.class);
            unused.assertExhausted();
            ParentSampler sampler = policy.prepare(Collections.nCopies(4, 7.0), direction, 4);
            ScriptedRandom first = new ScriptedRandom(0.5);
            ScriptedRandom later = new ScriptedRandom();
            assertThatThrownBy(() -> sampler.select(null)).isInstanceOf(NullPointerException.class);
            assertThat(sampler.select(first)).isZero();
            assertThatThrownBy(() -> sampler.select(null)).isInstanceOf(NullPointerException.class);
            assertThat(sampler.select(later)).isEqualTo(1);
            assertThat(sampler.select(later)).isEqualTo(2);
            assertThat(sampler.select(later)).isEqualTo(3);
            assertThatThrownBy(() -> sampler.select(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> sampler.select(later)).isInstanceOf(IllegalStateException.class);
            first.assertExhausted(); later.assertExhausted();
        }
    }

    @Test
    void longMaxBudgetAndSingletonUseOnlyTheFirstPhaseDraw() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int size : new int[] {1, 2}) {
                ParentSampler sampler = new StochasticUniversalParentSelection()
                        .prepare(Collections.nCopies(size, 7.0), direction, Long.MAX_VALUE);
                ScriptedRandom first = new ScriptedRandom(0.5);
                ScriptedRandom later = new ScriptedRandom();
                assertThat(sampler.select(first)).isZero();
                assertThat(sampler.select(later)).isZero();
                assertThat(sampler.select(later)).isZero();
                first.assertExhausted(); later.assertExhausted();
            }
            assertRound(List.of(42.0), direction, 0.5, 0, 0, 0);
        }
    }

    @Test
    void sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces() {
        ParentSelection shared = new StochasticUniversalParentSelection();
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Random previous = null;
            for (int run = 0; run < 2; run++) {
                Fixture f = new Fixture(direction);
                List<Long> budgets = new ArrayList<>();
                ParentSelection observed = (fitness, actualDirection, count) -> {
                    assertThat(actualDirection).isSameAs(direction);
                    assertThat(fitness).containsExactly(1.0, 2.0, 3.0, 4.0);
                    budgets.add(count);
                    ParentSampler delegate = shared.prepare(fitness, actualDirection, count);
                    return random -> { f.sources.add(random); return delegate.select(random); };
                };
                OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f,
                        new OptimizationConfig(4, 1, 3, 1.0, 0.0, 42L), f::cross, f::mutateChild, observed);
                assertThat(budgets).containsExactly(6L);
                assertThat(f.parents).containsExactlyElementsOf(direction == ObjectiveDirection.MINIMIZE
                        ? List.of(1, 1, 1, 2, 2, 3) : List.of(2, 3, 3, 4, 4, 4));
                assertThat(f.sources).hasSize(16);
                for (Random source : f.sources) assertThat(source).isSameAs(f.random);
                if (previous != null) assertThat(f.random).isNotSameAs(previous);
                previous = f.random;
                assertThat(f.random.nextLong()).isEqualTo(-6169532649852302182L);
                assertThat(result.getBestSolution().id()).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1 : 4);
                assertThat(result.getBestFitness()).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1.0 : 4.0);
                assertThat(result.getGenerations()).isEqualTo(1);
                assertThat(result.getEvaluations()).isEqualTo(7);
                assertThat(f.evaluations).isEqualTo(7);
            }
        }
    }

    private static void assertRound(List<Double> scores, ObjectiveDirection direction, double phase, int... expected) {
        assertSampler(new StochasticUniversalParentSelection().prepare(scores, direction, expected.length), phase, expected);
    }
    private static void assertSampler(ParentSampler sampler, double phase, int... expected) {
        ScriptedRandom first = new ScriptedRandom(phase);
        ScriptedRandom later = new ScriptedRandom();
        List<Integer> actual = new ArrayList<>();
        for (int i = 0; i < expected.length; i++) actual.add(sampler.select(i == 0 ? first : later));
        assertThat(actual).containsExactlyElementsOf(Arrays.stream(expected).boxed().toList());
        assertThatThrownBy(() -> sampler.select(later)).isInstanceOf(IllegalStateException.class);
        first.assertExhausted(); later.assertExhausted();
    }
    private static final class ScriptedRandom extends Random {
        private final double[] values;
        private int cursor;
        ScriptedRandom(double... values) { super(0L); this.values = values.clone(); }
        @Override public double nextDouble() {
            if (cursor >= values.length) throw new AssertionError("Unexpected extra phase draw");
            double value = values[cursor++];
            if (!(value >= 0.0 && value < 1.0)) throw new AssertionError("Invalid scripted phase");
            return value;
        }
        @Override protected int next(int bits) { throw new AssertionError("Unexpected inherited RNG draw"); }
        @Override public double nextGaussian() { throw new AssertionError("Unexpected Gaussian draw"); }
        void assertExhausted() { assertThat(cursor).isEqualTo(values.length); }
    }
    private record Candidate(int id, double score) {}
    private static final class Fixture implements OptimizationProblem<Candidate> {
        final ObjectiveDirection direction;
        final List<Integer> parents = new ArrayList<>();
        final List<Random> sources = new ArrayList<>();
        Random random;
        int initial, evaluations;
        Fixture(ObjectiveDirection direction) { this.direction = direction; }
        public String name() { return "sus-fixture"; }
        public ObjectiveDirection objectiveDirection() { return direction; }
        public Candidate randomSolution(Random random) {
            this.random = random; sources.add(random); int id = ++initial; return new Candidate(id, id);
        }
        public double evaluate(Candidate candidate) { evaluations++; return candidate.score(); }
        public Candidate crossover(Candidate a, Candidate b, Random random) { throw new AssertionError("Legacy crossover"); }
        public Candidate mutate(Candidate candidate, double rate, Random random) { throw new AssertionError("Legacy mutation"); }
        Candidate cross(Candidate a, Candidate b, Random random) {
            sources.add(random); parents.add(a.id()); parents.add(b.id()); return a;
        }
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            assertThat(rate).isEqualTo(0.0); sources.add(random); return candidate;
        }
    }
}
