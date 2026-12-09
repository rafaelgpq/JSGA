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
 * Regression tests for generic stochastic universal sampling, including one shared phase per prepared round, correlated picks, numerical edge cases, independent snapshots and seeded integration traces.
 */
class StochasticUniversalParentSelectionTest {
    /**
     * Largest representable double strictly below one, used to test phase boundaries.
     */
    private static final double LAST = Math.nextDown(1.0);

    /**
     * Rejects null, empty, nonfinite and negative-budget inputs before any picks, including zero-budget preparations.
     */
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

    /**
     * Requires indices zero through three for four equal weights at phases zero, 0.5 and the upper endpoint neighbor in both directions, with just one phase draw.
     */
    @Test
    void uniformRoundKeepsOnePhaseIncludingTheUpperEndpointNeighbor() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double phase : new double[] {0.0, 0.5, LAST}) {
                assertRound(Collections.nCopies(4, 7.0), direction, phase, 0, 1, 2, 3);
            }
        }
    }

    /**
     * For scores one through four and phase 0.5, requires six correlated indices [0,0,0,1,1,2] for minimization and [1,2,2,3,3,3] for maximization.
     */
    @Test
    void weightedMinAndMaxProduceLiteralCorrelatedSequences() {
        assertRound(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MINIMIZE, 0.5, 0, 0, 0, 1, 1, 2);
        assertRound(List.of(1.0, 2.0, 3.0, 4.0), ObjectiveDirection.MAXIMIZE, 0.5, 1, 2, 2, 3, 3, 3);
    }

    /**
     * Checks exact correlated selections for negative, extreme finite and subnormal score arrays in both directions.
     */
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

    /**
     * Tests single-pick half-open boundaries at 0.5 for equal and signed-zero scores, and checks positive-probability tails at the range endpoints for unequal weights.
     */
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

    /**
     * Changes and clears the caller list between picks; requires the prepared weights and first phase to remain in effect without further random draws.
     */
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

    /**
     * Prepares independent rounds with different population sizes, pick budgets and phases; verifies distinct sampler identity and literal outputs.
     */
    @Test
    void preparationsOwnDifferentWeightsBudgetsAndPhases() {
        ParentSelection policy = new StochasticUniversalParentSelection();
        ParentSampler first = policy.prepare(Collections.nCopies(4, 7.0), ObjectiveDirection.MINIMIZE, 2);
        ParentSampler second = policy.prepare(List.of(7.0, 7.0), ObjectiveDirection.MINIMIZE, 4);
        assertThat(second).isNotSameAs(first);
        assertSampler(first, 0.0, 0, 2);
        assertSampler(second, 0.5, 0, 0, 1, 1);
    }

    /**
     * Requires null-source rejection and exhaustion to consume no random draws or advance the round, including interruptions before and after the first phase.
     */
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

    /**
     * Prepares singleton and two-member rounds with Long.MAX_VALUE budget, checks the first three picks consume only the initial phase, and verifies a finite singleton round.
     */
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

    /**
     * Runs a one-generation seeded fixture twice per direction using the shared policy; checks six parent picks, exact direction-specific traces, one shared run RNG, seven evaluations and the frozen nextLong oracle.
     */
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

    /**
     * Prepares a round with a budget matching the expected sequence.
     * @param scores candidate objective scores
     * @param direction comparison direction
     * @param phase scripted starting phase
     * @param expected expected indices
     */
    private static void assertRound(List<Double> scores, ObjectiveDirection direction, double phase, int... expected) {
        assertSampler(new StochasticUniversalParentSelection().prepare(scores, direction, expected.length), phase, expected);
    }
    /**
     * Checks all selected indices, allowing one uniform on the first pick and forbidding later draws; requires exhaustion afterward.
     * @param sampler prepared round
     * @param phase scripted starting phase
     * @param expected expected selected indices
     */
    private static void assertSampler(ParentSampler sampler, double phase, int... expected) {
        ScriptedRandom first = new ScriptedRandom(phase);
        ScriptedRandom later = new ScriptedRandom();
        List<Integer> actual = new ArrayList<>();
        for (int i = 0; i < expected.length; i++) actual.add(sampler.select(i == 0 ? first : later));
        assertThat(actual).containsExactlyElementsOf(Arrays.stream(expected).boxed().toList());
        assertThatThrownBy(() -> sampler.select(later)).isInstanceOf(IllegalStateException.class);
        first.assertExhausted(); later.assertExhausted();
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
        ScriptedRandom(double... values) { super(0L); this.values = values.clone(); }
        /**
         * Consumes one scripted uniform, requiring a value in [0, 1) and rejecting exhaustion.
         * @return next scripted uniform
         * @throws AssertionError for invalid or unexpected draw
         */
        @Override public double nextDouble() {
            if (cursor >= values.length) throw new AssertionError("Unexpected extra phase draw");
            double value = values[cursor++];
            if (!(value >= 0.0 && value < 1.0)) throw new AssertionError("Invalid scripted phase");
            return value;
        }
        /**
         * Rejects inherited primitive random draws.
         * @param bits unused bit count
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override protected int next(int bits) { throw new AssertionError("Unexpected inherited RNG draw"); }
        /**
         * Rejects Gaussian draws.
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override public double nextGaussian() { throw new AssertionError("Unexpected Gaussian draw"); }
        /**
         * Checks that every configured uniform was consumed exactly once.
         */
        void assertExhausted() { assertThat(cursor).isEqualTo(values.length); }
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
         * Counts initialized candidates and direct objective evaluations.
         */
        int initial, evaluations;
        /**
         * Stores the requested objective direction.
         * @param direction minimization or maximization
         */
        Fixture(ObjectiveDirection direction) { this.direction = direction; }
        /**
         * Returns the fixed fixture display label.
         * @return fixture name
         */
        public String name() { return "sus-fixture"; }
        /**
         * Returns the configured objective direction.
         * @return fixture direction
         */
        public ObjectiveDirection objectiveDirection() { return direction; }
        /**
         * Records the supplied stream and creates the next candidate with matching one-based identifier and score.
         * @param random run-owned source
         * @return initialized candidate
         */
        public Candidate randomSolution(Random random) {
            this.random = random; sources.add(random); int id = ++initial; return new Candidate(id, id);
        }
        /**
         * Counts direct evaluation and returns the candidate's stored score.
         * @param candidate fixture candidate
         * @return raw objective value
         */
        public double evaluate(Candidate candidate) { evaluations++; return candidate.score(); }
        /**
         * Rejects the legacy crossover hook to require explicit operator routing.
         * @param a unused first parent
         * @param b unused second parent
         * @param random unused source
         * @return never returns normally
         * @throws AssertionError always
         */
        public Candidate crossover(Candidate a, Candidate b, Random random) { throw new AssertionError("Legacy crossover"); }
        /**
         * Rejects the legacy mutation hook to require explicit operator routing.
         * @param candidate unused candidate
         * @param rate unused probability
         * @param random unused source
         * @return never returns normally
         * @throws AssertionError always
         */
        public Candidate mutate(Candidate candidate, double rate, Random random) { throw new AssertionError("Legacy mutation"); }
        /**
         * Records both parent identifiers and the RNG reference, returning the first parent without modification.
         * @param a first parent
         * @param b second parent
         * @param random run-owned source
         * @return first parent
         */
        Candidate cross(Candidate a, Candidate b, Random random) {
            sources.add(random); parents.add(a.id()); parents.add(b.id()); return a;
        }
        /**
         * Requires zero mutation rate, records RNG identity and returns the candidate unchanged.
         * @param candidate candidate to mutate
         * @param rate expected zero probability
         * @param random run-owned source
         * @return input candidate
         */
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            assertThat(rate).isEqualTo(0.0); sources.add(random); return candidate;
        }
    }
}
