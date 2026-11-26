package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.operator.permutation.OrderedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.SwapMutation;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Euclidean TSP over immutable {@link Permutation} tours of city indices {@code 0..n-1}. Scoring,
 * random initialization, and local search are delegated to {@link TspProblem}. Variation uses the
 * typed operators supplied to the constructor; the defaults are {@link OrderedCrossover} and
 * {@link SwapMutation}.
 *
 * <p>Each variation result is validated and then passed through the configured
 * {@link TspProblem.LocalSearch} policy. The cities-only constructor uses
 * {@link TspProblem.LocalSearch#NONE}; the policy constructor honors the supplied policy; the
 * legacy {@link TspProblem#TspProblem(List)} constructor defaults to 2-opt. Choose the policy
 * deliberately.
 *
 * <p>{@link com.rafaelgpq.jsga.optimization.GeneticAlgorithm#solve(OptimizationProblem,
 * com.rafaelgpq.jsga.optimization.OptimizationConfig)} uses these configured callbacks. The
 * four-argument {@code solve} overload replaces them completely, so raw operators passed there
 * bypass this problem's local search. Pass {@code problem::crossover} and {@code problem::mutate}
 * to retain it.
 *
 * <p>The supplied operators must follow their ownership contracts. This class does not verify
 * their thread safety or reset their state between runs.
 */
public final class PermutationTspProblem implements OptimizationProblem<Permutation> {

    private final TspProblem delegate;
    private final int cityCount;
    private final CrossoverOperator<Permutation> crossoverOperator;
    private final MutationOperator<Permutation> mutationOperator;

    /** Creates a problem with typed OX, typed swap mutation, and no local search. */
    public PermutationTspProblem(List<TspProblem.City> cities) {
        this(cities, TspProblem.LocalSearch.NONE);
    }

    /** Creates a problem with typed OX, typed swap mutation, and the requested local-search policy. */
    public PermutationTspProblem(List<TspProblem.City> cities, TspProblem.LocalSearch localSearch) {
        this(cities, localSearch, new OrderedCrossover(), new SwapMutation());
    }

    /** Creates a problem with exactly the supplied typed operators and local-search policy. */
    public PermutationTspProblem(List<TspProblem.City> cities, TspProblem.LocalSearch localSearch,
                                 CrossoverOperator<Permutation> crossover,
                                 MutationOperator<Permutation> mutation) {
        this.delegate = new TspProblem(cities, localSearch);
        this.cityCount = cities.size();
        this.crossoverOperator = Objects.requireNonNull(crossover, "Crossover operator must not be null.");
        this.mutationOperator = Objects.requireNonNull(mutation, "Mutation operator must not be null.");
    }

    @Override
    public String name() {
        return delegate.name();
    }

    @Override
    public Permutation randomSolution(Random random) {
        Objects.requireNonNull(random, "Random must not be null.");
        return toPermutation(delegate.randomSolution(random));
    }

    @Override
    public double evaluate(Permutation solution) {
        return delegate.evaluate(toList(requireTour(solution, "Solution")));
    }

    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        requireTour(first, "First parent");
        requireTour(second, "Second parent");
        Objects.requireNonNull(random, "Random must not be null.");
        Permutation child = Objects.requireNonNull(crossoverOperator.crossover(first, second, random),
                "Crossover operator returned null.");
        return withLocalSearch(requireTour(child, "Crossover result"));
    }

    @Override
    public Permutation mutate(Permutation solution, double mutationRate, Random random) {
        requireTour(solution, "Solution");
        Objects.requireNonNull(random, "Random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0.0 || mutationRate > 1.0) {
            throw new IllegalArgumentException("Mutation rate must be finite and within [0, 1]: " + mutationRate);
        }
        Permutation mutant = Objects.requireNonNull(mutationOperator.mutate(solution, mutationRate, random),
                "Mutation operator returned null.");
        return withLocalSearch(requireTour(mutant, "Mutation result"));
    }

    private Permutation requireTour(Permutation tour, String role) {
        Objects.requireNonNull(tour, role + " must not be null.");
        if (tour.size() != cityCount) {
            throw new IllegalArgumentException(role + " must contain exactly " + cityCount + " city indices.");
        }
        // Permutation guarantees distinct identifiers, so size and range establish a complete tour.
        for (int i = 0; i < tour.size(); i++) {
            int city = tour.get(i);
            if (city < 0 || city >= cityCount) {
                throw new IllegalArgumentException(role + " contains out-of-range city index " + city + ".");
            }
        }
        return tour;
    }

    private Permutation withLocalSearch(Permutation tour) {
        return toPermutation(delegate.applyLocalSearch(toList(tour)));
    }

    private static List<Integer> toList(Permutation tour) {
        return Arrays.stream(tour.toArray()).boxed().toList();
    }

    private static Permutation toPermutation(List<Integer> tour) {
        return Permutation.of(tour.stream().mapToInt(Integer::intValue).toArray());
    }
}
