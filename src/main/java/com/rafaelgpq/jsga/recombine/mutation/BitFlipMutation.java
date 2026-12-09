package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Independent per-locus Bernoulli mutation on packed binary genomes. With rate p greater than zero, N uniform draws are consumed; zero rate takes no draws.
 */
public class BitFlipMutation implements Mutation {
    /**
     * Probability of flipping each logical bit.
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
    public BitFlipMutation(double mutationRate, int geneLength) {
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
    public BitFlipMutation(double mutationRate, int geneLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.mutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.randomSource = () -> fixed;
    }

    /**
     * Validates and copies the input, then flips each bit whose uniform draw is below the configured positive rate. At rate one all logical bits flip; at zero no random draw is consumed. Returns a detached child, canonicalizes padding and retains dirty state when the input was dirty or bytes changed.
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