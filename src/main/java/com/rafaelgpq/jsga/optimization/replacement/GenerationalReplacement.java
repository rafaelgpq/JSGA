package com.rafaelgpq.jsga.optimization.replacement;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Keeps the best E parent slots, then all N-E offspring slots in supplied order.
 * E defaults to one and must be in [0, N). Parent-score ties, including signed
 * zeros, retain parent order. Offspring are not sorted or compared for survival:
 * worse children still replace nonelite parents. This is generational replacement,
 * not best-N selection from the combined parents and offspring.
 *
 * <p>Inputs are structurally copied and the returned list is unmodifiable, but
 * evaluated wrappers and their solutions are retained by reference. No evaluation
 * or random draw is performed. Runner wiring is separate from this standalone API.
 */
public final class GenerationalReplacement<S> implements ReplacementPolicy<S> {
    private final int eliteCount;

    public GenerationalReplacement() {
        this(1);
    }

    public GenerationalReplacement(int eliteCount) {
        if (eliteCount < 0) {
            throw new IllegalArgumentException("Elite count must not be negative.");
        }
        this.eliteCount = eliteCount;
    }

    public int getEliteCount() { return eliteCount; }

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
