package com.rafaelgpq.jsga.checkpoint;

import com.rafaelgpq.jsga.model.Population;

/**
 * Single-population restart state containing a completed generation, mutable population, optional evaluation count and optional RNG state. The population reference is not copied; RNG arrays are copied at both boundaries.
 */
public final class CheckpointState {

    /**
     * Nonnegative completed generation index.
     */
    private final int generation;
    /**
     * Live population reference; no defensive snapshot is made.
     */
    private final Population population;
    /**
     * Nonnegative recorded evaluation count, or -1 when unavailable.
     */
    private final long evaluationCount;
    /**
     * Private copy of the optional random-generator state.
     */
    private final long[] randomState;

    /**
     * Creates a state without evaluation or random metadata.
     * @param generation nonnegative generation
     * @param population nonempty population
     */
    public CheckpointState(int generation, Population population) {
        this(generation, population, -1L, null);
    }

    /**
     * Validates generation, population and evaluation sentinel; retains the population reference and clones the random-state array. Does not validate RNG layout here.
     * @param generation nonnegative generation
     * @param population nonempty population
     * @param evaluationCount nonnegative count or -1
     * @param randomState optional state array
     * @throws IllegalArgumentException for invalid generation, population or count
     */
    public CheckpointState(int generation, Population population, long evaluationCount, long[] randomState) {
        if (generation < 0 || population == null || population.size() == 0) {
            throw new IllegalArgumentException("Checkpoint state requires a non-negative generation and population.");
        }
        if (evaluationCount < -1L) {
            throw new IllegalArgumentException("Checkpoint evaluation count must be non-negative or unavailable.");
        }
        this.generation = generation;
        this.population = population;
        this.evaluationCount = evaluationCount;
        this.randomState = randomState == null ? null : randomState.clone();
    }

    /**
     * Returns the saved generation index.
     * @return completed generation
     */
    public int getGeneration() {
        return generation;
    }

    /**
     * Returns the original mutable population reference; callers can change the saved state through it.
     * @return live population
     */
    public Population getPopulation() {
        return population;
    }

    /**
     * Returns the recorded evaluation count or the unavailable sentinel.
     * @return count or -1
     */
    public long getEvaluationCount() {
        return evaluationCount;
    }

    /**
     * Returns a defensive clone of the optional state.
     * @return independent array or null
     */
    public long[] getRandomState() {
        return randomState == null ? null : randomState.clone();
    }
}
