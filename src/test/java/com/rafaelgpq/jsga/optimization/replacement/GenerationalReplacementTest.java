package com.rafaelgpq.jsga.optimization.replacement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Characterizes generational replacement using literal slot oracles, extreme scores, ownership checks and an independent small exhaustive grid.
 */
class GenerationalReplacementTest {
    /**
     * Minimization direction used by fixtures.
     */
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    /**
     * Maximization direction used by fixtures.
     */
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    /**
     * Checks the default one elite and exact offspring cardinality for explicit elite counts.
     */
    @Test
    void defaultAndExplicitEliteCountsDetermineExactOffspringSlots() {
        GenerationalReplacement<String> defaultPolicy = new GenerationalReplacement<>();
        assertThat(defaultPolicy.getEliteCount()).isEqualTo(1);
        for (int n : new int[] {2, 4, 8}) assertThat(defaultPolicy.offspringCount(n)).isEqualTo(n - 1);
        assertThat(new GenerationalReplacement<String>(0).offspringCount(5)).isEqualTo(5);
        GenerationalReplacement<String> two = new GenerationalReplacement<>(2);
        assertThat(two.getEliteCount()).isEqualTo(2);
        assertThat(two.offspringCount(5)).isEqualTo(3);
    }

    /**
     * Rejects negative elite counts and invalid population sizes; includes extreme counts without allocating a corresponding population.
     */
    @Test
    void validatesEliteCountsAndSizesWithoutAllocatingByTheCount() {
        for (int e : new int[] {-1, Integer.MIN_VALUE}) {
            assertThatThrownBy(() -> new GenerationalReplacement<>(e)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Elite count must not be negative.");
        }
        for (int n : new int[] {Integer.MIN_VALUE, -1, 0, 1}) {
            assertThatThrownBy(() -> new GenerationalReplacement<>().offspringCount(n))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("Population size must be at least two.");
        }
        for (int e : new int[] {4, 5, Integer.MAX_VALUE}) {
            assertThatThrownBy(() -> new GenerationalReplacement<>(e).offspringCount(4))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("Elite count must be smaller than population size.");
        }
        assertThat(new GenerationalReplacement<>(0).offspringCount(Integer.MAX_VALUE)).isEqualTo(Integer.MAX_VALUE);
        assertThat(new GenerationalReplacement<>(Integer.MAX_VALUE - 1).offspringCount(Integer.MAX_VALUE)).isEqualTo(1);
    }

    /**
     * Requires the best minimization parent followed by all supplied children in their order even when every child is worse.
     */
    @Test
    void defaultMinimizeKeepsOneParentThenEveryOffspringEvenWhenWorse() {
        List<EvaluatedSolution<String>> parents = rows("p", 4, 1, 3, 2);
        List<EvaluatedSolution<String>> children = rows("c", 10, 8, 9);
        List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>().replace(parents, children, MIN, new NoDrawRandom());
        assertThat(ids(result)).containsExactly("p1", "c0", "c1", "c2");
        assertThat(result.get(0)).isSameAs(parents.get(1));
        for (int i = 0; i < 3; i++) assertThat(result.get(i + 1)).isSameAs(children.get(i));
    }

    /**
     * Requires the best maximization parent followed by all supplied children in their order even when every child is worse.
     */
    @Test
    void defaultMaximizeKeepsOneParentThenEveryOffspringEvenWhenWorse() {
        List<EvaluatedSolution<String>> parents = rows("p", 4, 1, 3, 2);
        List<EvaluatedSolution<String>> children = rows("c", -10, -8, -9);
        List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>().replace(parents, children, MAX, new NoDrawRandom());
        assertThat(ids(result)).containsExactly("p0", "c0", "c1", "c2");
        assertThat(result.get(0)).isSameAs(parents.get(0));
    }

    /**
     * Checks both objective directions retain only the children in input order when elite count is zero.
     */
    @Test
    void zeroElitesUsesOnlyOffspringInTheirOriginalOrder() {
        List<EvaluatedSolution<String>> parents = rows("p", 1, 2, 3, 4);
        List<EvaluatedSolution<String>> children = rows("c", 100, 400, 200, 300);
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>(0).replace(parents, children, direction, new NoDrawRandom());
            assertThat(ids(result)).containsExactly("c0", "c1", "c2", "c3");
            for (int i = 0; i < 4; i++) assertThat(result.get(i)).isSameAs(children.get(i));
        }
    }

