package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Implements generation-gap mixing of previously selected candidates and old parents for packed populations. The replacement count is the floor of gap times population size. The object and index overloads have different endpoint draw and ordering contracts; neither performs objective evaluation.
 */
public class GapHandler {

    /**
     * Replaces the selected population with clones of selected candidates and surviving parents. At gap one, clones every selected slot in original order without random draws. Otherwise independently shuffles selected and parent indices, takes the first replacement-count selected slots followed by the required number of old parent slots. Parent population is not modified. Both populations must be distinct, nonempty, equal-sized and contain valid finite-score genomes; dirty state is not rejected.
     * @param parents old population
     * @param selected selected population modified in place
     * @param gapSize finite replacement fraction in [0, 1]
     * @param random nonnull generator
     * @return number of selected candidates retained
     * @throws NullPointerException for missing required inputs or null first parent
     * @throws IllegalArgumentException for invalid fraction, population size, aliasing or member state
     */
    public int applyGap(Population parents, Population selected, double gapSize, RandomGenerator random) {
        Objects.requireNonNull(parents, "Parent population must not be null.");
        Objects.requireNonNull(selected, "Selected population must not be null.");
        Objects.requireNonNull(random, "Random generator must not be null.");

        requireGapSize(gapSize);
        if (parents == selected) {
            throw new IllegalArgumentException("Parent and selected populations must be different instances.");
        }
        if (parents.size() != selected.size()) {
            throw new IllegalArgumentException("Parent and selected populations must have equal sizes.");
        }
        int populationSize = parents.size();
        if (populationSize == 0) {
            throw new IllegalArgumentException("Gap handling requires a non-empty population.");
        }
        int geneLength = validatePopulation(parents, "Parent");
        validatePopulation(selected, "Selected", geneLength);
        if (gapSize == 1.0) {
            for (int i = 0; i < populationSize; i++) {
                selected.set(i, selected.get(i).clone());
            }
            return populationSize;
        }
        int replacementCount = replacementCount(gapSize, populationSize);
        replacementCount = Math.min(replacementCount, populationSize);

        List<Integer> selectedIndices = shuffledIndices(populationSize, random);
        List<Integer> survivorIndices = shuffledIndices(populationSize, random);
        List<Individual> nextGeneration = new ArrayList<>(populationSize);
        for (int i = 0; i < replacementCount; i++) {
            nextGeneration.add(selected.get(selectedIndices.get(i)).clone());
        }
        for (int i = 0; i < populationSize - replacementCount; i++) {
            nextGeneration.add(parents.get(survivorIndices.get(i)).clone());
        }
        selected.setIndividuals(nextGeneration);
        return replacementCount;
    }

    /**
     * Mixes indices in the first populationSize entries of the supplied sample array. Always performs two full shuffles, including gap endpoints. The first floor(gap times size) entries come from the shuffled existing sample; the remainder come from corresponding positions of an independently shuffled sequence of parent indices. Entries beyond populationSize are untouched. Input index values are not range-validated.
     * @param sample array containing at least populationSize entries
     * @param gapSize finite fraction in [0, 1]
     * @param populationSize positive population size
     * @param random nonnull generator
     * @throws IllegalArgumentException for invalid size or fraction
     * @throws NullPointerException for missing array or generator
     */
    public void applyGap(int[] sample, double gapSize, int populationSize, RandomGenerator random) {
        Objects.requireNonNull(sample, "Sample must not be null.");
        Objects.requireNonNull(random, "Random generator must not be null.");
        requireGapSize(gapSize);
        if (populationSize <= 0) {
            throw new IllegalArgumentException("Population size must be greater than zero.");
        }
        if (sample.length < populationSize) {
            throw new IllegalArgumentException("Sample must contain at least populationSize entries.");
        }
        List<Integer> sampleOrder = shuffledIndices(populationSize, random);
        int[] selected = new int[populationSize];
        for (int i = 0; i < populationSize; i++) {
            selected[i] = sample[sampleOrder.get(i)];
        }
        List<Integer> survivors = shuffledIndices(populationSize, random);
        int replacementCount = replacementCount(gapSize, populationSize);
        for (int i = replacementCount; i < populationSize; i++) {
            selected[i] = survivors.get(i);
        }
        System.arraycopy(selected, 0, sample, 0, populationSize);
    }

    /**
     * Creates a zero-based index permutation using descending Fisher-Yates bounds from size to two.
     * @param size number of indices
     * @param random generator
     * @return newly allocated shuffled list
     */
    private static List<Integer> shuffledIndices(int size, RandomGenerator random) {
        List<Integer> indices = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            indices.add(i);
        }
        for (int i = size - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int value = indices.get(i);
            indices.set(i, indices.get(j));
            indices.set(j, value);
        }
        return indices;
    }

    /**
     * Rejects nonfinite or out-of-range replacement fractions.
     * @param gapSize fraction to validate
     * @throws IllegalArgumentException unless finite and in [0, 1]
     */
    private static void requireGapSize(double gapSize) {
        if (!Double.isFinite(gapSize) || gapSize < 0.0 || gapSize > 1.0) {
            throw new IllegalArgumentException("Gap size must be finite and between 0 and 1.");
        }
    }

    /**
     * Truncates the nonnegative product toward zero, equivalent to flooring the product under the validated domain.
     * @param gapSize validated replacement fraction
     * @param populationSize positive population size
     * @return replacement count
     */
    private static int replacementCount(double gapSize, int populationSize) {
        return (int) (gapSize * populationSize);
    }

    /**
     * Derives the logical genome length from the first parent, validates storage and finite cached scores for all members.
     * @param population nonempty population
     * @param name diagnostic label
     * @return common positive logical genome length
     */
    private static int validatePopulation(Population population, String name) {
        Individual first = Objects.requireNonNull(population.get(0), name + " individual at index 0 must not be null.");
        int geneLength = first.getGeneLength();
        if (geneLength <= 0 || first.getGene() == null
                || first.getGene().length != (geneLength + Byte.SIZE - 1) / Byte.SIZE) {
            throw new IllegalArgumentException(name + " population has an invalid genome at index 0.");
        }
        validateIndividual(first, geneLength, name, 0);
        for (int i = 1; i < population.size(); i++) {
            validateIndividual(population.get(i), geneLength, name, i);
        }
        return geneLength;
    }

    /**
     * Validates every member against an already established common logical length.
     * @param population population to inspect
     * @param name diagnostic label
     * @param expectedGeneLength required logical length
     */
    private static void validatePopulation(Population population, String name, int expectedGeneLength) {
        for (int i = 0; i < population.size(); i++) {
            validateIndividual(population.get(i), expectedGeneLength, name, i);
        }
    }

    /**
     * Rejects null members, mismatched logical length or storage shape and nonfinite current or raw fitness. Does not inspect padding or require a clean cache.
     * @param individual candidate member
     * @param geneLength required logical length
     * @param name diagnostic population label
     * @param index slot index for diagnostics
     * @throws IllegalArgumentException for invalid member state
     */
    private static void validateIndividual(Individual individual, int geneLength, String name, int index) {
        if (individual == null || individual.getGeneLength() != geneLength || individual.getGene() == null
                || individual.getGene().length != (geneLength + Byte.SIZE - 1) / Byte.SIZE
                || !Double.isFinite(individual.getFitness()) || !Double.isFinite(individual.getRawFitness())) {
            throw new IllegalArgumentException(name + " individual at index " + index
                    + " has invalid genome or fitness state.");
        }
    }
}
