package com.rafaelgpq.jsga.track.impl;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression fixture for the disabled statistics implementation, verifying that observation calls do not activate saving or dumping and that its best-value sentinel remains zero.
 */
class DummyStatsTest {

    /**
     * Exercises every hook, including saving a null individual. Requires zero best value and false for both save and dump flags after all calls.
     */
    @Test
    void isAQuietNoOpStatisticsTracker() {
        DummyStats stats = new DummyStats();

        stats.incrementTrials();
        stats.updateBest(-12.0);
        stats.accumulateOnSum(3.0);
        stats.accumulateOffSum(4.0);
        stats.saveBest(null);
        stats.dumpCheckpoint();

        assertThat(stats.getBest()).isZero();
        assertThat(stats.shouldSaveBest()).isFalse();
        assertThat(stats.shouldDump()).isFalse();
    }
}
