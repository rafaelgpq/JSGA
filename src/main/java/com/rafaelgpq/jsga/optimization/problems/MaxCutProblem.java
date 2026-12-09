package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * Weighted maximum cut on a graph with zero-based vertices. A Boolean at each vertex selects one of two partitions. The objective is the negative total weight of edges crossing between partitions; parallel or duplicate edges are counted individually.
 */
public final class MaxCutProblem implements OptimizationProblem<List<Boolean>> {

    /**
     * Number of vertices and length of the Boolean partition.
     */
    private final int vertices;
    /**
     * Unmodifiable snapshot of validated weighted edges; edge objects are immutable.
     */
    private final List<WeightedEdge> edges;

    /**
     * Validates at least two vertices and a nonempty list of edges with distinct endpoints and positive finite weights. The constructor does not deduplicate edges or check total weight overflow.
     * @param vertices number of vertices
     * @param edges weighted edges using zero-based endpoints
     * @throws IllegalArgumentException for an invalid graph or edge
     */
    public MaxCutProblem(int vertices, List<WeightedEdge> edges) {
        if (vertices < 2 || edges == null || edges.isEmpty()) {
            throw new IllegalArgumentException("Max-Cut requires a non-empty graph with at least two vertices.");
        }
        for (WeightedEdge edge : edges) {
            if (edge == null || edge.first < 0 || edge.second < 0 || edge.first >= vertices
                    || edge.second >= vertices || edge.first == edge.second
                    || !Double.isFinite(edge.weight) || edge.weight <= 0.0) {
                throw new IllegalArgumentException("Max-Cut edge is invalid.");
            }
        }
        this.vertices = vertices;
        this.edges = List.copyOf(edges);
    }

    /**
     * Returns the catalog display name, Maximum Cut.
     * @return stable display label
     */
    @Override public String name() { return "Maximum Cut"; }
    /**
     * Initializes one partition bit per vertex independently with one Boolean draw per locus.
     * @param random caller-owned random source
     * @return unmodifiable bit vector; feasibility is not enforced by initialization
     */
    @Override public List<Boolean> randomSolution(Random random) {
        return OptimizationUtils.randomBits(vertices, random);
    }

    /**
     * Adds the weight of each edge whose endpoints have different partition bits and negates the sum. Edges within one partition contribute nothing.
     * @param partition Boolean vector indexed by vertex
     * @return negative crossing weight, potentially nonfinite if weights overflow in aggregate
     * @throws IllegalArgumentException for invalid vector shape
     */
    @Override
    public double evaluate(List<Boolean> partition) {
        OneMaxProblem.requireLength(partition, vertices);
        double cutWeight = 0.0;
        for (WeightedEdge edge : edges) {
            if (partition.get(edge.first) != partition.get(edge.second)) cutWeight += edge.weight;
        }
        return -cutWeight;
    }

    /**
     * Validates both partition vectors and selects each child bit independently from one of the parents using a Boolean draw.
     * @param first first valid parent
     * @param second second valid parent
     * @param random caller-owned random source
     * @return unmodifiable child; neither parent is modified
     */
    @Override public List<Boolean> crossover(List<Boolean> first, List<Boolean> second, Random random) {
        OneMaxProblem.requireLength(first, vertices);
        OneMaxProblem.requireLength(second, vertices);
        return OptimizationUtils.uniformBits(first, second, random);
    }

    /**
     * Validates the partition vector and flips each bit when a uniform draw is strictly below the rate; draws occur even at rate zero or one. No constraint repair is performed.
     * @param solution valid candidate
     * @param rate per-locus probability, expected in [0, 1] (not checked here)
     * @param random caller-owned random source
     * @return unmodifiable mutated vector
     */
    @Override public List<Boolean> mutate(List<Boolean> solution, double rate, Random random) {
        OneMaxProblem.requireLength(solution, vertices);
        return OptimizationUtils.mutateBits(solution, rate, random);
    }

    /**
     * Immutable weighted edge value; endpoint and weight validation occurs when the edge is supplied to a MaxCutProblem.
     */
    public static final class WeightedEdge {
        /**
         * First zero-based endpoint.
         */
        private final int first;
        /**
         * Second zero-based endpoint.
         */
        private final int second;
        /**
         * Weight used once per occurrence of this edge in the graph.
         */
        private final double weight;

        /**
         * Stores endpoints and weight without validation.
         * @param first first endpoint
         * @param second second endpoint
         * @param weight edge weight
         */
        public WeightedEdge(int first, int second, double weight) {
            this.first = first;
            this.second = second;
            this.weight = weight;
        }
    }
}
