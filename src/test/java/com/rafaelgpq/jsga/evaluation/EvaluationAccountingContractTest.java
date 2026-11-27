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

class EvaluationAccountingContractTest {
    private static OptimizationConfig config(int generations) {
        return new OptimizationConfig(4, generations, 2, 0.0, 0.0, 42L);
    }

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

    private static void assertResult(OptimizationResult<Candidate> result, int generations, long evaluations) {
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }
    private record Candidate(int id, double score) {}
    private static final class GenericFixture implements OptimizationProblem<Candidate> {
        final ObjectiveDirection direction;
        final Candidate shared = new Candidate(1, 1.0);
        final Candidate target;
        final List<Candidate> evaluated = new ArrayList<>();
        int initialCalls, evaluationCalls, mutationCalls, crossoverCalls, preparations, picks;
        int nonfiniteAt = -1;
        boolean initiallySolved, solveOnFirstMutation;
        GenericFixture(ObjectiveDirection direction) {
            this.direction = direction;
            this.target = new Candidate(2, direction == ObjectiveDirection.MINIMIZE ? 0.0 : 2.0);
        }
        public String name() { return "accounting-fixture"; }
        public ObjectiveDirection objectiveDirection() { return direction; }
        public Candidate randomSolution(Random random) { initialCalls++; return shared; }
        public double evaluate(Candidate candidate) {
            evaluationCalls++; evaluated.add(candidate);
            return evaluationCalls == nonfiniteAt ? Double.NaN : candidate.score();
        }
        public Candidate crossover(Candidate a, Candidate b, Random random) { return cross(a, b, random); }
        public Candidate mutate(Candidate candidate, double rate, Random random) { return mutateChild(candidate, rate, random); }
        Candidate cross(Candidate a, Candidate b, Random random) { crossoverCalls++; return a; }
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            mutationCalls++;
            assertThat(rate).isEqualTo(0.0);
            return solveOnFirstMutation && mutationCalls == 1 ? target : candidate;
        }
        public boolean isSolved(double fitness) {
            return initiallySolved || (solveOnFirstMutation && fitness == target.score());
        }
    }
}
