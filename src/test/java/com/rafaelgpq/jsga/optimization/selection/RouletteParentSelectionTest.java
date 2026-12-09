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
 * Regression tests for generic roulette selection, including finite-score scaling, half-open boundaries, exact per-pick uniform consumption, immutable preparation snapshots and seeded integration traces.
 */
class RouletteParentSelectionTest {
    /**
     * Largest representable double strictly below one, used to test the upper endpoint.
     */
    private static final double LAST = Math.nextDown(1.0);

    /**
     * Checks null, empty, nonfinite or negative-budget inputs are rejected even when no picks were requested.
     */
    @Test
    void validatesArgumentsEvenWithZeroBudget() {
        ParentSelection policy = new RouletteParentSelection();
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
     * For scores one through four and five scripted uniforms, requires literal indices [0,0,1,2,3] for minimization and [0,2,3,3,3] for maximization, consuming exactly one uniform per pick.
     */
    @Test
    void literalMinAndMaxChoicesConsumeExactlyOneDoublePerPick() {
        double[] script = {0.0, 0.25, 0.6, 0.9, LAST};
        assertChoices(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MINIMIZE, script, 0, 0, 1, 2, 3);
        assertChoices(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MAXIMIZE, script, 0, 2, 3, 3, 3);
    }

    /**
     * Checks equal scores and signed zeros use the half-open boundary at 0.5, with equality selecting the second slot.
     */
    @Test
    void equalAndSignedZeroScoresHaveExactHalfOpenBoundaryBehavior() {
        double[] script = {0.0, Math.nextDown(0.5), 0.5, Math.nextUp(0.5), LAST};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertChoices(List.of(7.0, 7.0), direction, script, 0, 0, 1, 1, 1);
            assertChoices(List.of(0.0, -0.0), direction, script, 0, 0, 1, 1, 1);
        }
    }

    /**
     * Compares literal minimization and maximization choices for negative, extreme finite and subnormal scores, guarding against overflow and underflow in score mapping.
     */
    @Test
    void sharedMappingHandlesNegativeExtremeAndSubnormalScores() {
        double[] script = {0.0, 0.1, 0.5, 0.9, LAST};
        for (List<Double> scores : List.of(List.of(-10.0, 0.0, 10.0),
                List.of(-Double.MAX_VALUE, 0.0, Double.MAX_VALUE))) {
            assertChoices(scores, ObjectiveDirection.MINIMIZE, script, 0, 0, 0, 1, 2);
            assertChoices(scores, ObjectiveDirection.MAXIMIZE, script, 0, 1, 2, 2, 2);
        }
        List<Double> subnormal = List.of(0.0, Double.MIN_VALUE, Double.MAX_VALUE);
        assertChoices(subnormal, ObjectiveDirection.MINIMIZE, new double[] {0, 0.25, 0.75, LAST}, 0, 0, 1, 2);
        assertChoices(subnormal, ObjectiveDirection.MAXIMIZE, new double[] {0, 0.25, 0.75, LAST}, 0, 2, 2, 2);
    }

