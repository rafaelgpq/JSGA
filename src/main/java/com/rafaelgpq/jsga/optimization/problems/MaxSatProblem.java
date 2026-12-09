package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * Maximum satisfiability benchmark with one Boolean per variable and unweighted disjunctive clauses. Positive literal k denotes variable k minus one; negative literal -k denotes its negation. The objective is minus the number of satisfied clauses; full satisfaction may be impossible.
 */
public final class MaxSatProblem implements OptimizationProblem<List<Boolean>> {

    /**
     * Positive variable count.
     */
    private final int variables;
    /**
     * Unmodifiable copy of the clause list; each occurrence contributes independently.
     */
    private final List<Clause> clauses;

    /**
     * Validates nonempty clauses and signed nonzero literal indices whose magnitudes are at most the variable count. Copies the outer list.
     * @param variables number of Boolean variables
     * @param clauses nonempty list of nonempty clauses
     * @throws IllegalArgumentException for invalid counts, clauses or literals
     */
    public MaxSatProblem(int variables, List<Clause> clauses) {
        if (variables <= 0 || clauses == null || clauses.isEmpty()) {
            throw new IllegalArgumentException("MAX-SAT requires variables and at least one clause.");
        }
        for (Clause clause : clauses) {
            if (clause == null || clause.literals.length == 0) {
                throw new IllegalArgumentException("MAX-SAT clauses must not be empty.");
            }
            for (int literal : clause.literals) {
                if (literal == 0 || Math.abs((long) literal) > variables) {
                    throw new IllegalArgumentException("MAX-SAT literal references an invalid variable.");
                }
            }
        }
        this.variables = variables;
        this.clauses = List.copyOf(clauses);
    }

    /**
     * Returns the catalog display name, MAX-SAT.
     * @return stable display label
     */
    @Override public String name() { return "MAX-SAT"; }
    /**
     * Initializes one truth value per variable independently with one Boolean draw per locus.
     * @param random caller-owned random source
     * @return unmodifiable bit vector; feasibility is not enforced by initialization
     */
    @Override public List<Boolean> randomSolution(Random random) {
        return OptimizationUtils.randomBits(variables, random);
    }

    /**
     * For each clause, inspects literals until a true one is found; increments the satisfied count at most once for that clause. Negates the count for minimization.
     * @param assignment Boolean variable values
     * @return negative number of satisfied clauses
     * @throws IllegalArgumentException for invalid assignment length or null entries
     */
    @Override
    public double evaluate(List<Boolean> assignment) {
        OneMaxProblem.requireLength(assignment, variables);
        int satisfied = 0;
        for (Clause clause : clauses) {
            for (int literal : clause.literals) {
                boolean value = assignment.get(Math.abs(literal) - 1);
                if (literal < 0) value = !value;
                if (value) {
                    satisfied++;
                    break;
                }
            }
        }
        return -satisfied;
    }

    /**
     * Validates both truth assignments and selects each child bit independently from one of the parents using a Boolean draw.
     * @param first first valid parent
     * @param second second valid parent
     * @param random caller-owned random source
     * @return unmodifiable child; neither parent is modified
     */
    @Override public List<Boolean> crossover(List<Boolean> first, List<Boolean> second, Random random) {
        OneMaxProblem.requireLength(first, variables);
        OneMaxProblem.requireLength(second, variables);
        return OptimizationUtils.uniformBits(first, second, random);
    }

    /**
     * Validates the truth assignment and flips each bit when a uniform draw is strictly below the rate; draws occur even at rate zero or one. No constraint repair is performed.
     * @param solution valid candidate
     * @param rate per-locus probability, expected in [0, 1] (not checked here)
     * @param random caller-owned random source
     * @return unmodifiable mutated vector
     */
    @Override public List<Boolean> mutate(List<Boolean> solution, double rate, Random random) {
        OneMaxProblem.requireLength(solution, variables);
        return OptimizationUtils.mutateBits(solution, rate, random);
    }

    /**
     * Recognizes full clause satisfaction by exact equality to minus the clause count; may never become true for an unsatisfiable instance.
     * @param fitness raw objective score
     * @return whether the full-satisfaction score was reached
     */
    @Override public boolean isSolved(double fitness) { return fitness == -clauses.size(); }

    /**
     * Immutable disjunction represented by a private copy of signed literal indices; clause nonemptiness and index bounds are validated by MaxSatProblem.
     */
    public static final class Clause {
        /**
         * Private copied literal array.
         */
        private final int[] literals;

        /**
         * Copies the literal array without checking nonemptiness or variable bounds.
         * @param literals signed one-based literal indices
         * @throws IllegalArgumentException if the array is null
         */
        public Clause(int... literals) {
            if (literals == null) throw new IllegalArgumentException("Clause literals must not be null.");
            this.literals = literals.clone();
        }
    }
}
