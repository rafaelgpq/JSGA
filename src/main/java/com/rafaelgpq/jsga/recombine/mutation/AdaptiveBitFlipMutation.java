package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Samples an individual-level effective bit-flip rate when adaptation is enabled: min(1, p(1 + 1.5u)), where p is the base rate and u a uniform draw. This policy is stochastic rate amplification, not feedback from population diversity, fitness or generation count.
 */
public class AdaptiveBitFlipMutation implements Mutation {
    /**
     * Base per-locus mutation probability before optional amplification.
     */
    private final double baseMutationRate;
    /**
     * Logical bit count; padding bits are not mutation targets.
     */
    private final int geneLength;
    /**
     * Whether to sample one rate multiplier per mutation call with positive base rate.
     */
    private final boolean adaptiveEnabled;
    /**
     * Supplier for the current legacy generator or a fixed injected generator.
     */
    private final Supplier<RandomGenerator> randomSource;
    /**
     * Coefficient of the sampled uniform term in the multiplier, equal to 1.5.
     */
    private static final double ADAPTIVE_FACTOR = 1.5;

    /**
     * Constructs a legacy operator, resolving the global generator on each mutation call.
     * @param baseMutationRate finite base probability in [0, 1]
     * @param geneLength positive logical bit count
     * @param adaptiveEnabled whether to amplify the rate stochastically
     * @throws IllegalArgumentException for invalid rate or length
     */
    public AdaptiveBitFlipMutation(double baseMutationRate, int geneLength, boolean adaptiveEnabled) {
        this.baseMutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", baseMutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.adaptiveEnabled = adaptiveEnabled;
        this.randomSource = RandomUtils::getInstance;
    }

    /**
     * Constructs an operator bound to the supplied generator.
     * @param baseMutationRate finite base probability in [0, 1]
     * @param geneLength positive logical bit count
     * @param adaptiveEnabled whether to amplify the rate stochastically
     * @param random nonnull caller-owned generator
     * @throws NullPointerException if random is null
     * @throws IllegalArgumentException for invalid rate or length
     */
    public AdaptiveBitFlipMutation(double baseMutationRate, int geneLength,
                                   boolean adaptiveEnabled, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.baseMutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", baseMutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.adaptiveEnabled = adaptiveEnabled;
        this.randomSource = () -> fixed;
    }

    /**
     * Copies and validates the source. With positive base rate and adaptation enabled, consumes one double to calculate the capped rate, then one double per locus for bit flips. Disabled adaptation uses the base rate directly. Zero base rate consumes no draws in either mode. Returns a detached canonical child, marking it dirty if required.
     * @param individual compatible packed source candidate
     * @return detached offspring
     * @throws NullPointerException if individual is null
     * @throws IllegalArgumentException if logical length or storage is invalid
     */
    @Override
    public Individual mutate(Individual individual) {
        byte[] gene = GeneticOperatorSupport.copyGene(individual, geneLength);
        RandomGenerator random = randomSource.get();
        double mutationRate = adaptiveEnabled && baseMutationRate > 0.0
                ? Math.min(1.0, baseMutationRate * (1.0 + ADAPTIVE_FACTOR * random.nextDouble()))
                : baseMutationRate;
        if (mutationRate > 0.0) {
            for (int bit = 0; bit < geneLength; bit++) {
                if (random.nextDouble() < mutationRate) {
                    int byteIndex = bit / 8;
                    int bitIndex = bit % 8;
                    gene[byteIndex] ^= (byte) (1 << bitIndex);
                }
            }
        }
        return GeneticOperatorSupport.offspring(individual, gene);
    }
}
