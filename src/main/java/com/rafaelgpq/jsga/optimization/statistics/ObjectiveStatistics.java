package com.rafaelgpq.jsga.optimization.statistics;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Immutable numerical snapshot of one population's finite cached raw objectives. Reports directional extrema, arithmetic mean and sample standard deviation, not best-ever history or genetic diversity. Counts are supplied by the caller, and the input score array is not retained. No objective calls or random draws occur.
 */
public final class ObjectiveStatistics {
    /**
     * Number of completed reproduction cycles at the observed boundary; zero denotes initialization.
     */
    private final int completedGenerations;
    /**
     * Explicit direct-evaluation ledger at the boundary, not an inferred count.
     */
    private final long evaluations;
    /**
     * Number of score entries summarized, including repeated slots.
     */
    private final int populationSize;
    /**
     * Direction defining which raw extremum is best and which is worst.
     */
    private final ObjectiveDirection objectiveDirection;
    /**
     * Best current population score; first tied score is retained.
     */
    private final double bestFitness;
    /**
     * Worst current population score; first tied score is retained.
     */
    private final double worstFitness;
    /**
     * Arithmetic mean of current population scores in raw units.
     */
    private final double meanFitness;
    /**
     * Sample standard deviation using n-1, with zero for a singleton.
     */
    private final double sampleStandardDeviation;

    /**
     * Stores a completed validated statistical snapshot. The factory establishes nonnegative counters, nonempty population and finite statistics.
     * @param completedGenerations completed cycles
     * @param evaluations supplied objective ledger
     * @param populationSize number of scores
     * @param objectiveDirection comparison direction
     * @param bestFitness directional best
     * @param worstFitness directional worst
     * @param meanFitness arithmetic mean
     * @param sampleStandardDeviation sample deviation in objective units
     */
    private ObjectiveStatistics(int completedGenerations, long evaluations, int populationSize,
            ObjectiveDirection objectiveDirection, double bestFitness, double worstFitness,
            double meanFitness, double sampleStandardDeviation) {
        this.completedGenerations = completedGenerations;
        this.evaluations = evaluations;
        this.populationSize = populationSize;
        this.objectiveDirection = objectiveDirection;
        this.bestFitness = bestFitness;
        this.worstFitness = worstFitness;
        this.meanFitness = meanFitness;
        this.sampleStandardDeviation = sampleStandardDeviation;
    }

