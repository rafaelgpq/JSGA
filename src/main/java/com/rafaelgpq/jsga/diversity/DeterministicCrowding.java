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
 * One generation of parent-based deterministic crowding for packed binary minimization. Random mating forms disjoint pairs; offspring are matched to parents by minimum total logical Hamming distance, then compete on raw objective score. Unlike consensus crowding, this policy does not replace arbitrary similar members with immigrants. It is distinct from probabilistic crowding and persistent island migration.
 */
public final class DeterministicCrowding {
    /**
     * Prevents instantiation of the stateless algorithm utility.
     */
    private DeterministicCrowding() {
    }

    /**
     * Result containing detached survivor slots in original parent order and the count of direct child objective calls. The record does not make its mutable population immutable.
     * @param survivors caller-owned population
     * @param evaluations count of directly evaluated children
     */
    public record Result(Population survivors, int evaluations) {
    }

    /**
     * Requires a nonempty population with common positive logical length, finite raw and current scores and clean evaluation state. Copies each slot independently before shuffling indices with descending Fisher-Yates bounds. Adjacent shuffled indices form pairs; one uniform crossover gate is drawn per pair, including endpoint rates. Mutation and objective calls occur in child order, even for unchanged offspring. Operators must share the caller's generator if their internal draws are to belong to the same run stream. Both siblings and mutation outputs are copied before subsequent operator calls. Each objective receives a cloned genome. Chooses crossed matching only when its total logical Hamming distance is strictly smaller than direct matching; ties retain direct matching. A child replaces its assigned parent only on strict raw-fitness improvement. Matching and competition consume no random draws. An odd unpaired slot remains a detached copy with cached scores and padding intact.
     * @param parents evaluated packed population
     * @param crossover operator returning exactly two offspring when invoked
     * @param crossoverRate finite pair-level probability in [0, 1]
     * @param mutation operator applied once per child
     * @param objective raw minimization objective
     * @param random generator for shuffle and crossover gates
     * @return detached survivors and direct child evaluation count (two per complete pair on success)
     * @throws IllegalArgumentException for invalid probability, genome shape, parent fitness or nonfinite child score
     * @throws IllegalStateException if crossover does not return exactly two children
     * @throws NullPointerException for missing required inputs or members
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

    /**
     * Validates logical length and exact storage size, then copies genome bytes and both cached scores and dirty flag into a fresh SimpleIndividual. Preserves padding rather than normalizing it.
     * @param original packed individual to copy
     * @param length expected logical genome length
     * @return independent mutable individual
     * @throws NullPointerException if original is null
     * @throws IllegalArgumentException if length or storage shape differs
     */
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

    /**
     * Counts differing logical bits using XOR and bit counts, masking the final byte so padding cannot affect matching. The long result also permits summing pair distances without int overflow.
     * @param parent first packed genome
     * @param child second packed genome
     * @param length common positive logical bit length
     * @return logical Hamming distance
     */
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
