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

/**
 * Tests generic linear-rank parent selection with literal probability-boundary oracles, numeric ties, prepared sampler ownership and seeded optimizer integration.
 */
class LinearRankParentSelectionTest {
    /**
     * Largest representable double strictly below one, used as the last valid uniform value.
     */
    private static final double LAST = Math.nextDown(1.0);

    /**
     * Rejects invalid population, direction and budget inputs even when the requested count is zero.
     */
    @Test
    void validatesArgumentsEvenWithZeroBudget() {
        ParentSelection policy = new LinearRankParentSelection();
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

    /**
     * Uses four distinct unsorted scores and nine scripted draws to check rank-weight intervals in original slot order for both directions.
     */
    @Test
    void literalDistinctRanksUseOriginalIndexOrderInBothDirections() {
        List<Double> scores = List.of(4.0, 1.0, 3.0, 2.0);
        double[] script = {0.0, 0.05, 0.1, 0.25, 0.5, 0.69, 0.7, 0.9, LAST};
        assertChoices(scores, ObjectiveDirection.MINIMIZE, script, 0, 0, 1, 1, 2, 2, 3, 3, 3);
        assertChoices(scores, ObjectiveDirection.MAXIMIZE, script, 0, 0, 0, 0, 2, 2, 2, 3, 3);
    }

    /**
     * Checks equal scores and signed-zero ties yield equal weights; tests values immediately below, equal to and above 0.5.
     */
    @Test
    void equalScoresAndSignedZerosAreUniformWithExactBoundaries() {
        double[] script = {0.0, Math.nextDown(0.5), 0.5, Math.nextUp(0.5), 0.6, LAST};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertChoices(List.of(7.0, 7.0), direction, script, 0, 0, 1, 1, 1, 1);
            assertChoices(List.of(0.0, -0.0), direction, script, 0, 0, 1, 1, 1, 1);
            assertChoices(Collections.nCopies(4, 7.0), direction,
                    new double[] {0.0, Math.nextDown(0.25), 0.25, 0.5, 0.75, LAST}, 0, 0, 1, 2, 3, 3);
        }
    }

    /**
     * Compares rank choices for ordinary and extreme finite magnitudes, including subnormal differences.
     */
    @Test
    void finiteExtremesAndSubnormalDifferencesAreRankedWithoutMagnitudeScaling() {
        double[] script = {0.0, 0.25, 0.45, 0.6, 0.9, LAST};
        for (List<Double> scores : List.of(List.of(-10.0, 0.0, 10.0),
                List.of(-Double.MAX_VALUE, 0.0, Double.MAX_VALUE))) {
            assertChoices(scores, ObjectiveDirection.MINIMIZE, script, 0, 0, 0, 1, 2, 2);
            assertChoices(scores, ObjectiveDirection.MAXIMIZE, script, 0, 1, 1, 2, 2, 2);
        }
        List<Double> distinct = List.of(0.0, Double.MIN_VALUE, Double.MAX_VALUE);
        List<Double> tied = List.of(0.0, 0.0, Double.MAX_VALUE);
        assertChoices(distinct, ObjectiveDirection.MINIMIZE, new double[] {0.45}, 0);
        assertChoices(tied, ObjectiveDirection.MINIMIZE, new double[] {0.45}, 1);
        assertChoices(distinct, ObjectiveDirection.MAXIMIZE, new double[] {0.2}, 1);
        assertChoices(tied, ObjectiveDirection.MAXIMIZE, new double[] {0.2}, 0);
    }

