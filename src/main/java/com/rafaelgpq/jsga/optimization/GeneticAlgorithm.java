package com.rafaelgpq.jsga.optimization;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.replacement.GenerationalReplacement;
import com.rafaelgpq.jsga.optimization.replacement.ReplacementPolicy;
import com.rafaelgpq.jsga.optimization.selection.ParentSampler;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;

import java.util.ArrayList;
import java.util.List;
import java.util.IdentityHashMap;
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
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, new GenerationalReplacement<>(), null);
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
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, new GenerationalReplacement<>(), observer);
    }

    /**
     * Runs with an explicit replacement policy and observations disabled. The policy plans
     * a positive offspring count once per otherwise eligible generation, before evaluation-budget
     * admission. Admitted generations evaluate that many children and request two parents per child.
     * All collaborators are required, even if no reproduction occurs.
     *
     * <p>Replacement receives unmodifiable evaluated-parent/child lists and the same run-owned RNG
     * used by initialization, mating and variation. It must return exactly N supplied evaluated
     * slots by identity; repeated slots are allowed. Foreign or rewrapped slots are rejected.
     * Results track the best of all directly evaluated candidates, including a discarded child.
     */
    public <S> OptimizationResult<S> solveWithReplacement(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection,
                                           ReplacementPolicy<S> replacementPolicy) {
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, replacementPolicy, null);
    }

    /**
     * Runs with explicit replacement and a required synchronous observer. Snapshots describe the
     * actual survivor population, while the result/solved check uses the best directly evaluated
     * candidate ever seen, which a custom policy may have discarded. A successful G-generation
     * run emits G+1 snapshots; validation or callback failures return no partial result.
     */
    public <S> OptimizationResult<S> solveWithReplacement(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection,
                                           ReplacementPolicy<S> replacementPolicy,
                                           Consumer<? super ObjectiveStatistics> observer) {
        Objects.requireNonNull(observer, "Statistics observer must not be null.");
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, replacementPolicy, observer);
    }

    private <S> OptimizationResult<S> run(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection,
                                           ReplacementPolicy<S> replacementPolicy,
                                           Consumer<? super ObjectiveStatistics> observer) {
        Objects.requireNonNull(problem, "Optimization problem must not be null.");
        Objects.requireNonNull(config, "Optimization configuration must not be null.");
        if (problem.name() == null || problem.name().trim().isEmpty()) {
            throw new IllegalArgumentException("Optimization problem name must not be empty.");
        }
        Objects.requireNonNull(crossoverOperator, "Crossover operator must not be null.");
        Objects.requireNonNull(mutationOperator, "Mutation operator must not be null.");
        Objects.requireNonNull(parentSelection, "Parent selection must not be null.");
        Objects.requireNonNull(replacementPolicy, "Replacement policy must not be null.");
        ObjectiveDirection direction = Objects.requireNonNull(problem.objectiveDirection(),
                "Objective direction must not be null.");
        Random random = new Random(config.getSeed());
        List<EvaluatedSolution<S>> population = new ArrayList<>(config.getPopulationSize());
        long evaluations = 0;
        for (int i = 0; i < config.getPopulationSize(); i++) {
            S solution = Objects.requireNonNull(problem.randomSolution(random),
                    "Problem generated a null solution.");
            double fitness = evaluate(problem, solution);
            population.add(new EvaluatedSolution<>(solution, fitness));
            evaluations++;
        }

        EvaluatedSolution<S> best = bestOf(population, direction);
        observe(observer, population, direction, 0, evaluations);
        if (problem.isSolved(best.fitness())) {
            return result(best, 0, evaluations, TerminationReason.SOLVED);
        }

        int generations = 0;
        TerminationReason terminationReason = TerminationReason.GENERATION_LIMIT;
        while (generations < config.getMaxGenerations()) {
            int required = replacementPolicy.offspringCount(population.size());
            if (required < 1) {
                throw new IllegalArgumentException("Replacement offspring count must be positive.");
            }
            if (config.getMaxEvaluations() > 0
                    && config.getMaxEvaluations() - evaluations < required) {
                terminationReason = TerminationReason.EVALUATION_BUDGET;
                break;
            }
            List<Double> fitnessSnapshot = new ArrayList<>(population.size());
            for (EvaluatedSolution<S> candidate : population) {
                fitnessSnapshot.add(candidate.fitness());
            }
            ParentSampler sampler = Objects.requireNonNull(parentSelection.prepare(
                    List.copyOf(fitnessSnapshot), direction, 2L * required),
                    "Parent selection returned a null sampler.");
            List<EvaluatedSolution<S>> offspring = new ArrayList<>(required);
            while (offspring.size() < required) {
                S first = select(population, sampler, random);
                S second = select(population, sampler, random);
                S child = random.nextDouble() < config.getCrossoverRate()
                        ? crossoverOperator.crossover(first, second, random)
                        : first;
                child = Objects.requireNonNull(child, "Problem generated a null crossover result.");
                child = Objects.requireNonNull(mutationOperator.mutate(child, config.getMutationRate(), random),
                        "Problem generated a null mutant.");
                double fitness = evaluate(problem, child);
                offspring.add(new EvaluatedSolution<>(child, fitness));
                evaluations++;
            }
            List<EvaluatedSolution<S>> next = validateReplacement(replacementPolicy.replace(
                    List.copyOf(population), List.copyOf(offspring), direction, random), population, offspring);
            EvaluatedSolution<S> generationBest = bestOf(offspring, direction);
            population = next;
            if (direction.isBetter(generationBest.fitness(), best.fitness())) {
                best = generationBest;
            }
            generations++;
            observe(observer, population, direction, generations, evaluations);
            if (problem.isSolved(best.fitness())) {
                terminationReason = TerminationReason.SOLVED;
                break;
            }
        }
        return result(best, generations, evaluations, terminationReason);
    }

    private static <S> List<EvaluatedSolution<S>> validateReplacement(List<EvaluatedSolution<S>> result,
            List<EvaluatedSolution<S>> parents, List<EvaluatedSolution<S>> offspring) {
        Objects.requireNonNull(result, "Replacement policy returned a null population.");
        if (result.size() != parents.size()) {
            throw new IllegalArgumentException("Replacement population size must equal configured population size.");
        }
        List<EvaluatedSolution<S>> snapshot = List.copyOf(result);
        IdentityHashMap<EvaluatedSolution<S>, Boolean> supplied = new IdentityHashMap<>();
        for (EvaluatedSolution<S> row : parents) supplied.put(row, Boolean.TRUE);
        for (EvaluatedSolution<S> row : offspring) supplied.put(row, Boolean.TRUE);
        for (EvaluatedSolution<S> row : snapshot) {
            if (!supplied.containsKey(row)) {
                throw new IllegalArgumentException("Replacement survivors must be supplied evaluated slots.");
            }
        }
        return snapshot;
    }

    private static <S> void observe(Consumer<? super ObjectiveStatistics> observer,
            List<EvaluatedSolution<S>> population, ObjectiveDirection direction,
            int completedGenerations, long evaluations) {
        if (observer == null) return;
        double[] scores = new double[population.size()];
        for (int index = 0; index < population.size(); index++) {
            scores[index] = population.get(index).fitness();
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

    private static <S> S select(List<EvaluatedSolution<S>> population, ParentSampler sampler, Random random) {
        int index = sampler.select(random);
        if (index < 0 || index >= population.size()) {
            throw new IllegalArgumentException("Parent sampler returned index outside population: " + index);
        }
        return population.get(index).solution();
    }

    private static <S> EvaluatedSolution<S> bestOf(List<EvaluatedSolution<S>> population,
                                                ObjectiveDirection direction) {
        EvaluatedSolution<S> best = population.get(0);
        for (int i = 1; i < population.size(); i++) {
            if (direction.isBetter(population.get(i).fitness(), best.fitness())) best = population.get(i);
        }
        return best;
    }

    private static <S> OptimizationResult<S> result(EvaluatedSolution<S> best,
                                                    int generations, long evaluations,
                                                    TerminationReason terminationReason) {
        return new OptimizationResult<>(best.solution(), best.fitness(), generations, evaluations, terminationReason);
    }

}
