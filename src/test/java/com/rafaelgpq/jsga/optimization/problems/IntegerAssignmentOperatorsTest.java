package com.rafaelgpq.jsga.optimization.problems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Deterministic tests for list-based bounded integer initialization, uniform crossover and mutation. Uses a strict scripted random source to verify call order, exact probability boundaries and immutable output contracts.
 */
class IntegerAssignmentOperatorsTest {

    /**
     * Strict test double with separate FIFO queues for bounded integers, Booleans and doubles, and an ordered method trace; scripted values are not independently range-checked by the double.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Ordered call trace, including the requested bound for integer draws.
         */
        final List<String> calls = new ArrayList<>();
        /**
         * FIFO of scripted bounded integer return values.
         */
        private final Deque<Integer> ints = new ArrayDeque<>();
        /**
         * FIFO of scripted Boolean return values.
         */
        private final Deque<Boolean> bools = new ArrayDeque<>();
        /**
         * FIFO of scripted uniform-double return values.
         */
        private final Deque<Double> doubles = new ArrayDeque<>();

        /**
         * Initializes the inherited Random with seed zero; the overridden draw methods consume their explicit scripts instead.
         */
        ScriptedRandom() {
            super(0L);
        }

        /**
         * Appends supplied integer results in order.
         * @param values next scripted integer returns
         * @return this fixture for chaining
         */
        ScriptedRandom scriptInts(int... values) {
            for (int v : values) ints.add(v);
            return this;
        }

        /**
         * Appends supplied Boolean results in order.
         * @param values next scripted Boolean returns
         * @return this fixture for chaining
         */
        ScriptedRandom bools(boolean... values) {
            for (boolean v : values) bools.add(v);
            return this;
        }

        /**
         * Appends supplied double results in order.
         * @param values next scripted uniform returns
         * @return this fixture for chaining
         */
        ScriptedRandom doubles(double... values) {
            for (double v : values) doubles.add(v);
            return this;
        }

        /**
         * Records the requested bound and returns the next scripted integer without enforcing the bound.
         * @param bound requested exclusive upper bound
         * @return scripted integer
         * @throws AssertionError if no integer is scripted
         */
        @Override
        public int nextInt(int bound) {
            calls.add("int:" + bound);
            return take(ints, "nextInt");
        }

        /**
         * Records a Boolean draw and consumes its next scripted result.
         * @return scripted Boolean
         * @throws AssertionError if no Boolean is scripted
         */
        @Override
        public boolean nextBoolean() {
            calls.add("bool");
            return take(bools, "nextBoolean");
        }

        /**
         * Records a uniform draw and consumes its next scripted result.
         * @return scripted double
         * @throws AssertionError if no double is scripted
         */
        @Override
        public double nextDouble() {
            calls.add("double");
            return take(doubles, "nextDouble");
        }

        /**
         * Consumes the next value from the selected queue, failing explicitly if it is empty.
         * @param <T> scripted result type
         * @param queue method-specific FIFO
         * @param method diagnostic method name
         * @return next scripted value
         * @throws AssertionError for an unscripted draw
         */
        private static <T> T take(Deque<T> queue, String method) {
            if (queue.isEmpty()) {
                throw new AssertionError("Unscripted " + method + " draw");
            }
            return queue.poll();
        }

