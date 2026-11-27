package com.rafaelgpq.jsga.optimization.statistics;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Immutable statistics for one population's cached, raw objective scores.
 * This class does not evaluate solutions or retain the supplied score array.
 * It does not aggregate observation history or best-ever incumbents.
 */
public final class ObjectiveStatistics {
    private final int completedGenerations;
    private final long evaluations;
    private final int populationSize;
    private final ObjectiveDirection objectiveDirection;
    private final double bestFitness;
    private final double worstFitness;
    private final double meanFitness;
    private final double sampleStandardDeviation;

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
     * Summarizes a nonempty array of finite raw objective scores.
     * Generations count completed reproduction steps; evaluations are an explicit
     * nonnegative ledger, not an estimate derived from population size.
     * Sample deviation uses n-1, with zero for a singleton. Unrepresentable
     * nonfinite summaries are rejected. Computation uses double arithmetic;
     * tiny results may round to zero. Tied best/worst values retain the first
     * score, including the sign of zero. Aggregate zero values are canonical +0.
     *
     * @throws NullPointerException if direction or scores is null
     * @throws IllegalArgumentException for negative metadata, empty/nonfinite
     *         scores, or summaries outside the finite double range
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

    public int getCompletedGenerations() { return completedGenerations; }
    public long getEvaluations() { return evaluations; }
    public int getPopulationSize() { return populationSize; }
    public ObjectiveDirection getObjectiveDirection() { return objectiveDirection; }
    public double getBestFitness() { return bestFitness; }
    public double getWorstFitness() { return worstFitness; }
    public double getMeanFitness() { return meanFitness; }
    public double getSampleStandardDeviation() { return sampleStandardDeviation; }

    // Rare exponent-spread fallback: scaled small terms must survive later cancellation.
    private static double wideRangeMean(double[] values) {
        BigDecimal sum = BigDecimal.ZERO;
        for (double value : values) sum = sum.add(new BigDecimal(value));
        return sum.divide(BigDecimal.valueOf(values.length), MathContext.DECIMAL128).doubleValue();
    }

    private static final class CompensatedSum {
        private double sum;
        private double correction;

        void add(double value) {
            double next = sum + value;
            correction += Math.abs(sum) >= Math.abs(value)
                    ? (sum - next) + value : (value - next) + sum;
            sum = next;
        }

        double value() { return sum + correction; }
    }
}
