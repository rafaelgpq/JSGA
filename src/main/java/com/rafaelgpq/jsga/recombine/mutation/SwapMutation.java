package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Single pair-swap mutation for packed binary genomes. A successful exchange preserves the number of one bits, and may leave the genome unchanged when both selected bits are equal.
 */
public class SwapMutation implements Mutation {
    /**
     * Probability of attempting one swap for the entire genome, not per locus.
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
    public SwapMutation(double mutationRate, int geneLength) {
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
    public SwapMutation(double mutationRate, int geneLength, RandomGenerator random) {
        RandomGenerator fixed = Objects.requireNonNull(random, "Random generator must not be null.");
        this.mutationRate = GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        this.geneLength = GeneticOperatorSupport.requireGeneLength(geneLength);
        this.randomSource = () -> fixed;
    }

    /**
     * Copies the input, then when N exceeds one and rate is positive consumes one double for the gate. If it succeeds, draws indices with bounds N and N-1, skipping the first index to guarantee distinct loci. Equal selected bits produce no logical change. A singleton or zero rate consumes no draws. Returns a detached offspring with the appropriate evaluation flag.
     * @param individual compatible packed source candidate
     * @return detached canonical offspring
     * @throws NullPointerException if individual is null
     * @throws IllegalArgumentException if its length or storage is invalid
     */
    @Override
    public Individual mutate(Individual individual) {
        byte[] gene = GeneticOperatorSupport.copyGene(individual, geneLength);
        RandomGenerator random = randomSource.get();
        if (geneLength > 1 && mutationRate > 0.0 && random.nextDouble() < mutationRate) {
            int pos1 = random.nextInt(geneLength);
            int pos2 = random.nextInt(geneLength - 1);
            if (pos2 >= pos1) {
                pos2++;
            }
            int byte1 = pos1 / 8, bit1 = pos1 % 8;
            int byte2 = pos2 / 8, bit2 = pos2 % 8;
            boolean bit1Val = ((gene[byte1] >> bit1) & 1) != 0;
            boolean bit2Val = ((gene[byte2] >> bit2) & 1) != 0;
            if (bit1Val != bit2Val) {
                gene[byte1] ^= (byte) (1 << bit1);
                gene[byte2] ^= (byte) (1 << bit2);
            }
        }
        return GeneticOperatorSupport.offspring(individual, gene);
    }
}
