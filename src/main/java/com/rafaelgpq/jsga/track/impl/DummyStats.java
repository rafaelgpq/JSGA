package com.rafaelgpq.jsga.track.impl;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.track.StatisticsTracker;

/**
 * Disabled implementation of the optional statistics hooks. It retains no counters or candidates, writes no files and returns fixed sentinel values; use it when observation is intentionally disabled.
 */
public class DummyStats implements StatisticsTracker {

    /**
     * Ignores the trial notification.
     */
    @Override
    public void incrementTrials() {}

    /**
     * Ignores the offered fitness.
     * @param f unused fitness
     */
    @Override
    public void updateBest(double f) {}

    /**
     * Returns a fixed sentinel, not a measured objective.
     * @return zero
     */
    @Override
    public double getBest() { return 0; }

    /**
     * Ignores the online contribution.
     * @param f unused contribution
     */
    @Override
    public void accumulateOnSum(double f) {}

    /**
     * Ignores the offline contribution.
     * @param b unused contribution
     */
    @Override
    public void accumulateOffSum(double b) {}

    /**
     * Never requests candidate saving.
     * @return false
     */
    @Override
    public boolean shouldSaveBest() { return false; }

    /**
     * Ignores the candidate, including null.
     * @param i unused candidate reference
     */
    @Override
    public void saveBest(Individual i) {}

    /**
     * Never requests output.
     * @return false
     */
    @Override
    public boolean shouldDump() { return false; }

    /**
     * Performs no output or checkpoint creation.
     */
    @Override
    public void dumpCheckpoint() {}
}

