package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Replaces a fixed number of distinct packed-population slots with random unevaluated genomes. Slot selection is uniform without replacement through a full Fisher-Yates shuffle, independent of fitness. Unlike deterministic crowding, no parent-child matching or fitness competition occurs. The caller evaluates immigrants later.
 */
public class RandomImmigrantsStrategy implements DiversityStrategy {
    /**
     * Number of slots replaced per application; nonnegative and checked against the actual population size.
     */
    private final int count;
    /**
     * Positive logical genome length in bits.
     */
    private final int geneLength;
    /**
     * Generator supplier resolved on application; explicit generators are retained while the legacy constructor follows the current global stream.
     */
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Creates a policy using the current legacy global generator on each application.
     * @param count nonnegative number of immigrants
     * @param geneLength positive logical genome length
     */
    public RandomImmigrantsStrategy(int count, int geneLength) {
        this(count, geneLength, (Supplier<RandomGenerator>) () -> RandomUtils.getInstance());
    }

    /**
     * Creates a policy bound to the supplied generator.
     * @param count nonnegative number of immigrants
     * @param geneLength positive logical genome length
     * @param random nonnull generator retained by reference
     */
    public RandomImmigrantsStrategy(int count, int geneLength, RandomGenerator random) {
        this(count, geneLength, requireRandom(random));
    }

    /**
     * Validates configuration and retains the random-source supplier.
     * @param count nonnegative immigrant count
     * @param geneLength positive logical length
     * @param randomSource nonnull supplier
     * @throws IllegalArgumentException for negative count or nonpositive length
     */
    private RandomImmigrantsStrategy(int count, int geneLength, Supplier<RandomGenerator> randomSource) {
        if (count < 0) {
            throw new IllegalArgumentException("Immigrant count must not be negative.");
        }
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Gene length must be greater than zero.");
        }
        this.count = count;
        this.geneLength = geneLength;
        this.randomSource = Objects.requireNonNull(randomSource, "Random source must not be null.");
    }

    /**
     * Captures a nonnull generator without consuming randomness.
     * @param random generator to retain
     * @return supplier of that same instance
     * @throws NullPointerException for null generator
     */
    private static Supplier<RandomGenerator> requireRandom(RandomGenerator random) {
        RandomGenerator validatedRandom = Objects.requireNonNull(random, "Random generator must not be null.");
        return () -> validatedRandom;
    }

    /**
     * Validates count and member logical lengths before drawing. Shuffles all slot indices using descending bounds from size to two, even when count is zero; then replaces the first count shuffled slots. Draws one bounded integer per packed byte of each immigrant, masks padding and marks the new individual dirty. Unselected slots retain their original references. No objective evaluation is performed.
     * @param nextGen population exposing a mutable backing list
     * @param generation unused generation index
     * @throws IllegalArgumentException for null population, excessive count or null/mismatched members
     */
    @Override
    public void apply(Population nextGen, int generation) {
        if (nextGen == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        List<Individual> individuals = nextGen.getAll();
        if (count > individuals.size()) {
            throw new IllegalArgumentException("Immigrant count must not exceed population size.");
        }
        List<Integer> indices = new ArrayList<>(individuals.size());
        for (int i = 0; i < individuals.size(); i++) {
            if (individuals.get(i) == null || individuals.get(i).getGeneLength() != geneLength) {
                throw new IllegalArgumentException("Population individuals must match the configured gene length.");
            }
            indices.add(i);
        }
        RandomGenerator random = randomSource.get();
        for (int i = indices.size() - 1; i > 0; i--) {
            int selected = random.nextInt(i + 1);
            int temp = indices.get(i);
            indices.set(i, indices.get(selected));
            indices.set(selected, temp);
        }
        for (int i = 0; i < count; i++) {
            int index = indices.get(i);
            Individual randomIndividual = PopulationFactory.create(1, geneLength).get(0);
            byte[] gene = randomIndividual.getGene();
            for (int byteIndex = 0; byteIndex < gene.length; byteIndex++) {
                gene[byteIndex] = (byte) random.nextInt(256);
            }
            int usedBits = geneLength % Byte.SIZE;
            if (usedBits != 0) {
                gene[gene.length - 1] &= (byte) ((1 << usedBits) - 1);
            }
            randomIndividual.setNeedsEvaluation(true);
            individuals.set(index, randomIndividual);
        }
    }
}
