package com.rafaelgpq.jsga.optimization;

/**
 * Immutable configuration of a generic optimization run. Population size and tournament size count slots, which may represent repeated solutions. A finite evaluation cap applies to direct runner calls only and may leave an unusable remainder because replacement cycles are admitted atomically. The seed initializes a fresh run-owned random generator.
 */
public final class OptimizationConfig {

    /**
     * Number of evaluated population slots, at least two.
     */
    private final int populationSize;
    /**
     * Maximum number of completed replacement cycles, excluding initialization.
     */
    private final int maxGenerations;
    /**
     * Default tournament draw count; custom selection policies need not use it.
     */
    private final int tournamentSize;
    /**
     * Probability gate for crossover of two selected parents.
     */
    private final double crossoverRate;
    /**
     * Rate passed to the mutation callback; the callback defines its meaning.
     */
    private final double mutationRate;
    /**
     * Seed used to create a fresh java.util.Random for each run.
     */
    private final long seed;
    /**
     * Hard direct-evaluation limit; zero disables the limit.
     */
    private final long maxEvaluations;

    /**
     * Creates configuration with an unlimited direct-evaluation budget. All other validation is delegated to the full constructor.
     * @param populationSize population slots, at least two
     * @param maxGenerations nonnegative maximum reproduction cycles
     * @param tournamentSize draws in [1, populationSize]
     * @param crossoverRate finite probability in [0, 1]
     * @param mutationRate finite rate in [0, 1]
     * @param seed initial run seed
     * @throws IllegalArgumentException if any size, count or rate is outside its range
     */
    public OptimizationConfig(int populationSize, int maxGenerations, int tournamentSize,
                              double crossoverRate, double mutationRate, long seed) {
        this(populationSize, maxGenerations, tournamentSize, crossoverRate, mutationRate, seed, 0L);
    }

    /**
     * Validates sizes, generation count, tournament size, finite rates and budget in that order. A positive cap must permit initialization of every slot; a later generation is admitted only if its complete planned child count fits.
     * @param populationSize population slots, at least two
     * @param maxGenerations nonnegative maximum reproduction cycles
     * @param tournamentSize draws in [1, populationSize]
     * @param crossoverRate finite probability in [0, 1]
     * @param mutationRate finite rate in [0, 1]
     * @param seed initial run seed
     * @param maxEvaluations zero or at least populationSize
     * @throws IllegalArgumentException if a documented range is violated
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

    /**
     * Returns the fixed number of evaluated slots maintained through replacement.
     * @return population size
     */
    public int getPopulationSize() { return populationSize; }
    /**
     * Returns the reproduction-cycle limit; zero allows only initialization.
     * @return maximum completed cycles
     */
    public int getMaxGenerations() { return maxGenerations; }
    /**
     * Returns the default tournament draw count; it is not a unique-parent requirement.
     * @return configured tournament size
     */
    public int getTournamentSize() { return tournamentSize; }
    /**
     * Returns the crossover probability, applied per child after parent selection.
     * @return configured crossover rate
     */
    public double getCrossoverRate() { return crossoverRate; }
    /**
     * Returns the rate passed to each mutation invocation, even when zero.
     * @return configured mutation rate
     */
    public double getMutationRate() { return mutationRate; }
    /**
     * Returns the initial seed; this is not a snapshot of RNG state.
     * @return run seed
     */
    public long getSeed() { return seed; }
    /**
     * Returns the maximum direct runner evaluations, including initialization.
     * @return positive cap or zero for unlimited
     */
    public long getMaxEvaluations() { return maxEvaluations; }
}
