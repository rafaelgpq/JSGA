package com.rafaelgpq.jsga.optimization.replacement;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Generational policy retaining E best evaluated parent slots then N-E children in creation order. E defaults to one and must be smaller than N. The single-elite case uses a linear scan; larger elite sets use stable ranking. Ties retain original parent order, including signed zeros. Offspring are admitted regardless of their scores: this is not best-N selection from the combined population. No random draws or evaluations occur.
 * @param <S> immutable solution representation
 */
public final class GenerationalReplacement<S> implements ReplacementPolicy<S> {
    /**
     * Number of parent slots retained each cycle; zero means complete replacement.
     */
    private final int eliteCount;

    /**
     * Creates the default policy with exactly one retained elite parent.
     */
    public GenerationalReplacement() {
        this(1);
    }

    /**
     * Sets the number of retained slots. Validation against population size occurs when planning or replacing.
     * @param eliteCount nonnegative number of elites
     * @throws IllegalArgumentException if eliteCount is negative
     */
    public GenerationalReplacement(int eliteCount) {
        if (eliteCount < 0) {
            throw new IllegalArgumentException("Elite count must not be negative.");
        }
        this.eliteCount = eliteCount;
    }

    /**
     * Returns the configured elite count, which is not a count of unique genomes.
     * @return nonnegative retained-parent count
     */
    public int getEliteCount() { return eliteCount; }

    /**
     * Computes N-E, the exact positive child count used for evaluation-budget admission.
     * @param populationSize N, at least two
     * @return number of children needed for one complete cycle
     * @throws IllegalArgumentException if N is below two or E is at least N
     */
    @Override
    public int offspringCount(int populationSize) {
        if (populationSize < 2) {
            throw new IllegalArgumentException("Population size must be at least two.");
        }
        if (eliteCount >= populationSize) {
            throw new IllegalArgumentException("Elite count must be smaller than population size.");
        }
        return populationSize - eliteCount;
    }

    /**
     * Copies input list structures; keeps E best parents by direction with stable ties then all children in original creation order. Returned wrappers and immutable solutions are retained by identity. No input list is changed, no random draws occur and no evaluation is performed.
     * @param parents nonnull evaluated parent slots in population order
     * @param offspring exactly N-E evaluated child slots
     * @param direction nonnull objective comparison direction
     * @param random required nonnull run RNG, unused
     * @return unmodifiable N-slot survivor list
     * @throws NullPointerException if an argument or slot is null
     * @throws IllegalArgumentException if the parent size or elite count is invalid, or child count differs from N-E
     */
    @Override
    public List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents,
                                             List<EvaluatedSolution<S>> offspring,
                                             ObjectiveDirection direction, Random random) {
        Objects.requireNonNull(parents, "Parent population must not be null.");
        Objects.requireNonNull(offspring, "Offspring population must not be null.");
        Objects.requireNonNull(direction, "Objective direction must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        List<EvaluatedSolution<S>> parentSnapshot = List.copyOf(parents);
        List<EvaluatedSolution<S>> offspringSnapshot = List.copyOf(offspring);
        int expected = offspringCount(parentSnapshot.size());
        if (offspringSnapshot.size() != expected) {
            throw new IllegalArgumentException("Offspring count must equal population size minus elite count.");
        }
        List<EvaluatedSolution<S>> survivors = new ArrayList<>(parentSnapshot.size());
        if (eliteCount == 1) {
            // Preserve a linear scan for the default one-elite case and keep first-on-tie semantics.
            EvaluatedSolution<S> best = parentSnapshot.get(0);
            for (int i = 1; i < parentSnapshot.size(); i++) {
                EvaluatedSolution<S> candidate = parentSnapshot.get(i);
                if (direction.isBetter(candidate.fitness(), best.fitness())) best = candidate;
            }
            survivors.add(best);
        } else if (eliteCount > 1) {
            List<EvaluatedSolution<S>> ranked = new ArrayList<>(parentSnapshot);
            ranked.sort((a, b) -> {
                if (direction.isBetter(a.fitness(), b.fitness())) return -1;
                if (direction.isBetter(b.fitness(), a.fitness())) return 1;
                return 0;
            });
            survivors.addAll(ranked.subList(0, eliteCount));
        }
        survivors.addAll(offspringSnapshot);
        return List.copyOf(survivors);
    }
}
