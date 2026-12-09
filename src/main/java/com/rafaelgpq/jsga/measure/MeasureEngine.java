package com.rafaelgpq.jsga.measure;

import com.rafaelgpq.jsga.model.Population;

import java.util.Arrays;

/**
 * Accumulates packed-population measurements under minimization. Online performance averages observed generation means; offline performance averages observed generation minima, not best-ever values. Worst reference depends on the configured window policy.
 */
public class MeasureEngine {

    /**
     * Multiplier of sample standard deviation in negative-window mode.
     */
    private final double sigFactor;
    /**
     * Worst-reference policy: -1 for mean plus sigma factor, zero for historical maximum, positive for rolling maximum.
     */
    private final int windowSize;
    /**
     * Enables console diagnostics after accepted observations.
     */
    private final boolean trace;
    /**
     * Controls printing of online performance, not its calculation.
     */
    private final boolean trackOnline;
    /**
     * Controls printing of offline performance, not its calculation.
     */
    private final boolean trackOffline;
    /**
     * Ring buffer of generation maxima for positive-window mode.
     */
    private final double[] window;

    /**
     * Count of successfully recorded observations.
     */
    private int generation = 0;
    /**
     * Number of populated entries in the rolling window.
     */
    private int windowCount = 0;
    /**
     * Cumulative objective evaluation count supplied or inferred by the caller.
     */
    private long trials = 0;

    /**
     * Worst reference for the configured policy; initially negative infinity.
     */
    private double worst = Double.NEGATIVE_INFINITY;
    /**
     * Running arithmetic mean of generation means.
     */
    private double online = 0;
    /**
     * Running arithmetic mean of generation minima.
     */
    private double offline = 0;
    /**
     * Mean of the most recently accepted population.
     */
    private double average = 0;

    /**
     * Configures measurement policies and allocates the worst-reference buffer.
     * @param sigFactor finite multiplier for sigma mode
     * @param windowSize -1, zero or positive window length
     * @param trace enable console reporting
     * @param trackOnline print online statistic when tracing
     * @param trackOffline print offline statistic when tracing
     * @throws IllegalArgumentException for nonfinite multiplier or invalid window
     */
    public MeasureEngine(double sigFactor, int windowSize, boolean trace, boolean trackOnline, boolean trackOffline) {
        if (!Double.isFinite(sigFactor)) {
            throw new IllegalArgumentException("Sigma factor must be finite.");
        }
        if (windowSize < -1) {
            throw new IllegalArgumentException("Window size must be -1, zero, or a positive value.");
        }
        this.sigFactor = sigFactor;
        this.windowSize = windowSize;
        this.trace = trace;
        this.trackOnline = trackOnline;
        this.trackOffline = trackOffline;
        this.window = new double[Math.max(windowSize, 1)];
    }

    /**
     * Records an observation assuming one additional evaluation per population member. Use the explicit-count overload for selective evaluation.
     * @param population nonempty population with finite stored fitness
     * @throws IllegalArgumentException for invalid population or resulting count
     */
    public void update(Population population) {
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        update(population, trials + population.size());
    }

    /**
     * Records a population observation with a caller-supplied cumulative trial count. Scales fitness by maximum magnitude for mean and sample variance calculations, computes the configured worst reference and validates finite aggregate results before committing state. Does not evaluate individuals.
     * @param population nonempty population with finite stored fitness
     * @param totalTrials cumulative count not less than previous count
     * @throws IllegalArgumentException for invalid inputs or nonfinite statistics
     * @throws IllegalStateException on observation-counter overflow
     */
    public void update(Population population, long totalTrials) {
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        int popSize = population.size();
        if (popSize == 0) {
            throw new IllegalArgumentException("Cannot measure an empty population.");
        }
        if (totalTrials < trials) {
            throw new IllegalArgumentException("Total trials must not decrease.");
        }
        double scale = 0.0;
        double worstCurrent = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < popSize; i++) {
            if (population.get(i) == null) {
                throw new IllegalArgumentException("Population individuals must not be null.");
            }
            double perf = population.get(i).getFitness();
            if (!Double.isFinite(perf)) {
                throw new IllegalArgumentException("Population fitness values must be finite.");
            }
            scale = Math.max(scale, Math.abs(perf));
            if (perf > worstCurrent) {
                worstCurrent = perf;
            }
        }

