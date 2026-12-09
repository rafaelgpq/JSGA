package com.rafaelgpq.jsga.optimization.replacement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SteadyStateReplacementTest {
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    @Test
    void plansOneChildForEveryValidPopulationWithoutAllocatingBySize() {
        ReplacementPolicy<String> policy = new SteadyStateReplacement<>();
        for (int n : new int[] {2, 4, 8, Integer.MAX_VALUE}) assertThat(policy.offspringCount(n)).isEqualTo(1);
        for (int n : new int[] {Integer.MIN_VALUE, -1, 0, 1}) {
            assertThatThrownBy(() -> policy.offspringCount(n)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Population size must be at least two.");
        }
    }

    @Test
    void minimizeAcceptsAChildBetterThanTheWorstEvenIfWorseThanTheBest() {
        List<EvaluatedSolution<String>> parents = rows("p", 4, 1, 4, 2), children = rows("c", 3);
        List<EvaluatedSolution<String>> result = replace(parents, children, MIN);
        assertThat(ids(result)).containsExactly("c0", "p1", "p2", "p3");
        assertThat(result.get(0)).isSameAs(children.get(0));
        for (int i = 1; i < 4; i++) assertThat(result.get(i)).isSameAs(parents.get(i));
    }

    @Test
    void maximizeAcceptsAChildBetterThanTheWorstEvenIfWorseThanTheBest() {
        List<EvaluatedSolution<String>> parents = rows("p", 1, 4, 1, 3), children = rows("c", 2);
        assertThat(ids(replace(parents, children, MAX))).containsExactly("c0", "p1", "p2", "p3");
    }

    @Test
    void tiesAndWorseChildrenPreserveEveryParentInEitherDirection() {
        List<EvaluatedSolution<String>> parents = rows("p", 4, 1, 3, 2);
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double child : direction == MIN ? new double[] {4, 5} : new double[] {1, 0}) {
                List<EvaluatedSolution<String>> result = replace(parents, rows("c", child), direction);
                for (int i = 0; i < 4; i++) assertThat(result.get(i)).isSameAs(parents.get(i));
            }
        }
    }

    @Test
    void victimIsTheFirstWorstSlotAndThePopulationIsNotSorted() {
        assertThat(ids(replace(rows("p", 2, 4, 4, 1), rows("c", 3), MIN))).containsExactly("p0", "c0", "p2", "p3");
        assertThat(ids(replace(rows("p", 3, 1, 1, 4), rows("c", 2), MAX))).containsExactly("p0", "c0", "p2", "p3");
    }

    @Test
    void signedZeroTiesRejectTheChildAndKeepVictimTieOrder() {
        for (double first : new double[] {0.0, -0.0}) {
            List<EvaluatedSolution<String>> parents = rows("p", first, -first, first, -first);
            for (ObjectiveDirection direction : ObjectiveDirection.values()) {
                List<EvaluatedSolution<String>> tied = replace(parents, rows("c", -first), direction);
                assertThat(Double.doubleToRawLongBits(tied.get(0).fitness())).isEqualTo(Double.doubleToRawLongBits(first));
                assertThat(tied.get(0)).isSameAs(parents.get(0));
                List<EvaluatedSolution<String>> accepted = replace(parents, rows("c", direction == MIN ? -1 : 1), direction);
                assertThat(ids(accepted)).containsExactly("c0", "p1", "p2", "p3");
                assertThat(accepted.get(1)).isSameAs(parents.get(1));
            }
        }
    }

    @Test
    void finiteExtremesAndSubnormalsUseDirectionalComparisonsWithoutSubtraction() {
        List<EvaluatedSolution<String>> parents = rows("p", Double.MAX_VALUE, -Double.MAX_VALUE,
                Double.MIN_VALUE, -Double.MIN_VALUE);
        assertThat(ids(replace(parents, rows("c", -2 * Double.MIN_VALUE), MIN))).containsExactly("c0", "p1", "p2", "p3");
        assertThat(ids(replace(parents, rows("c", 2 * Double.MIN_VALUE), MAX))).containsExactly("p0", "c0", "p2", "p3");
    }

    @Test
    void acceptedAndRejectedResultsAreIndependentUnmodifiableStructures() {
        for (boolean accepted : new boolean[] {false, true}) {
            List<EvaluatedSolution<String>> parents = new ArrayList<>(rows("p", 4, 1, 3, 2));
            List<EvaluatedSolution<String>> children = new ArrayList<>(rows("c", accepted ? 3 : 5));
            List<EvaluatedSolution<String>> parentCopy = List.copyOf(parents), childCopy = List.copyOf(children);
            List<EvaluatedSolution<String>> result = replace(parents, children, MIN);
            assertThat(parents).containsExactlyElementsOf(parentCopy);
            assertThat(children).containsExactlyElementsOf(childCopy);
            parents.clear(); children.clear();
            assertThat(ids(result)).containsExactly(accepted ? "c0" : "p0", "p1", "p2", "p3");
            assertThat(result.get(1)).isSameAs(parentCopy.get(1));
            assertThat(result.get(0)).isSameAs(accepted ? childCopy.get(0) : parentCopy.get(0));
            assertThatThrownBy(() -> result.add(parentCopy.get(0))).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> result.set(0, parentCopy.get(0))).isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Test
    void repeatedReferencesAreSlotsRatherThanUniquenessKeys() {
        EvaluatedSolution<String> best = new EvaluatedSolution<>("best", 1), worst = new EvaluatedSolution<>("worst", 4);
        List<EvaluatedSolution<String>> result = replace(List.of(worst, best, worst, best), List.of(best), MIN);
        assertThat(result).hasSize(4);
        assertThat(result.get(0)).isSameAs(best); assertThat(result.get(1)).isSameAs(best);
        assertThat(result.get(2)).isSameAs(worst); assertThat(result.get(3)).isSameAs(best);
    }

    @Test
    void nullArgumentsSlotsAndInvalidShapesAreRejected() {
        SteadyStateReplacement<String> policy = new SteadyStateReplacement<>();
        List<EvaluatedSolution<String>> parents = rows("p", 4, 1, 3, 2), children = rows("c", 3);
        assertThatThrownBy(() -> policy.replace(null, children, MIN, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.replace(parents, null, MIN, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.replace(parents, children, null, new NoDrawRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> policy.replace(parents, children, MIN, null)).isInstanceOf(NullPointerException.class);
        List<EvaluatedSolution<String>> bad = new ArrayList<>(parents); bad.set(2, null);
        assertThatThrownBy(() -> replace(bad, children, MIN)).isInstanceOf(NullPointerException.class);
        List<EvaluatedSolution<String>> badChild = new ArrayList<>(); badChild.add(null);
        assertThatThrownBy(() -> replace(parents, badChild, MIN)).isInstanceOf(NullPointerException.class);
        for (List<EvaluatedSolution<String>> invalid : List.of(List.<EvaluatedSolution<String>>of(), rows("c", 2, 3))) {
            assertThatThrownBy(() -> replace(parents, invalid, MIN)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Steady-state replacement requires exactly one offspring slot.");
        }
        assertThatThrownBy(() -> replace(List.of(), children, MIN)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> replace(rows("p", 1), children, MIN)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reusablePolicyNeverInspectsOpaqueSolutionsOrOwnsRandomState() {
        ReplacementPolicy<Opaque> policy = new SteadyStateReplacement<>();
        List<EvaluatedSolution<Opaque>> parents = List.of(new EvaluatedSolution<>(new Opaque(), 4),
                new EvaluatedSolution<>(new Opaque(), 1), new EvaluatedSolution<>(new Opaque(), 3));
        EvaluatedSolution<Opaque> child = new EvaluatedSolution<>(new Opaque(), 2);
        assertThat(policy.replace(parents, List.of(child), MIN, new NoDrawRandom()).get(0)).isSameAs(child);
        assertThat(policy.replace(parents, List.of(child), MAX, new NoDrawRandom()).get(1)).isSameAs(child);
    }

    @Test
    void independentGridPinsDownStrictAcceptanceAndExactlyOnePosition() {
        int cases = 0;
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int n = 2; n <= 8; n++) {
                for (int pattern = 0; pattern < 3; pattern++) {
                    List<EvaluatedSolution<String>> parents = new ArrayList<>();
                    for (int i = 0; i < n; i++) parents.add(new EvaluatedSolution<>("p" + i, pattern == 0 ? i : pattern == 1 ? n - i : 3));
                    int victim = pattern == 2 ? 0 : (pattern == 0 ? (direction == MIN ? n - 1 : 0) : (direction == MIN ? 0 : n - 1));
                    for (int kind = 0; kind < 3; kind++) {
                        double score = kind == 0 ? (direction == MIN ? -100 : 100)
                                : kind == 1 ? parents.get(victim).fitness() : (direction == MIN ? 100 : -100);
                        EvaluatedSolution<String> child = new EvaluatedSolution<>("c", score);
                        List<EvaluatedSolution<String>> result = replace(parents, List.of(child), direction);
                        assertThat(result).hasSize(n);
                        for (int i = 0; i < n; i++) assertThat(result.get(i)).isSameAs(kind == 0 && i == victim ? child : parents.get(i));
                        cases++;
                    }
                }
            }
        }
        assertThat(cases).isEqualTo(126);
    }

    private static <S> List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents,
            List<EvaluatedSolution<S>> children, ObjectiveDirection direction) {
        return new SteadyStateReplacement<S>().replace(parents, children, direction, new NoDrawRandom());
    }
    private static List<EvaluatedSolution<String>> rows(String prefix, double... scores) {
        List<EvaluatedSolution<String>> rows = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) rows.add(new EvaluatedSolution<>(prefix + i, scores[i]));
        return rows;
    }
    private static List<String> ids(List<EvaluatedSolution<String>> rows) { return rows.stream().map(EvaluatedSolution::solution).toList(); }
    private static final class NoDrawRandom extends Random {
        NoDrawRandom() { super(0L); }
        @Override protected int next(int bits) { throw new AssertionError("Steady-state replacement must not draw"); }
    }
    private static final class Opaque {
        @Override public boolean equals(Object o) { throw new AssertionError("Do not inspect solution equality"); }
        @Override public int hashCode() { throw new AssertionError("Do not inspect solution hashing"); }
        @Override public String toString() { throw new AssertionError("Do not inspect solution formatting"); }
    }
}
