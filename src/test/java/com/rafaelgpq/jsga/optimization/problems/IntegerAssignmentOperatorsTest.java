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

class IntegerAssignmentOperatorsTest {

    /** Returns scripted values per method and records every call with its bound, in order. */
    private static final class ScriptedRandom extends Random {
        final List<String> calls = new ArrayList<>();
        private final Deque<Integer> ints = new ArrayDeque<>();
        private final Deque<Boolean> bools = new ArrayDeque<>();
        private final Deque<Double> doubles = new ArrayDeque<>();

        ScriptedRandom() {
            super(0L);
        }

        ScriptedRandom scriptInts(int... values) {
            for (int v : values) ints.add(v);
            return this;
        }

        ScriptedRandom bools(boolean... values) {
            for (boolean v : values) bools.add(v);
            return this;
        }

        ScriptedRandom doubles(double... values) {
            for (double v : values) doubles.add(v);
            return this;
        }

        @Override
        public int nextInt(int bound) {
            calls.add("int:" + bound);
            return take(ints, "nextInt");
        }

        @Override
        public boolean nextBoolean() {
            calls.add("bool");
            return take(bools, "nextBoolean");
        }

        @Override
        public double nextDouble() {
            calls.add("double");
            return take(doubles, "nextDouble");
        }

        private static <T> T take(Deque<T> queue, String method) {
            if (queue.isEmpty()) {
                throw new AssertionError("Unscripted " + method + " draw");
            }
            return queue.poll();
        }

        void assertExhausted() {
            assertTrue(ints.isEmpty() && bools.isEmpty() && doubles.isEmpty(), "unconsumed scripted draws");
        }
    }

    @Test
    void randomAssignmentDrawsNextIntOncePerGeneWithTheGivenBound() {
        ScriptedRandom random = new ScriptedRandom().scriptInts(3, 0, 2);

        List<Integer> values = IntegerAssignmentOperators.randomAssignment(3, 4, random);

        assertEquals(List.of(3, 0, 2), values);
        assertEquals(List.of("int:4", "int:4", "int:4"), random.calls);
        random.assertExhausted();
    }

    @Test
    void randomAssignmentHandlesEndpointsRepeatsAndSingletons() {
        ScriptedRandom endpoints = new ScriptedRandom().scriptInts(0, 3, 0, 3);
        assertEquals(List.of(0, 3, 0, 3), IntegerAssignmentOperators.randomAssignment(4, 4, endpoints));
        endpoints.assertExhausted();

        ScriptedRandom singleton = new ScriptedRandom().scriptInts(1);
        assertEquals(List.of(1), IntegerAssignmentOperators.randomAssignment(1, 2, singleton));
        assertEquals(List.of("int:2"), singleton.calls);
    }

    @Test
    void randomAssignmentWithZeroLengthDrawsNothing() {
        ScriptedRandom random = new ScriptedRandom();

        assertEquals(List.of(), IntegerAssignmentOperators.randomAssignment(0, 4, random));
        assertTrue(random.calls.isEmpty());
    }

    @Test
    void uniformCrossoverSelectsFirstParentOnTrueAndSecondOnFalse() {
        ScriptedRandom random = new ScriptedRandom().bools(true, false, true);

        List<Integer> child = IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 2, 3), List.of(4, 5, 6), random);

        assertEquals(List.of(1, 5, 3), child);
        assertEquals(List.of("bool", "bool", "bool"), random.calls);
        random.assertExhausted();
    }

    @Test
    void uniformCrossoverWithAllTrueOrAllFalseCopiesOneParent() {
        assertEquals(List.of(1, 2), IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 2), List.of(3, 4), new ScriptedRandom().bools(true, true)));
        assertEquals(List.of(3, 4), IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 2), List.of(3, 4), new ScriptedRandom().bools(false, false)));
    }

    @Test
    void uniformCrossoverWithEqualParentsReturnsThatAssignment() {
        ScriptedRandom random = new ScriptedRandom().bools(false, true, false);

        assertEquals(List.of(2, 2, 2), IntegerAssignmentOperators.uniformCrossover(
                List.of(2, 2, 2), List.of(2, 2, 2), random));
    }

    @Test
    void mutationWithZeroRateDrawsDoubleOnlyAndLeavesValuesUnchanged() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.5, 0.999);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(1, 2, 3), 4, 0.0, random);

        assertEquals(List.of(1, 2, 3), child);
        assertEquals(List.of("double", "double", "double"), random.calls);
        random.assertExhausted();
    }

    @Test
    void mutationWithRateOneDrawsIntForEveryGene() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.5, 0.999).scriptInts(3, 0, 1);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(1, 2, 3), 4, 1.0, random);

        assertEquals(List.of(3, 0, 1), child);
        assertEquals(List.of("double", "int:4", "double", "int:4", "double", "int:4"), random.calls);
        random.assertExhausted();
    }

    @Test
    void mutationThresholdIsStrictlyLessThanRate() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.4999, 0.5, 0.9).scriptInts(0);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(1, 2, 3), 4, 0.5, random);

        assertEquals(List.of(0, 2, 3), child);
        assertEquals(List.of("double", "int:4", "double", "double"), random.calls);
        random.assertExhausted();
    }

    @Test
    void mutationMayRedrawTheSameValueAndStillConsumesOneIntDraw() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0).scriptInts(2);

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(List.of(2), 4, 0.5, random);

        assertEquals(List.of(2), child);
        assertEquals(List.of("double", "int:4"), random.calls);
    }

    @Test
    void mutationDoesNotModifyTheInputAndReturnsAnImmutableIndependentList() {
        List<Integer> input = new ArrayList<>(List.of(1, 2, 3));

        List<Integer> child = IntegerAssignmentOperators.perPositionMutation(
                input, 4, 0.0, new ScriptedRandom().doubles(0.1, 0.1, 0.1));
        input.set(0, 9);

        assertEquals(List.of(1, 2, 3), child);
        assertThrows(UnsupportedOperationException.class, () -> child.set(0, 0));
    }

    @Test
    void crossoverAndInitializationReturnImmutableResults() {
        List<Integer> random = IntegerAssignmentOperators.randomAssignment(2, 4, new ScriptedRandom().scriptInts(1, 2));
        List<Integer> crossed = IntegerAssignmentOperators.uniformCrossover(
                List.of(1, 1), List.of(2, 2), new ScriptedRandom().bools(true, false));

        assertThrows(UnsupportedOperationException.class, () -> random.add(0));
        assertThrows(UnsupportedOperationException.class, () -> crossed.add(0));
    }

    @Test
    void helperIsANonInstantiableUtilityClass() throws ReflectiveOperationException {
        assertFalse(Modifier.isPublic(IntegerAssignmentOperators.class.getModifiers()));
        Constructor<IntegerAssignmentOperators> constructor = IntegerAssignmentOperators.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(constructor.getModifiers()));
        constructor.setAccessible(true);
        assertEquals(IntegerAssignmentOperators.class, constructor.newInstance().getClass());
    }
}
