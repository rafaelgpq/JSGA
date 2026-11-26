package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

public class OnePointCrossover implements Crossover {

    private final int chromosomeLength;
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Uses the legacy global generator, resolved each time crossover runs so that
     * later seeding or restoration of RandomUtils is respected.
     */
    public OnePointCrossover(int chromosomeLength) {
        this.chromosomeLength = GeneticOperatorSupport.requireGeneLength(chromosomeLength);
        this.randomSource = RandomUtils::getInstance;
    }

    /**
     * Uses the supplied generator exclusively; the global RandomUtils state is never consulted.
     */
    public OnePointCrossover(int chromosomeLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.chromosomeLength = GeneticOperatorSupport.requireGeneLength(chromosomeLength);
        this.randomSource = () -> fixed;
    }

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
