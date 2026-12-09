package com.rafaelgpq.jsga.init;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.Random;

/**
 * Fills each packed genome from a {@link Random} stream, clearing unused high bits in the final byte and marking each individual dirty. Repeatability requires the same starting RNG state, population sizes and logical lengths.
 */
public class RandomInitializer implements PopulationInitializer {

    /**
     * Random stream retained across initialization calls.
     */
    private final Random random;

    /**
     * Constructs an initializer with a new random stream seeded by the supplied value.
     * @param seed initial seed for {@link Random}
     */
    public RandomInitializer(long seed) {
        this(new Random(seed));
    }

    /**
     * Constructs an initializer sharing the caller's random stream; its state advances during initialization.
     * @param random nonnull random source
     * @throws IllegalArgumentException if the source is null
     */
    public RandomInitializer(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random generator must not be null.");
        }
        this.random = random;
    }

    /**
     * Allocates and fills a fresh packed array for each member using {@link Random#nextBytes(byte[])}. Clears unused padding bits and marks the member dirty. Empty populations are a no-op; a later invalid member may leave earlier members initialized.
     * @param population destination population
     * @throws IllegalArgumentException if the population is null or a member has nonpositive logical length
     */
    public void initialize(Population population) {
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        for (int i = 0; i < population.size(); i++) {
            Individual ind = population.get(i);
            if (ind.getGeneLength() <= 0) {
                throw new IllegalArgumentException("Gene length must be greater than zero.");
            }
            byte[] gene = new byte[ind.getGeneLength() / 8 + ((ind.getGeneLength() % 8 == 0) ? 0 : 1)];
            random.nextBytes(gene);
            int usedBitsInLastByte = ind.getGeneLength() % 8;
            if (usedBitsInLastByte != 0) {
                gene[gene.length - 1] &= (byte) ((1 << usedBitsInLastByte) - 1);
            }
            ind.setGene(gene);
            ind.setNeedsEvaluation(true);
        }
    }

    /**
     * Exposes the actual random stream, not a copy; external draws affect later initialization.
     * @return retained random generator
     */
    public Random getRandom() {
        return random;
    }
}
