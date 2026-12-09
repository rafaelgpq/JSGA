package com.rafaelgpq.jsga.core;

/**
 * Tracks packed-engine termination from successive finite minimization best values, cumulative objective trials and an explicit stop flag. This is a boundary check, not a mechanism that prevents objective calls mid-generation. Once done, it remains done.
 */
public class DoneChecker {

    /**
     * Maximum consecutive non-improving updates; zero disables the plateau condition.
     */
    private final int plateauLimit;
    /**
     * Cumulative trial threshold; zero disables this condition.
     */
    private final long trialLimit;
    /**
     * Explicit stop flag checked on each update.
     */
    private final boolean lastFlag;

    /**
     * Consecutive updates without a strict improvement since the last recorded best.
     */
    private int plateauCounter = 0;
    /**
     * Lowest finite best value observed so far; initially the Java default zero before the first observation.
     */
    private double previousBest;
    /**
     * Whether the first best value has been observed.
     */
    private boolean hasPreviousBest;
    /**
     * Latched termination state.
     */
    private boolean done = false;

    /**
     * Configures the stopping conditions. Zero thresholds disable their respective conditions.
     * @param plateauLimit nonnegative non-improving update threshold
     * @param trialLimit nonnegative cumulative trial threshold
     * @param lastFlag stop on the first valid update when true
     * @throws IllegalArgumentException if either threshold is negative
     */
    public DoneChecker(int plateauLimit, long trialLimit, boolean lastFlag) {
        if (plateauLimit < 0) {
            throw new IllegalArgumentException("Plateau limit must not be negative.");
        }
        if (trialLimit < 0) {
            throw new IllegalArgumentException("Trial limit must not be negative.");
        }
        this.plateauLimit = plateauLimit;
        this.trialLimit = trialLimit;
        this.lastFlag = lastFlag;
    }

    /**
     * Records a generation-boundary observation. The first value or a strict decrease resets the plateau count; equal or worse values increment it. Any enabled threshold reached, or the stop flag, latches completion.
     * @param currentBest finite minimization best value
     * @param totalTrials nonnegative cumulative objective trials
     * @throws IllegalArgumentException if the best is nonfinite or trials are negative
     */
    public void update(double currentBest, long totalTrials) {
        if (!Double.isFinite(currentBest)) {
            throw new IllegalArgumentException("Best fitness must be finite.");
        }
        if (totalTrials < 0) {
            throw new IllegalArgumentException("Total trials must not be negative.");
        }
        if (!hasPreviousBest || currentBest < previousBest) {
            previousBest = currentBest;
            plateauCounter = 0;
            hasPreviousBest = true;
        } else {
            plateauCounter++;
        }

        if ((plateauLimit > 0 && plateauCounter >= plateauLimit) ||
                (trialLimit > 0 && totalTrials >= trialLimit) ||
                lastFlag) {
            done = true;
        }
    }

    /**
     * Reports whether a previous valid update has triggered a stopping condition.
     * @return latched completion flag
     */
    public boolean isDone() {
        return done;
    }

    /**
     * Returns consecutive non-improving updates since the first observation or latest improvement.
     * @return plateau count
     */
    public int getPlateauCounter() {
        return plateauCounter;
    }

    /**
     * Returns the lowest best value observed; zero before any observation.
     * @return tracked minimization best
     */
    public double getPreviousBest() {
        return previousBest;
    }
}
