package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * Capacitated vehicle routing using a permutation of customer IDs, not explicit routes. Location zero is the depot and customer k is location k+1. A greedy sequential decoder opens a new route when the next demand would exceed capacity. Minimizes round-trip distance plus an excess-vehicle penalty; a decoded route count is not a proof that no other feasible routing exists.
 */
public final class VehicleRoutingProblem implements OptimizationProblem<List<Integer>> {

    /**
     * Unmodifiable copy of locations, depot first.
     */
    private final List<TspProblem.City> locations;
    /**
     * Private copied positive demands indexed by customer ID.
     */
    private final int[] demands;
    /**
     * Positive per-vehicle capacity.
     */
    private final int capacity;
    /**
     * Maximum fleet size used by the penalty.
     */
    private final int maxVehicles;
    /**
     * Penalty per vehicle beyond fleet size: (location count + maxVehicles + 1) times maximum pairwise distance plus one; may be nonfinite for extreme coordinates.
     */
    private final double infeasiblePenalty;

    /**
     * Validates nonnull locations and one positive demand per customer, each fitting capacity; requires positive capacity and fleet size. Copies inputs and computes the distance-based penalty.
     * @param locations depot followed by customers
     * @param demands customer demands
     * @param capacity per-vehicle capacity
     * @param maxVehicles maximum fleet size
     * @throws IllegalArgumentException for invalid instance
     */
    public VehicleRoutingProblem(List<TspProblem.City> locations, int[] demands, int capacity, int maxVehicles) {
        if (locations == null || demands == null || locations.size() < 2
                || demands.length != locations.size() - 1 || capacity <= 0 || maxVehicles <= 0) {
            throw new IllegalArgumentException("VRP locations, demands, capacity, and fleet size are invalid.");
        }
        if (locations.stream().anyMatch(location -> location == null)) {
            throw new IllegalArgumentException("VRP locations must not be null.");
        }
        this.locations = List.copyOf(locations);
        this.demands = demands.clone();
        this.capacity = capacity;
        this.maxVehicles = maxVehicles;
        double maxDistance = 0.0;
        for (int i = 0; i < this.demands.length; i++) {
            if (this.demands[i] <= 0 || this.demands[i] > capacity) {
                throw new IllegalArgumentException("Customer demand must be positive and fit vehicle capacity.");
            }
        }
        for (int i = 0; i < locations.size(); i++) {
            for (int j = i + 1; j < locations.size(); j++) {
                maxDistance = Math.max(maxDistance, distance(locations.get(i), locations.get(j)));
            }
        }
        this.infeasiblePenalty = (locations.size() + maxVehicles + 1.0) * maxDistance + 1.0;
    }

    /**
     * Returns the catalog display name, Capacitated Vehicle Routing.
     * @return stable display label
     */
    @Override public String name() { return "Capacitated Vehicle Routing"; }
    /**
     * Shuffles every customer ID exactly once.
     * @param random caller-owned random source
     * @return immutable visit order
     */
    @Override public List<Integer> randomSolution(Random random) {
        return OptimizationUtils.randomPermutation(demands.length, random);
    }

    /**
     * Decodes customers in order, closes the current route and returns to the depot before serving a customer that would exceed capacity, then closes the final route. Adds the penalty for every vehicle beyond maxVehicles.
     * @param routeOrder complete customer permutation
     * @return penalized total distance
     * @throws IllegalArgumentException for invalid order
     */
    @Override
    public double evaluate(List<Integer> routeOrder) {
        validate(routeOrder);
        double distance = 0.0;
        int vehicles = 1;
        int load = 0;
        int previousLocation = 0;
        for (int customerId : routeOrder) {
            int location = customerId + 1;
            int demand = demands[customerId];
            if ((long) load + demand > capacity) {
                distance += distance(locations.get(previousLocation), locations.get(0));
                vehicles++;
                load = 0;
                previousLocation = 0;
            }
            distance += distance(locations.get(previousLocation), locations.get(location));
            previousLocation = location;
            load += demand;
        }
        distance += distance(locations.get(previousLocation), locations.get(0));
        return distance + Math.max(0, vehicles - maxVehicles) * infeasiblePenalty;
    }

    /**
     * Validates both customer permutations and applies list-based ordered crossover.
     * @param first first visit order
     * @param second second visit order
     * @param random caller-owned random source
     * @return immutable child
     */
    @Override public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validate(first);
        validate(second);
        return OptimizationUtils.orderedCrossover(first, second, random);
    }

    /**
     * Validates the order and applies list-based per-position swap mutation.
     * @param solution valid customer permutation
     * @param rate per-position probability
     * @param random caller-owned random source
     * @return immutable visit order
     */
    @Override public List<Integer> mutate(List<Integer> solution, double rate, Random random) {
        validate(solution);
        return OptimizationUtils.swapMutation(solution, rate, random);
    }

    /**
     * Requires exactly one occurrence of each customer identifier in range, with no null values.
     * @param order proposed visit order
     * @throws IllegalArgumentException for invalid permutation
     */
    private void validate(List<Integer> order) {
        if (order == null || order.size() != demands.length
                || order.stream().anyMatch(id -> id == null || id < 0 || id >= demands.length)
                || order.stream().distinct().count() != demands.length) {
            throw new IllegalArgumentException("VRP solution must visit every customer exactly once.");
        }
    }

    /**
     * Computes Cartesian Euclidean distance with Math.hypot.
     * @param first first location
     * @param second second location
     * @return distance
     */
    private static double distance(TspProblem.City first, TspProblem.City second) {
        return Math.hypot(first.getX() - second.getX(), first.getY() - second.getY());
    }
}
