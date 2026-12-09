package com.rafaelgpq.jsga.analysis;

import com.rafaelgpq.jsga.config.Constants;
import com.rafaelgpq.jsga.model.Population;

import static com.rafaelgpq.jsga.util.MeasureUtils.calculateGeneticBias;
import static com.rafaelgpq.jsga.util.MeasureUtils.calculateSigma;

/**
 * Measures fixed and near-fixed binary loci and tracks best-fitness stagnation for the packed minimization path. Genotypic convergence statistics and the fitness-stagnation stopping condition are distinct; neither establishes discovery of a global optimum.
 */
public class ConvergenceChecker {

    /**
     * Configured logical bits per individual.
     */
    private final int geneLength;
    /**
     * Maximum count of the rarer allele for a locus to qualify as near-fixed.
     */
    private final int fewThreshold;
    /**
     * Enables population analysis and stagnation checking.
     */
    private final boolean enabled;
    /**
     * Earliest generation index eligible for stagnation checks.
     */
    private final int minGenerationsBeforeCheck;
    /**
     * Absolute fitness-difference tolerance for stagnation.
     */
    private final double convergenceThreshold;
    /**
     * Number of consecutive qualifying stagnant checks required to report convergence; zero disables this stop.
     */
    private final int maxConsecutiveStagnantGenerations;

    /**
     * Number of loci with only one observed allele in the last analysis.
     */
    private int lostBits;
    /**
     * Number of loci whose minor allele count is at most the configured threshold.
     */
    private int convergedBits;
    /**
     * Mean majority-allele frequency across logical loci; zero when analysis is disabled or empty.
     */
    private double bias;

    /**
     * Reference best value for the stagnation comparison, initialized to negative infinity so the first finite eligible check sets it.
     */
    private double lastBestFitness = Double.NEGATIVE_INFINITY;
    /**
     * Consecutive eligible checks within tolerance of the reference best fitness.
     */
    private int stagnantGenerations = 0;

    /**
     * Constructs a checker using the constants for default fitness tolerance and maximum stagnant checks.
     * @param geneLength positive logical genome length
     * @param fewThreshold nonnegative minor-allele count threshold
     * @param enabled whether to enable analysis and stopping
     * @param minGenerationsBeforeCheck nonnegative earliest eligible generation
     * @throws IllegalArgumentException if lengths or thresholds are invalid
     */
    public ConvergenceChecker(int geneLength, int fewThreshold, boolean enabled, int minGenerationsBeforeCheck) {
        this(geneLength, fewThreshold, enabled, minGenerationsBeforeCheck,
                Constants.DEFAULT_CONV_THRESHOLD, Constants.DEFAULT_MAXCONV);
    }

