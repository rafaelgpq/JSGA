package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.evaluation.FitnessEvaluator;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import com.rafaelgpq.jsga.model.SimplePopulation;
import com.rafaelgpq.jsga.problem.Problem;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.recombine.crossover.Crossover;
import com.rafaelgpq.jsga.recombine.mutation.Mutation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * Runs one packed-binary generation of parent-based deterministic crowding with random mating.
 * Replacement stays within each mating pair. Consensus replacement, probabilistic
 * crowding and island migration are separate algorithms.
 */
public final class DeterministicCrowding {
    private DeterministicCrowding() {
    }

    /**
     * @param survivors caller-owned population in original parent-slot order
     * @param evaluations number of direct child objective evaluations
     */
    public record Result(Population survivors, int evaluations) {
    }

    /**
     * Shuffles slot indices once, using descending Fisher–Yates bounds from the population size
     * through two. Adjacent shuffled slots form mating pairs. For each pair, consume one
     * {@code nextDouble()} gate even at rates zero and one, apply crossover when the draw is
     * strictly below the rate, then mutate child one and child two in order. Evaluate both
     * children in that order, including unchanged offspring. Matching and competition draw
     * no randomness. An odd final slot survives with its cache and genome bytes intact.
     *
     * <p>Parents must be clean, with finite raw and current fitness and a common positive
     * logical length. Pass operators configured to use {@code random} for any internal draws.
     * The objective must score logical loci by minimization. The offspring evaluator has no
     * scaling or statistics side effects. Logical Hamming matching ignores padding. A tie
     * between assignments uses direct pairing, and an equal raw score retains the parent.
     * Repeated input references are separate mating slots and are copied independently.
     *
     * @param parents evaluated input population
     * @param crossover two-child packed crossover
     * @param crossoverRate probability of applying crossover to a pair
     * @param mutation packed mutation applied once to each child, using its own rate contract
     * @param objective packed minimization problem
     * @param random caller-owned run generator for pairing, gates, and operator draws
     * @return detached packed survivors and direct evaluation count
     * @throws IllegalArgumentException for invalid lengths, rates, parent caches or objective scores
     * @throws IllegalStateException if crossover fails to produce exactly two children
     * @throws NullPointerException for missing inputs, parents or offspring
     */
    public static Result evolve(Population parents, Crossover crossover, double crossoverRate,
                                Mutation mutation, Problem objective, RandomGenerator random) {
        Objects.requireNonNull(parents, "Parent population must not be null.");
        Objects.requireNonNull(crossover, "Crossover must not be null.");
        Objects.requireNonNull(mutation, "Mutation must not be null.");
        Objects.requireNonNull(objective, "Objective must not be null.");
        Objects.requireNonNull(random, "Run RNG must not be null.");
        GeneticOperatorSupport.requireProbability("Crossover rate", crossoverRate);
        int size = parents.size();
        if (size == 0) {
            throw new IllegalArgumentException("Parent population must not be empty.");
        }
        int length = Objects.requireNonNull(parents.get(0), "Parent must not be null.").getGeneLength();
        GeneticOperatorSupport.requireGeneLength(length);
        List<Individual> survivors = new ArrayList<>(size);
        for (int slot = 0; slot < size; slot++) {
            Individual parent = copyPacked(parents.get(slot), length);
            if (parent.needsEvaluation() || !Double.isFinite(parent.getRawFitness())
                    || !Double.isFinite(parent.getFitness())) {
                throw new IllegalArgumentException("Parent at slot " + slot + " must have finite evaluated fitness.");
            }
            survivors.add(parent);
        }

        int[] order = IntStream.range(0, size).toArray();
        for (int i = size - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int slot = order[i];
            order[i] = order[j];
            order[j] = slot;
        }
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> objective.evaluate(gene.clone(), length), null);
        int evaluations = 0;
        for (int i = 0; i + 1 < size; i += 2) {
            int firstSlot = order[i];
            int secondSlot = order[i + 1];
            Individual firstParent = survivors.get(firstSlot);
            Individual secondParent = survivors.get(secondSlot);
            Individual[] offspring = random.nextDouble() < crossoverRate
                    ? crossover.crossover(firstParent.clone(), secondParent.clone())
                    : new Individual[]{firstParent, secondParent};
            if (offspring == null || offspring.length != 2) {
                throw new IllegalStateException("Crossover must return exactly two offspring.");
            }
            // Copy both siblings before either mutation, and own each result before the next call.
            Individual firstInput = copyPacked(offspring[0], length);
            Individual secondInput = copyPacked(offspring[1], length);
            Individual firstChild = copyPacked(mutation.mutate(firstInput), length);
            Individual secondChild = copyPacked(mutation.mutate(secondInput), length);
            firstChild.setNeedsEvaluation(true);
            secondChild.setNeedsEvaluation(true);
            evaluations += evaluator.evaluate(new SimplePopulation(List.of(firstChild, secondChild)));

            long direct = distance(firstParent, firstChild, length) + distance(secondParent, secondChild, length);
            long crossed = distance(firstParent, secondChild, length) + distance(secondParent, firstChild, length);
            if (crossed < direct) {
                Individual child = firstChild;
                firstChild = secondChild;
                secondChild = child;
            }
            if (firstChild.getRawFitness() < firstParent.getRawFitness()) {
                survivors.set(firstSlot, firstChild);
            }
            if (secondChild.getRawFitness() < secondParent.getRawFitness()) {
                survivors.set(secondSlot, secondChild);
            }
        }
        return new Result(new SimplePopulation(survivors), evaluations);
    }

    private static Individual copyPacked(Individual original, int length) {
        Objects.requireNonNull(original, "Packed individual must not be null.");
        byte[] gene = original.getGene();
        if (original.getGeneLength() != length || gene == null || gene.length != (length + 7L) / Byte.SIZE) {
            throw new IllegalArgumentException("Packed individual must match the population genome length and shape.");
        }
        Individual copy = new SimpleIndividual(gene.clone(), length);
        copy.setFitness(original.getFitness());
        copy.setRawFitness(original.getRawFitness());
        copy.setNeedsEvaluation(original.needsEvaluation());
        return copy;
    }

    private static long distance(Individual parent, Individual child, int length) {
        byte[] first = parent.getGene();
        byte[] second = child.getGene();
        int last = first.length - 1;
        long distance = 0;
        for (int i = 0; i < last; i++) {
            distance += Integer.bitCount((first[i] ^ second[i]) & 0xff);
        }
        int slop = length % Byte.SIZE;
        int mask = slop == 0 ? 0xff : (1 << slop) - 1;
        return distance + Integer.bitCount((first[last] ^ second[last]) & mask);
    }
}