    /**
     * Mutates and clears the caller's score list after preparation; requires selections to still use the original score snapshot without changing the list during preparation.
     */
    @Test
    void snapshotSurvivesScoreReplacementAndClearingWithoutChangingInput() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            List<Double> source = new LinkedList<>(List.of(1.0, 2.0, 3.0, 4.0));
            ParentSampler sampler = new RouletteParentSelection().prepare(source, direction, 2);
            assertThat(source).containsExactly(1.0, 2.0, 3.0, 4.0);
            ScriptedRandom random = new ScriptedRandom(0.25, 0.9);
            source.set(0, 1.0e9);
            assertThat(sampler.select(random)).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 0 : 2);
            source.clear();
            assertThat(sampler.select(random)).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 2 : 3);
            random.assertExhausted();
        }
    }

    /**
     * Creates two independent one-pick samplers, checks their distinct identity and rejects exhaustion without additional draws.
     */
    @Test
    void preparationsHaveIndependentBudgetsAndNoDrawOnExhaustion() {
        ParentSelection policy = new RouletteParentSelection();
        ParentSampler first = policy.prepare(List.of(7.0, 7.0), ObjectiveDirection.MINIMIZE, 1);
        ParentSampler second = policy.prepare(List.of(7.0, 7.0), ObjectiveDirection.MINIMIZE, 1);
        assertThat(second).isNotSameAs(first);
        ScriptedRandom a = new ScriptedRandom(0.75);
        ScriptedRandom b = new ScriptedRandom(0.25);
        assertThat(first.select(a)).isEqualTo(1);
        assertThatThrownBy(() -> first.select(a)).isInstanceOf(IllegalStateException.class);
        a.assertExhausted();
        assertThat(second.select(b)).isZero();
        assertThatThrownBy(() -> second.select(b)).isInstanceOf(IllegalStateException.class);
        b.assertExhausted();
    }

    /**
     * Requires null stream and zero-budget rejection to leave the valid pick budget and scripted draws unchanged.
     */
    @Test
    void zeroBudgetAndNullRandomNeverConsumeAValidPickOrDraw() {
        ParentSelection policy = new RouletteParentSelection();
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
     * Prepares a singleton with Long.MAX_VALUE budget, then checks three independent uniforms select its only slot without allocating one object per pick.
     */
    @Test
    void hugeLongBudgetDoesNotAllocateByCountAndSingletonStillDrawsEachTime() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            ParentSampler sampler = new RouletteParentSelection().prepare(List.of(42.0), direction, Long.MAX_VALUE);
            ScriptedRandom random = new ScriptedRandom(0.0, 0.3, LAST);
            for (int i = 0; i < 3; i++) {
                assertThat(sampler.select(random)).isZero();
            }
            random.assertExhausted();
        }
    }

    /**
     * Checks fallback to final index nine when ten 0.1 subtractions from the upper endpoint neighbor leave a positive floating-point remainder.
     */
    @Test
    void roundedUniformTailFallsBackToTheLastIndex() {
        // Ten 0.1 subtractions from nextDown(1.0) leave a positive floating-point remainder.
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertChoices(Collections.nCopies(10, 7.0), direction, new double[] {LAST}, 9);
        }
    }

    /**
     * Runs a one-generation seeded fixture twice per direction using the shared policy; requires six parent picks, literal parent traces, 16 references to one run RNG, distinct streams across runs, seven evaluations and the frozen nextLong oracle.
     */
    @Test
    void sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces() {
        ParentSelection shared = new RouletteParentSelection();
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
                    return random -> {
                        f.sources.add(random);
                        return delegate.select(random);
                    };
                };
                OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f,
                        new OptimizationConfig(4, 1, 3, 1.0, 0.0, 42L), f::cross, f::mutateChild, observed);
                assertThat(budgets).containsExactly(6L);
                assertThat(f.parents).containsExactlyElementsOf(direction == ObjectiveDirection.MINIMIZE
                        ? List.of(2, 2, 1, 2, 1, 1) : List.of(4, 4, 3, 4, 3, 3));
                assertThat(f.sources).hasSize(16);
                for (Random source : f.sources) {
                    assertThat(source).isSameAs(f.random);
                }
                if (previous != null) {
                    assertThat(f.random).isNotSameAs(previous);
                }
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
     * Prepares a sampler with the expected pick count, checks literal indices, exhaustion and exact uniform consumption.
     * @param scores candidate scores
     * @param direction objective direction
     * @param script scripted uniforms
     * @param expected expected selected indices
     */
    private static void assertChoices(List<Double> scores, ObjectiveDirection direction, double[] script, int... expected) {
        ParentSampler sampler = new RouletteParentSelection().prepare(scores, direction, expected.length);
        ScriptedRandom random = new ScriptedRandom(script);
        List<Integer> actual = new ArrayList<>();
        for (int ignored : expected) {
            actual.add(sampler.select(random));
        }
        assertThat(actual).containsExactlyElementsOf(Arrays.stream(expected).boxed().toList());
        assertThatThrownBy(() -> sampler.select(random)).isInstanceOf(IllegalStateException.class);
        random.assertExhausted();
    }

    /**
     * Test double that permits only the supplied uniform draws; all inherited and Gaussian draws fail.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Defensive copy of the uniform script.
         */
        private final double[] values;
        /**
         * Index of the next scripted uniform.
         */
        private int cursor;

        /**
         * Copies the supplied uniform script.
         * @param values scripted uniforms
         */
        ScriptedRandom(double... values) {
            super(0L);
            this.values = values.clone();
        }

        /**
         * Consumes one scripted uniform, requiring a value in [0, 1) and rejecting exhaustion.
         * @return next scripted uniform
         * @throws AssertionError for invalid or unexpected draw
         */
        @Override
        public double nextDouble() {
            if (cursor >= values.length) {
                throw new AssertionError("Unexpected extra double draw");
            }
            double value = values[cursor++];
            if (!(value >= 0.0 && value < 1.0)) {
                throw new AssertionError("Invalid scripted double");
            }
            return value;
        }

        /**
         * Rejects inherited primitive random draws.
         * @param bits unused bit count
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("Unexpected inherited RNG draw");
        }

        /**
         * Rejects Gaussian draws.
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        public double nextGaussian() {
            throw new AssertionError("Unexpected Gaussian draw");
        }

        /**
         * Checks that every configured uniform was consumed exactly once.
         */
        void assertExhausted() {
            assertThat(cursor).isEqualTo(values.length);
        }
    }

    /**
     * Immutable fixture candidate with stable integer identifier and raw score.
     * @param id stable fixture identifier
     * @param score raw objective value used for selection
     */
    private record Candidate(int id, double score) {}

    /**
     * Generic optimizer fixture providing scores one through four, recording RNG identity and selected parents, and rejecting accidental use of legacy variation.
     */
    private static final class Fixture implements OptimizationProblem<Candidate> {
        /**
         * Direction supplied by each test case.
         */
        final ObjectiveDirection direction;
        /**
         * Parent identifiers recorded in crossover call order.
         */
        final List<Integer> parents = new ArrayList<>();
        /**
         * Random object references observed across initialization, selection and variation.
         */
        final List<Random> sources = new ArrayList<>();
        /**
         * Run-owned random object captured during initialization.
         */
        Random random;
        /**
         * Number of initialized candidates.
         */
        int initial;
        /**
         * Number of direct objective calls.
         */
        int evaluations;

        /**
         * Stores the requested objective direction.
         * @param direction minimization or maximization
         */
        Fixture(ObjectiveDirection direction) {
            this.direction = direction;
        }

        /**
         * Returns the fixed fixture display label.
         * @return fixture name
         */
        @Override
        public String name() {
            return "roulette-fixture";
        }

        /**
         * Returns the configured objective direction.
         * @return fixture direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        /**
         * Records the supplied stream and creates the next candidate with matching one-based identifier and score.
         * @param random run-owned source
         * @return initialized candidate
         */
        @Override
        public Candidate randomSolution(Random random) {
            this.random = random;
            sources.add(random);
            int id = ++initial;
            return new Candidate(id, id);
        }

        /**
         * Counts direct evaluation and returns the candidate's stored score.
         * @param candidate fixture candidate
         * @return raw objective value
         */
        @Override
        public double evaluate(Candidate candidate) {
            evaluations++;
            return candidate.score();
        }

        /**
         * Rejects the legacy crossover hook to require explicit operator routing.
         * @param a unused first parent
         * @param b unused second parent
         * @param random unused source
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        public Candidate crossover(Candidate a, Candidate b, Random random) {
            throw new AssertionError("Legacy crossover");
        }

        /**
         * Rejects the legacy mutation hook to require explicit operator routing.
         * @param candidate unused candidate
         * @param rate unused probability
         * @param random unused source
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        public Candidate mutate(Candidate candidate, double rate, Random random) {
            throw new AssertionError("Legacy mutation");
        }

        /**
         * Records both parent identifiers and the RNG reference, returning the first parent without modification.
         * @param a first parent
         * @param b second parent
         * @param random run-owned source
         * @return first parent
         */
        Candidate cross(Candidate a, Candidate b, Random random) {
            sources.add(random);
            parents.add(a.id());
            parents.add(b.id());
            return a;
        }

        /**
         * Requires zero mutation rate, records RNG identity and returns the candidate unchanged.
         * @param candidate candidate to mutate
         * @param rate expected zero probability
         * @param random run-owned source
         * @return input candidate
         */
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            assertThat(rate).isEqualTo(0.0);
            sources.add(random);
            return candidate;
        }
    }
}
