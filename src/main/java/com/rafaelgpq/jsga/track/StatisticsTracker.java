package com.rafaelgpq.jsga.track;

import com.rafaelgpq.jsga.model.Individual;

/**
 * Optional observation hooks for the packed genetic algorithm. Trial counting, best tracking, accumulated online and offline statistics, archival hooks and output hooks are separate operations. Implementations may disable any hooks; this is not the persistent-island checkpoint contract.
 */
public interface StatisticsTracker {
    /**
     * Records one trial in implementations that maintain a trial counter; does not itself evaluate an objective.
     */
    void incrementTrials();
    /**
     * Offers a fitness value to the best-value tracker.
     * @param fitness observed fitness, interpreted by the implementation
     */
    void updateBest(double fitness);
    /**
     * Retrieves the tracked best value or the implementation's disabled-state sentinel.
     * @return tracked best value
     */
    double getBest();
    /**
     * Offers one online-performance contribution; normalization is not specified by the interface.
     * @param fitness contribution to the online sum
     */
    void accumulateOnSum(double fitness);
    /**
     * Offers one offline-performance contribution, normally a best-so-far value.
     * @param best contribution to the offline sum
     */
    void accumulateOffSum(double best);

    /**
     * Reports whether the implementation requests the candidate-saving hook.
     * @return true if saving is enabled or requested
     */
    boolean shouldSaveBest();
    /**
     * Offers a candidate to the optional best-solution archival hook.
     * @param individual candidate to save, subject to implementation policy
     */
    void saveBest(Individual individual);

    /**
     * Reports whether the implementation requests its output hook.
     * @return true when a dump is requested
     */
    boolean shouldDump();
    /**
     * Invokes the optional statistics-output hook; it need not save sufficient state to restart evolution.
     */
    void dumpCheckpoint();
}