    /**
     * Prepares a sampler from a mutable linked list and verifies later replacement or clearing does not affect its choices.
     */
    @Test
    void snapshotSurvivesScoreReplacementAndClearingWithoutChangingInput() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            List<Double> source = new LinkedList<>(List.of(4.0, 1.0, 3.0, 2.0));
            ParentSampler sampler = new LinearRankParentSelection().prepare(source, direction, 2);
            assertThat(source).containsExactly(4.0, 1.0, 3.0, 2.0);
            ScriptedRandom random = new ScriptedRandom(0.35, 0.75);
            source.set(1, 1.0e9);
            assertThat(sampler.select(random)).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1 : 0);
            source.clear();
            assertThat(sampler.select(random)).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 3 : 2);
            random.assertExhausted();
        }
    }

    /**
     * Checks independent prepared budgets and that null RNG, zero budget and exhausted calls do not consume extra draws.
     */
    @Test
    void independentBudgetsAndNullZeroExhaustionNeverConsumeExtraDraws() {
        ParentSelection policy = new LinearRankParentSelection();
        ParentSampler first = policy.prepare(List.of(4.0, 1.0, 3.0, 2.0), ObjectiveDirection.MINIMIZE, 2);
        ParentSampler second = policy.prepare(List.of(7.0, 7.0), ObjectiveDirection.MINIMIZE, 1);
        assertThat(second).isNotSameAs(first);
        ScriptedRandom a = new ScriptedRandom(0.15, 0.75);
        ScriptedRandom b = new ScriptedRandom(0.75);
        assertThat(first.select(a)).isEqualTo(1);
        assertThat(first.select(a)).isEqualTo(3);
        assertThatThrownBy(() -> first.select(a)).isInstanceOf(IllegalStateException.class);
        a.assertExhausted();
        assertThat(second.select(b)).isEqualTo(1);
        assertThatThrownBy(() -> second.select(b)).isInstanceOf(IllegalStateException.class);
        b.assertExhausted();
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            ParentSampler zero = policy.prepare(List.of(1.0), direction, 0);
            ScriptedRandom unused = new ScriptedRandom();
            assertThatThrownBy(() -> zero.select(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> zero.select(unused)).isInstanceOf(IllegalStateException.class);
            unused.assertExhausted();
            ParentSampler one = policy.prepare(List.of(7.0, 7.0), direction, 1);
            ScriptedRandom random = new ScriptedRandom(0.5);
            assertThatThrownBy(() -> one.select(null)).isInstanceOf(NullPointerException.class);
            assertThat(one.select(random)).isEqualTo(1);
            assertThatThrownBy(() -> one.select(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> one.select(random)).isInstanceOf(IllegalStateException.class);
            random.assertExhausted();
        }
    }

    /**
     * Uses Long.MAX_VALUE budget with a singleton and checks one uniform draw per selection without budget-sized allocation.
     */
    @Test
    void hugeLongBudgetDoesNotAllocateByCountAndSingletonStillDrawsEachTime() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            ParentSampler sampler = new LinearRankParentSelection().prepare(List.of(42.0), direction, Long.MAX_VALUE);
            ScriptedRandom random = new ScriptedRandom(0.0, 0.3, LAST);
            for (int i = 0; i < 3; i++) assertThat(sampler.select(random)).isZero();
            random.assertExhausted();
        }
    }

    /**
     * Checks tied ranks receive their mean ordinal weights using a literal four-slot probability oracle in both directions.
     */
    @Test
    void nontrivialTieGroupsReceiveTheirMeanOrdinalWeights() {
        List<Double> scores = List.of(1.0, 1.0, 3.0, 4.0);
        double[] script = {0.0, 0.2, 0.35, 0.6, 0.7, 0.85, 0.9, LAST};
        assertChoices(scores, ObjectiveDirection.MINIMIZE, script, 0, 0, 1, 1, 2, 2, 3, 3);
        assertChoices(scores, ObjectiveDirection.MAXIMIZE, script, 0, 1, 2, 3, 3, 3, 3, 3);
    }

    /**
     * Requires identical choices under magnitude transformations preserving relative order.
     */
    @Test
    void changingMagnitudesWithoutChangingOrderKeepsLiteralChoices() {
        double[] script = {0.0, 0.1, 0.5, 0.7, LAST};
        for (List<Double> scores : List.of(List.of(4.0, 1.0, 3.0, 2.0), List.of(4000.0, -17.0, 999.0, 50.0))) {
            assertChoices(scores, ObjectiveDirection.MINIMIZE, script, 0, 1, 2, 3, 3);
            assertChoices(scores, ObjectiveDirection.MAXIMIZE, script, 0, 0, 2, 2, 3);
        }
    }

    /**
     * Reuses a rank policy in two optimizer runs per direction and verifies frozen parent traces, preparation budgets and RNG identity.
     */
    @Test
    void sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces() {
        ParentSelection shared = new LinearRankParentSelection();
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
                        ? List.of(3, 2, 1, 2, 1, 1) : List.of(4, 4, 2, 4, 3, 2));
                assertThat(f.sources).hasSize(16);
                for (Random source : f.sources) assertThat(source).isSameAs(f.random);
                if (previous != null) assertThat(f.random).isNotSameAs(previous);
                previous = f.random;
                assertThat(f.random.nextLong()).isEqualTo(-4004755535478349341L);
                assertThat(result.getBestSolution().id()).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1 : 4);
                assertThat(result.getBestFitness()).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 1.0 : 4.0);
                assertThat(result.getGenerations()).isEqualTo(1);
                assertThat(result.getEvaluations()).isEqualTo(7);
                assertThat(f.evaluations).isEqualTo(7);
            }
        }
    }

    /**
     * Prepares a sampler with the expected selection count, compares literal selected slots and requires exact script consumption.
     * @param scores objective scores in slot order
     * @param direction comparison direction
     * @param script uniform draws
     * @param expected expected slot indices
     */
    private static void assertChoices(List<Double> scores, ObjectiveDirection direction, double[] script, int... expected) {
        ParentSampler sampler = new LinearRankParentSelection().prepare(scores, direction, expected.length);
        ScriptedRandom random = new ScriptedRandom(script);
        List<Integer> actual = new ArrayList<>();
        for (int ignored : expected) actual.add(sampler.select(random));
        assertThat(actual).containsExactlyElementsOf(Arrays.stream(expected).boxed().toList());
        assertThatThrownBy(() -> sampler.select(random)).isInstanceOf(IllegalStateException.class);
        random.assertExhausted();
    }

    /**
     * Strict uniform-only RNG fixture.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Private copy of scripted uniform values.
         */
        private final double[] values;
        /**
         * Index of the next uniform value.
         */
        private int cursor;
        /**
         * Copies the supplied uniform script.
         * @param values scripted draws
         */
        ScriptedRandom(double... values) { super(0L); this.values = values.clone(); }
        /**
         * Rejects unexpected extra draws and values outside [0, 1), then returns the scripted value.
         * @return next uniform value
         */
        @Override public double nextDouble() {
            if (cursor >= values.length) throw new AssertionError("Unexpected extra double draw");
            double value = values[cursor++];
            if (!(value >= 0.0 && value < 1.0)) throw new AssertionError("Invalid scripted double");
            return value;
        }
        /**
         * Rejects inherited primitive draws.
         * @param bits requested width
         * @return never returns normally
         */
        @Override protected int next(int bits) { throw new AssertionError("Unexpected inherited RNG draw"); }
        /**
         * Rejects Gaussian draws.
         * @return never returns normally
         */
        @Override public double nextGaussian() { throw new AssertionError("Unexpected Gaussian draw"); }
        /**
         * Asserts exact uniform-script consumption.
         */
        void assertExhausted() { assertThat(cursor).isEqualTo(values.length); }
    }

    /**
     * Immutable candidate carrying a stable identifier and objective score.
     * @param id candidate identity
     * @param score cached objective
     */
    private record Candidate(int id, double score) {}
    /**
     * Integration fixture that records parent identities and random-stream references while forbidding legacy variation methods.
     */
    private static final class Fixture implements OptimizationProblem<Candidate> {
        /**
         * Objective direction configured for this run.
         */
        final ObjectiveDirection direction;
        /**
         * Parent identifiers in crossover call order.
         */
        final List<Integer> parents = new ArrayList<>();
        /**
         * Observed random-stream references.
         */
        final List<Random> sources = new ArrayList<>();
        /**
         * Stream supplied during initialization.
         */
        Random random;
        /**
         * Counters for initialization and evaluation invocations.
         */
        int initial, evaluations;
        /**
         * Creates a fixture for the selected direction.
         * @param direction objective direction
         */
        Fixture(ObjectiveDirection direction) { this.direction = direction; }
        /**
         * Returns a stable fixture label.
         * @return fixture name
         */
        public String name() { return "linear-rank-fixture"; }
        /**
         * Returns the configured direction.
         * @return comparison direction
         */
        public ObjectiveDirection objectiveDirection() { return direction; }
        /**
         * Records the stream and creates a candidate whose score equals its sequential identifier.
         * @param random optimizer stream
         * @return next candidate
         */
        public Candidate randomSolution(Random random) {
            this.random = random; sources.add(random); int id = ++initial; return new Candidate(id, id);
        }
        /**
         * Counts the evaluation and returns the candidate score.
         * @param candidate candidate under evaluation
         * @return objective score
         */
        public double evaluate(Candidate candidate) { evaluations++; return candidate.score(); }
        /**
         * Fails if legacy crossover is invoked instead of the injected operator.
         * @param a first parent
         * @param b second parent
         * @param random optimizer stream
         * @return never returns normally
         */
        public Candidate crossover(Candidate a, Candidate b, Random random) { throw new AssertionError("Legacy crossover"); }
        /**
         * Fails if legacy mutation is invoked instead of the injected operator.
         * @param candidate candidate
         * @param rate mutation rate
         * @param random optimizer stream
         * @return never returns normally
         */
        public Candidate mutate(Candidate candidate, double rate, Random random) { throw new AssertionError("Legacy mutation"); }
        /**
         * Records stream and both parent IDs and returns the first parent.
         * @param a first parent
         * @param b second parent
         * @param random optimizer stream
         * @return first parent
         */
        Candidate cross(Candidate a, Candidate b, Random random) {
            sources.add(random); parents.add(a.id()); parents.add(b.id()); return a;
        }
        /**
         * Requires mutation rate zero, records the stream and returns the candidate unchanged.
         * @param candidate candidate
         * @param rate expected zero
         * @param random optimizer stream
         * @return input candidate
         */
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            assertThat(rate).isEqualTo(0.0); sources.add(random); return candidate;
        }
    }
}
