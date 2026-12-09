package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Exchanges the suffix of two packed genomes at one interior cut. For N greater than one the cut is uniform over 1 through N-1; a singleton has no interior cut and consumes no draws.
 */
public class OnePointCrossover implements Crossover {

    /**
     * Number of logical loci; unused high bits in the last storage byte are excluded.
     */
    private final int chromosomeLength;
    /**
     * Supplier that resolves the global generator at execution time or returns the injected fixed generator.
     */
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Constructs a legacy operator without drawing randomness. Later reseeding or restoration of RandomUtils is reflected in subsequent calls.
     * @param chromosomeLength positive logical chromosome length
     * @throws IllegalArgumentException if length is nonpositive
     */
    public OnePointCrossover(int chromosomeLength) {
        this.chromosomeLength = GeneticOperatorSupport.requireGeneLength(chromosomeLength);
        this.randomSource = RandomUtils::getInstance;
    }

    /**
     * Constructs an operator bound to the supplied generator without drawing randomness.
     * @param chromosomeLength positive logical chromosome length
     * @param random nonnull caller-owned generator
     * @throws NullPointerException if random is null
     * @throws IllegalArgumentException if length is nonpositive
     */
    public OnePointCrossover(int chromosomeLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.chromosomeLength = GeneticOperatorSupport.requireGeneLength(chromosomeLength);
        this.randomSource = () -> fixed;
    }

    /**
     * Copies and validates both parents before drawing one bounded integer when N exceeds one. Exchanges bits at and after the cut through N-1. A singleton receives detached canonical copies without draws. Children inherit their corresponding parent state but require evaluation if the bytes changed or the parent was already dirty.
     * @param parent1 first compatible packed parent
     * @param parent2 second compatible packed parent
     * @return two detached offspring in parent order
     * @throws NullPointerException if a parent is null
     * @throws IllegalArgumentException if logical length or packed storage is invalid
     */
    @Override
    public Individual[] crossover(Individual parent1, Individual parent2) {
        byte[] gene1 = GeneticOperatorSupport.copyGene(parent1, chromosomeLength);
        byte[] gene2 = GeneticOperatorSupport.copyGene(parent2, chromosomeLength);
        int crossoverPoint = chromosomeLength == 1
                ? 1 : 1 + randomSource.get().nextInt(chromosomeLength - 1);

        for (int i = crossoverPoint; i < chromosomeLength; i++) {
            int byteIndex = i / 8;
            int bitIndex = i % 8;

            boolean abit = ((gene1[byteIndex] >> bitIndex) & 1) != 0;
            boolean bbit = ((gene2[byteIndex] >> bitIndex) & 1) != 0;

            if (abit != bbit) {
                gene1[byteIndex] ^= (byte) (1 << bitIndex);
                gene2[byteIndex] ^= (byte) (1 << bitIndex);
            }
        }

        return new Individual[]{
                GeneticOperatorSupport.offspring(parent1, gene1),
                GeneticOperatorSupport.offspring(parent2, gene2)
        };
    }
}
