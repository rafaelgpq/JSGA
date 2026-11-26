package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

public class BitFlipMutation implements Mutation {
    private final double mutationRate;
    private final int geneLength;
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Uses the legacy global generator, resolved each time mutation runs.
     */
    public BitFlipMutation(double mutationRate, int geneLength) {
        this.mutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.randomSource = RandomUtils::getInstance;
    }

    /**
     * Uses the supplied generator exclusively; the global RandomUtils state is never consulted.
     */
    public BitFlipMutation(double mutationRate, int geneLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.mutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.randomSource = () -> fixed;
    }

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