    /**
     * Checks stable ordering of tied best parents and preservation of unsorted offspring order.
     */
    @Test
    void multipleElitesAreBestParentsInStableOrderAndChildrenAreNotSorted() {
        List<EvaluatedSolution<String>> parents = rows("p", 5, 1, 5, 1, 4);
        List<EvaluatedSolution<String>> children = rows("c", 100, -100, 60);
        GenerationalReplacement<String> policy = new GenerationalReplacement<>(2);
        assertThat(ids(policy.replace(parents, children, MIN, new NoDrawRandom()))).containsExactly("p1", "p3", "c0", "c1", "c2");
        assertThat(ids(policy.replace(parents, children, MAX, new NoDrawRandom()))).containsExactly("p0", "p2", "c0", "c1", "c2");
    }

    /**
     * Checks signed-zero ties preserve the first parent's raw IEEE 754 bits in both directions.
     */
    @Test
    void signedZerosTieWithoutChangingTheFirstParentsRawBits() {
        for (double first : new double[] {0.0, -0.0}) {
            double second = -first;
            List<EvaluatedSolution<String>> parents = rows("p", first, second, first, second);
            for (ObjectiveDirection direction : ObjectiveDirection.values()) {
                for (int elite : new int[] {1, 2}) {
                    List<EvaluatedSolution<String>> children = elite == 1 ? rows("c", 3, 4, 5) : rows("c", 3, 4);
                    List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>(elite).replace(parents, children, direction, new NoDrawRandom());
                    assertThat(result.get(0)).isSameAs(parents.get(0));
                    assertThat(Double.doubleToRawLongBits(result.get(0).fitness())).isEqualTo(Double.doubleToRawLongBits(first));
                    if (elite == 2) assertThat(result.get(1)).isSameAs(parents.get(1));
                }
            }
        }
    }

    /**
     * Checks ordering of opposite finite extremes and subnormal differences without overflow from score subtraction.
     */
    @Test
    void finiteExtremesAndSubnormalsAreOrderedWithoutScoreSubtraction() {
        List<EvaluatedSolution<String>> parents = rows("p", Double.MAX_VALUE, -Double.MAX_VALUE,
                Double.MIN_VALUE, -Double.MIN_VALUE, 0.0, -0.0);
        List<EvaluatedSolution<String>> children = rows("c", 0, 0, 0, 0);
        GenerationalReplacement<String> policy = new GenerationalReplacement<>(2);
        assertThat(ids(policy.replace(parents, children, MIN, new NoDrawRandom()))).containsExactly("p1", "p3", "c0", "c1", "c2", "c3");
        assertThat(ids(policy.replace(parents, children, MAX, new NoDrawRandom()))).containsExactly("p0", "p2", "c0", "c1", "c2", "c3");
    }

