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
 * N-Queens over immutable {@link Permutation} values. Position {@code i} is column {@code i} and
 * its value is that queen's row, so a valid solution is a permutation of rows {@code 0..size-1}.
 * Scoring, random initialization, and the solved predicate are delegated to {@link NQueensProblem}.
 * Variation uses the typed operators supplied to the constructor; the defaults are
 * {@link OrderedCrossover} and {@link SwapMutation}.
 *
 * <p>The supplied operators must follow their ownership contracts. This class does not verify
 * their thread safety or reset their state between runs.
 */
public final class PermutationNQueensProblem implements OptimizationProblem<Permutation> {

    private final NQueensProblem delegate;
    private final int size;
    private final CrossoverOperator<Permutation> crossoverOperator;
    private final MutationOperator<Permutation> mutationOperator;

    /** Creates a problem with typed OX crossover and typed swap mutation. */
    public PermutationNQueensProblem(int size) {
        this(size, new OrderedCrossover(), new SwapMutation());
    }

    /** Creates a problem with exactly the supplied typed operators. */
    public PermutationNQueensProblem(int size,
                                     CrossoverOperator<Permutation> crossover,
                                     MutationOperator<Permutation> mutation) {
        this.delegate = new NQueensProblem(size);
        this.size = size;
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
        return delegate.evaluate(toList(requireRows(solution, "Solution")));
    }

    @Override
    public ObjectiveDirection objectiveDirection() {
        return ObjectiveDirection.MINIMIZE;
    }

    @Override
    public boolean isSolved(double fitness) {
        return delegate.isSolved(fitness);
    }

    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        requireRows(first, "First parent");
        requireRows(second, "Second parent");
        Objects.requireNonNull(random, "Random must not be null.");
        Permutation child = Objects.requireNonNull(crossoverOperator.crossover(first, second, random),
                "Crossover operator returned null.");
        return requireRows(child, "Crossover result");
    }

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

    private static List<Integer> toList(Permutation rows) {
        return Arrays.stream(rows.toArray()).boxed().toList();
    }

    private static Permutation toPermutation(List<Integer> rows) {
        return Permutation.of(rows.stream().mapToInt(Integer::intValue).toArray());
    }
}
