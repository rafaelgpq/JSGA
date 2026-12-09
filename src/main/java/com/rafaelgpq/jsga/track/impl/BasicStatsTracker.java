package com.rafaelgpq.jsga.track.impl;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.track.StatisticsTracker;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Accumulates caller-supplied packed-GA statistics and optionally writes CSV snapshots. Best fitness is minimized; online and offline values are cumulative sums, not averages. No objective is evaluated here. Despite the dumpCheckpoint name, its CSV is not a restartable genetic checkpoint. Mutable state is intended for a single run/thread.
 */
public class BasicStatsTracker implements StatisticsTracker {

    /**
     * Number of explicit trial increments, initially zero; independent of fitness updates.
     */
    private int trialCount = 0;
    /**
     * Smallest offered fitness so far; positive infinity until a strictly smaller value is supplied.
     */
    private double bestFitness = Double.POSITIVE_INFINITY;
    /**
     * Running sum of online fitness contributions, initially zero.
     */
    private double onSum = 0.0;
    /**
     * Running sum of offline contributions, initially zero.
     */
    private double offSum = 0.0;
    /**
     * Whether CSV initialization and append operations are enabled.
     */
    private final boolean logToFile;
    /**
     * Destination path used by the file-writing hooks when enabled.
     */
    private final String outputFile;

    /**
     * Initializes counters and optionally creates or truncates the output file and writes its header. IOExceptions are reported on standard error instead of propagated; the logging flag remains unchanged.
     * @param logToFile true to enable CSV output
     * @param outputFile destination filename when logging is enabled
     */
    public BasicStatsTracker(boolean logToFile, String outputFile) {
        this.logToFile = logToFile;
        this.outputFile = outputFile;
        if (logToFile) {
            try (PrintWriter writer = new PrintWriter(new FileWriter(outputFile))) {
                writer.println("Trial,BestFitness,OnlineSum,OfflineSum");
            } catch (IOException e) {
                System.err.println("[BasicStatsTracker] Failed to initialize output file: " + e.getMessage());
            }
        }
    }

    /**
     * Increments the trial counter by one without changing the best fitness or sums.
     */
    @Override
    public void incrementTrials() {
        trialCount++;
    }

    /**
     * Replaces the stored best only when the offered fitness is strictly smaller; equality and NaN do not improve it.
     * @param fitness offered fitness value
     */
    @Override
    public void updateBest(double fitness) {
        if (fitness < bestFitness) {
            bestFitness = fitness;
        }
    }

    /**
     * Returns the smallest fitness recorded by the tracker, initially positive infinity.
     * @return current best-so-far scalar
     */
    @Override
    public double getBest() {
        return bestFitness;
    }

    /**
     * Adds the contribution to the online sum using ordinary double addition, without division by trial count.
     * @param fitness online contribution
     */
    @Override
    public void accumulateOnSum(double fitness) {
        onSum += fitness;
    }

    /**
     * Adds the contribution to the offline sum using ordinary double addition, without division by trial count.
     * @param fitness offline contribution
     */
    @Override
    public void accumulateOffSum(double fitness) {
        offSum += fitness;
    }

    /**
     * Reports that the basic tracker does not request a separate candidate archive.
     * @return false
     */
    @Override
    public boolean shouldSaveBest() {
        return false; // Hook for BestSetManager if needed
    }

    /**
     * Does nothing; this tracker stores scalar fitness rather than candidate genomes.
     * @param i ignored candidate reference
     */
    @Override
    public void saveBest(Individual i) {
        // Not used in basic stats
    }

    /**
     * Reports whether file logging was enabled at construction, not whether earlier writes succeeded.
     * @return configured file-logging flag
     */
    @Override
    public boolean shouldDump() {
        return logToFile;
    }

    /**
     * Appends trial count, best fitness and both sums to the configured CSV using five decimal places and the default formatting locale. Disabled logging performs no IO. IOExceptions are reported on standard error; this operation neither clears the sums nor saves restart state.
     */
    @Override
    public void dumpCheckpoint() {
        if (!logToFile) return;
        try (PrintWriter writer = new PrintWriter(new FileWriter(outputFile, true))) {
            writer.printf("%d,%.5f,%.5f,%.5f\n", trialCount, bestFitness, onSum, offSum);
        } catch (IOException e) {
            System.err.println("[BasicStatsTracker] Failed to write checkpoint: " + e.getMessage());
        }
    }
}
