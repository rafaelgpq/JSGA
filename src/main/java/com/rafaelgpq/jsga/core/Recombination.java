package com.rafaelgpq.jsga.core;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.recombine.crossover.Crossover;
import com.rafaelgpq.jsga.recombine.mutation.Mutation;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Applies crossover and mutation to an already selected prefix of a packed-binary population. Parent selection is performed elsewhere. Pairing and mutation order are separately shuffled; the remaining suffix is not replaced. Genetic operators receive clones and the stage tracks genome changes to invalidate cached objectives.
 */
public class Recombination {

    /**
     * Supplies the random generator for this stage's pairing shuffles and crossover gates.
     */
    private final Supplier<RandomGenerator> randomSource;
    /**
     * Configured pairwise crossover implementation.
     */
    private Crossover crossover;
    /**
     * Configured mutation implementation, which owns its own mutation probability and random draws.
     */
    private Mutation mutation;
    /**
     * Probability of applying crossover to each shuffled pair.
     */
    private double crossoverRate;
    /**
     * Whether all required operator settings have been successfully installed.
     */
    private boolean configured;

    /**
     * Creates a stage whose pairing shuffles and crossover gates use the global {@link RandomUtils} generator, resolved on each apply call.
     */
    public Recombination() {
        randomSource = RandomUtils::getInstance;
    }

    /**
     * Creates a stage using the supplied generator for its own shuffles and crossover gates. Configured operators own their own random streams; legacy global-backed operators may still depend on global state.
     * @param random nonnull generator for this stage
     * @throws NullPointerException if random is null
     */
    public Recombination(RandomGenerator random) {
        RandomGenerator validatedRandom = Objects.requireNonNull(random, "Random generator must not be null.");
        randomSource = () -> validatedRandom;
    }

    /**
     * Validates both operators and the crossover probability before installing the configuration. A failed validation leaves the prior configuration unchanged.
     * @param crossover nonnull pairwise crossover
     * @param crossoverRate finite probability in the closed interval from zero to one
     * @param mutation nonnull mutation operator
     * @throws NullPointerException if either operator is null
     * @throws IllegalArgumentException if crossoverRate is nonfinite or outside the interval
     */
    public void configure(Crossover crossover, double crossoverRate, Mutation mutation) {
        Crossover validatedCrossover = Objects.requireNonNull(crossover, "Crossover must not be null.");
        double validatedCrossoverRate =
                GeneticOperatorSupport.requireProbability("Crossover rate", crossoverRate);
        Mutation validatedMutation = Objects.requireNonNull(mutation, "Mutation must not be null.");
        this.crossover = validatedCrossover;
        this.crossoverRate = validatedCrossoverRate;
        this.mutation = validatedMutation;
        configured = true;
    }

    /**
     * Checks every member, including the untouched suffix, for a common logical length and valid packed storage. The validation copies are discarded; empty populations are accepted.
     * @param population destination population
     * @throws NullPointerException if any member is null
     * @throws IllegalArgumentException if a member has inconsistent length or invalid storage
     */
    private void validatePopulation(Population population) {
        if (population.size() == 0) {
            return;
        }
        Individual first = Objects.requireNonNull(population.get(0), "Population individual must not be null.");
        int geneLength = first.getGeneLength();
        GeneticOperatorSupport.copyGene(first, geneLength);
        for (int i = 1; i < population.size(); i++) {
            Individual individual = Objects.requireNonNull(
                    population.get(i), "Population individual at index " + i + " must not be null.");
            if (individual.getGeneLength() != geneLength) {
                throw new IllegalArgumentException("Population individuals must have matching gene lengths.");
            }
            GeneticOperatorSupport.copyGene(individual, geneLength);
        }
    }

    /**
     * Creates a Fisher-Yates permutation of the indices from zero through size minus one, making one bounded integer draw for each position except the first.
     * @param size number of indices
     * @param random generator for shuffle draws
     * @return independently allocated shuffled list
     */
    private static List<Integer> shuffledIndices(int size, RandomGenerator random) {
        List<Integer> indices = IntStream.range(0, size).boxed().collect(Collectors.toList());
        for (int i = size; i > 1; i--) {
            Collections.swap(indices, i - 1, random.nextInt(i));
        }
        return indices;
    }

