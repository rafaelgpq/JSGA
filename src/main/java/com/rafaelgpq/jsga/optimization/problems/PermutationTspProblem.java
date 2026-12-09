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
 * Euclidean TSP over immutable typed permutations of city indices. Delegates scoring, random initialization and local search to TspProblem; variation uses the configured typed operators. Defaults are OrderedCrossover and SwapMutation with no local search, unlike the legacy list-based TspProblem constructor. The explicit-operator GeneticAlgorithm.solve overload bypasses these problem callbacks unless passed problem::crossover and problem::mutate. Caller-supplied operators must honor ownership and thread-safety contracts; this class does not reset their state.
 */
public final class PermutationTspProblem implements OptimizationProblem<Permutation> {

    /**
     * List-based distance, initialization and local-search delegate.
     */
    private final TspProblem delegate;
    /**
     * Required number of city identifiers.
     */
    private final int cityCount;
    /**
     * Caller-supplied typed crossover reference.
     */
    private final CrossoverOperator<Permutation> crossoverOperator;
    /**
     * Caller-supplied typed mutation reference.
     */
    private final MutationOperator<Permutation> mutationOperator;

    /**
     * Constructs with typed OX, swap mutation and no local search.
     * @param cities at least three nonnull cities
     */
    public PermutationTspProblem(List<TspProblem.City> cities) {
        this(cities, TspProblem.LocalSearch.NONE);
    }

    /**
     * Constructs with typed OX, swap mutation and explicit local search.
     * @param cities at least three nonnull cities
     * @param localSearch nonnull local-search policy
     */
    public PermutationTspProblem(List<TspProblem.City> cities, TspProblem.LocalSearch localSearch) {
        this(cities, localSearch, new OrderedCrossover(), new SwapMutation());
    }

    /**
     * Constructs with explicit operators and search policy.
     * @param cities at least three nonnull cities
     * @param localSearch nonnull local-search policy
     * @param crossover nonnull typed crossover
     * @param mutation nonnull typed mutation
     */
    public PermutationTspProblem(List<TspProblem.City> cities, TspProblem.LocalSearch localSearch,
                                 CrossoverOperator<Permutation> crossover,
                                 MutationOperator<Permutation> mutation) {
        this.delegate = new TspProblem(cities, localSearch);
        this.cityCount = cities.size();
        this.crossoverOperator = Objects.requireNonNull(crossover, "Crossover operator must not be null.");
        this.mutationOperator = Objects.requireNonNull(mutation, "Mutation operator must not be null.");
    }

    /**
     * Returns the delegated catalog label.
     * @return display name
     */
    @Override
    public String name() {
        return delegate.name();
    }

    /**
     * Delegates random initialization and converts to an immutable typed tour without local improvement.
     * @param random nonnull caller-owned random source
     * @return initial tour
     */
    @Override
    public Permutation randomSolution(Random random) {
        Objects.requireNonNull(random, "Random must not be null.");
        return toPermutation(delegate.randomSolution(random));
    }

    /**
     * Validates a complete tour and delegates closed Euclidean distance calculation.
     * @param solution valid typed tour
     * @return raw closed-tour length
     */
    @Override
    public double evaluate(Permutation solution) {
        return delegate.evaluate(toList(requireTour(solution, "Solution")));
    }

    /**
     * Validates both parents and stream, calls configured crossover, validates the returned tour, then applies configured local search.
     * @param first first valid tour
     * @param second second valid tour
     * @param random nonnull caller-owned random source
     * @return immutable offspring tour
     */
    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        requireTour(first, "First parent");
        requireTour(second, "Second parent");
        Objects.requireNonNull(random, "Random must not be null.");
        Permutation child = Objects.requireNonNull(crossoverOperator.crossover(first, second, random),
                "Crossover operator returned null.");
        return withLocalSearch(requireTour(child, "Crossover result"));
    }

    /**
     * Validates candidate, stream and finite mutation rate in [0, 1], calls configured mutation, validates its result and applies local search even if mutation returns the original.
     * @param solution valid typed tour
     * @param mutationRate operator-specific probability
     * @param random nonnull caller-owned random source
     * @return immutable tour
     */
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

    /**
     * Checks nonnull tour, exact city count and identifier range; Permutation already ensures uniqueness.
     * @param tour proposed tour
     * @param role label for diagnostics
     * @return validated input reference
     * @throws NullPointerException for null
     * @throws IllegalArgumentException for invalid size or range
     */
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

    /**
     * Converts to list form, applies the delegated search policy and constructs a typed permutation from the result.
     * @param tour valid typed tour
     * @return immutable postprocessed tour
     */
    private Permutation withLocalSearch(Permutation tour) {
        return toPermutation(delegate.applyLocalSearch(toList(tour)));
    }

    /**
     * Boxes the detached permutation array into an unmodifiable list.
     * @param tour typed tour
     * @return list order
     */
    private static List<Integer> toList(Permutation tour) {
        return Arrays.stream(tour.toArray()).boxed().toList();
    }

    /**
     * Converts list order to a typed immutable permutation.
     * @param tour list order
     * @return typed tour
     */
    private static Permutation toPermutation(List<Integer> tour) {
        return Permutation.of(tour.stream().mapToInt(Integer::intValue).toArray());
    }
}