        double normalizedSum = 0.0;
        double normalizedSumSquares = 0.0;
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < popSize; i++) {
            double fitness = population.get(i).getFitness();
            double normalized = scale == 0.0 ? 0.0 : fitness / scale;
            normalizedSum += normalized;
            normalizedSumSquares += normalized * normalized;
            best = Math.min(best, fitness);
        }
        double normalizedAverage = normalizedSum / popSize;
        double avg = scale == 0.0 ? 0.0 : normalizedAverage * scale;
        double variance = popSize == 1 ? 0.0
                : Math.max(0.0, (normalizedSumSquares - popSize * normalizedAverage * normalizedAverage)
                / (popSize - 1));
        double sigma = scale == 0.0 ? 0.0 : Math.sqrt(variance) * scale;

        double nextWorst = worst;
        int nextWindowCount = windowCount;
        double[] nextWindow = window.clone();
        if (windowSize < 0) {
            nextWorst = avg + sigFactor * sigma;
        } else if (windowSize > 0) {
            nextWindow[generation % windowSize] = worstCurrent;
            nextWindowCount = Math.min(windowSize, windowCount + 1);
            nextWorst = Arrays.stream(nextWindow, 0, nextWindowCount).max().orElse(worstCurrent);
        } else {
            nextWorst = Math.max(worst, worstCurrent);
        }
        if (!Double.isFinite(avg) || !Double.isFinite(sigma) || !Double.isFinite(nextWorst)) {
            throw new IllegalArgumentException("Population statistics exceed the finite numeric range.");
        }
        if (generation == Integer.MAX_VALUE) {
            throw new IllegalStateException("Generation counter overflow.");
        }

        double nextGeneration = generation + 1.0;
        double nextOnline = generation == 0
                ? avg : online * (generation / nextGeneration) + avg / nextGeneration;
        double nextOffline = generation == 0
                ? best : offline * (generation / nextGeneration) + best / nextGeneration;
        if (!Double.isFinite(nextOnline) || !Double.isFinite(nextOffline)) {
            throw new IllegalArgumentException("Aggregate statistics exceed the finite numeric range.");
        }

        System.arraycopy(nextWindow, 0, window, 0, window.length);
        windowCount = nextWindowCount;
        worst = nextWorst;
        trials = totalTrials;
        generation++;
        online = nextOnline;
        offline = nextOffline;
        average = avg;

        if (trace) {
            System.out.printf("Gen %d, Evaluations %d\n", generation - 1, trials);
            if (trackOnline) System.out.printf("  Online:  %e\n", online);
            if (trackOffline) System.out.printf("  Offline: %e\n", offline);
        }

    }

    /**
     * Returns the configured worst-reference statistic, not necessarily the current maximum.
     * @return reference or negative infinity before the first observation
     */
    public double getWorst() {
        return worst;
    }

    /**
     * Returns the running mean of generation-average stored fitness values.
     * @return online performance, initially zero
     */
    public double getOnline() {
        return online;
    }

    /**
     * Returns the running mean of generation-minimum stored fitness values.
     * @return offline performance, initially zero
     */
    public double getOffline() {
        return offline;
    }

    /**
     * Returns the arithmetic mean of stored fitness in the most recently measured population.
     * @return current mean, initially zero
     */
    public double getAverage() {
        return average;
    }

    /**
     * Returns the last recorded cumulative evaluation count.
     * @return trial count
     */
    public long getTrials() {
        return trials;
    }

    /**
     * Returns the number of accepted population observations; the printed generation index is one less.
     * @return observation count
     */
    public int getGeneration() {
        return generation;
    }
}
