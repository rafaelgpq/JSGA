package com.rafaelgpq.jsga.optimization.problems;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Shared package-private loops for list-based bounded integer representations. Consumers validate dimensions and domains. Preserves legacy RNG call order: one bounded integer per initialized locus, one Boolean per crossover locus, one double per mutation locus and one bounded integer only after a successful mutation gate. No feasibility repair or evaluation is performed.
 */
final class IntegerAssignmentOperators {

    /**
     * Prevents construction of this stateless utility class.
     */
    private IntegerAssignmentOperators() {
    }

    /**
     * Builds a list by drawing one integer from zero through bound minus one per locus.
     * @param length number of loci
     * @param bound exclusive positive identifier bound
     * @param random caller-owned random source
     * @return unmodifiable assignment
     */
    static List<Integer> randomAssignment(int length, int bound, Random random) {
        List<Integer> values = new ArrayList<>(length);
        for (int i = 0; i < length; i++) values.add(random.nextInt(bound));
        return List.copyOf(values);
    }

    /**
     * Selects the first parent when the Boolean draw is true, otherwise the second, once per locus. Assumes equal-length valid inputs.
     * @param first first parent
     * @param second second parent
     * @param random caller-owned random source
     * @return unmodifiable child without parent mutation
     */
    static List<Integer> uniformCrossover(List<Integer> first, List<Integer> second, Random random) {
        List<Integer> child = new ArrayList<>(first.size());
        for (int i = 0; i < first.size(); i++) child.add(random.nextBoolean() ? first.get(i) : second.get(i));
        return List.copyOf(child);
    }

    /**
     * Copies the assignment and draws once per locus even at rate zero or one; on a successful gate samples a legal identifier which may equal the original.
     * @param assignment valid parent
     * @param bound exclusive positive identifier bound
     * @param rate expected per-locus probability in [0, 1], not validated here
     * @param random caller-owned random source
     * @return unmodifiable mutated assignment
     */
    static List<Integer> perPositionMutation(List<Integer> assignment, int bound, double rate, Random random) {
        List<Integer> child = new ArrayList<>(assignment);
        for (int i = 0; i < child.size(); i++) {
            if (random.nextDouble() < rate) child.set(i, random.nextInt(bound));
        }
        return List.copyOf(child);
    }
}
