package com.rafaelgpq.jsga.optimization;

/**
 * Immutable settings for the reusable, representation-independent GA runner.
 */
public final class OptimizationConfig {

    private final int populationSize;
    private final int maxGenerations;
    private final int tournamentSize;
    private final double crossoverRate;
    private final double mutationRate;
    private final long seed;
    private final long maxEvaluations;

    public OptimizationConfig(int populationSize, int maxGenerations, int tournamentSize,
                              double crossoverRate, double mutationRate, long seed) {
        this(populationSize, maxGenerations, tournamentSize, crossoverRate, mutationRate, seed, 0L);
    }

    /**
     * Creates settings with a hard cap on direct runner objective evaluations.
     * Zero disables the cap. A positive cap must fit the entire initial population.
     * Only complete offspring generations are admitted, so some budget may remain unused.
     * Arbitrary objective work inside user operators or observers is outside this counter.
     */
    public OptimizationConfig(int populationSize, int maxGenerations, int tournamentSize,
                              double crossoverRate, double mutationRate, long seed, long maxEvaluations) {
        if (populationSize < 2) {
            throw new IllegalArgumentException("Population size must be at least two.");
        }
        if (maxGenerations < 0) {
            throw new IllegalArgumentException("Maximum generations must not be negative.");
        }
        if (tournamentSize < 1 || tournamentSize > populationSize) {
            throw new IllegalArgumentException("Tournament size must be between one and population size.");
        }
        if (!Double.isFinite(crossoverRate) || crossoverRate < 0.0 || crossoverRate > 1.0) {
            throw new IllegalArgumentException("Crossover rate must be between zero and one.");
        }
        if (!Double.isFinite(mutationRate) || mutationRate < 0.0 || mutationRate > 1.0) {
            throw new IllegalArgumentException("Mutation rate must be between zero and one.");
        }
        if (maxEvaluations < 0 || (maxEvaluations > 0 && maxEvaluations < populationSize)) {
            throw new IllegalArgumentException("Maximum evaluations must be zero or at least the population size.");
        }
        this.populationSize = populationSize;
        this.maxGenerations = maxGenerations;
        this.tournamentSize = tournamentSize;
        this.crossoverRate = crossoverRate;
        this.mutationRate = mutationRate;
        this.seed = seed;
        this.maxEvaluations = maxEvaluations;
    }

    public int getPopulationSize() { return populationSize; }
    public int getMaxGenerations() { return maxGenerations; }
    public int getTournamentSize() { return tournamentSize; }
    public double getCrossoverRate() { return crossoverRate; }
    public double getMutationRate() { return mutationRate; }
    public long getSeed() { return seed; }
    /** Returns the direct-evaluation cap, or zero when disabled. */
    public long getMaxEvaluations() { return maxEvaluations; }
}