    /**
     * Constructs a checker with explicit genotype and fitness-stagnation settings.
     * @param geneLength positive logical genome length
     * @param fewThreshold nonnegative minor-allele count threshold
     * @param enabled whether to enable analysis and stopping
     * @param minGenerationsBeforeCheck nonnegative earliest eligible generation
     * @param convergenceThreshold finite nonnegative absolute fitness tolerance
     * @param maxConsecutiveStagnantGenerations nonnegative consecutive-check threshold (zero disables stop)
     * @throws IllegalArgumentException if any numeric argument is outside its allowed domain
     */
    public ConvergenceChecker(int geneLength, int fewThreshold, boolean enabled, int minGenerationsBeforeCheck,
                              double convergenceThreshold, int maxConsecutiveStagnantGenerations) {
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Gene length must be greater than zero.");
        }
        if (fewThreshold < 0) {
            throw new IllegalArgumentException("Few threshold must not be negative.");
        }
        if (minGenerationsBeforeCheck < 0) {
            throw new IllegalArgumentException("Minimum generations before checking must not be negative.");
        }
        if (!Double.isFinite(convergenceThreshold) || convergenceThreshold < 0.0) {
            throw new IllegalArgumentException("Convergence threshold must be finite and not negative.");
        }
        if (maxConsecutiveStagnantGenerations < 0) {
            throw new IllegalArgumentException("Maximum stagnant generations must not be negative.");
        }
        this.geneLength = geneLength;
        this.fewThreshold = fewThreshold;
        this.enabled = enabled;
        this.minGenerationsBeforeCheck = minGenerationsBeforeCheck;
        this.convergenceThreshold = convergenceThreshold;
        this.maxConsecutiveStagnantGenerations = maxConsecutiveStagnantGenerations;
    }

    /**
     * Resets and recomputes locus statistics from the current population without invoking the objective. Counts fixed loci, loci with minor-allele count at most fewThreshold, and mean majority-allele frequency. Disabled analysis and empty populations leave all three statistics zero.
     * @param population packed members with the configured logical length
     * @throws IllegalArgumentException if population is null or an analyzed member has invalid genome shape
     */
    public void analyze(Population population) {
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        lostBits = 0;
        convergedBits = 0;
        bias = 0.0;
        if (!enabled || population.size() == 0) return;

        int popSize = population.size();
        double totalBias = 0;

        for (int j = 0; j < geneLength; j++) {
            int byteIndex = j / 8;
            int bitIndex = j % 8;
            int ones = 0;
            for (int i = 0; i < popSize; i++) {
                if (population.get(i) == null || population.get(i).getGene() == null
                        || population.get(i).getGene().length != (geneLength + Byte.SIZE - 1) / Byte.SIZE
                        || population.get(i).getGeneLength() != geneLength) {
                    throw new IllegalArgumentException("Individual at index " + i
                            + " has an invalid genome shape for configured gene length " + geneLength + ".");
                }
                byte[] gene = population.get(i).getGene();
                if ((gene[byteIndex] & (1 << bitIndex)) != 0) ones++;
            }
            if (ones == 0 || ones == popSize) lostBits++;
            if (ones <= fewThreshold || ones >= popSize - fewThreshold) convergedBits++;
            totalBias += Math.max(ones, popSize - ones);
        }

        bias = totalBias / (popSize * geneLength);
    }

    /**
     * Checks fitness stagnation only when enabled, at or after the minimum generation, with a nonzero consecutive-check threshold and nonempty population. Recomputes locus statistics, validates finite cached selection fitness and compares minimum fitness to the stored reference. A difference within tolerance increments the counter without moving the reference; a larger difference resets the counter and reference. The return value depends on the counter, not on the locus counts.
     * @param population packed population at the observation boundary
     * @param generation nonnegative generation index
     * @return true when the stagnant-check threshold is reached
     * @throws IllegalArgumentException if generation is negative or an eligible population is null or invalid
     */
    public boolean hasConverged(Population population, int generation) {
        if (generation < 0) {
            throw new IllegalArgumentException("Generation must not be negative.");
        }
        if (!enabled || maxConsecutiveStagnantGenerations == 0
                || generation < minGenerationsBeforeCheck) return false;
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        if (population.size() == 0) {
            return false;
        }

        analyze(population);
        for (int i = 0; i < population.size(); i++) {
            if (population.get(i) == null || !Double.isFinite(population.get(i).getFitness())) {
                throw new IllegalArgumentException("Population fitness values must be finite.");
            }
        }
        double bestFitness = population.getBestIndividual().getFitness();
        if (!Double.isFinite(bestFitness)) {
            throw new IllegalArgumentException("Best fitness must be finite.");
        }

        if (Math.abs(bestFitness - lastBestFitness) <= convergenceThreshold) {
            stagnantGenerations++;
        } else {
            stagnantGenerations = 0;
            lastBestFitness = bestFitness;
        }

        return stagnantGenerations >= maxConsecutiveStagnantGenerations;
    }

    /**
     * Returns the last number of fully fixed loci.
     * @return count of lost loci
     */
    public int getLostBits() { return lostBits; }
    /**
     * Returns the last number of loci at or beyond the configured near-fixation threshold.
     * @return count of near-fixed loci
     */
    public int getConvergedBits() { return convergedBits; }
    /**
     * Returns the last mean majority-allele frequency; zero before active nonempty analysis.
     * @return mean locus bias
     */
    public double getBias() { return bias; }

    /**
     * Checks the separate global bias flag and threshold using MeasureUtils, not this object's stagnation configuration.
     * @param population population to measure if the global flag is enabled
     * @return true when the global check is enabled and calculated genetic bias exceeds its threshold
     */
    public boolean isBiasExceeded(Population population) {
        return Constants.BIAS_CHECK_ENABLED && calculateGeneticBias(population) > Constants.DEFAULT_MAXBIAS;
    }

    /**
     * Checks the separate global sigma flag and threshold using MeasureUtils.
     * @param population population to measure if the global flag is enabled
     * @return true when the global check is enabled and calculated sigma is below its threshold
     */
    public boolean isSigmaTooLow(Population population) {
        return Constants.SIGMA_CHECK_ENABLED && calculateSigma(population) < Constants.DEFAULT_SIGMA_FACTOR;
    }
}
