package com.rafaelgpq.jsga.optimization.problems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rafaelgpq.jsga.optimization.problems.GraphColoringProblem.Edge;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Characterizes legacy graph and packing integer operators with strict scripted random draws, immutable results, independent objective oracles and explicit stopping limitations.
 */
class IntegerAssignmentOperatorCharacterizationTest {

    // ---------------------------------------------------------------- scripted random

    /**
     * Scripted Random fixture rejects incorrect draw kinds, bounds, unexpected methods and exhausted queues.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Integer draw kind.
         */
        private static final int INT = 0;
        /**
         * Boolean draw kind.
         */
        private static final int BOOL = 1;
        /**
         * Double draw kind.
         */
        private static final int DOUBLE = 2;

        /**
         * FIFO queue containing draw kind, bound and value.
         */
        private final Deque<Object[]> draws = new ArrayDeque<>();

        /**
         * Initializes the fixture with an otherwise unused zero seed.
         */
        ScriptedRandom() {
            super(0L);
        }

        /**
         * Queues a bounded integer draw.
         * @param bound expected exclusive bound
         * @param value prescribed integer
         * @return this fixture
         */
        ScriptedRandom nextIntDraw(int bound, int value) {
            draws.add(new Object[] {INT, bound, value});
            return this;
        }

        /**
         * Queues a boolean draw.
         * @param value prescribed boolean
         * @return this fixture
         */
        ScriptedRandom nextBooleanDraw(boolean value) {
            draws.add(new Object[] {BOOL, 0, value});
            return this;
        }

        /**
         * Queues a double draw.
         * @param value prescribed value
         * @return this fixture
         */
        ScriptedRandom nextDoubleDraw(double value) {
            draws.add(new Object[] {DOUBLE, 0, value});
            return this;
        }

        /**
         * Consumes an integer entry and verifies the exact bound.
         * @param bound exclusive bound
         * @return prescribed integer
         */
        @Override
        public int nextInt(int bound) {
            Object[] next = pop(INT, "nextInt(" + bound + ")");
            assertEquals(next[1], bound, "nextInt bound");
            return (Integer) next[2];
        }

        /**
         * Consumes the next boolean entry.
         * @return prescribed boolean
         */
        @Override
        public boolean nextBoolean() {
            return (Boolean) pop(BOOL, "nextBoolean()")[2];
        }

        /**
         * Consumes the next double entry.
         * @return prescribed value
         */
        @Override
        public double nextDouble() {
            return (Double) pop(DOUBLE, "nextDouble()")[2];
        }

        /**
         * Rejects unbounded integer calls.
         * @return never returns
         */
        @Override
        public int nextInt() {
            throw new AssertionError("unexpected nextInt()");
        }

        /**
         * Rejects long calls.
         * @return never returns
         */
        @Override
        public long nextLong() {
            throw new AssertionError("unexpected nextLong()");
        }

        /**
         * Rejects float calls.
         * @return never returns
         */
        @Override
        public float nextFloat() {
            throw new AssertionError("unexpected nextFloat()");
        }

        /**
         * Rejects Gaussian calls.
         * @return never returns
         */
        @Override
        public double nextGaussian() {
            throw new AssertionError("unexpected nextGaussian()");
        }

        /**
         * Rejects byte filling.
         * @param bytes unused array
         */
        @Override
        public void nextBytes(byte[] bytes) {
            throw new AssertionError("unexpected nextBytes()");
        }

        /**
         * Rejects origin-bound integer calls.
         * @param origin unused lower bound
         * @param bound unused upper bound
         * @return never returns
         */
        @Override
        public int nextInt(int origin, int bound) {
            throw new AssertionError("unexpected nextInt(origin, bound)");
        }

        /**
         * Requires no unconsumed scripted draws.
         */
        void assertExhausted() {
            assertTrue(draws.isEmpty(), "unused scripted draws: " + draws.size());
        }

