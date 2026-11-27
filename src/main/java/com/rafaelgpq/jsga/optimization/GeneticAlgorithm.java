package com.rafaelgpq.jsga.optimization;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.selection.ParentSampler;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Runs a GA. Representation and initialization come from the problem; the objective direction comes
 * from {@link OptimizationProblem#objectiveDirection()} and defaults to minimization. Variation comes
 * from the problem's own operators or from caller-supplied operators; both paths share one implementation.
 */
public final class GeneticAlgorithm {

    /**
     * Runs the GA with the problem's own {@link OptimizationProblem#crossover} and
     * {@link OptimizationProblem#mutate} operators.
     */
    public <S> OptimizationResult<S> solve(OptimizationProblem<S> problem, OptimizationConfig config) {
        Objects.requireNonNull(problem, "Optimization problem must not be null.");
        return solve(problem, config, problem::crossover, problem::mutate);
    }

    /**
     * Runs the GA with caller-selected variation. The supplied operators replace the problem's
     * legacy crossover and mutation for this run. Both operators are required even when a rate is zero.
     */
    public <S> OptimizationResult<S> solve(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator) {
        Objects.requireNonNull(problem, "Optimization problem must not be null.");
        Objects.requireNonNull(config, "Optimization configuration must not be null.");
        return solve(problem, config, crossoverOperator, mutationOperator,
                new TournamentParentSelection(config.getTournamentSize()));
    }

    /**
     * Runs the GA with caller-selected variation and parent selection. The policy receives a fresh,
     * unmodifiable raw-fitness snapshot in population order once per reproduced generation, with a
     * budget of two parents per nonelite child. Sampling is lazy and uses the run-owned RNG shared
     * with initialization and variation. Nothing is prepared when no offspring generation runs.
     *
     * <p>All collaborators are required, even for zero-generation or initially solved runs. A null
     * prepared sampler is rejected with {@link NullPointerException}; an index outside the population
     * is rejected with {@link IllegalArgumentException} before any variation or RNG gate for that child.
     */
    public <S> OptimizationResult<S> solve(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection) {
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, null);
    }

    /**
     * Runs the GA with synchronous, opt-in population observations. The required observer is
     * called on the calling thread after full initialization and after every completed generation,
     * before that population's solved check. Snapshots use cached raw scores and explicit counters;
     * no objective evaluations or RNG draws are added by observation delivery.
     *
     * <p>No history is retained by the runner. Observer exceptions propagate unchanged. Snapshot
     * construction failures, including unrepresentable sample deviation, abort this observed run
     * before delivery of the failing snapshot. Existing overloads do not compute snapshots and
     * retain their original numeric acceptance. User callback side effects are the caller's concern.
     */
    public <S> OptimizationResult<S> solve(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection,
                                           Consumer<? super ObjectiveStatistics> observer) {
        Objects.requireNonNull(observer, "Statistics observer must not be null.");
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, observer);
    }

    private <S> OptimizationResult<S> run(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection,
                                           Consumer<? super ObjectiveStatistics> observer) {
        Objects.requireNonNull(problem, "Optimization problem must not be null.");
        Objects.requireNonNull(config, "Optimization configuration must not be null.");
        if (problem.name() == null || problem.name().trim().isEmpty()) {
            throw new IllegalArgumentException("Optimization problem name must not be empty.");
        }
        Objects.requireNonNull(crossoverOperator, "Crossover operator must not be null.");
        Objects.requireNonNull(mutationOperator, "Mutation operator must not be null.");
        Objects.requireNonNull(parentSelection, "Parent selection must not be null.");
        ObjectiveDirection direction = Objects.requireNonNull(problem.objectiveDirection(),
                "Objective direction must not be null.");
        Random random = new Random(config.getSeed());
        List<ScoredSolution<S>> population = new ArrayList<>(config.getPopulationSize());
        long evaluations = 0;
        for (int i = 0; i < config.getPopulationSize(); i++) {
            S solution = Objects.requireNonNull(problem.randomSolution(random),
                    "Problem generated a null solution.");
            double fitness = evaluate(problem, solution);
            population.add(new ScoredSolution<>(solution, fitness));
            evaluations++;
        }

        ScoredSolution<S> best = bestOf(population, direction);
        observe(observer, population, direction, 0, evaluations);
        if (problem.isSolved(best.fitness)) {
            return result(best, 0, evaluations, TerminationReason.SOLVED);
        }

        int generations = 0;
        TerminationReason terminationReason = TerminationReason.GENERATION_LIMIT;
        while (generations < config.getMaxGenerations()) {
            long required = population.size() - 1L;
            if (config.getMaxEvaluations() > 0
                    && config.getMaxEvaluations() - evaluations < required) {
                terminationReason = TerminationReason.EVALUATION_BUDGET;
                break;
            }
            List<Double> fitnessSnapshot = new ArrayList<>(population.size());
            for (ScoredSolution<S> candidate : population) {
                fitnessSnapshot.add(candidate.fitness);
            }
            ParentSampler sampler = Objects.requireNonNull(parentSelection.prepare(
                    List.copyOf(fitnessSnapshot), direction, 2L * (population.size() - 1)),
                    "Parent selection returned a null sampler.");
            List<ScoredSolution<S>> next = new ArrayList<>(config.getPopulationSize());
            next.add(best);
            while (next.size() < config.getPopulationSize()) {
                S first = select(population, sampler, random);
                S second = select(population, sampler, random);
                S child = random.nextDouble() < config.getCrossoverRate()
                        ? crossoverOperator.crossover(first, second, random)
                        : first;
                child = Objects.requireNonNull(child, "Problem generated a null crossover result.");
                child = Objects.requireNonNull(mutationOperator.mutate(child, config.getMutationRate(), random),
                        "Problem generated a null mutant.");
                double fitness = evaluate(problem, child);
                next.add(new ScoredSolution<>(child, fitness));
                evaluations++;
            }
            population = next;
            ScoredSolution<S> generationBest = bestOf(population, direction);
            if (direction.isBetter(generationBest.fitness, best.fitness)) {
                best = generationBest;
            }
            generations++;
            observe(observer, population, direction, generations, evaluations);
            if (problem.isSolved(best.fitness)) {
                terminationReason = TerminationReason.SOLVED;
                break;
            }
        }
        return result(best, generations, evaluations, terminationReason);
    }

    private static <S> void observe(Consumer<? super ObjectiveStatistics> observer,
            List<ScoredSolution<S>> population, ObjectiveDirection direction,
            int completedGenerations, long evaluations) {
        if (observer == null) return;
        double[] scores = new double[population.size()];
        for (int index = 0; index < population.size(); index++) {
            scores[index] = population.get(index).fitness;
        }
        observer.accept(ObjectiveStatistics.fromObjectiveScores(
                completedGenerations, evaluations, direction, scores));
    }

    private static <S> double evaluate(OptimizationProblem<S> problem, S solution) {
        double fitness = problem.evaluate(solution);
        if (!Double.isFinite(fitness)) {
            throw new IllegalArgumentException("Problem '" + problem.name() + "' returned non-finite fitness.");
        }
        return fitness;
    }

    private static <S> S select(List<ScoredSolution<S>> population, ParentSampler sampler, Random random) {
        int index = sampler.select(random);
        if (index < 0 || index >= population.size()) {
            throw new IllegalArgumentException("Parent sampler returned index outside population: " + index);
        }
        return population.get(index).solution;
    }

    private static <S> ScoredSolution<S> bestOf(List<ScoredSolution<S>> population,
                                                ObjectiveDirection direction) {
        ScoredSolution<S> best = population.get(0);
        for (int i = 1; i < population.size(); i++) {
            if (direction.isBetter(population.get(i).fitness, best.fitness)) best = population.get(i);
        }
        return best;
    }

    private static <S> OptimizationResult<S> result(ScoredSolution<S> best,
                                                    int generations, long evaluations,
                                                    TerminationReason terminationReason) {
        return new OptimizationResult<>(best.solution, best.fitness, generations, evaluations, terminationReason);
    }

    private static final class ScoredSolution<S> {
        private final S solution;
        private final double fitness;

        private ScoredSolution(S solution, double fitness) {
            this.solution = solution;
            this.fitness = fitness;
        }
    }
}
