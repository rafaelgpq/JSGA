package com.rafaelgpq.jsga.model;

import java.util.Arrays;

/**
 * Mutable packed-binary candidate. Logical bit zero occupies the least significant bit of byte zero. Genome access is by reference; changing a bit or replacing the array does not invalidate the cached objective automatically. Cloning detaches the genome and retains both cached fitness values and the dirty flag.
 */
public class SimpleIndividual implements Individual {

    /**
     * Backing packed genome array; may include unused high bits in its last byte.
     */
    private byte[] gene;
    /**
     * Logical number of bits, independent of array capacity.
     */
    private int geneLength;
    /**
     * Cached selection-facing fitness, initially zero; meaningful only when the caller maintains validity.
     */
    private double fitness = 0.0;
    /**
     * Cached objective before diversity adjustment, initially zero.
     */
    private double rawFitness = 0.0;
    /**
     * Evaluation validity flag; initially true because the objective has not been evaluated.
     */
    private boolean needsEvaluation = true;

    /**
     * Constructs a candidate retaining the supplied genome reference and logical length. No length or padding validation occurs here.
     * @param gene packed genome storage
     * @param geneLength logical number of bits
     */
    public SimpleIndividual(byte[] gene, int geneLength) {
        this.gene = gene;
        this.geneLength = geneLength;
    }

    /**
     * Constructs an empty genome of length zero, initially requiring evaluation.
     */
    public SimpleIndividual() {
        this(new byte[0], 0);
    }

    /**
     * Returns the live packed array; modifications are visible to this candidate.
     * @return backing genome array
     */
    @Override
    public byte[] getGene() {
        return gene;
    }

    /**
     * Replaces the array reference without copying, resizing the logical length, or marking fitness dirty.
     * @param gene replacement packed storage
     */
    @Override
    public void setGene(byte[] gene) {
        this.gene = gene;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getFitness() {
        return fitness;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setFitness(double value) {
        this.fitness = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getRawFitness() {
        return rawFitness;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setRawFitness(double value) {
        this.rawFitness = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean needsEvaluation() {
        return needsEvaluation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setNeedsEvaluation(boolean value) {
        this.needsEvaluation = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getGeneLength() {
        return geneLength;
    }

    /**
     * Changes the logical length only; does not resize or validate the backing array.
     * @param length new logical bit count
     */
    public void setGeneLength(int length) {
        this.geneLength = length;
    }

    /**
     * Toggles the bit at the supplied zero-based index using least-significant-bit-first packing. Cached fitness and the dirty flag are unchanged.
     * @param index logical bit index
     * @throws IndexOutOfBoundsException if the index is negative or at least the logical length, or the storage is too short
     */
    @Override
    public void flipBit(int index) {
        if (index < 0 || index >= geneLength) {
            throw new IndexOutOfBoundsException("Bit index must be between 0 and " + (geneLength - 1) + ".");
        }
        int byteIndex = index / 8;
        int bitIndex = index % 8;
        gene[byteIndex] ^= (1 << bitIndex);
    }

    /**
     * Creates a detached copy of the genome and copies both cached fitness values, logical length and dirty flag.
     * @return independent candidate with equivalent state
     */
    @Override
    public Individual clone() {
        byte[] clonedGene = Arrays.copyOf(gene, gene.length);
        SimpleIndividual copy = new SimpleIndividual(clonedGene, geneLength);
        copy.setFitness(this.fitness);
        copy.setRawFitness(this.rawFitness);
        copy.setNeedsEvaluation(this.needsEvaluation);
        return copy;
    }

    /**
     * Formats the logical bits in increasing index order, excluding padding when the backing array is consistent with the length.
     * @return diagnostic chromosome string and logical length
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        int totalBits = 0;
        for (byte b : gene) {
            for (int i = 0; i < 8 && totalBits < geneLength; i++) {
                sb.append((b >> i & 1) == 1 ? '1' : '0');
                totalBits++;
            }
        }
        return "[RGP][SimpleIndividual][toString()] chromosome: |" + sb + "| geneLength=" + geneLength;
    }


}
