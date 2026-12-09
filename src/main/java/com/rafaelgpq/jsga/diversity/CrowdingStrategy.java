package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Consensus-based replacement heuristic for packed binary populations, not parent-based deterministic crowding. Builds a majority genotype, replaces members strictly closer than the configured logical Hamming-distance cutoff with fresh random genomes, and retains the first best cached-fitness member if every member would otherwise be replaced. New members require objective evaluation; no universal diversity or optimality guarantee is implied.
 */
public class CrowdingStrategy implements DiversityStrategy {
    /**
     * Positive logical chromosome length in bits, excluding storage padding.
     */
    private final int geneLength;
    /**
     * Fraction of logical loci used to compute the strict distance cutoff; zero disables replacement.
     */
    private final double similarityThreshold;
    /**
     * Supplier of the generator resolved for each application; the legacy constructor follows global stream replacement.
     */
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Constructs a policy using the current legacy global generator at each application.
     * @param geneLength positive logical genome length
     * @param similarityThreshold finite cutoff fraction in [0, 1]
     */
    public CrowdingStrategy(int geneLength, double similarityThreshold) {
        this(geneLength, similarityThreshold, (Supplier<RandomGenerator>) () -> RandomUtils.getInstance());
    }

    /**
     * Constructs a policy bound to an explicit generator instance.
     * @param geneLength positive logical genome length
     * @param similarityThreshold finite cutoff fraction in [0, 1]
     * @param random nonnull generator retained by reference
     */
    public CrowdingStrategy(int geneLength, double similarityThreshold, RandomGenerator random) {
        this(geneLength, similarityThreshold, requireRandom(random));
    }

    /**
     * Validates the length and threshold before retaining the source.
     * @param geneLength positive logical genome length
     * @param similarityThreshold finite cutoff fraction in [0, 1]
     * @param randomSource nonnull generator supplier
     * @throws IllegalArgumentException for invalid length or threshold
     */
    private CrowdingStrategy(int geneLength, double similarityThreshold, Supplier<RandomGenerator> randomSource) {
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Gene length must be greater than zero.");
        }
        if (!Double.isFinite(similarityThreshold) || similarityThreshold < 0.0 || similarityThreshold > 1.0) {
            throw new IllegalArgumentException("Similarity threshold must be finite and between 0 and 1.");
        }
        this.geneLength = geneLength;
        this.similarityThreshold = similarityThreshold;
        this.randomSource = Objects.requireNonNull(randomSource, "Random source must not be null.");
    }

    /**
     * Validates and captures the given generator without drawing from it.
     * @param random generator to retain
     * @return supplier returning the same instance
     * @throws NullPointerException if random is null
     */
    private static Supplier<RandomGenerator> requireRandom(RandomGenerator random) {
        RandomGenerator validatedRandom = Objects.requireNonNull(random, "Random generator must not be null.");
        return () -> validatedRandom;
    }

    /**
     * For a nonempty enabled population, validates genome shape and finite current fitness, then determines all replacements from the original consensus. If all slots qualify, protects the first minimum-fitness slot (ties retain the earlier index). Replaces eligible slots in ascending order, without modifying surviving members or evaluating immigrants. Empty populations and zero threshold return before member validation or random draws.
     * @param nextGen mutable packed population
     * @param generation unused generation index
     * @throws NullPointerException for a null population
     * @throws IllegalArgumentException for invalid members or nonfinite current fitness
     */
    @Override
    public void apply(Population nextGen, int generation) {
        Objects.requireNonNull(nextGen, "Population must not be null.");
        if (nextGen.size() == 0 || similarityThreshold == 0.0) {
            return;
        }

        List<Individual> individuals = new ArrayList<>(nextGen.getAll());
        for (int i = 0; i < individuals.size(); i++) {
            Individual individual = individuals.get(i);
            if (individual == null || individual.getGeneLength() != geneLength
                    || individual.getGene() == null
                    || individual.getGene().length != (geneLength + 7) / 8) {
                throw new IllegalArgumentException("Population individual at index " + i + " is invalid.");
            }
        }

        byte[] consensus = computeConsensus(individuals);
        boolean[] replace = new boolean[individuals.size()];
        int replacementCount = 0;
        int bestIndex = 0;
        for (int i = 0; i < individuals.size(); i++) {
            if (!Double.isFinite(individuals.get(i).getFitness())) {
                throw new IllegalArgumentException("Population fitness values must be finite.");
            }
            if (individuals.get(i).getFitness() < individuals.get(bestIndex).getFitness()) {
                bestIndex = i;
            }
            replace[i] = hammingDistance(individuals.get(i).getGene(), consensus)
                    < similarityThreshold * geneLength;
            if (replace[i]) {
                replacementCount++;
            }
        }
        if (replacementCount == individuals.size()) {
            replace[bestIndex] = false;
        }
        RandomGenerator random = randomSource.get();
        for (int i = 0; i < replace.length; i++) {
            if (replace[i]) {
                nextGen.set(i, randomIndividual(random));
            }
        }
    }

    /**
     * Sets each logical bit only if strictly more than half the members contain one; ties resolve to zero. Padding remains zero.
     * @param individuals validated nonempty population snapshot
     * @return packed consensus genome
     */
    private byte[] computeConsensus(List<Individual> individuals) {
        byte[] consensus = new byte[(geneLength + 7) / 8];
        for (int bit = 0; bit < geneLength; bit++) {
            int oneCount = 0;
            for (Individual individual : individuals) {
                if ((individual.getGene()[bit / 8] & (1 << (bit % 8))) != 0) {
                    oneCount++;
                }
            }
            if (oneCount > individuals.size() / 2) {
                consensus[bit / 8] |= (byte) (1 << (bit % 8));
            }
        }
        return consensus;
    }

    /**
     * Counts unequal logical loci, ignoring padding in the last byte.
     * @param gene candidate storage
     * @param consensus majority-genotype storage
     * @return Hamming distance in [0, geneLength]
     */
    private int hammingDistance(byte[] gene, byte[] consensus) {
        int distance = 0;
        for (int bit = 0; bit < geneLength; bit++) {
            if (((gene[bit / 8] ^ consensus[bit / 8]) & (1 << (bit % 8))) != 0) {
                distance++;
            }
        }
        return distance;
    }

    /**
     * Allocates a fresh packed individual, draws one bounded integer per storage byte, clears unused high bits and marks the individual dirty.
     * @param random generator used for all byte draws
     * @return unevaluated random immigrant
     */
    private Individual randomIndividual(RandomGenerator random) {
        Individual individual = PopulationFactory.create(1, geneLength).get(0);
        byte[] gene = individual.getGene();
        for (int i = 0; i < gene.length; i++) {
            gene[i] = (byte) random.nextInt(256);
        }
        int usedBits = geneLength % Byte.SIZE;
        if (usedBits != 0) {
            gene[gene.length - 1] &= (byte) ((1 << usedBits) - 1);
        }
        individual.setNeedsEvaluation(true);
        return individual;
    }
}
