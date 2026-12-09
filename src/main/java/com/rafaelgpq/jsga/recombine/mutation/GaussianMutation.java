package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Binary mutation with a Gaussian noise gate followed by a uniform probability gate. Unlike continuous-coordinate Gaussian mutation, it flips a logical bit rather than adding noise to a real value.
 */
public class GaussianMutation implements Mutation {
    /**
     * Standard deviation of the zero-centered Gaussian perturbation (0.1).
     */
    private static final double NOISE_STANDARD_DEVIATION = 0.1;
    /**
     * Strict magnitude threshold (0.05); equality does not reach the uniform gate.
     */
    private static final double FLIP_THRESHOLD = 0.05;

    /**
     * Conditional flip probability after the noise magnitude passes its threshold.
     */
    private final double mutationRate;
    /**
     * Number of logical bits, excluding storage padding.
     */
    private final int geneLength;
    /**
     * Supplier for the current legacy generator or a fixed injected generator.
     */
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Creates the legacy operator, which resolves the global RNG when mutation executes.
     * @param mutationRate finite probability in [0, 1]
     * @param geneLength positive logical bit count
     * @throws IllegalArgumentException for invalid rate or length
     */
    public GaussianMutation(double mutationRate, int geneLength) {
        this.mutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.randomSource = RandomUtils::getInstance;
    }

    /**
     * Creates an operator with a fixed injected RNG; does not consume draws during construction.
     * @param mutationRate finite probability in [0, 1]
     * @param geneLength positive logical bit count
     * @param random nonnull caller-owned generator
     * @throws NullPointerException if random is null
     * @throws IllegalArgumentException for invalid rate or length
     */
    public GaussianMutation(double mutationRate, int geneLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.mutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.randomSource = () -> fixed;
    }

    /**
     * Copies the input and, for positive rate, obtains one Gaussian variate per logical bit. Only when the absolute scaled noise exceeds 0.05 does it request a double draw and compare against the rate. Zero rate consumes no draws. Returns a detached child and preserves correct evaluation state.
     * @param individual compatible packed source candidate
     * @return detached canonical offspring
     * @throws NullPointerException if individual is null
     * @throws IllegalArgumentException if its length or storage is invalid
     */
    @Override
    public Individual mutate(Individual individual) {
        byte[] gene = GeneticOperatorSupport.copyGene(individual, geneLength);
        if (mutationRate > 0.0) {
            RandomGenerator random = randomSource.get();
            for (int bit = 0; bit < geneLength; bit++) {
                double noise = random.nextGaussian() * NOISE_STANDARD_DEVIATION;
                if (Math.abs(noise) > FLIP_THRESHOLD && random.nextDouble() < mutationRate) {
                    int byteIndex = bit / 8;
                    int bitIndex = bit % 8;
                    gene[byteIndex] ^= (byte) (1 << bitIndex);
                }
            }
        }
        return GeneticOperatorSupport.offspring(individual, gene);
    }
}
