package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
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
 * Typed immutable permutation adapter for VehicleRoutingProblem. The customer order is greedily partitioned into capacity-limited routes; no explicit route separators are encoded. Scoring and initialization delegate to the list-based implementation; configured typed operators drive variation. Operator inputs and returned domains are validated; operator state and thread safety remain caller responsibilities. The four-argument GeneticAlgorithm.solve overload may replace these callbacks.
 */
public final class PermutationVehicleRoutingProblem implements OptimizationProblem<Permutation> {

    /**
     * List-based VehicleRoutingProblem scoring and initialization delegate.
     */
    private final VehicleRoutingProblem delegate;
    /**
     * Required permutation length (customerCount).
     */
    private final int customerCount;
    /**
     * Caller-supplied typed crossover reference.
     */
    private final CrossoverOperator<Permutation> crossoverOperator;
    /**
     * Caller-supplied typed mutation reference.
     */
    private final MutationOperator<Permutation> mutationOperator;

    /**
     * Creates a routing problem with typed OX and swap mutation.
     * @param locations depot and customer coordinates
     * @param demands customer demands
     * @param capacity vehicle capacity
     * @param maxVehicles fleet-size limit
     */
    public PermutationVehicleRoutingProblem(List<TspProblem.City> locations, int[] demands,
                                            int capacity, int maxVehicles) {
        this(locations, demands, capacity, maxVehicles, new OrderedCrossover(), new SwapMutation());
    }

    /**
     * Creates a routing problem with supplied nonnull operators.
     * @param locations depot and customer coordinates
     * @param demands customer demands
     * @param capacity vehicle capacity
     * @param maxVehicles fleet-size limit
     * @param crossover typed crossover
     * @param mutation typed mutation
     */
    public PermutationVehicleRoutingProblem(List<TspProblem.City> locations, int[] demands,
                                            int capacity, int maxVehicles,
                                            CrossoverOperator<Permutation> crossover,
                                            MutationOperator<Permutation> mutation) {
        this.delegate = new VehicleRoutingProblem(locations, demands, capacity, maxVehicles);
        this.customerCount = demands.length;
        this.crossoverOperator = Objects.requireNonNull(crossover, "Crossover operator must not be null.");
        this.mutationOperator = Objects.requireNonNull(mutation, "Mutation operator must not be null.");
    }

    /**
     * Returns the delegate's catalog label.
     * @return display name
     */
    @Override
    public String name() {
        return delegate.name();
    }

    /**
     * Declares minimization.
     * @return minimization direction
     */
    @Override
    public ObjectiveDirection objectiveDirection() {
        return delegate.objectiveDirection();
    }

    /**
     * The delegate uses the default stopping predicate, which never reports solved.
     * @param fitness raw objective
     * @return stopping decision
     */
    @Override
    public boolean isSolved(double fitness) {
        return delegate.isSolved(fitness);
    }

    /**
     * Delegates random permutation generation and converts to the immutable typed representation.
     * @param random nonnull caller-owned random source
     * @return initial permutation
     */
    @Override
    public Permutation randomSolution(Random random) {
        Objects.requireNonNull(random, "Random must not be null.");
        return toPermutation(delegate.randomSolution(random));
    }

    /**
     * Validates the complete customer permutation and delegates scoring.
     * @param solution valid typed permutation
     * @return greedily decoded route length plus excess-vehicle penalty
     */
    @Override
    public double evaluate(Permutation solution) {
        return delegate.evaluate(toList(requireOrder(solution, "Solution")));
    }

    /**
     * Checks both parents and the stream, calls the configured crossover, rejects null or out-of-domain output.
     * @param first first valid customer permutation
     * @param second second valid permutation
     * @param random nonnull caller-owned random source
     * @return validated immutable operator result
     */
    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        requireOrder(first, "First parent");
        requireOrder(second, "Second parent");
        Objects.requireNonNull(random, "Random must not be null.");
        Permutation child = Objects.requireNonNull(crossoverOperator.crossover(first, second, random),
                "Crossover operator returned null.");
        return requireOrder(child, "Crossover result");
    }

    /**
     * Checks the candidate and stream and finite rate in [0, 1], calls configured mutation, and validates nonnull result.
     * @param solution valid customer permutation
     * @param mutationRate operator-specific probability
     * @param random nonnull caller-owned random source
     * @return validated immutable operator result
     */
    @Override
    public Permutation mutate(Permutation solution, double mutationRate, Random random) {
        requireOrder(solution, "Solution");
        Objects.requireNonNull(random, "Random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0.0 || mutationRate > 1.0) {
            throw new IllegalArgumentException("Mutation rate must be finite and within [0, 1]: " + mutationRate);
        }
        Permutation mutant = Objects.requireNonNull(mutationOperator.mutate(solution, mutationRate, random),
                "Mutation operator returned null.");
        return requireOrder(mutant, "Mutation result");
    }

    /**
     * Checks nonnull permutation with length customerCount and all identifiers in [0, customerCount); uniqueness is guaranteed by Permutation.
     * @param order candidate
     * @param role label for diagnostics
     * @return the validated input reference
     * @throws NullPointerException for null
     * @throws IllegalArgumentException for invalid size or range
     */
    private Permutation requireOrder(Permutation order, String role) {
        Objects.requireNonNull(order, role + " must not be null.");
        if (order.size() != customerCount) {
            throw new IllegalArgumentException(role + " must contain exactly " + customerCount + " customer IDs.");
        }
        // Permutation guarantees distinct identifiers, so size and range establish a complete customer order.
        for (int i = 0; i < order.size(); i++) {
            int customer = order.get(i);
            if (customer < 0 || customer >= customerCount) {
                throw new IllegalArgumentException(role + " contains out-of-range customer ID " + customer + ".");
            }
        }
        return order;
    }

    /**
     * Boxes a detached permutation array into an unmodifiable list for the delegate.
     * @param order typed permutation
     * @return boxed order
     */
    private static List<Integer> toList(Permutation order) {
        return Arrays.stream(order.toArray()).boxed().toList();
    }

    /**
     * Converts an ordered list of identifiers into an immutable typed permutation.
     * @param order list order
     * @return typed permutation
     */
    private static Permutation toPermutation(List<Integer> order) {
        return Permutation.of(order.stream().mapToInt(Integer::intValue).toArray());
    }
}
