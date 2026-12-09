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
 * Representation-independent genetic algorithm runner. Creates a fresh seeded random stream per solve, caches each direct objective evaluation, and separates mating, variation and survivor selection. The default replacement retains one parent elite. Best-ever tracking includes discarded children; observations describe actual survivors. The runner neither guarantees global optimality nor counts hidden objective work inside domain callbacks. Caller-provided mutable collaborators must be scoped appropriately for reproducibility.
 */
public final class GeneticAlgorithm {

    /**
     * Runs with the problem's own crossover and mutation, default tournament selection and one-elite generational replacement.
     * @param <S> immutable representation
     * @param problem nonnull problem providing domain operators
     * @param config run configuration
     * @return best-ever candidate, counters and stopping reason
     * @throws NullPointerException if a required collaborator is null
     */
    public <S> OptimizationResult<S> solve(OptimizationProblem<S> problem, OptimizationConfig config) {
        Objects.requireNonNull(problem, "Optimization problem must not be null.");
        return solve(problem, config, problem::crossover, problem::mutate);
    }

    /**
     * Runs with caller-supplied variation, default tournament selection and one-elite generational replacement. Both operators are required even when rates are zero; mutation is invoked for every child.
     * @param <S> immutable representation
     * @param problem problem providing initialization and objective
     * @param config run configuration
     * @param crossoverOperator substitute crossover
     * @param mutationOperator substitute mutation
     * @return completed run summary
     * @throws NullPointerException if a required collaborator is null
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
     * Uses custom mating selection with default one-elite replacement. Each admitted generation prepares a fresh unmodifiable list of cached scores and a budget of two parent selections per child. Sampling is lazy, using the same RNG as initialization and variation; no sampler is prepared when no reproduction is admitted.
     * @param <S> immutable representation
     * @param problem domain adapter
     * @param config run configuration
     * @param crossoverOperator child-producing operator
     * @param mutationOperator mutation operator
     * @param parentSelection policy preparing an index sampler
     * @return completed run summary
     * @throws NullPointerException if a required collaborator or prepared sampler is null
     * @throws IllegalArgumentException if a sampler index or other run contract is invalid
     */
    public <S> OptimizationResult<S> solve(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection) {
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, new GenerationalReplacement<>(), null);
    }

    /**
     * Adds synchronous observations to custom mating and default replacement. Delivers initialization and each completed survivor population before testing its best-ever solved criterion; no evaluation or random draw is added by snapshot construction. No history is retained. Snapshot or observer failures abort the run; numerical acceptance can differ from an unobserved run if deviation overflows.
     * @param <S> immutable representation
     * @param problem domain adapter
     * @param config run configuration
     * @param crossoverOperator child-producing operator
     * @param mutationOperator mutation operator
     * @param parentSelection policy preparing index sampling
     * @param observer required synchronous statistics consumer
     * @return completed run summary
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
     * Runs custom mating and survivor selection without observation. The replacement policy determines the positive child count before budget admission. Receives unmodifiable evaluated parent/child lists; must return exactly N supplied wrapper identities (duplicates allowed). The runner tracks the best evaluated candidate even if discarded.
     * @param <S> immutable representation
     * @param problem domain adapter
     * @param config run configuration
     * @param crossoverOperator child-producing operator
     * @param mutationOperator mutation operator
     * @param parentSelection mating policy
     * @param replacementPolicy offspring planning and survivor selection
     * @return completed run summary
     */
    public <S> OptimizationResult<S> solveWithReplacement(OptimizationProblem<S> problem, OptimizationConfig config,
                                           CrossoverOperator<S> crossoverOperator,
                                           MutationOperator<S> mutationOperator,
                                           ParentSelection parentSelection,
                                           ReplacementPolicy<S> replacementPolicy) {
        return run(problem, config, crossoverOperator, mutationOperator, parentSelection, replacementPolicy, null);
    }

    /**
     * Runs custom mating and replacement with synchronous observation. A successful run of G completed cycles delivers G+1 snapshots of actual survivors. The solved check and result instead use the best-ever directly evaluated candidate. Callback or validation failures propagate rather than returning a partial result.
     * @param <S> immutable representation
     * @param problem domain adapter
     * @param config run configuration
     * @param crossoverOperator child-producing operator
     * @param mutationOperator mutation operator
     * @param parentSelection mating policy
     * @param replacementPolicy offspring planning and survivor selection
     * @param observer required synchronous statistics consumer
     * @return completed run summary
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

    /**
     * Shared loop: validates collaborators and problem name/direction, initializes and evaluates N slots, observes boundary zero, then checks solved. At each eligible cycle obtains a positive child count, checks the remaining budget, prepares a sampler for twice that count, selects two parents per child and draws the crossover gate. Mutation runs even if crossover is skipped; every nonnull resulting child is evaluated exactly once by the runner. Validates survivor identities, updates the best-ever on strict improvement, increments completed cycles, observes survivors and checks solved. Stops on solved, generation limit or inability to admit a complete child batch.
     * @param <S> immutable representation
     * @param problem domain adapter
     * @param config run configuration
     * @param crossoverOperator child-producing operator
     * @param mutationOperator mutation operator
     * @param parentSelection mating policy
     * @param replacementPolicy offspring planning and survivor selection
     * @param observer optional synchronous statistics consumer, null disables observation
     * @return best-ever candidate and explicit run counters
     * @throws NullPointerException if a required collaborator or result is null
     * @throws IllegalArgumentException for an invalid name, count, score, index or replacement population
     */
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

    /**
     * Validates that replacement returns exactly the parent count and only evaluated wrapper identities already supplied. Uses identity rather than solution equality or score equality, so newly wrapped copies are rejected while repeated supplied slots are allowed.
     * @param <S> immutable representation
     * @param result proposed survivor list
     * @param parents supplied evaluated parents
     * @param offspring supplied evaluated children
     * @return unmodifiable survivor snapshot
     * @throws NullPointerException if result or a survivor is null
     * @throws IllegalArgumentException if size or survivor identity is invalid
     */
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

    /**
     * Does nothing when observation is disabled. Otherwise copies cached survivor scores into a numeric array and synchronously passes a statistical snapshot with explicit counters to the observer.
     * @param <S> immutable representation
     * @param observer nullable statistics consumer
     * @param population current evaluated survivor slots
     * @param direction objective comparison direction
     * @param completedGenerations completed reproduction count
     * @param evaluations direct evaluation ledger
     */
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

    /**
     * Invokes the domain objective once and validates finiteness before caching. The caller increments the evaluation ledger after a successful return.
     * @param <S> immutable representation
     * @param problem domain objective provider
     * @param solution candidate to evaluate
     * @return finite raw objective
     * @throws IllegalArgumentException if the returned score is nonfinite
     */
    private static <S> double evaluate(OptimizationProblem<S> problem, S solution) {
        double fitness = problem.evaluate(solution);
        if (!Double.isFinite(fitness)) {
            throw new IllegalArgumentException("Problem '" + problem.name() + "' returned non-finite fitness.");
        }
        return fitness;
    }

    /**
     * Requests one index from the prepared sampler, validates it before variation and returns the selected immutable solution reference.
     * @param <S> immutable representation
     * @param population current evaluated slots in sampler order
     * @param sampler prepared index sampler
     * @param random shared run RNG
     * @return selected parent reference
     * @throws IllegalArgumentException if index is outside the population
     */
    private static <S> S select(List<EvaluatedSolution<S>> population, ParentSampler sampler, Random random) {
        int index = sampler.select(random);
        if (index < 0 || index >= population.size()) {
            throw new IllegalArgumentException("Parent sampler returned index outside population: " + index);
        }
        return population.get(index).solution();
    }

    /**
     * Scans a nonempty evaluated list with strict directional comparison, retaining the first tied slot. Does not sort or evaluate.
     * @param <S> immutable representation
     * @param population nonempty list of evaluated slots
     * @param direction raw objective comparison direction
     * @return first best evaluated wrapper
     */
    private static <S> EvaluatedSolution<S> bestOf(List<EvaluatedSolution<S>> population,
                                                ObjectiveDirection direction) {
        EvaluatedSolution<S> best = population.get(0);
        for (int i = 1; i < population.size(); i++) {
            if (direction.isBetter(population.get(i).fitness(), best.fitness())) best = population.get(i);
        }
        return best;
    }

    /**
     * Packages the already tracked best-ever solution and score with explicit termination metadata, without re-evaluation.
     * @param <S> immutable representation
     * @param best best-ever evaluated wrapper
     * @param generations completed reproduction cycles
     * @param evaluations direct evaluation count
     * @param terminationReason nonnull stopping rule
     * @return immutable run summary
     */
    private static <S> OptimizationResult<S> result(EvaluatedSolution<S> best,
                                                    int generations, long evaluations,
                                                    TerminationReason terminationReason) {
        return new OptimizationResult<>(best.solution(), best.fitness(), generations, evaluations, terminationReason);
    }

}