        /**
         * Requires all three queues to be empty, detecting unused scripted values.
         */
        void assertExhausted() {
            assertTrue(ints.isEmpty() && bools.isEmpty() && doubles.isEmpty(), "unconsumed scripted draws");
        }
    }

    /**
     * Requires three initialization draws with exclusive bound four, returning exactly 3, 0, 2 and exhausting the script.
     */
    @Test
    void randomAssignmentDrawsNextIntOncePerGeneWithTheGivenBound() {
        ScriptedRandom random = new ScriptedRandom().scriptInts(3, 0, 2);

        List<Integer> values = IntegerAssignmentOperators.randomAssignment(3, 4, random);

        assertEquals(List.of(3, 0, 2), values);
        assertEquals(List.of("int:4", "int:4", "int:4"), random.calls);
        random.assertExhausted();
    }

    /**
     * Checks repeated endpoint values zero and three, and singleton initialization with one draw of bound two.
     */
    @Test
    void randomAssignmentHandlesEndpointsRepeatsAndSingletons() {
        ScriptedRandom endpoints = new ScriptedRandom().scriptInts(0, 3, 0, 3);
        assertEquals(List.of(0, 3, 0, 3), IntegerAssignmentOperators.randomAssignment(4, 4, endpoints));
        endpoints.assertExhausted();

        ScriptedRandom singleton = new ScriptedRandom().scriptInts(1);
        assertEquals(List.of(1), IntegerAssignmentOperators.randomAssignment(1, 2, singleton));
        assertEquals(List.of("int:2"), singleton.calls);
    }

    /**
     * Requires zero-length initialization to return an empty list and perform no random calls.
     */
    @Test
    void randomAssignmentWithZeroLengthDrawsNothing() {
        ScriptedRandom random = new ScriptedRandom();

        assertEquals(List.of(), IntegerAssignmentOperators.randomAssignment(0, 4, random));
        assertTrue(random.calls.isEmpty());
    }

    /**
     * Uses true, false, true gates to select the first, second and first parent loci, yielding 1, 5, 3 with exactly three Boolean draws.
     */
    @Test
    void uniformCrossoverSelectsFirstParentOnTrueAndSecondOnFalse() {
        ScriptedRandom random = new ScriptedRandom().bools(true, false, true);

        List<Integer> child = IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 2, 3), List.of(4, 5, 6), random);

        assertEquals(List.of(1, 5, 3), child);
        assertEquals(List.of("bool", "bool", "bool"), random.calls);
        random.assertExhausted();
    }

    /**
     * Checks that all-true and all-false Boolean scripts reproduce the corresponding entire parent assignment.
     */
    @Test
    void uniformCrossoverWithAllTrueOrAllFalseCopiesOneParent() {
        assertEquals(List.of(1, 2), IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 2), List.of(3, 4), new ScriptedRandom().bools(true, true)));
        assertEquals(List.of(3, 4), IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 2), List.of(3, 4), new ScriptedRandom().bools(false, false)));
    }

    /**
     * Uses identical parents and mixed gates; requires the resulting values to remain 2, 2, 2.
     */
    @Test
    void uniformCrossoverWithEqualParentsReturnsThatAssignment() {
        ScriptedRandom random = new ScriptedRandom().bools(false, true, false);

        assertEquals(List.of(2, 2, 2), IntegerAssignmentOperators.uniformCrossover(
                List.of(2, 2, 2), List.of(2, 2, 2), random));
    }

    /**
     * Requires rate zero to consume one uniform gate per position but no bounded-integer draw, retaining 1, 2, 3 and exhausting the script.
     */
    @Test
    void mutationWithZeroRateDrawsDoubleOnlyAndLeavesValuesUnchanged() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.5, 0.999);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(1, 2, 3), 4, 0.0, random);

        assertEquals(List.of(1, 2, 3), child);
        assertEquals(List.of("double", "double", "double"), random.calls);
        random.assertExhausted();
    }

    /**
     * Requires rate one to consume alternating uniform and bound-four integer draws at every locus and produce 3, 0, 1.
     */
    @Test
    void mutationWithRateOneDrawsIntForEveryGene() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.5, 0.999).scriptInts(3, 0, 1);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(1, 2, 3), 4, 1.0, random);

        assertEquals(List.of(3, 0, 1), child);
        assertEquals(List.of("double", "int:4", "double", "int:4", "double", "int:4"), random.calls);
        random.assertExhausted();
    }

    /**
     * Uses gates 0.4999, 0.5 and 0.9 at rate 0.5; only the first mutates, establishing strict comparison and exact draw order.
     */
    @Test
    void mutationThresholdIsStrictlyLessThanRate() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.4999, 0.5, 0.9).scriptInts(0);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(1, 2, 3), 4, 0.5, random);

        assertEquals(List.of(0, 2, 3), child);
        assertEquals(List.of("double", "int:4", "double", "double"), random.calls);
        random.assertExhausted();
    }

    /**
     * Allows mutation to redraw the original value two, consuming one gate and one bound-four integer despite no visible change.
     */
    @Test
    void mutationMayRedrawTheSameValueAndStillConsumesOneIntDraw() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0).scriptInts(2);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(2), 4, 0.5, random);

        assertEquals(List.of(2), child);
        assertEquals(List.of("double", "int:4"), random.calls);
    }

    /**
     * Checks an unchanged result at rate zero, independence from later input-list changes and rejection of output mutation.
     */
    @Test
    void mutationDoesNotModifyTheInputAndReturnsAnImmutableIndependentList() {
        List<Integer> input = new ArrayList<>(List.of(1, 2, 3));

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(
                input, 4, 0.0, new ScriptedRandom().doubles(0.1, 0.1, 0.1));
        input.set(0, 9);

        assertEquals(List.of(1, 2, 3), child);
        assertThrows(UnsupportedOperationException.class, () -> child.set(0, 0));
    }

    /**
     * Requires initialization and crossover results to reject structural modification by adding an item.
     */
    @Test
    void crossoverAndInitializationReturnImmutableResults() {
        List<Integer> random = IntegerAssignmentOperators.randomAssignment(2, 4, new ScriptedRandom().scriptInts(1, 2));
        List<Integer> crossed = IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 1), List.of(2, 2), new ScriptedRandom().bools(true, false));

        assertThrows(UnsupportedOperationException.class, () -> random.add(0));
        assertThrows(UnsupportedOperationException.class, () -> crossed.add(0));
    }

    /**
     * Checks package-private utility visibility and a private constructor; reflective access can still instantiate it, so ordinary Java access rather than absolute impossibility is enforced.
     * @throws ReflectiveOperationException if reflective inspection or construction fails
     */
    @Test
    void helperIsANonInstantiableUtilityClass() throws ReflectiveOperationException {
        assertFalse(Modifier.isPublic(IntegerAssignmentOperators.class.getModifiers()));
        Constructor<IntegerAssignmentOperators> constructor = IntegerAssignmentOperators.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(constructor.getModifiers()));
        constructor.setAccessible(true);
        assertEquals(IntegerAssignmentOperators.class, constructor.newInstance().getClass());
    }
}
