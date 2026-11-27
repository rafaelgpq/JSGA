package com.rafaelgpq.jsga.optimization;

import java.util.Objects;

/**
 * Immutable summary of one genetic algorithm run.
 */
public final class OptimizationResult<S> {

    private final S bestSolution;
    private final double bestFitness;
    private final int generations;
    private final long evaluations;
    private final TerminationReason terminationReason;

    OptimizationResult(S bestSolution, double bestFitness, int generations, long evaluations,
                       TerminationReason terminationReason) {
        this.bestSolution = bestSolution;
        this.bestFitness = bestFitness;
        this.generations = generations;
        this.evaluations = evaluations;
        this.terminationReason = Objects.requireNonNull(terminationReason, "Termination reason must not be null.");
    }

    public S getBestSolution() { return bestSolution; }
    public double getBestFitness() { return bestFitness; }
    public int getGenerations() { return generations; }
    public long getEvaluations() { return evaluations; }
    public TerminationReason getTerminationReason() { return terminationReason; }
}
