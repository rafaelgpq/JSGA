package com.rafaelgpq.jsga.optimization.problems;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Shared, package-private loops for integer-assignment consumers. Inputs are assumed to be validated
 * by the caller. RNG methods, call order and bounds match the legacy consumers exactly:
 * initialization draws {@code nextInt(bound)} once per gene; uniform crossover draws {@code nextBoolean}
 * once per gene (true selects the first parent); per-position mutation draws {@code nextDouble} once per
 * gene and {@code nextInt(bound)} only when that draw is below the rate.
 */
final class IntegerAssignmentOperators {

    private IntegerAssignmentOperators() {
    }

    static List<Integer> randomAssignment(int length, int bound, Random random) {
        List<Integer> values = new ArrayList<>(length);
        for (int i = 0; i < length; i++) values.add(random.nextInt(bound));
        return List.copyOf(values);
    }

    static List<Integer> uniformCrossover(List<Integer> first, List<Integer> second, Random random) {
        List<Integer> child = new ArrayList<>(first.size());
        for (int i = 0; i < first.size(); i++) child.add(random.nextBoolean() ? first.get(i) : second.get(i));
        return List.copyOf(child);
    }

    static List<Integer> perPositionMutation(List<Integer> assignment, int bound, double rate, Random random) {
        List<Integer> child = new ArrayList<>(assignment);
        for (int i = 0; i < child.size(); i++) {
            if (random.nextDouble() < rate) child.set(i, random.nextInt(bound));
        }
        return List.copyOf(child);
    }
}
