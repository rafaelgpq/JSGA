package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;

import java.util.List;
import java.util.Random;

/**
 * Four-color graph coloring with list-based integer assignments. Each vertex has a color from zero through three. Minimizes the count of monochromatic edges times vertices plus one, plus the number of distinct colors used; this is not an exact chromatic-number solver.
 */
public final class GraphColoringProblem implements OptimizationProblem<List<Integer>> {

    /**
     * Positive vertex count and assignment length.
     */
    private final int vertices;
    /**
     * Unmodifiable snapshot of the edge list; each occurrence is scored independently.
     */
    private final List<Edge> edges;

    /**
     * Validates a positive vertex count and a nonnull edge list (which may be empty), then checks distinct endpoints within the vertex range.
     * @param vertices number of vertices
     * @param edges undirected edge constraints
     * @throws IllegalArgumentException for an invalid graph or edge
     */
    public GraphColoringProblem(int vertices, List<Edge> edges) {
        if (vertices <= 0 || edges == null) throw new IllegalArgumentException("Graph is invalid.");
        for (Edge edge : edges) {
            if (edge == null || edge.first < 0 || edge.second < 0
                    || edge.first >= vertices || edge.second >= vertices || edge.first == edge.second) {
                throw new IllegalArgumentException("Graph edge has an invalid endpoint.");
            }
        }
        this.vertices = vertices;
        this.edges = List.copyOf(edges);
    }

    /**
     * Returns the catalog display name, Four-Color Graph Coloring.
     * @return stable display label
     */
    @Override public String name() { return "Four-Color Graph Coloring"; }

    /**
     * Samples a legal identifier independently for each vertex from the four-color domain; repeated identifiers are allowed.
     * @param random caller-owned random source
     * @return immutable assignment; feasibility is not guaranteed
     */
    @Override
    public List<Integer> randomSolution(Random random) {
        return IntegerAssignmentOperators.randomAssignment(vertices, 4, random);
    }

    /**
     * Counts used colors and edges with equal endpoint colors, then returns conflicts times (vertices + 1) plus used colors. Conflict-free assignments score from one through four.
     * @param colors one legal color per vertex
     * @return penalized coloring objective
     * @throws IllegalArgumentException for invalid assignment
     */
    @Override
    public double evaluate(List<Integer> colors) {
        validate(colors);
        int conflicts = 0;
        boolean[] used = new boolean[4];
        int usedCount = 0;
        for (int color : colors) {
            if (!used[color]) {
                used[color] = true;
                usedCount++;
            }
        }
        for (Edge edge : edges) if (colors.get(edge.first).equals(colors.get(edge.second))) conflicts++;
        return conflicts * (vertices + 1.0) + usedCount;
    }

    /**
     * Validates both color assignments and takes each child identifier from one of the parents.
     * @param first valid first assignment
     * @param second valid second assignment
     * @param random caller-owned random source
     * @return immutable child with unchanged parents
     */
    @Override
    public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validate(first);
        validate(second);
        return IntegerAssignmentOperators.uniformCrossover(first, second, random);
    }

    /**
     * Validates the color assignment and delegates to bounded per-position mutation. A replacement identifier may equal the old one; no feasibility repair is performed.
     * @param solution valid candidate
     * @param rate per-position mutation probability
     * @param random caller-owned random source
     * @return immutable mutated assignment
     */
    @Override
    public List<Integer> mutate(List<Integer> solution, double rate, Random random) {
        validate(solution);
        return IntegerAssignmentOperators.perPositionMutation(solution, 4, rate, random);
    }

    /**
     * Recognizes scores at most four. This threshold is not a minimum-color certificate and is not always a feasibility certificate: a two-vertex graph with one monochromatic edge scores four and passes it. Inspect conflicts separately when feasibility matters.
     * @param fitness raw objective score
     * @return true when fitness is at most four
     */
    @Override public boolean isSolved(double fitness) { return fitness <= 4.0; }

    /**
     * Checks for exactly one nonnull color in [0, 3] for every vertex.
     * @param colors candidate assignment
     * @throws IllegalArgumentException for invalid shape or color
     */
    private void validate(List<Integer> colors) {
        if (colors == null || colors.size() != vertices
                || colors.stream().anyMatch(color -> color == null || color < 0 || color >= 4)) {
            throw new IllegalArgumentException("Coloring must assign one of four colors to every vertex.");
        }
    }

    /**
     * Immutable edge endpoints; graph-level validity is checked by the enclosing problem constructor.
     */
    public static final class Edge {
        /**
         * First endpoint index.
         */
        private final int first;
        /**
         * Second endpoint index.
         */
        private final int second;

        /**
         * Stores endpoint indices without validating the graph domain.
         * @param first first endpoint
         * @param second second endpoint
         */
        public Edge(int first, int second) {
            this.first = first;
            this.second = second;
        }

        /**
         * Exposes the first endpoint.
         * @return first vertex index
         */
        public int getFirst() { return first; }
        /**
         * Exposes the second endpoint.
         * @return second vertex index
         */
        public int getSecond() { return second; }
    }
}
