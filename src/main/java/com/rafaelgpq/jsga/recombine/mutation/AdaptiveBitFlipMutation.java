package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

public class AdaptiveBitFlipMutation implements Mutation {
    private final double baseMutationRate;
    private final int geneLength;
    private final boolean adaptiveEnabled;
    private final Supplier<RandomGenerator> randomSource;
    private static final double ADAPTIVE_FACTOR = 1.5;

    /**
     * Uses the legacy global generator, resolved each time mutation runs.
     */
    public AdaptiveBitFlipMutation(double baseMutationRate, int geneLength, boolean adaptiveEnabled) {
        this.baseMutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", baseMutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.adaptiveEnabled = adaptiveEnabled;
        this.randomSource = RandomUtils::getInstance;
    }

    /**
     * Uses the supplied generator exclusively; the global RandomUtils state is never consulted.
     */
    public AdaptiveBitFlipMutation(double baseMutationRate, int geneLength,
                                   boolean adaptiveEnabled, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.baseMutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", baseMutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.adaptiveEnabled = adaptiveEnabled;
        this.randomSource = () -> fixed;
    }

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
