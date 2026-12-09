package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Exchanges each logical locus independently when its uniform draw is strictly below 0.5. Draw count equals logical length even for identical parents; padding is excluded.
 */
public class UniformCrossover implements Crossover {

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
    public UniformCrossover(int chromosomeLength) {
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
    public UniformCrossover(int chromosomeLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.chromosomeLength = GeneticOperatorSupport.requireGeneLength(chromosomeLength);
        this.randomSource = () -> fixed;
    }

    /**
     * Copies and validates both parents before taking exactly N double draws in locus order. Exchanges differing bits only on draws below 0.5; equality retains the original bit. Returns detached canonical offspring and preserves clean evaluation flags only if the full bytes remain unchanged.
     * @param p1 first compatible packed parent
     * @param p2 second compatible packed parent
     * @return two detached offspring in parent order
     * @throws NullPointerException if a parent is null
     * @throws IllegalArgumentException if logical length or packed storage is invalid
     */
    @Override
    public Individual[] crossover(Individual p1, Individual p2) {
        byte[] gene1 = GeneticOperatorSupport.copyGene(p1, chromosomeLength);
        byte[] gene2 = GeneticOperatorSupport.copyGene(p2, chromosomeLength);

        RandomGenerator random = randomSource.get();
        for (int i = 0; i < chromosomeLength; i++) {
            if (random.nextDouble() < 0.5) {
                int byteIndex = i / 8;
                int bitIndex = i % 8;
                boolean a = ((gene1[byteIndex] >> bitIndex) & 1) != 0;
                boolean b = ((gene2[byteIndex] >> bitIndex) & 1) != 0;
                if (a != b) {
                    gene1[byteIndex] ^= (byte) (1 << bitIndex);
                    gene2[byteIndex] ^= (byte) (1 << bitIndex);
                }
            }
        }

        return new Individual[]{
                GeneticOperatorSupport.offspring(p1, gene1),
                GeneticOperatorSupport.offspring(p2, gene2)
        };
    }
}
