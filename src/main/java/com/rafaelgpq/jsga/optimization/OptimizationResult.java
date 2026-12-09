package com.rafaelgpq.jsga.optimization;

import java.util.Objects;

/**
 * Immutable summary of a successfully completed generic run. Records the best directly evaluated candidate ever observed, not necessarily a final survivor, and the reason and counters at termination. Solutions are held by reference and must obey the problem's immutability contract.
 * @param <S> immutable solution representation
 */
public final class OptimizationResult<S> {

    /**
     * Best-ever directly evaluated solution reference; no defensive copy is made.
     */
    private final S bestSolution;
    /**
     * Finite raw objective associated with the recorded solution, without sign conversion or selection scaling.
     */
    private final double bestFitness;
    /**
     * Number of completed replacement cycles, excluding initialization.
     */
    private final int generations;
    /**
     * Number of direct runner objective calls, including all initial slots and all evaluated children.
     */
    private final long evaluations;
    /**
     * Non-null stopping rule selected by the runner.
     */
    private final TerminationReason terminationReason;

    /**
     * Packages runner-produced results without re-evaluating or copying the candidate. Only the termination reason is independently null-checked here; the runner establishes the other invariants.
     * @param bestSolution immutable best-ever candidate
     * @param bestFitness its finite raw score
     * @param generations completed reproduction cycles
     * @param evaluations direct objective-call count
     * @param terminationReason nonnull stopping rule
     * @throws NullPointerException if terminationReason is null
     */
    OptimizationResult(S bestSolution, double bestFitness, int generations, long evaluations,
                       TerminationReason terminationReason) {
        this.bestSolution = bestSolution;
        this.bestFitness = bestFitness;
        this.generations = generations;
        this.evaluations = evaluations;
        this.terminationReason = Objects.requireNonNull(terminationReason, "Termination reason must not be null.");
    }

    /**
     * Returns the best-ever candidate reference, even if a custom replacement policy discarded it.
     * @return immutable solution reference
     */
    public S getBestSolution() { return bestSolution; }
    /**
     * Returns the cached raw score of the recorded candidate. Its interpretation depends on the problem's objective direction.
     * @return finite objective score
     */
    public double getBestFitness() { return bestFitness; }
    /**
     * Reports completed cycles; an initially solved run has zero.
     * @return nonnegative generation count
     */
    public int getGenerations() { return generations; }
    /**
     * Reports direct runner evaluations, not unique genomes, elapsed time or hidden domain evaluations.
     * @return count including initialization and evaluated offspring
     */
    public long getEvaluations() { return evaluations; }
    /**
     * Identifies why a successful run stopped. A generation or evaluation limit does not imply optimality.
     * @return nonnull stopping reason
     */
    public TerminationReason getTerminationReason() { return terminationReason; }
}
