package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Euclidean TSP with ordered crossover and swap mutation. Variation results receive an optional
 * local search; the one-argument constructor retains 2-opt improvement by default.
 */
public final class TspProblem implements OptimizationProblem<List<Integer>> {

    /** Local improvement applied to crossover and mutation results. */
    public enum LocalSearch {
        /** Keeps variation results unchanged. */
        NONE,
        /** Applies first-improvement 2-opt to variation results. */
        TWO_OPT
    }

    private final List<City> cities;
    private final LocalSearch localSearch;

    public TspProblem(List<City> cities) {
        this(cities, LocalSearch.TWO_OPT);
    }

    /** Creates a TSP with the selected local-search policy applied after crossover and mutation. */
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

    @Override public String name() { return "Traveling Salesman"; }
    @Override public List<Integer> randomSolution(Random random) {
        return OptimizationUtils.randomPermutation(cities.size(), random);
    }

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

    @Override public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validateTour(first);
        validateTour(second);
        return applyLocalSearch(OptimizationUtils.orderedCrossover(first, second, random));
    }

    @Override public List<Integer> mutate(List<Integer> tour, double rate, Random random) {
        validateTour(tour);
        return applyLocalSearch(OptimizationUtils.swapMutation(tour, rate, random));
    }

    /** Applies this problem's local-search policy to a complete tour without using randomness. */
    public List<Integer> applyLocalSearch(List<Integer> tour) {
        validateTour(tour);
        return localSearch == LocalSearch.NONE ? List.copyOf(tour) : improve(tour);
    }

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

    private static double distance(City first, City second) {
        return Math.hypot(first.x - second.x, first.y - second.y);
    }

    private void validateTour(List<Integer> tour) {
        if (tour == null || tour.size() != cities.size()
                || tour.stream().anyMatch(city -> city == null || city < 0 || city >= cities.size())
                || tour.stream().distinct().count() != cities.size()) {
            throw new IllegalArgumentException("TSP solution must be a permutation of all city indices.");
        }
    }

    public static final class City {
        private final double x;
        private final double y;

        public City(double x, double y) {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("City coordinates must be finite.");
            }
            this.x = x;
            this.y = y;
        }

        public double getX() { return x; }
        public double getY() { return y; }
    }
}