        /**
         * Removes the next entry and verifies the draw kind; fails on exhaustion.
         * @param kind expected kind
         * @param call diagnostic call name
         * @return draw entry
         */
        private Object[] pop(int kind, String call) {
            Object[] next = draws.poll();
            if (next == null) {
                throw new AssertionError("unexpected " + call + " with no scripted draws left");
            }
            assertEquals(kind, next[0], "draw kind for " + call);
            return next;
        }
    }

    /**
     * Creates a mutable list fixture.
     * @param values elements
     * @return independent mutable list
     */
    private static List<Integer> list(Integer... values) {
        return new ArrayList<>(Arrays.asList(values));
    }

    /**
     * Constructs the four-vertex path graph.
     * @return graph fixture
     */
    private static GraphColoringProblem path4() {
        return new GraphColoringProblem(4, List.of(new Edge(0, 1), new Edge(1, 2), new Edge(2, 3)));
    }

    /**
     * Constructs the packing fixture with weights 2, 3, 4 and capacity 5.
     * @return packing fixture
     */
    private static BinPackingProblem bins3() {
        return new BinPackingProblem(new int[] {2, 3, 4}, 5);
    }

    // ---------------------------------------------------------------- initialization

    /**
     * Pins four consecutive bound-four draws to colors [0,3,3,1].
     */
    @Test
    void graphInitializationDrawsOneFourWayIntegerPerVertexInOrder() {
        ScriptedRandom random = new ScriptedRandom()
                .nextIntDraw(4, 0).nextIntDraw(4, 3).nextIntDraw(4, 3).nextIntDraw(4, 1);
        assertEquals(List.of(0, 3, 3, 1), path4().randomSolution(random));
        random.assertExhausted();
    }

    /**
     * A singleton graph still draws from four colors; scripted result is color two.
     */
    @Test
    void graphSingletonStillUsesFourColors() {
        GraphColoringProblem singleton = new GraphColoringProblem(1, List.of());
        ScriptedRandom random = new ScriptedRandom().nextIntDraw(4, 2);
        assertEquals(List.of(2), singleton.randomSolution(random));
        random.assertExhausted();
    }

    /**
     * Pins one bound-three integer per item to [2,0,2].
     */
    @Test
    void binInitializationDrawsOneItemCountBoundedIntegerPerItem() {
        ScriptedRandom random = new ScriptedRandom()
                .nextIntDraw(3, 2).nextIntDraw(3, 0).nextIntDraw(3, 2);
        assertEquals(List.of(2, 0, 2), bins3().randomSolution(random));
        random.assertExhausted();
    }

    /**
     * Singleton packing draws with bound one and assigns label zero.
     */
    @Test
    void binSingletonHasBoundOneAndAlwaysSelectsTheOnlyBin() {
        BinPackingProblem singleton = new BinPackingProblem(new int[] {5}, 5);
        ScriptedRandom random = new ScriptedRandom().nextIntDraw(1, 0);
        assertEquals(List.of(0), singleton.randomSolution(random));
        random.assertExhausted();
    }

    /**
     * Requires both initialized assignments to reject list mutation.
     */
    @Test
    void initializationReturnsImmutableLists() {
        List<Integer> graph = path4().randomSolution(new ScriptedRandom()
                .nextIntDraw(4, 0).nextIntDraw(4, 0).nextIntDraw(4, 0).nextIntDraw(4, 0));
        assertThrows(UnsupportedOperationException.class, () -> graph.set(0, 1));
        List<Integer> bins = bins3().randomSolution(new ScriptedRandom()
                .nextIntDraw(3, 0).nextIntDraw(3, 0).nextIntDraw(3, 0));
        assertThrows(UnsupportedOperationException.class, () -> bins.add(0));
    }

    // ---------------------------------------------------------------- uniform crossover

    /**
     * Alternating true/false draws select first/second parents and produce [0,2,2,0] without modifying either parent.
     */
    @Test
    void graphCrossoverSelectsFirstParentWhenTrueAndSecondWhenFalse() {
        List<Integer> first = list(0, 1, 2, 3);
        List<Integer> second = list(3, 2, 1, 0);
        ScriptedRandom random = new ScriptedRandom()
                .nextBooleanDraw(true).nextBooleanDraw(false).nextBooleanDraw(true).nextBooleanDraw(false);
        assertEquals(List.of(0, 2, 2, 0), path4().crossover(first, second, random));
        random.assertExhausted();
        assertEquals(list(0, 1, 2, 3), first);
        assertEquals(list(3, 2, 1, 0), second);
    }

    /**
     * All true and all false draw sequences reproduce the corresponding parent and consume all draws.
     */
    @Test
    void allTrueAndAllFalseCrossoverReproduceTheirParents() {
        List<Integer> first = list(0, 1, 2, 3);
        List<Integer> second = list(3, 2, 1, 0);
        ScriptedRandom allTrue = new ScriptedRandom().nextBooleanDraw(true).nextBooleanDraw(true)
                .nextBooleanDraw(true).nextBooleanDraw(true);
        assertEquals(first, path4().crossover(first, second, allTrue));
        allTrue.assertExhausted();
        ScriptedRandom allFalse = new ScriptedRandom().nextBooleanDraw(false).nextBooleanDraw(false)
                .nextBooleanDraw(false).nextBooleanDraw(false);
        assertEquals(second, path4().crossover(first, second, allFalse));
        allFalse.assertExhausted();
    }

    /**
     * Three booleans false,true,true produce packing child [1,2,0] with repeated genes supported.
     */
    @Test
    void binCrossoverUsesSameBooleanOrderAndRepeatedGenes() {
        List<Integer> first = list(2, 2, 0);
        List<Integer> second = list(1, 2, 1);
        ScriptedRandom random = new ScriptedRandom()
                .nextBooleanDraw(false).nextBooleanDraw(true).nextBooleanDraw(true);
        assertEquals(List.of(1, 2, 0), bins3().crossover(first, second, random));
        random.assertExhausted();
    }

    /**
     * Equal graph parents still consume one boolean per locus and retain all ones.
     */
    @Test
    void equalParentsConsumeOneBooleanPerPositionAndCopyTheParent() {
        List<Integer> parent = list(1, 1, 1, 1);
        ScriptedRandom random = new ScriptedRandom().nextBooleanDraw(true).nextBooleanDraw(false)
                .nextBooleanDraw(false).nextBooleanDraw(true);
        assertEquals(List.of(1, 1, 1, 1), path4().crossover(parent, parent, random));
        random.assertExhausted();
    }

    /**
     * Later edits to either graph parent do not alter child [0,1,1,0]; child is immutable.
     */
    @Test
    void crossoverChildIsIndependentOfLaterParentMutation() {
        List<Integer> first = list(0, 1, 2, 3);
        List<Integer> second = list(3, 2, 1, 0);
        List<Integer> child = path4().crossover(first, second, new ScriptedRandom()
                .nextBooleanDraw(true).nextBooleanDraw(true).nextBooleanDraw(false).nextBooleanDraw(false));
        first.set(0, 9);
        second.set(2, 9);
        assertEquals(List.of(0, 1, 1, 0), child);
        assertThrows(UnsupportedOperationException.class, () -> child.set(0, 1));
    }

    /**
     * Packing all-true, all-false and equal-parent cases reproduce the prescribed assignment and exhaust draws.
     */
    @Test
    void binCrossoverAllTrueAllFalseAndEqualParentsPreserveExpectedAssignments() {
        List<Integer> first = list(0, 1, 2);
        List<Integer> second = list(2, 1, 0);
        ScriptedRandom allTrue = new ScriptedRandom()
                .nextBooleanDraw(true).nextBooleanDraw(true).nextBooleanDraw(true);
        assertEquals(list(0, 1, 2), bins3().crossover(first, second, allTrue));
        allTrue.assertExhausted();
        ScriptedRandom allFalse = new ScriptedRandom()
                .nextBooleanDraw(false).nextBooleanDraw(false).nextBooleanDraw(false);
        assertEquals(list(2, 1, 0), bins3().crossover(first, second, allFalse));
        allFalse.assertExhausted();
        List<Integer> parent = list(1, 0, 1);
        ScriptedRandom equalParents = new ScriptedRandom()
                .nextBooleanDraw(false).nextBooleanDraw(true).nextBooleanDraw(false);
        assertEquals(list(1, 0, 1), bins3().crossover(parent, parent, equalParents));
        equalParents.assertExhausted();
    }

    /**
     * Packing child [0,1,0] leaves parents unchanged, survives later parent edits and rejects mutation.
     */
    @Test
    void binCrossoverPreservesParentsAndReturnsIndependentImmutableChild() {
        List<Integer> first = list(0, 1, 2);
        List<Integer> second = list(2, 1, 0);
        List<Integer> child = bins3().crossover(first, second, new ScriptedRandom()
                .nextBooleanDraw(true).nextBooleanDraw(false).nextBooleanDraw(false));
        assertEquals(list(0, 1, 2), first);
        assertEquals(list(2, 1, 0), second);
        assertEquals(list(0, 1, 0), child);
        first.set(0, 2);
        second.set(2, 2);
        assertEquals(list(0, 1, 0), child);
        assertThrows(UnsupportedOperationException.class, () -> child.set(0, 1));
    }

    // ---------------------------------------------------------------- mutation

    /**
     * Rate zero consumes four doubles but no replacement integers; graph assignment remains unchanged.
     */
    @Test
    void graphMutationRateZeroConsumesOneDoublePerGeneAndNeverReplaces() {
        ScriptedRandom random = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.5)
                .nextDoubleDraw(0.999).nextDoubleDraw(0.25);
        assertEquals(List.of(0, 1, 2, 3), path4().mutate(list(0, 1, 2, 3), 0.0, random));
        random.assertExhausted();
    }

    /**
     * Rate one alternates double and bound-four integer for every vertex, yielding [2,3,0,1].
     */
    @Test
    void graphMutationRateOneConsumesDoubleThenIntegerPerGene() {
        ScriptedRandom random = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(4, 2)
                .nextDoubleDraw(0.3).nextIntDraw(4, 3)
                .nextDoubleDraw(0.9).nextIntDraw(4, 0)
                .nextDoubleDraw(0.1).nextIntDraw(4, 1);
        assertEquals(List.of(2, 3, 0, 1), path4().mutate(list(0, 1, 2, 3), 1.0, random));
        random.assertExhausted();
    }

    /**
     * At rate 0.5, draws 0.49 and 0.2 replace; equal and higher draws retain genes, yielding [3,1,2,0].
     */
    @Test
    void graphMutationAtIntermediateRateReplacesOnlyStrictlyBelowThreshold() {
        // Draws 0.49 and 0.2 are below 0.5 and replace; 0.5 (equal) and 0.51 (above) keep the gene.
        ScriptedRandom random = new ScriptedRandom()
                .nextDoubleDraw(0.49).nextIntDraw(4, 3)
                .nextDoubleDraw(0.5)
                .nextDoubleDraw(0.51)
                .nextDoubleDraw(0.2).nextIntDraw(4, 0);
        assertEquals(List.of(3, 1, 2, 0), path4().mutate(list(0, 1, 2, 3), 0.5, random));
        random.assertExhausted();
    }

    /**
     * A successful mutation may redraw the existing color two; all genes remain unchanged.
     */
    @Test
    void mutationMayRedrawTheExistingValue() {
        ScriptedRandom random = new ScriptedRandom().nextDoubleDraw(0.0).nextIntDraw(4, 2)
                .nextDoubleDraw(0.9).nextDoubleDraw(0.9).nextDoubleDraw(0.9);
        assertEquals(List.of(2, 2, 2, 2), path4().mutate(list(2, 2, 2, 2), 0.5, random));
        random.assertExhausted();
    }

    /**
     * Singleton packing still performs a bound-one redraw and retains its only label zero.
     */
    @Test
    void binSingletonMutationRedrawsBoundOneAndKeepsTheOnlyBin() {
        BinPackingProblem singleton = new BinPackingProblem(new int[] {5}, 5);
        ScriptedRandom random = new ScriptedRandom().nextDoubleDraw(0.0).nextIntDraw(1, 0);
        assertEquals(List.of(0), singleton.mutate(list(0), 1.0, random));
        random.assertExhausted();
    }

    /**
     * At rate 0.5, packing replacements use bound three and yield [1,0,2].
     */
    @Test
    void binMutationUsesItemCountBoundForReplacement() {
        ScriptedRandom random = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(3, 1)
                .nextDoubleDraw(0.6)
                .nextDoubleDraw(0.2).nextIntDraw(3, 2);
        assertEquals(List.of(1, 0, 2), bins3().mutate(list(0, 0, 0), 0.5, random));
        random.assertExhausted();
    }

    /**
     * Direct legacy graph mutation follows comparison semantics for invalid rates: negative and NaN retain; above one and positive infinity replace all. Runner configuration rejects these rates.
     */
    @Test
    void directRateOutsideUnitIntervalFollowsObservedComparisonSemantics() {
        // Characterization of the consumers only; the runner rejects these rates (see OptimizationConfig).
        ScriptedRandom negative = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.0)
                .nextDoubleDraw(0.0).nextDoubleDraw(0.0);
        assertEquals(List.of(0, 1, 2, 3), path4().mutate(list(0, 1, 2, 3), -0.5, negative));
        negative.assertExhausted();

        ScriptedRandom aboveOne = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(4, 1)
                .nextDoubleDraw(0.0).nextIntDraw(4, 1)
                .nextDoubleDraw(0.0).nextIntDraw(4, 1)
                .nextDoubleDraw(0.0).nextIntDraw(4, 1);
        assertEquals(List.of(1, 1, 1, 1), path4().mutate(list(0, 1, 2, 3), 1.5, aboveOne));
        aboveOne.assertExhausted();

        ScriptedRandom nan = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.0)
                .nextDoubleDraw(0.0).nextDoubleDraw(0.0);
        assertEquals(List.of(0, 1, 2, 3), path4().mutate(list(0, 1, 2, 3), Double.NaN, nan));
        nan.assertExhausted();

        ScriptedRandom positiveInfinity = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(4, 3)
                .nextDoubleDraw(0.0).nextIntDraw(4, 3)
                .nextDoubleDraw(0.0).nextIntDraw(4, 3)
                .nextDoubleDraw(0.0).nextIntDraw(4, 3);
        assertEquals(List.of(3, 3, 3, 3),
                path4().mutate(list(0, 1, 2, 3), Double.POSITIVE_INFINITY, positiveInfinity));
        positiveInfinity.assertExhausted();
    }

    /**
     * Graph mutation leaves original list unchanged and returns an immutable child.
     */
    @Test
    void mutationInputIsNotModifiedAndResultIsImmutable() {
        List<Integer> input = list(0, 1, 2, 3);
        List<Integer> child = path4().mutate(input, 1.0, new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(4, 3)
                .nextDoubleDraw(0.0).nextIntDraw(4, 3)
                .nextDoubleDraw(0.0).nextIntDraw(4, 3)
                .nextDoubleDraw(0.0).nextIntDraw(4, 3));
        assertEquals(list(0, 1, 2, 3), input);
        assertThrows(UnsupportedOperationException.class, () -> child.set(0, 1));
    }

    /**
     * Packing mutation yields [2,1,0], preserves input, and returns immutable independent output.
     */
    @Test
    void binMutationPreservesInputAndReturnsIndependentImmutableResult() {
        List<Integer> input = list(0, 1, 2);
        ScriptedRandom random = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(3, 2)
                .nextDoubleDraw(0.9)
                .nextDoubleDraw(0.0).nextIntDraw(3, 0);
        List<Integer> child = bins3().mutate(input, 0.5, random);
        random.assertExhausted();
        assertEquals(list(0, 1, 2), input);
        assertEquals(list(2, 1, 0), child);
        input.set(0, 2);
        assertEquals(list(2, 1, 0), child);
        assertThrows(UnsupportedOperationException.class, () -> child.set(0, 1));
    }

    // ---------------------------------------------------------------- validation

    /**
     * Null, wrong-length, null-element and out-of-range assignments fail scoring and either parent position of crossover or mutation before random draws.
     */
    @Test
    void invalidAssignmentsAreRejectedBeforeAnyRandomDraw() {
        GraphColoringProblem graph = path4();
        BinPackingProblem bins = bins3();
        List<List<Integer>> invalidGraph = Arrays.asList(
                null,
                list(0, 1, 2),
                list(0, 1, 2, 3, 0),
                list(0, null, 2, 3),
                list(0, -1, 2, 3),
                list(0, 1, 2, 4));
        for (List<Integer> candidate : invalidGraph) {
            ScriptedRandom none = new ScriptedRandom();
            assertThrows(IllegalArgumentException.class, () -> graph.evaluate(candidate));
            assertThrows(IllegalArgumentException.class,
                    () -> graph.crossover(candidate, list(0, 0, 0, 0), none));
            assertThrows(IllegalArgumentException.class,
                    () -> graph.crossover(list(0, 0, 0, 0), candidate, none));
            assertThrows(IllegalArgumentException.class, () -> graph.mutate(candidate, 0.5, none));
            none.assertExhausted();
        }
        List<List<Integer>> invalidBins = Arrays.asList(
                null,
                list(0, 1),
                list(0, 1, 2, 0),
                list(0, null, 2),
                list(0, -1, 2),
                list(0, 3, 2));
        for (List<Integer> candidate : invalidBins) {
            ScriptedRandom none = new ScriptedRandom();
            assertThrows(IllegalArgumentException.class, () -> bins.evaluate(candidate));
            assertThrows(IllegalArgumentException.class,
                    () -> bins.crossover(candidate, list(0, 0, 0), none));
            assertThrows(IllegalArgumentException.class,
                    () -> bins.crossover(list(0, 0, 0), candidate, none));
            assertThrows(IllegalArgumentException.class, () -> bins.mutate(candidate, 0.5, none));
            none.assertExhausted();
        }
    }

    /**
     * Rejects zero vertices, null edges or entries, invalid endpoints and self-loops.
     */
    @Test
    void graphRejectsInvalidConstructorInputs() {
        assertThrows(IllegalArgumentException.class, () -> new GraphColoringProblem(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new GraphColoringProblem(3, null));
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(3, Arrays.asList(new Edge(0, 1), null)));
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(3, List.of(new Edge(-1, 1))));
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(3, List.of(new Edge(0, 3))));
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(3, List.of(new Edge(2, 2))));
    }

    /**
     * Rejects null or empty weights, zero capacity, nonpositive weights and items exceeding capacity.
     */
    @Test
    void binRejectsInvalidConstructorInputs() {
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(null, 5));
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(new int[0], 5));
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(new int[] {2}, 0));
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(new int[] {0, 2}, 5));
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(new int[] {-1, 2}, 5));
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(new int[] {6}, 5));
    }

    // ---------------------------------------------------------------- defensive copying

    /**
     * Graph constructor copies edges; a subsequently added conflicting edge cannot alter the score of two.
     */
    @Test
    void graphCopiesEdgesAtConstruction() {
        List<Edge> edges = new ArrayList<>(List.of(new Edge(0, 1)));
        GraphColoringProblem graph = new GraphColoringProblem(3, edges);
        edges.add(new Edge(0, 2));
        // Edge (0,2) added later must not count: colors [0,1,0] would otherwise have one conflict.
        assertEquals(2.0, graph.evaluate(list(0, 1, 0)));
    }

    /**
     * Packing copies weights: original loads five at capacity three yield score seven despite caller edits.
     */
    @Test
    void binCopiesWeightsAtConstruction() {
        int[] weights = {2, 3};
        BinPackingProblem bins = new BinPackingProblem(weights, 3);
        weights[0] = 1;
        weights[1] = 1;
        // Original loads are 5 in bin 0: overflow 2, one bin used, fitness 1 + 3 * 2.
        assertEquals(7.0, bins.evaluate(list(0, 0)));
    }

    // ---------------------------------------------------------------- objective

    /**
     * Path graph scores two for alternating colors, sixteen for uniform colors and eight for [0,0,1,2].
     */
    @Test
    void graphObjectiveCountsConflictsAndDistinctColors() {
        GraphColoringProblem graph = path4();
        assertEquals(2.0, graph.evaluate(list(0, 1, 0, 1)));
        assertEquals(16.0, graph.evaluate(list(0, 0, 0, 0)));
        assertEquals(8.0, graph.evaluate(list(0, 0, 1, 2)));
    }

    /**
     * Pins graph solved boundary at four and documents that a conflicting two-vertex graph also scores four and is accepted; not a feasibility guarantee.
     */
    @Test
    void graphSolvedPredicateBoundary() {
        GraphColoringProblem graph = path4();
        assertTrue(graph.isSolved(2.0));
        assertTrue(graph.isSolved(4.0));
        assertFalse(graph.isSolved(Math.nextUp(4.0)));
        // Characterization: a conflicting two-vertex graph scores 1*3.0+1 = 4.0 and is accepted as solved.
        GraphColoringProblem conflictingPair = new GraphColoringProblem(2, List.of(new Edge(0, 1)));
        double conflictingFitness = conflictingPair.evaluate(list(0, 0));
        assertEquals(4.0, conflictingFitness);
        assertTrue(conflictingPair.isSolved(conflictingFitness));
    }

    /**
     * Pins overflowing packing score six and feasible two-bin score two.
     */
    @Test
    void binObjectiveCountsUsedBinsAndOverflow() {
        BinPackingProblem bins = bins3();
        assertEquals(6.0, bins.evaluate(list(0, 1, 0)));
        assertEquals(2.0, new BinPackingProblem(new int[] {2, 3}, 5).evaluate(list(0, 1)));
    }

    /**
     * Exact fit is solved at score one; unused bin labels do not contribute to occupied-bin count.
     */
    @Test
    void binExactFitIsSolvedAndUnusedLabelsDoNotCount() {
        BinPackingProblem bins = new BinPackingProblem(new int[] {2, 3}, 5);
        double exactFit = bins.evaluate(list(0, 0));
        assertEquals(1.0, exactFit);
        assertTrue(bins.isSolved(exactFit));
        // Bins 0 and 1 are unused; label 2 alone carries load 9 (within capacity 9) => one bin, no overflow.
        assertEquals(1.0, new BinPackingProblem(new int[] {2, 3, 4}, 9).evaluate(list(2, 2, 2)));
    }

    /**
     * Weights four each at capacity four score eighteen for an overflowing two-bin assignment; split packing scores three and is solved.
     */
    @Test
    void binOverflowIsPenalizedAndSolvedOnlyAtLowerBound() {
        BinPackingProblem bins = new BinPackingProblem(new int[] {4, 4, 4}, 4);
        // lower bound is 3; loads 8 and 4 give binsUsed 2 and overflow 4 => 2 + 4 * 4 = 18.
        double overflowing = bins.evaluate(list(0, 0, 1));
        assertEquals(18.0, overflowing);
        assertFalse(bins.isSolved(overflowing));
        double packed = bins.evaluate(list(0, 1, 2));
        assertEquals(3.0, packed);
        assertTrue(bins.isSolved(packed));
    }

    /**
     * Feasible three-bin packing is not solved when the volume lower bound is two; a two-bin packing is solved.
     */
    @Test
    void binFeasiblePackingAboveLowerBoundIsNotSolved() {
        // weights {2,3,4}, capacity 5: total 9 gives lower bound ceil(9/5) = 2.
        BinPackingProblem bins = new BinPackingProblem(new int[] {2, 3, 4}, 5);
        double oneItemPerBin = bins.evaluate(list(0, 1, 2));
        assertEquals(3.0, oneItemPerBin);
        assertFalse(bins.isSolved(oneItemPerBin));
        double attainingLowerBound = bins.evaluate(list(0, 0, 1));
        assertEquals(2.0, attainingLowerBound);
        assertTrue(bins.isSolved(attainingLowerBound));
    }

    /**
     * Two maximum-int weights in one bin score 6442450942 using wide arithmetic; separated bins score two and are solved.
     */
    @Test
    void binLongArithmeticHandlesLoadsBeyondIntRange() {
        BinPackingProblem bins = new BinPackingProblem(
                new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}, Integer.MAX_VALUE);
        // Total 4294967294 exceeds int range; lower bound is 2 and 1 bin with overflow 2147483647.
        double overloaded = bins.evaluate(list(0, 0));
        assertEquals(6442450942.0, overloaded);
        assertFalse(bins.isSolved(overloaded));
        double split = bins.evaluate(list(0, 1));
        assertEquals(2.0, split);
        assertTrue(bins.isSolved(split));
    }

    // ---------------------------------------------------------------- gap coverage (R1 audit)

    /**
     * Packing rate zero consumes one double per item without replacements.
     */
    @Test
    void binMutationRateZeroConsumesOneDoublePerItemAndNeverReplaces() {
        ScriptedRandom random = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextDoubleDraw(0.5).nextDoubleDraw(0.99);
        assertEquals(list(2, 1, 0), bins3().mutate(list(2, 1, 0), 0.0, random));
        random.assertExhausted();
    }

    /**
     * Packing rate one alternates one double and bound-three integer per item, producing [0,1,2].
     */
    @Test
    void binMutationRateOneReplacesEveryItemWithDoubleThenIntegerPerItem() {
        ScriptedRandom random = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(3, 0)
                .nextDoubleDraw(0.0).nextIntDraw(3, 1)
                .nextDoubleDraw(0.0).nextIntDraw(3, 2);
        assertEquals(list(0, 1, 2), bins3().mutate(list(2, 2, 2), 1.0, random));
        random.assertExhausted();
    }

    /**
     * At rate 0.5 only the 0.4999 draw triggers replacement; equal and higher draws do not.
     */
    @Test
    void binMutationThresholdIsStrictlyLessThanRate() {
        // draw == rate does not replace; draw just below rate does.
        ScriptedRandom equalAndBelow = new ScriptedRandom()
                .nextDoubleDraw(0.5)
                .nextDoubleDraw(0.4999).nextIntDraw(3, 1)
                .nextDoubleDraw(0.5000001);
        assertEquals(list(0, 1, 0), bins3().mutate(list(0, 0, 0), 0.5, equalAndBelow));
        equalAndBelow.assertExhausted();
    }

    /**
     * Singleton packing may redraw its existing zero label with bound one.
     */
    @Test
    void binMutationMayRedrawTheExistingValue() {
        // Singleton bin: the only legal redraw is bound 1, which returns the existing value 0.
        BinPackingProblem single = new BinPackingProblem(new int[] {2}, 5);
        ScriptedRandom random = new ScriptedRandom().nextDoubleDraw(0.0).nextIntDraw(1, 0);
        assertEquals(list(0), single.mutate(list(0), 1.0, random));
        random.assertExhausted();
    }

    /**
     * Singleton graph mutation performs a bound-four redraw and returns color two.
     */
    @Test
    void graphSingletonMutationRedrawsFourWayAndKeepsOneVertex() {
        GraphColoringProblem single = new GraphColoringProblem(1, List.of());
        ScriptedRandom random = new ScriptedRandom().nextDoubleDraw(0.0).nextIntDraw(4, 2);
        assertEquals(list(2), single.mutate(list(0), 1.0, random));
        random.assertExhausted();
    }

    /**
     * Direct legacy packing mutation characterizes invalid rates: negative, NaN and negative infinity retain; above one and positive infinity redraw every item. Configuration rejects these rates.
     */
    @Test
    void binDirectRateOutsideUnitIntervalFollowsObservedComparisonSemantics() {
        // Consumer-only characterization; OptimizationConfig rejects these rates before reaching the operator.
        ScriptedRandom negative = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.0).nextDoubleDraw(0.0);
        assertEquals(list(0, 1, 2), bins3().mutate(list(0, 1, 2), -0.5, negative));
        negative.assertExhausted();

        ScriptedRandom aboveOne = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(3, 0)
                .nextDoubleDraw(0.0).nextIntDraw(3, 0)
                .nextDoubleDraw(0.0).nextIntDraw(3, 0);
        assertEquals(list(0, 0, 0), bins3().mutate(list(1, 1, 1), 1.5, aboveOne));
        aboveOne.assertExhausted();

        ScriptedRandom nan = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.0).nextDoubleDraw(0.0);
        assertEquals(list(0, 1, 2), bins3().mutate(list(0, 1, 2), Double.NaN, nan));
        nan.assertExhausted();

        ScriptedRandom posInf = new ScriptedRandom()
                .nextDoubleDraw(0.0).nextIntDraw(3, 2)
                .nextDoubleDraw(0.0).nextIntDraw(3, 2)
                .nextDoubleDraw(0.0).nextIntDraw(3, 2);
        assertEquals(list(2, 2, 2), bins3().mutate(list(0, 1, 2), Double.POSITIVE_INFINITY, posInf));
        posInf.assertExhausted();

        ScriptedRandom negInf = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.0).nextDoubleDraw(0.0);
        assertEquals(list(0, 1, 2), bins3().mutate(list(0, 1, 2), Double.NEGATIVE_INFINITY, negInf));
        negInf.assertExhausted();
    }

    /**
     * Graph negative-infinity direct mutation consumes four doubles without changing genes.
     */
    @Test
    void graphDirectNegativeInfinityRateNeverReplaces() {
        ScriptedRandom random = new ScriptedRandom().nextDoubleDraw(0.0).nextDoubleDraw(0.0)
                .nextDoubleDraw(0.0).nextDoubleDraw(0.0);
        assertEquals(List.of(0, 1, 2, 3),
                path4().mutate(list(0, 1, 2, 3), Double.NEGATIVE_INFINITY, random));
        random.assertExhausted();
    }

    /**
     * Rejects negative vertex count, invalid edge endpoints and negative capacity.
     */
    @Test
    void constructorRejectsOutOfRangeAndNonPositiveInputs() {
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(-1, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(3, List.of(new Edge(3, 0))));
        assertThrows(IllegalArgumentException.class,
                () -> new GraphColoringProblem(3, List.of(new Edge(0, -1))));
        assertThrows(IllegalArgumentException.class,
                () -> new BinPackingProblem(new int[] {2, 3}, -1));
    }

    /**
     * Script fixture rejects wrong draw kind or bound even when the scripted value would otherwise be legal.
     */
    @Test
    void drawOrderIsSensitiveToKindAndBound() {
        // Same values, swapped draw kind: the strict source must reject the call.
        ScriptedRandom swappedKind = new ScriptedRandom().nextBooleanDraw(true).nextIntDraw(4, 0);
        assertThrows(AssertionError.class, () -> path4().randomSolution(swappedKind));

        // Same kind, wrong bound: the strict source must reject the call.
        ScriptedRandom wrongBound = new ScriptedRandom().nextIntDraw(4, 0);
        assertThrows(AssertionError.class, () -> bins3().randomSolution(wrongBound));
    }

    /**
     * Unscripted unbounded integer, double and graph initialization calls raise assertion errors.
     */
    @Test
    void strictScriptedRandomRejectsUnexpectedMethodsAndExhaustion() {
        ScriptedRandom random = new ScriptedRandom();
        assertThrows(AssertionError.class, random::nextInt);
        assertThrows(AssertionError.class, () -> random.nextDouble());
        assertThrows(AssertionError.class, () -> path4().randomSolution(random));
    }
}
