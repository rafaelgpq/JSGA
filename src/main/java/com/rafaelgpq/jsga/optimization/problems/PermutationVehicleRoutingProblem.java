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
 * Capacitated vehicle routing over a typed {@link Permutation} of customer IDs.
 *
 * <p>Customer ID {@code id} is location index {@code id + 1}; location 0 is the fixed depot.
 * A chromosome is a customer order containing exactly the IDs {@code 0..customerCount-1}.
 * Scoring uses the greedy capacity-splitting objective of {@link VehicleRoutingProblem}, including
 * its soft excess-fleet penalty. Fitness is not a hard feasibility rejection.
 *
 * <p>Solution values are immutable. Configuration is copied at construction. Custom operators retain
 * their own ownership and thread-safety obligations; this class does not make them stateless.
 */
public final class PermutationVehicleRoutingProblem implements OptimizationProblem<Permutation> {

    private final VehicleRoutingProblem delegate;
    private final int customerCount;
    private final CrossoverOperator<Permutation> crossoverOperator;
    private final MutationOperator<Permutation> mutationOperator;

    /** Creates a problem with typed OX crossover and typed swap mutation. */
    public PermutationVehicleRoutingProblem(List<TspProblem.City> locations, int[] demands,
                                            int capacity, int maxVehicles) {
        this(locations, demands, capacity, maxVehicles, new OrderedCrossover(), new SwapMutation());
    }

    /** Creates a problem with exactly the supplied typed operators. */
    public PermutationVehicleRoutingProblem(List<TspProblem.City> locations, int[] demands,
                                            int capacity, int maxVehicles,
                                            CrossoverOperator<Permutation> crossover,
                                            MutationOperator<Permutation> mutation) {
        this.delegate = new VehicleRoutingProblem(locations, demands, capacity, maxVehicles);
        this.customerCount = demands.length;
        this.crossoverOperator = Objects.requireNonNull(crossover, "Crossover operator must not be null.");
        this.mutationOperator = Objects.requireNonNull(mutation, "Mutation operator must not be null.");
    }

    @Override
    public String name() {
        return delegate.name();
    }

    @Override
    public ObjectiveDirection objectiveDirection() {
        return delegate.objectiveDirection();
    }

    @Override
    public boolean isSolved(double fitness) {
        return delegate.isSolved(fitness);
    }

    @Override
    public Permutation randomSolution(Random random) {
        Objects.requireNonNull(random, "Random must not be null.");
        return toPermutation(delegate.randomSolution(random));
    }

    @Override
    public double evaluate(Permutation solution) {
        return delegate.evaluate(toList(requireOrder(solution, "Solution")));
    }

    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        requireOrder(first, "First parent");
        requireOrder(second, "Second parent");
        Objects.requireNonNull(random, "Random must not be null.");
        Permutation child = Objects.requireNonNull(crossoverOperator.crossover(first, second, random),
                "Crossover operator returned null.");
        return requireOrder(child, "Crossover result");
    }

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

    private static List<Integer> toList(Permutation order) {
        return Arrays.stream(order.toArray()).boxed().toList();
    }

    private static Permutation toPermutation(List<Integer> order) {
        return Permutation.of(order.stream().mapToInt(Integer::intValue).toArray());
    }
}
