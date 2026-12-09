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
 * Typed immutable permutation adapter for NQueensProblem. Each column is assigned a unique row; scoring counts diagonal conflicts. Scoring and initialization delegate to the list-based implementation; configured typed operators drive variation. Operator inputs and returned domains are validated; operator state and thread safety remain caller responsibilities. The four-argument GeneticAlgorithm.solve overload may replace these callbacks.
 */
public final class PermutationNQueensProblem implements OptimizationProblem<Permutation> {

    /**
     * List-based NQueensProblem scoring and initialization delegate.
     */
    private final NQueensProblem delegate;
    /**
     * Required permutation length (size).
     */
    private final int size;
    /**
     * Caller-supplied typed crossover reference.
     */
    private final CrossoverOperator<Permutation> crossoverOperator;
    /**
     * Caller-supplied typed mutation reference.
     */
    private final MutationOperator<Permutation> mutationOperator;

    /**
     * Creates a board with typed OX and swap mutation.
     * @param size board side length, at least four
     */
    public PermutationNQueensProblem(int size) {
        this(size, new OrderedCrossover(), new SwapMutation());
    }

    /**
     * Creates a board with supplied nonnull operators.
     * @param size board side length
     * @param crossover typed crossover
     * @param mutation typed mutation
     */
    public PermutationNQueensProblem(int size,
                                     CrossoverOperator<Permutation> crossover,
                                     MutationOperator<Permutation> mutation) {
        this.delegate = new NQueensProblem(size);
        this.size = size;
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
     * Validates the complete row permutation and delegates scoring.
     * @param solution valid typed permutation
     * @return diagonal-conflict count
     */
    @Override
    public double evaluate(Permutation solution) {
        return delegate.evaluate(toList(requireRows(solution, "Solution")));
    }

    /**
     * Declares minimization.
     * @return minimization direction
     */
    @Override
    public ObjectiveDirection objectiveDirection() {
        return ObjectiveDirection.MINIMIZE;
    }

    /**
     * Delegates the zero-conflict stopping criterion.
     * @param fitness raw objective
     * @return stopping decision
     */
    @Override
    public boolean isSolved(double fitness) {
        return delegate.isSolved(fitness);
    }

    /**
     * Checks both parents and the stream, calls the configured crossover, rejects null or out-of-domain output.
     * @param first first valid row permutation
     * @param second second valid permutation
     * @param random nonnull caller-owned random source
     * @return validated immutable operator result
     */
    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        requireRows(first, "First parent");
        requireRows(second, "Second parent");
        Objects.requireNonNull(random, "Random must not be null.");
        Permutation child = Objects.requireNonNull(crossoverOperator.crossover(first, second, random),
                "Crossover operator returned null.");
        return requireRows(child, "Crossover result");
    }

    /**
     * Checks the candidate and stream and finite rate in [0, 1], calls configured mutation, and validates nonnull result.
     * @param solution valid row permutation
     * @param mutationRate operator-specific probability
     * @param random nonnull caller-owned random source
     * @return validated immutable operator result
     */
    @Override
    public Permutation mutate(Permutation solution, double mutationRate, Random random) {
        requireRows(solution, "Solution");
        Objects.requireNonNull(random, "Random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0.0 || mutationRate > 1.0) {
            throw new IllegalArgumentException("Mutation rate must be finite and within [0, 1]: " + mutationRate);
        }
        Permutation mutant = Objects.requireNonNull(mutationOperator.mutate(solution, mutationRate, random),
                "Mutation operator returned null.");
        return requireRows(mutant, "Mutation result");
    }

    /**
     * Checks nonnull permutation with length size and all identifiers in [0, size); uniqueness is guaranteed by Permutation.
     * @param rows candidate
     * @param role label for diagnostics
     * @return the validated input reference
     * @throws NullPointerException for null
     * @throws IllegalArgumentException for invalid size or range
     */
    private Permutation requireRows(Permutation rows, String role) {
        Objects.requireNonNull(rows, role + " must not be null.");
        if (rows.size() != size) {
            throw new IllegalArgumentException(role + " must contain exactly " + size + " rows.");
        }
        // Permutation guarantees distinct values, so size and range establish one queen per row.
        for (int column = 0; column < size; column++) {
            int row = rows.get(column);
            if (row < 0 || row >= size) {
                throw new IllegalArgumentException(role + " contains out-of-range row " + row + ".");
            }
        }
        return rows;
    }

    /**
     * Boxes a detached permutation array into an unmodifiable list for the delegate.
     * @param rows typed permutation
     * @return boxed order
     */
    private static List<Integer> toList(Permutation rows) {
        return Arrays.stream(rows.toArray()).boxed().toList();
    }

    /**
     * Converts an ordered list of identifiers into an immutable typed permutation.
     * @param rows list order
     * @return typed permutation
     */
    private static Permutation toPermutation(List<Integer> rows) {
        return Permutation.of(rows.stream().mapToInt(Integer::intValue).toArray());
    }
}