    /**
     * Summarizes a nonempty finite score array, copying it first. Directional extrema retain the first tie, including signed zero. Uses a power-of-two scale and compensated summation to reduce overflow and cancellation; a wide-exponent mean falls back to exact BigDecimal accumulation and DECIMAL128 division. Deviation uses corrected squared residuals divided by n-1, or zero for one score; negative rounding residue is clamped to zero. Nonfinite final summaries are rejected, and aggregate zero is canonical positive zero. Tiny results may round to zero; this is not arbitrary-precision variance.
     * @param completedGenerations nonnegative completed-cycle count
     * @param evaluations nonnegative explicit evaluation count
     * @param direction nonnull objective direction
     * @param scores nonempty array of finite raw scores
     * @return detached immutable snapshot
     * @throws NullPointerException if direction or scores is null
     * @throws IllegalArgumentException for negative counts, empty/nonfinite scores or nonfinite summaries
     */
    public static ObjectiveStatistics fromObjectiveScores(int completedGenerations, long evaluations,
            ObjectiveDirection direction, double[] scores) {
        Objects.requireNonNull(direction, "Objective direction must not be null.");
        Objects.requireNonNull(scores, "Objective scores must not be null.");
        if (completedGenerations < 0 || evaluations < 0) {
            throw new IllegalArgumentException("Generation and evaluation counts must not be negative.");
        }
        if (scores.length == 0) {
            throw new IllegalArgumentException("Objective scores must not be empty.");
        }
        double[] values = scores.clone();
        double best = values[0];
        double worst = values[0];
        double scale = 0.0;
        for (double value : values) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Objective scores must be finite.");
            }
            if (direction.isBetter(value, best)) best = value;
            if (direction.isBetter(worst, value)) worst = value;
            scale = Math.max(scale, Math.abs(value));
        }
        double mean = 0.0;
        double deviation = 0.0;
        if (scale > 0.0) {
            scale = Math.scalb(1.0, Math.getExponent(scale));
            // A power-of-two scale avoids introducing division error into normal ratios.
            CompensatedSum sum = new CompensatedSum();
            boolean wideMean = false;
            for (double value : values) {
                double normalized = value / scale;
                wideMean |= value != 0.0 && Math.abs(normalized) < Double.MIN_NORMAL;
                sum.add(normalized);
            }
            double restoredSum = sum.value() * scale;
            mean = wideMean ? wideRangeMean(values) : Double.isFinite(restoredSum)
                    ? restoredSum / values.length : (sum.value() / values.length) * scale;
            if (values.length > 1) {
                CompensatedSum residuals = new CompensatedSum();
                CompensatedSum squares = new CompensatedSum();
                for (double value : values) {
                    double difference = value - mean;
                    double residual = Double.isFinite(difference)
                            ? difference / scale : value / scale - mean / scale;
                    residuals.add(residual);
                    squares.add(residual * residual);
                }
                double correction = residuals.value();
                double variance = Math.max(0.0,
                        (squares.value() - correction * correction / values.length) / (values.length - 1));
                deviation = Math.sqrt(variance) * scale;
            }
        }
        if (!Double.isFinite(mean) || !Double.isFinite(deviation)) {
            throw new IllegalArgumentException("Objective statistics exceed the finite numeric range.");
        }
        return new ObjectiveStatistics(completedGenerations, evaluations, values.length, direction,
                best, worst, mean == 0.0 ? 0.0 : mean, deviation == 0.0 ? 0.0 : deviation);
    }

    /**
     * Reports the generation boundary described by this snapshot.
     * @return nonnegative completed-cycle count
     */
    public int getCompletedGenerations() { return completedGenerations; }
    /**
     * Reports the explicit direct objective ledger supplied at the boundary.
     * @return nonnegative evaluation count
     */
    public long getEvaluations() { return evaluations; }
    /**
     * Reports the number of summarized slots, not distinct solutions.
     * @return positive population size
     */
    public int getPopulationSize() { return populationSize; }
    /**
     * Returns the comparison direction used for extrema.
     * @return minimization or maximization
     */
    public ObjectiveDirection getObjectiveDirection() { return objectiveDirection; }
    /**
     * Returns the best raw score in the observed population, not the run's best-ever candidate.
     * @return directional extremum, first on ties
     */
    public double getBestFitness() { return bestFitness; }
    /**
     * Returns the worst raw score in the observed population.
     * @return opposite directional extremum, first on ties
     */
    public double getWorstFitness() { return worstFitness; }
    /**
     * Returns the arithmetic mean, with zero canonicalized to positive zero.
     * @return finite mean in raw objective units
     */
    public double getMeanFitness() { return meanFitness; }
    /**
     * Returns sample deviation with Bessel correction; a singleton has zero deviation.
     * @return finite nonnegative standard deviation
     */
    public double getSampleStandardDeviation() { return sampleStandardDeviation; }

    // Rare exponent-spread fallback: scaled small terms must survive later cancellation.
    /**
     * Accumulates exact decimal representations of finite double inputs so tiny terms are not lost before cancellation of very large terms. Divides with DECIMAL128 and converts to double.
     * @param values nonempty finite score array
     * @return mean rounded to double
     */
    private static double wideRangeMean(double[] values) {
        BigDecimal sum = BigDecimal.ZERO;
        for (double value : values) sum = sum.add(new BigDecimal(value));
        return sum.divide(BigDecimal.valueOf(values.length), MathContext.DECIMAL128).doubleValue();
    }

    /**
     * Neumaier-style compensated accumulator used for scaled sums and residual statistics. Keeps the rounded sum separate from the accumulated correction.
     */
    private static final class CompensatedSum {
        /**
         * Running floating-point sum before compensation.
         */
        private double sum;
        /**
         * Accumulated low-order rounding corrections.
         */
        private double correction;

        /**
         * Adds a value and accumulates the roundoff correction using the larger-magnitude operand in the error-recovery expression.
         * @param value next normalized term
         */
        void add(double value) {
            double next = sum + value;
            correction += Math.abs(sum) >= Math.abs(value)
                    ? (sum - next) + value : (value - next) + sum;
            sum = next;
        }

        /**
         * Combines the rounded sum and correction.
         * @return compensated floating-point total
         */
        double value() { return sum + correction; }
    }
}