    /**
     * Shuffles the offspring prefix, then tests one crossover gate per complete pair. An unpaired last member is not crossed. Passes clones to the operator, validates exactly two nonnull children, copies their canonical packed genomes, and retains dirty status or marks changed genomes dirty. Earlier pairs may already have been replaced if a later operator fails.
     * @param population population to modify
     * @param offspringCount size of the replaceable prefix
     * @param random generator for shuffles and pair gates
     * @throws IllegalArgumentException if parent or child genome validation fails
     * @throws IllegalStateException if the operator does not return exactly two nonnull children
     */
    private void applyCrossover(Population population, int offspringCount, RandomGenerator random) {
        int size = offspringCount;
        List<Integer> indices = shuffledIndices(size, random);
        for (int i = 0; i + 1 < size; i += 2) {
            if (random.nextDouble() < crossoverRate) {
                int firstIndex = indices.get(i);
                int secondIndex = indices.get(i + 1);
                Individual p1 = population.get(firstIndex);
                Individual p2 = population.get(secondIndex);
                int geneLength = p1.getGeneLength();
                if (geneLength != p2.getGeneLength()) {
                    throw new IllegalArgumentException("Crossover parents must have matching gene lengths.");
                }
                byte[] parentGene1 = GeneticOperatorSupport.copyGene(p1, geneLength);
                byte[] parentGene2 = GeneticOperatorSupport.copyGene(p2, geneLength);
                boolean parent1NeedsEvaluation = p1.needsEvaluation();
                boolean parent2NeedsEvaluation = p2.needsEvaluation();
                var offspring = crossover.crossover(p1.clone(), p2.clone());
                if (offspring == null || offspring.length != 2) {
                    throw new IllegalStateException("Crossover must return exactly two offspring.");
                }
                if (offspring[0] == null || offspring[1] == null) {
                    throw new IllegalStateException("Crossover offspring must not be null.");
                }
                byte[] childGene1 = GeneticOperatorSupport.copyGene(offspring[0], geneLength);
                byte[] childGene2 = GeneticOperatorSupport.copyGene(offspring[1], geneLength);
                offspring[0] = offspring[0].clone();
                offspring[1] = offspring[1].clone();
                offspring[0].setGene(childGene1);
                offspring[1].setGene(childGene2);
                offspring[0].setNeedsEvaluation(
                        parent1NeedsEvaluation || !Arrays.equals(parentGene1, childGene1));
                offspring[1].setNeedsEvaluation(
                        parent2NeedsEvaluation || !Arrays.equals(parentGene2, childGene2));
                population.set(firstIndex, offspring[0]);
                population.set(secondIndex, offspring[1]);
            }
        }
    }

    /**
     * Shuffles the offspring prefix independently of crossover, invokes mutation once on a clone of each member, and replaces the slot with the returned individual after copying its canonical genome. Preserves dirty status or marks changed genomes dirty. Earlier slots may be replaced before a later failure.
     * @param population destination population
     * @param offspringCount size of the replaceable prefix
     * @param random generator for the mutation-order shuffle
     * @throws IllegalStateException if the mutation returns null
     * @throws IllegalArgumentException if genome validation fails
     */
    private void applyMutation(Population population, int offspringCount, RandomGenerator random) {
        int size = offspringCount;
        List<Integer> indices = shuffledIndices(size, random);
        for (int i = 0; i < size; i++) {
            int index = indices.get(i);
            Individual individual = population.get(index);
            int geneLength = individual.getGeneLength();
            byte[] previousGene = GeneticOperatorSupport.copyGene(individual, geneLength);
            boolean needsEvaluation = individual.needsEvaluation();
            var mutated = mutation.mutate(individual.clone());
            if (mutated == null) {
                throw new IllegalStateException("Mutation offspring must not be null.");
            }
            byte[] mutatedGene = GeneticOperatorSupport.copyGene(mutated, geneLength);
            mutated.setGene(mutatedGene);
            mutated.setNeedsEvaluation(needsEvaluation
                    || !Arrays.equals(previousGene, mutatedGene));
            population.set(index, mutated);
        }
    }

    /**
     * Runs crossover then mutation over the entire population.
     * @param population destination population
     * @param generation generation index (currently unused)
     * @param maxGenerations generation limit (currently unused)
     * @throws NullPointerException if population is null
     * @throws IllegalStateException if the stage is not configured or an operator returns invalid offspring
     */
    public void apply(Population population, int generation, int maxGenerations) {
        Objects.requireNonNull(population, "Population must not be null.");
        apply(population, generation, maxGenerations, population.size());
    }

    /**
     * Validates the population and applies crossover followed by mutation to the requested prefix. Even when the prefix is empty, configuration and population validation still occur. The stage does not evaluate fitness or guarantee transactional rollback.
     * @param population destination population
     * @param generation generation index (currently unused)
     * @param maxGenerations generation limit (currently unused)
     * @param offspringCount number of replaceable slots, from zero through population size
     * @throws NullPointerException if population is null or contains a null member
     * @throws IllegalStateException if not configured or an operator returns invalid offspring
     * @throws IllegalArgumentException if offspringCount is outside the allowed range or genome validation fails
     */
    public void apply(Population population, int generation, int maxGenerations, int offspringCount) {
        Objects.requireNonNull(population, "Population must not be null.");
        if (!configured) {
            throw new IllegalStateException("Recombination must be configured before use.");
        }
        if (offspringCount < 0 || offspringCount > population.size()) {
            throw new IllegalArgumentException("Offspring count must be between zero and population size.");
        }
        validatePopulation(population);
        RandomGenerator random = randomSource.get();
        applyCrossover(population, offspringCount, random);
        applyMutation(population, offspringCount, random);
    }
}
