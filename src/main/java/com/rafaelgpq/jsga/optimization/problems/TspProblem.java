package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Euclidean traveling-salesman minimization over a list permutation of city indices. Evaluates the closed tour including the return edge. Optional first-improvement 2-opt follows crossover and mutation, but not random initialization. Neither the genetic search nor 2-opt establishes global optimality.
 */
public final class TspProblem implements OptimizationProblem<List<Integer>> {

    /**
     * Local-search policy applied to variation results.
     */
    public enum LocalSearch {
        /**
         * No local improvement; return a copied tour.
         */
        NONE,
        /**
         * First-improvement 2-opt until no accepted reversal remains.
         */
        TWO_OPT
    }

    /**
     * Unmodifiable snapshot of immutable city coordinates.
     */
    private final List<City> cities;
    /**
     * Configured local-search policy.
     */
    private final LocalSearch localSearch;

    /**
     * Creates the list-based problem with 2-opt enabled by default, unlike the cities-only typed PermutationTspProblem constructor.
     * @param cities at least three nonnull cities
     */
    public TspProblem(List<City> cities) {
        this(cities, LocalSearch.TWO_OPT);
    }

    /**
     * Creates the problem with an explicit search policy.
     * @param cities at least three nonnull cities
     * @param localSearch nonnull variation postprocessing policy
     * @throws IllegalArgumentException for invalid city list
     * @throws NullPointerException for null policy
     */
    public TspProblem(List<City> cities, LocalSearch localSearch) {
        if (cities == null || cities.size() < 3) {
            throw new IllegalArgumentException("TSP requires at least three cities.");
        }
        if (cities.stream().anyMatch(city -> city == null)) {
            throw new IllegalArgumentException("TSP cities must not be null.");
        }
        this.cities = List.copyOf(cities);
        this.localSearch = Objects.requireNonNull(localSearch, "localSearch must not be null.");
    }

    /**
     * Returns the catalog display name, Traveling Salesman.
     * @return stable display label
     */
    @Override public String name() { return "Traveling Salesman"; }
    /**
     * Shuffles all city indices once; does not perform local search.
     * @param random caller-owned random source
     * @return immutable initial tour
     */
    @Override public List<Integer> randomSolution(Random random) {
        return OptimizationUtils.randomPermutation(cities.size(), random);
    }

    /**
     * Validates a complete permutation and sums Euclidean distances along each successive edge, including the last-to-first edge.
     * @param tour complete city permutation
     * @return closed-tour length, potentially nonfinite for extreme coordinates
     * @throws IllegalArgumentException for invalid tour
     */
    @Override
    public double evaluate(List<Integer> tour) {
        validateTour(tour);
        double distance = 0.0;
        for (int i = 0; i < tour.size(); i++) {
            City from = cities.get(tour.get(i));
            City to = cities.get(tour.get((i + 1) % tour.size()));
            distance += Math.hypot(from.x - to.x, from.y - to.y);
        }
        return distance;
    }

    /**
     * Validates both tours, applies list-based ordered crossover, then the configured local-search policy.
     * @param first valid first tour
     * @param second valid second tour
     * @param random caller-owned random source
     * @return immutable offspring tour
     */
    @Override public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validateTour(first);
        validateTour(second);
        return applyLocalSearch(OptimizationUtils.orderedCrossover(first, second, random));
    }

    /**
     * Validates the tour, applies list-based per-position swap mutation, then the configured search policy even when no swap occurs.
     * @param tour valid tour
     * @param rate per-position swap probability
     * @param random caller-owned random source
     * @return immutable result
     */
    @Override public List<Integer> mutate(List<Integer> tour, double rate, Random random) {
        validateTour(tour);
        return applyLocalSearch(OptimizationUtils.swapMutation(tour, rate, random));
    }

    /**
     * Validates the tour and returns an immutable copy or a first-improvement 2-opt result according to the policy.
     * @param tour valid closed-tour order
     * @return immutable tour after optional improvement
     */
    public List<Integer> applyLocalSearch(List<Integer> tour) {
        validateTour(tour);
        return localSearch == LocalSearch.NONE ? List.copyOf(tour) : improve(tour);
    }

    /**
     * Repeatedly scans contiguous reversal intervals in increasing index order, skipping reversal of the entire cycle. Accepts the first move whose new boundary-edge cost plus 1e-12 is strictly less than the old cost, restarts the scan, and stops when none qualifies. No random draws or separate framework objective invocations occur.
     * @param tour valid input permutation
     * @return immutable locally improved tour
     */
    private List<Integer> improve(List<Integer> tour) {
        List<Integer> improved = new ArrayList<>(tour);
        boolean changed;
        do {
            changed = false;
            for (int first = 0; first < improved.size() - 1 && !changed; first++) {
                for (int last = first + 1; last < improved.size(); last++) {
                    if (first == 0 && last == improved.size() - 1) continue;
                    City before = cities.get(improved.get((first + improved.size() - 1) % improved.size()));
                    City start = cities.get(improved.get(first));
                    City end = cities.get(improved.get(last));
                    City after = cities.get(improved.get((last + 1) % improved.size()));
                    double oldEdges = distance(before, start) + distance(end, after);
                    double newEdges = distance(before, end) + distance(start, after);
                    if (newEdges + 1e-12 < oldEdges) {
                        Collections.reverse(improved.subList(first, last + 1));
                        changed = true;
                        break;
                    }
                }
            }
        } while (changed);
        return List.copyOf(improved);
    }

    /**
     * Computes Euclidean distance using Math.hypot of coordinate differences.
     * @param first first city
     * @param second second city
     * @return distance
     */
    private static double distance(City first, City second) {
        return Math.hypot(first.x - second.x, first.y - second.y);
    }

    /**
     * Requires exactly one occurrence of every city index, with no null or out-of-range value.
     * @param tour proposed permutation
     * @throws IllegalArgumentException for invalid tour
     */
    private void validateTour(List<Integer> tour) {
        if (tour == null || tour.size() != cities.size()
                || tour.stream().anyMatch(city -> city == null || city < 0 || city >= cities.size())
                || tour.stream().distinct().count() != cities.size()) {
            throw new IllegalArgumentException("TSP solution must be a permutation of all city indices.");
        }
    }

    /**
     * Immutable Cartesian city coordinates; equal coordinates at distinct indices are permitted.
     */
    public static final class City {
        /**
         * Finite horizontal coordinate.
         */
        private final double x;
        /**
         * Finite vertical coordinate.
         */
        private final double y;

        /**
         * Creates a city with finite coordinates.
         * @param x horizontal coordinate
         * @param y vertical coordinate
         * @throws IllegalArgumentException for nonfinite coordinate
         */
        public City(double x, double y) {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("City coordinates must be finite.");
            }
            this.x = x;
            this.y = y;
        }

        /**
         * Exposes the stored horizontal coordinate.
         * @return x coordinate
         */
        public double getX() { return x; }
        /**
         * Exposes the stored vertical coordinate.
         * @return y coordinate
         */
        public double getY() { return y; }
    }
}
