package com.rafaelgpq.jsga.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.measure.MeasureEngine;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.selection.LinearRankParentSelection;
import com.rafaelgpq.jsga.optimization.selection.ParentSampler;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.RouletteParentSelection;
import com.rafaelgpq.jsga.optimization.selection.StochasticUniversalParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Contrasts generic runner objective-call accounting with packed dirty-state caching and distinguishes evaluation ledgers from observations or operator-internal scoring.
 */
class EvaluationAccountingContractTest {
    /**
     * Creates a four-member seeded generic run with tournament size two and disabled crossover and mutation probabilities.
     * @param generations maximum completed generations
     * @return run configuration
     */
    private static OptimizationConfig config(int generations) {
        return new OptimizationConfig(4, generations, 2, 0.0, 0.0, 42L);
    }

    /**
     * Across both objective directions, legacy and explicit solve overloads and four selection policies, checks initial and offspring-slot objective counts even when candidates repeat or operators return identical references.
     */
    @Test
    void genericCountsEveryChildSlotForAllOverloadsAndBuiltInPolicies() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 6; mode++) {
                GenericFixture f = new GenericFixture(direction);
                GeneticAlgorithm ga = new GeneticAlgorithm();
                OptimizationResult<Candidate> result;
                if (mode == 0) {
                    result = ga.solve(f, config(3));
                } else if (mode == 1) {
                    result = ga.solve(f, config(3), f::cross, f::mutateChild);
                } else {
                    ParentSelection selected = switch (mode) {
                        case 2 -> new TournamentParentSelection(2);
                        case 3 -> new RouletteParentSelection();
                        case 4 -> new StochasticUniversalParentSelection();
                        case 5 -> new LinearRankParentSelection();
                        default -> throw new AssertionError("Unexpected test mode");
                    };
                    ParentSelection observed = (scores, actualDirection, count) -> {
                        f.preparations++;
                        assertThat(actualDirection).isSameAs(direction);
                        assertThat(count).isEqualTo(6L);
                        ParentSampler delegate = selected.prepare(scores, actualDirection, count);
                        return random -> { f.picks++; return delegate.select(random); };
                    };
                    result = ga.solve(f, config(3), f::cross, f::mutateChild, observed);
                    assertThat(f.preparations).isEqualTo(3);
                    assertThat(f.picks).isEqualTo(18);
                }
                assertResult(result, 3, 13);
                assertThat(f.initialCalls).isEqualTo(4);
                assertThat(f.evaluationCalls).isEqualTo(13);
                assertThat(f.mutationCalls).isEqualTo(9);
                assertThat(f.crossoverCalls).isZero();
                assertThat(f.evaluated).hasSize(13).allSatisfy(value -> assertThat(value).isSameAs(f.shared));
                assertThat(result.getBestSolution()).isSameAs(f.shared);
            }
        }
    }

    /**
     * Requires all four initial candidates to be evaluated even with zero generations or an initially solved population, with no selection or variation.
     */
    @Test
    void zeroGenerationsAndInitialSolvedStillEvaluateTheWholeInitialPopulation() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (boolean initiallySolved : new boolean[] {false, true}) {
                GenericFixture f = new GenericFixture(direction);
                f.initiallySolved = initiallySolved;
                OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f,
                        config(initiallySolved ? 5 : 0), f::cross, f::mutateChild,
                        (scores, d, count) -> { throw new AssertionError("Unexpected selection preparation"); });
                assertResult(result, 0, 4);
                assertThat(f.initialCalls).isEqualTo(4);
                assertThat(f.evaluationCalls).isEqualTo(4);
                assertThat(f.mutationCalls).isZero();
                assertThat(f.crossoverCalls).isZero();
            }
        }
    }

    /**
     * Makes the first mutated child solve the objective and verifies the generation still evaluates all three offspring: seven total evaluations and one completed generation.
     */
    @Test
    void solutionFoundByTheFirstChildStillCompletesItsGeneration() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            GenericFixture f = new GenericFixture(direction);
            f.solveOnFirstMutation = true;
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(5));
            assertResult(result, 1, 7);
            assertThat(f.evaluationCalls).isEqualTo(7);
            assertThat(f.mutationCalls).isEqualTo(3);
            assertThat(f.crossoverCalls).isZero();
            assertThat(result.getBestSolution()).isSameAs(f.target);
            assertThat(result.getBestFitness()).isEqualTo(direction == ObjectiveDirection.MINIMIZE ? 0.0 : 2.0);
        }
    }

    /**
     * Compares packed dirty-flag caching with generic per-slot evaluation, including repeated clean evaluations and changed or cloned packed candidates.
     */
    @Test
    void binaryCachingAndCloningUseDirtyFlagsRatherThanChildOrGenotypeCounts() {
        Population population = PopulationFactory.create(4, 8);
        AtomicInteger calls = new AtomicInteger();
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> {
            calls.incrementAndGet(); return (double) Byte.toUnsignedInt(gene[0]);
        }, false, 0.0);
        List<Integer> batches = new ArrayList<>();
        batches.add(evaluator.evaluate(population));
        batches.add(evaluator.evaluate(population));
        assertThat(batches).containsExactly(4, 0);
        assertThat(calls).hasValue(4);
        GenericFixture generic = new GenericFixture(ObjectiveDirection.MINIMIZE);
        assertResult(new GeneticAlgorithm().solve(generic, config(1)), 1, 7);
        assertThat(generic.evaluationCalls).isEqualTo(7);

        population.get(1).setGene(new byte[] {9});
        population.get(1).setNeedsEvaluation(true);
        batches.add(evaluator.evaluate(population));
        batches.add(evaluator.evaluate(population));
        assertThat(population.get(1).getRawFitness()).isEqualTo(9.0);
        Population copy = PopulationFactory.copy(population);
        batches.add(evaluator.evaluate(copy));
        copy.markAllForEvaluation();
        batches.add(evaluator.evaluate(copy));
        assertThat(batches).containsExactly(4, 0, 1, 0, 0, 4);
        assertThat(calls).hasValue(9);
        assertThat(population.getAll()).allSatisfy(individual -> assertThat(individual.needsEvaluation()).isFalse());
    }

    /**
     * Requires fitness sharing on a clean cloned subset to recompute adjusted scores without new objective calls or mutation of the original population.
     */
    @Test
    void sharingCanChangeAdjustedFitnessOnACleanSubsetWithoutObjectiveCalls() {
        Population population = PopulationFactory.create(3, 8);
        population.get(2).setGene(new byte[] {1});
        AtomicInteger calls = new AtomicInteger();
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> {
            calls.incrementAndGet(); return gene[0] == 0 ? -8.0 : -4.0;
        }, true, 1.0);
        assertThat(evaluator.evaluate(population)).isEqualTo(3);
        assertThat(population.get(0).getFitness()).isEqualTo(-6.0);
        Population subset = PopulationFactory.create(0, 8);
        subset.setIndividuals(List.of(population.get(0).clone(), population.get(2).clone()));
        assertThat(evaluator.evaluate(subset)).isZero();
        assertThat(calls).hasValue(3);
        assertThat(subset.get(0).getFitness()).isEqualTo(-8.0);
        assertThat(subset.get(0).getRawFitness()).isEqualTo(-8.0);
        assertThat(subset.get(1).getFitness()).isEqualTo(-4.0);
        assertThat(population.get(0).getFitness()).isEqualTo(-6.0);
    }

    /**
     * Compares explicit trial-ledger updates of four total evaluations with legacy observation counting of eight across two population observations.
     */
    @Test
    void explicitMeasurementUsesTheSuppliedLedgerWhileLegacyMeasurementCountsObservations() {
        Population population = PopulationFactory.create(4, 8);
        AtomicInteger calls = new AtomicInteger();
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> {
            calls.incrementAndGet(); return 3.0;
        }, false, 0.0);
        assertThat(evaluator.evaluate(population)).isEqualTo(4);
        assertThat(evaluator.evaluate(population)).isZero();
        MeasureEngine explicit = new MeasureEngine(0.0, 0, false, false, false);
        explicit.update(population, 4L);
        explicit.update(population, 4L);
        assertThat(explicit.getTrials()).isEqualTo(4L);
        assertThat(explicit.getGeneration()).isEqualTo(2);
        MeasureEngine legacy = new MeasureEngine(0.0, 0, false, false, false);
        legacy.update(population);
        legacy.update(population);
        assertThat(legacy.getTrials()).isEqualTo(8L);
        assertThat(legacy.getGeneration()).isEqualTo(2);
        assertThat(calls).hasValue(4);
    }

    /**
     * Returns a finite value for the first packed individual and NaN for the second; requires rejection while preserving the first cached score and second dirty flag, without a returned batch count.
     */
    @Test
    void binaryFailurePublishesNoBatchCountAndCanLeaveEarlierEntriesCached() {
        Population population = PopulationFactory.create(2, 8);
        AtomicInteger attempts = new AtomicInteger();
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> attempts.incrementAndGet() == 1 ? 7.0 : Double.NaN,
                false, 0.0);
        assertThatThrownBy(() -> evaluator.evaluate(population)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
        assertThat(attempts).hasValue(2);
        assertThat(population.get(0).needsEvaluation()).isFalse();
        assertThat(population.get(0).getRawFitness()).isEqualTo(7.0);
        assertThat(population.get(1).needsEvaluation()).isTrue();
        assertThat(population.get(1).getRawFitness()).isZero();
    }

    /**
     * Injects NaN on the fifth generic objective call; checks five observed attempts, one mutation and no successful result.
     */
    @Test
    void genericFailureExposesAttemptedCallsToTheObserverButReturnsNoResult() {
        GenericFixture f = new GenericFixture(ObjectiveDirection.MINIMIZE);
        f.nonfiniteAt = 5;
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(2)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("non-finite");
        assertThat(f.initialCalls).isEqualTo(4);
        assertThat(f.evaluationCalls).isEqualTo(5);
        assertThat(f.mutationCalls).isEqualTo(1);
        assertThat(f.evaluated).hasSize(5);
    }

    /**
     * Performs an extra objective call inside each of three mutations and distinguishes ten direct calls from the seven runner-ledger evaluations.
     */
    @Test
    void operatorScoringIsObservedSeparatelyFromRunnerBoundaryEvaluations() {
        GenericFixture f = new GenericFixture(ObjectiveDirection.MINIMIZE);
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(1), f::cross,
                (candidate, rate, random) -> {
                    Candidate mutant = f.mutateChild(candidate, rate, random);
                    f.evaluate(mutant);
                    return mutant;
                });
        assertResult(result, 1, 7);
        assertThat(f.mutationCalls).isEqualTo(3);
        assertThat(f.evaluationCalls).isEqualTo(10);
        assertThat(f.evaluated).hasSize(10);
    }

    /**
     * Checks completed-generation and runner-evaluation counters.
     * @param result completed run
     * @param generations expected generations
     * @param evaluations expected ledger count
     */
    private static void assertResult(OptimizationResult<Candidate> result, int generations, long evaluations) {
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }
    /**
     * Immutable fixture candidate with identity and raw objective score.
     * @param id fixture identifier distinguishing candidates
     * @param score raw objective value returned by the fixture
     */
    private record Candidate(int id, double score) {}
    /**
     * Configurable generic objective fixture counting invocation attempts and returning repeated shared references or a direction-dependent solved target.
     */
    private static final class GenericFixture implements OptimizationProblem<Candidate> {
        /**
         * Objective direction for comparison and target selection.
         */
        final ObjectiveDirection direction;
        /**
         * Shared initial candidate with score one.
         */
        final Candidate shared = new Candidate(1, 1.0);
        /**
         * Target candidate with score zero for minimization or two for maximization.
         */
        final Candidate target;
        /**
         * Candidate references observed at each evaluation attempt.
         */
        final List<Candidate> evaluated = new ArrayList<>();
        /**
         * Counts initialization, evaluation, mutation, crossover, selection preparations and parent picks.
         */
        int initialCalls, evaluationCalls, mutationCalls, crossoverCalls, preparations, picks;
        /**
         * Optional one-based evaluation attempt to return NaN; minus one disables the fault.
         */
        int nonfiniteAt = -1;
        /**
         * Flags for initial termination or returning the target on first mutation.
         */
        boolean initiallySolved, solveOnFirstMutation;
        /**
         * Stores objective direction and constructs the corresponding target.
         * @param direction minimization or maximization
         */
        GenericFixture(ObjectiveDirection direction) {
            this.direction = direction;
            this.target = new Candidate(2, direction == ObjectiveDirection.MINIMIZE ? 0.0 : 2.0);
        }
        /**
         * Returns the fixed accounting fixture name.
         * @return fixture label
         */
        public String name() { return "accounting-fixture"; }
        /**
         * Returns the selected objective direction.
         * @return fixture direction
         */
        public ObjectiveDirection objectiveDirection() { return direction; }
        /**
         * Counts initialization and returns the identical shared candidate.
         * @param random unused source
         * @return shared candidate
         */
        public Candidate randomSolution(Random random) { initialCalls++; return shared; }
        /**
         * Counts and records each evaluation attempt, returning NaN at the configured failure index or the candidate score otherwise.
         * @param candidate evaluated fixture
         * @return objective value
         */
        public double evaluate(Candidate candidate) {
            evaluationCalls++; evaluated.add(candidate);
            return evaluationCalls == nonfiniteAt ? Double.NaN : candidate.score();
        }
        /**
         * Delegates the legacy crossover hook to the counting explicit fixture.
         * @param a first candidate
         * @param b second candidate
         * @param random caller stream
         * @return first candidate
         */
        public Candidate crossover(Candidate a, Candidate b, Random random) { return cross(a, b, random); }
        /**
         * Delegates the legacy mutation hook to the counting fixture.
         * @param candidate candidate to mutate
         * @param rate configured rate
         * @param random caller stream
         * @return fixture output
         */
        public Candidate mutate(Candidate candidate, double rate, Random random) { return mutateChild(candidate, rate, random); }
        /**
         * Increments crossover count without drawing or modifying parents.
         * @param a first parent
         * @param b unused second parent
         * @param random unused stream
         * @return first parent
         */
        Candidate cross(Candidate a, Candidate b, Random random) { crossoverCalls++; return a; }
        /**
         * Counts mutation, requires rate zero and optionally returns the target on the first call.
         * @param candidate input candidate
         * @param rate expected zero rate
         * @param random unused stream
         * @return original or target candidate
         */
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            mutationCalls++;
            assertThat(rate).isEqualTo(0.0);
            return solveOnFirstMutation && mutationCalls == 1 ? target : candidate;
        }
        /**
         * Reports solved for the configured initial flag or matching target score when first-mutation solving is enabled.
         * @param fitness raw score
         * @return fixture stopping decision
         */
        public boolean isSolved(double fitness) {
            return initiallySolved || (solveOnFirstMutation && fitness == target.score());
        }
    }
}