    /**
     * Checks structural independence from subsequent input-list edits, unmodifiable result and unchanged input lists.
     */
    @Test
    void resultStructureIsIndependentOfLaterInputListEditsAndIsUnmodifiable() {
        List<EvaluatedSolution<String>> parents = new ArrayList<>(rows("p", 3, 1, 2, 4));
        List<EvaluatedSolution<String>> children = new ArrayList<>(rows("c", 9, 8, 7));
        List<EvaluatedSolution<String>> parentCopy = List.copyOf(parents), childCopy = List.copyOf(children);
        List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>().replace(parents, children, MIN, new NoDrawRandom());
        assertThat(parents).containsExactlyElementsOf(parentCopy);
        assertThat(children).containsExactlyElementsOf(childCopy);
        parents.clear(); children.set(0, new EvaluatedSolution<>("different", -999)); children.clear();
        assertThat(ids(result)).containsExactly("p1", "c0", "c1", "c2");
        assertThat(result.get(0)).isSameAs(parentCopy.get(1));
        assertThat(result.get(1)).isSameAs(childCopy.get(0));
        assertThatThrownBy(() -> result.add(parentCopy.get(0))).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> result.set(0, parentCopy.get(0))).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * Rejects null parent or offspring lists, objective direction and null evaluated entries.
     */
    @Test
    void rejectsNullListsDirectionAndSlots() {
        GenerationalReplacement<String> policy = new GenerationalReplacement<>();
        List<EvaluatedSolution<String>> parents = rows("p", 1, 2, 3, 4), children = rows("c", 5, 6, 7);
        assertThatThrownBy(() -> policy.replace(null, children, MIN, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.replace(parents, null, MIN, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.replace(parents, children, null, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        List<EvaluatedSolution<String>> badParents = new ArrayList<>(parents); badParents.set(2, null);
        List<EvaluatedSolution<String>> badChildren = new ArrayList<>(children); badChildren.set(1, null);
        assertThatThrownBy(() -> policy.replace(badParents, children, MIN, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.replace(parents, badChildren, MIN, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
    }

    /**
     * Rejects incompatible population and offspring counts, including a population consisting entirely of elites.
     */
    @Test
    void rejectsPopulationAndOffspringShapesIncludingAnAllElitePopulation() {
        GenerationalReplacement<String> policy = new GenerationalReplacement<>();
        List<EvaluatedSolution<String>> parents = rows("p", 1, 2, 3, 4);
        for (List<EvaluatedSolution<String>> bad : List.of(List.<EvaluatedSolution<String>>of(), rows("c", 1, 2), rows("c", 1, 2, 3, 4))) {
            assertThatThrownBy(() -> policy.replace(parents, bad, MIN, new NoDrawRandom())).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Offspring count must equal population size minus elite count.");
        }
        assertThatThrownBy(() -> policy.replace(List.of(), List.of(), MIN, new NoDrawRandom())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> policy.replace(rows("p", 1), List.of(), MIN, new NoDrawRandom())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GenerationalReplacement<String>(2).replace(rows("p", 1, 2), List.of(), MIN, new NoDrawRandom()))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Elite count must be smaller than population size.");
    }

    /**
     * Requires repeated references to occupy separate slots rather than being deduplicated.
     */
    @Test
    void duplicateReferencesRemainDistinctPopulationSlots() {
        EvaluatedSolution<String> shared = new EvaluatedSolution<>("same", 7);
        List<EvaluatedSolution<String>> parents = List.of(shared, shared, shared, shared);
        List<EvaluatedSolution<String>> children = List.of(shared, shared, shared);
        List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>().replace(parents, children, MIN, new NoDrawRandom());
        assertThat(result).hasSize(4);
        for (EvaluatedSolution<String> row : result) assertThat(row).isSameAs(shared);
    }

    /**
     * Exercises both directions with opaque candidate objects that fail if inspected by equality, hashing or string conversion.
     */
    @Test
    void opaqueSolutionsAreNotInspectedAndOnePolicyCanBeReusedInBothDirections() {
        List<EvaluatedSolution<Opaque>> parents = List.of(new EvaluatedSolution<>(new Opaque(), 2),
                new EvaluatedSolution<>(new Opaque(), 1), new EvaluatedSolution<>(new Opaque(), 4));
        List<EvaluatedSolution<Opaque>> children = List.of(new EvaluatedSolution<>(new Opaque(), 3),
                new EvaluatedSolution<>(new Opaque(), 0));
        ReplacementPolicy<Opaque> policy = new GenerationalReplacement<>();
        List<EvaluatedSolution<Opaque>> min = policy.replace(parents, children, MIN, new NoDrawRandom());
        List<EvaluatedSolution<Opaque>> max = policy.replace(parents, children, MAX, new NoDrawRandom());
        assertThat(min.get(0)).isSameAs(parents.get(1));
        assertThat(max.get(0)).isSameAs(parents.get(2));
        assertThat(min.get(1)).isSameAs(children.get(0));
        assertThat(max.get(2)).isSameAs(children.get(1));
    }

    /**
     * Uses independently computed expected elite ordering and offspring concatenation over small population sizes and elite counts in both directions.
     */
    @Test
    void independentSmallGridPinsDownEliteOrderOffspringOrderAndCardinality() {
        int cases = 0;
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int n = 2; n <= 8; n++) {
                for (int elite = 0; elite < n; elite++) {
                    for (int pattern = 0; pattern < 3; pattern++) {
                        List<EvaluatedSolution<String>> parents = new ArrayList<>(), children = new ArrayList<>();
                        for (int i = 0; i < n; i++) parents.add(new EvaluatedSolution<>("p" + i,
                                pattern == 0 ? i : pattern == 1 ? n - i : 5));
                        for (int i = 0; i < n - elite; i++) children.add(new EvaluatedSolution<>("c" + i, 100 - i));
                        List<EvaluatedSolution<String>> result = new GenerationalReplacement<String>(elite).replace(parents, children, direction, new NoDrawRandom());
                        assertThat(result).hasSize(n);
                        for (int i = 0; i < elite; i++) {
                            boolean ascendingIndices = pattern == 2 || (pattern == 0 ? direction == MIN : direction == MAX);
                            int index = ascendingIndices ? i : n - 1 - i;
                            assertThat(result.get(i)).isSameAs(parents.get(index));
                        }
                        for (int i = 0; i < children.size(); i++) assertThat(result.get(elite + i)).isSameAs(children.get(i));
                        cases++;
                    }
                }
            }
        }
        assertThat(cases).isEqualTo(210);
    }

    /**
     * Requires a nonnull random collaborator even though generational replacement consumes no draws.
     */
    @Test
    void randomCollaboratorIsRequiredEvenForAZeroElitePolicy() {
        ReplacementPolicy<String> policy = new GenerationalReplacement<>(0);
        assertThatThrownBy(() -> policy.replace(rows("p", 1, 2), rows("c", 3, 4), MIN, null))
                .isInstanceOf(NullPointerException.class).hasMessage("Run random must not be null.");
    }

    /**
     * Random fixture that fails on any primitive draw.
     */
    private static final class NoDrawRandom extends Random {
        /**
         * Initializes the unused superclass stream deterministically.
         */
        NoDrawRandom() { super(0L); }
        /**
         * Fails if replacement attempts to draw random bits.
         * @param bits requested width
         * @return never returns normally
         */
        @Override protected int next(int bits) { throw new AssertionError("Generational replacement must not draw"); }
    }

    /**
     * Creates evaluated slots with stable distinct labels formed from the prefix and index.
     * @param prefix label prefix
     * @param scores cached objectives
     * @return ordered rows
     */
    private static List<EvaluatedSolution<String>> rows(String prefix, double... scores) {
        List<EvaluatedSolution<String>> result = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) result.add(new EvaluatedSolution<>(prefix + i, scores[i]));
        return result;
    }

    /**
     * Extracts solution labels in their existing slot order.
     * @param rows evaluated slots
     * @return ordered labels
     */
    private static List<String> ids(List<EvaluatedSolution<String>> rows) {
        return rows.stream().map(EvaluatedSolution::solution).toList();
    }

    /**
     * Opaque candidate that forbids equality, hashing and text inspection to enforce score-only replacement.
     */
    private static final class Opaque {
        /**
         * Fails on attempted candidate equality inspection.
         * @param other comparison operand
         * @return never returns normally
         */
        @Override public boolean equals(Object other) { throw new AssertionError("Do not inspect solution equality"); }
        /**
         * Fails on attempted candidate hash inspection.
         * @return never returns normally
         */
        @Override public int hashCode() { throw new AssertionError("Do not inspect solution hashing"); }
        /**
         * Fails on attempted candidate text inspection.
         * @return never returns normally
         */
        @Override public String toString() { throw new AssertionError("Do not inspect solution text"); }
    }
}
