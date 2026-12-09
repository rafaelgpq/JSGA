package com.rafaelgpq.jsga.recombine;

import com.rafaelgpq.jsga.model.Individual;

import java.util.Arrays;
import java.util.Objects;

/**
 * Shared packed-genome validation and copy helpers for crossover, mutation and recombination. Uses logical bit lengths and clears unused high bits in copied storage.
 */
public final class GeneticOperatorSupport {

    /**
     * Prevents instantiation of this stateless utility.
     */
    private GeneticOperatorSupport() {
    }

    /**
     * Validates the logical bit count used by packed genetic operators.
     * @param geneLength logical bits per genome
     * @return the validated length
     * @throws IllegalArgumentException if length is not positive
     */
    public static int requireGeneLength(int geneLength) {
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Gene length must be greater than zero.");
        }
        return geneLength;
    }

    /**
     * Validates a finite probability in the closed interval from zero to one.
     * @param name parameter label used in error messages
     * @param probability proposed probability
     * @return the validated probability
     * @throws IllegalArgumentException if probability is nonfinite or outside the interval
     */
    public static double requireProbability(String name, double probability) {
        if (!Double.isFinite(probability) || probability < 0.0 || probability > 1.0) {
            throw new IllegalArgumentException(name + " must be finite and between 0 and 1.");
        }
        return probability;
    }

    /**
     * Validates the expected logical length, the individual's declared length and exact packed-array size. Returns a detached copy with zeroed padding.
     * @param individual source candidate
     * @param expectedGeneLength required positive logical length
     * @return canonical packed copy
     * @throws NullPointerException if the individual is null
     * @throws IllegalArgumentException if the length or packed storage is invalid
     */
    public static byte[] copyGene(Individual individual, int expectedGeneLength) {
        Objects.requireNonNull(individual, "Individual must not be null.");
        requireGeneLength(expectedGeneLength);
        if (individual.getGeneLength() != expectedGeneLength) {
            throw new IllegalArgumentException("Individual gene length " + individual.getGeneLength()
                    + " does not match configured gene length " + expectedGeneLength + ".");
        }
        byte[] gene = individual.getGene();
        if (gene == null) {
            throw new IllegalArgumentException("Individual gene must not be null.");
        }
        int expectedBytes = expectedGeneLength / 8 + (expectedGeneLength % 8 == 0 ? 0 : 1);
        if (gene.length != expectedBytes) {
            throw new IllegalArgumentException("Individual gene requires " + expectedBytes
                    + " bytes for length " + expectedGeneLength + "; found " + gene.length + ".");
        }
        byte[] copy = Arrays.copyOf(gene, gene.length);
        clearPaddingBits(copy, expectedGeneLength);
        return copy;
    }

    /**
     * Clones the parent and copies the proposed genome into the child. The child needs evaluation if the parent was dirty or the full packed bytes differ. This helper assumes the caller has already validated the genome.
     * @param parent source candidate and cached state
     * @param gene proposed packed genome
     * @return offspring with detached genome storage
     */
    public static Individual offspring(Individual parent, byte[] gene) {
        Individual child = parent.clone();
        byte[] childGene = Arrays.copyOf(gene, gene.length);
        child.setGene(childGene);
        child.setNeedsEvaluation(parent.needsEvaluation() || !Arrays.equals(parent.getGene(), childGene));
        return child;
    }

    /**
     * Clears unused high bits of the last byte for a non-byte-aligned logical length. The supplied array is modified in place; the caller is responsible for a consistent positive length and array size.
     * @param gene packed storage to canonicalize
     * @param geneLength logical bit length
     */
    public static void clearPaddingBits(byte[] gene, int geneLength) {
        int usedBitsInLastByte = geneLength % 8;
        if (usedBitsInLastByte != 0) {
            gene[gene.length - 1] &= (byte) ((1 << usedBitsInLastByte) - 1);
        }
    }
}
