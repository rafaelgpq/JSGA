package com.rafaelgpq.jsga.representation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IntegerAssignmentTest {
    @Test
    void arrayFactoryKeepsOrderAndDuplicates() {
        IntegerAssignment assignment = IntegerAssignment.of(4, 3, 0, 3, 1, 1);
        assertThat(assignment.size()).isEqualTo(5);
        assertThat(assignment.toArray()).containsExactly(3, 0, 3, 1, 1);
        assertThat(assignment.toList()).containsExactly(3, 0, 3, 1, 1);
        assertThat(assignment.upperBoundExclusive()).isEqualTo(4);
    }

    @Test
    void listFactoryKeepsOrderAndDuplicates() {
        IntegerAssignment assignment = IntegerAssignment.copyOf(4, List.of(2, 2, 0, 3));
        assertThat(assignment.toArray()).containsExactly(2, 2, 0, 3);
        assertThat(assignment).isEqualTo(IntegerAssignment.of(4, 2, 2, 0, 3));
    }

    @Test
    void endpointsZeroAndBoundMinusOneAreAccepted() {
        IntegerAssignment assignment = IntegerAssignment.of(5, 0, 4, 0, 4);
        assertThat(assignment.toArray()).containsExactly(0, 4, 0, 4);
        assertThat(IntegerAssignment.copyOf(5, List.of(4, 0))).isEqualTo(IntegerAssignment.of(5, 4, 0));
    }

    @Test
    void singletonBoundOneAcceptsOnlyZero() {
        IntegerAssignment assignment = IntegerAssignment.of(1, 0, 0, 0);
        assertThat(assignment.toArray()).containsExactly(0, 0, 0);
        assertThatThrownBy(() -> IntegerAssignment.of(1, 0, 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void largeBoundAcceptsIntegerMaxValueMinusOne() {
        int bound = Integer.MAX_VALUE;
        IntegerAssignment assignment = IntegerAssignment.of(bound, 0, bound - 1);
        assertThat(assignment.get(1)).isEqualTo(Integer.MAX_VALUE - 1);
        assertThat(assignment.upperBoundExclusive()).isEqualTo(Integer.MAX_VALUE);
        assertThatThrownBy(() -> IntegerAssignment.of(bound, bound))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void negativeAndBoundValuesAreRejectedInBothFactories() {
        for (int value : new int[] {-1, Integer.MIN_VALUE, 4, Integer.MAX_VALUE}) {
            int finalValue = value;
            assertThatThrownBy(() -> IntegerAssignment.of(4, 0, finalValue))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> IntegerAssignment.copyOf(4, List.of(0, finalValue)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void nullArrayAndNullListAreRejected() {
        assertThatThrownBy(() -> IntegerAssignment.of(4, (int[]) null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(4, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void nullElementInListIsRejected() {
        List<Integer> values = new ArrayList<>();
        values.add(1);
        values.add(null);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(4, values)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void emptyValuesAreRejected() {
        assertThatThrownBy(() -> IntegerAssignment.of(4)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> IntegerAssignment.of(4, new int[0])).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(4, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nonPositiveBoundsAreRejectedInBothFactories() {
        for (int bound : new int[] {0, -1, Integer.MIN_VALUE}) {
            int finalBound = bound;
            assertThatThrownBy(() -> IntegerAssignment.of(finalBound, 0))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> IntegerAssignment.copyOf(finalBound, List.of(0)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void invalidBoundIsReportedBeforeNullArguments() {
        assertThatThrownBy(() -> IntegerAssignment.of(0, (int[]) null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(0, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void firstInvalidElementDeterminesTheException() {
        List<Integer> nullThenRange = new ArrayList<>();
        nullThenRange.add(null);
        nullThenRange.add(9);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(4, nullThenRange))
                .isInstanceOf(NullPointerException.class);

        List<Integer> rangeThenNull = new ArrayList<>();
        rangeThenNull.add(9);
        rangeThenNull.add(null);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(4, rangeThenNull))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> IntegerAssignment.of(4, 9, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void longAssignmentKeepsEveryValueWithoutLengthLimit() {
        int length = 10_000;
        int[] values = new int[length];
        for (int i = 0; i < length; i++) {
            values[i] = i % 3;
        }
        IntegerAssignment assignment = IntegerAssignment.of(3, values);
        assertThat(assignment.size()).isEqualTo(length);
        assertThat(assignment.get(0)).isEqualTo(0);
        assertThat(assignment.get(length - 1)).isEqualTo((length - 1) % 3);
        assertThat(assignment.toArray()).containsExactly(values);
        assertThat(IntegerAssignment.copyOf(3, assignment.toList())).isEqualTo(assignment);
    }

    @Test
    void arrayInputIsCopiedAndOutputsAreIndependent() {
        int[] source = {1, 2, 3};
        IntegerAssignment assignment = IntegerAssignment.of(4, source);
        source[0] = 0;
        assertThat(assignment.toArray()).containsExactly(1, 2, 3);

        int[] copy = assignment.toArray();
        copy[1] = 0;
        assertThat(assignment.toArray()).containsExactly(1, 2, 3);
        assertThat(assignment.get(1)).isEqualTo(2);
    }

    @Test
    void listInputIsCopiedAndOutputIsUnmodifiable() {
        List<Integer> source = new ArrayList<>(List.of(1, 2, 3));
        IntegerAssignment assignment = IntegerAssignment.copyOf(4, source);
        source.clear();
        source.add(0);
        assertThat(assignment.toList()).containsExactly(1, 2, 3);

        List<Integer> view = assignment.toList();
        assertThatThrownBy(() -> view.set(0, 0)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> view.add(0)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(assignment.toList()).containsExactly(1, 2, 3);
    }

    @Test
    void indexAccessCoversBoundariesAndRejectsInvalidIndexes() {
        IntegerAssignment assignment = IntegerAssignment.of(4, 3, 1, 0);
        assertThat(assignment.get(0)).isEqualTo(3);
        assertThat(assignment.get(2)).isEqualTo(0);
        assertThatThrownBy(() -> assignment.get(-1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> assignment.get(3)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> assignment.get(Integer.MIN_VALUE)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    void equalityIsReflexiveSymmetricAndTransitive() {
        IntegerAssignment a = IntegerAssignment.of(4, 0, 1, 2);
        IntegerAssignment b = IntegerAssignment.copyOf(4, List.of(0, 1, 2));
        IntegerAssignment c = IntegerAssignment.of(4, new int[] {0, 1, 2});
        assertThat(a).isEqualTo(a);
        assertThat(a).isEqualTo(b);
        assertThat(b).isEqualTo(a);
        assertThat(b).isEqualTo(c);
        assertThat(a).isEqualTo(c);
    }

    @Test
    void inequalityIsDetectedForBoundOrderLengthValueTypeAndNull() {
        IntegerAssignment base = IntegerAssignment.of(4, 0, 1, 2);
        assertThat(base).isNotEqualTo(IntegerAssignment.of(5, 0, 1, 2));
        assertThat(base).isNotEqualTo(IntegerAssignment.of(4, 1, 0, 2));
        assertThat(base).isNotEqualTo(IntegerAssignment.of(4, 0, 1));
        assertThat(base).isNotEqualTo(IntegerAssignment.of(4, 0, 1, 3));
        assertThat(base).isNotEqualTo(List.of(0, 1, 2));
        assertThat(base).isNotEqualTo(Arrays.asList(0, 1, 2));
        assertThat(base).isNotEqualTo(null);
    }

    @Test
    void hashCodeIsConsistentWithEquality() {
        IntegerAssignment a = IntegerAssignment.of(4, 0, 1, 2);
        IntegerAssignment b = IntegerAssignment.copyOf(4, List.of(0, 1, 2));
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a.hashCode()).isEqualTo(IntegerAssignment.of(4, 0, 1, 2).hashCode());
        Set<IntegerAssignment> set = new HashSet<>(List.of(a, b));
        assertThat(set).hasSize(1);
    }

    @Test
    void stringFormIsDeterministicAndIncludesBoundAndOrderedValues() {
        IntegerAssignment assignment = IntegerAssignment.of(4, 0, 3, 1);
        assertThat(assignment.toString()).isEqualTo("IntegerAssignment[bound=4, values=[0, 3, 1]]");
        assertThat(assignment.toString()).isEqualTo(IntegerAssignment.copyOf(4, List.of(0, 3, 1)).toString());
    }

    @Test
    void exhaustiveSmallDomainRoundTripsAndStaysInRange() {
        int bound = 3;
        for (int a = 0; a < bound; a++) {
            for (int b = 0; b < bound; b++) {
                for (int c = 0; c < bound; c++) {
                    IntegerAssignment assignment = IntegerAssignment.of(bound, a, b, c);
                    assertThat(assignment.toList()).containsExactly(a, b, c);
                    assertThat(IntegerAssignment.copyOf(bound, assignment.toList())).isEqualTo(assignment);
                    for (int index = 0; index < assignment.size(); index++) {
                        assertThat(assignment.get(index)).isBetween(0, bound - 1);
                    }
                }
            }
        }
    }

    @Test
    void everyBoundFromOneToEightRejectsExactlyTheBoundValue() {
        for (int bound = 1; bound <= 8; bound++) {
            IntegerAssignment last = IntegerAssignment.of(bound, bound - 1);
            assertThat(last.get(0)).isEqualTo(bound - 1);
            int finalBound = bound;
            assertThatThrownBy(() -> IntegerAssignment.of(finalBound, finalBound))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void graphColoringStyleAssignmentUsesFourColorBound() {
        IntegerAssignment colors = IntegerAssignment.copyOf(4, List.of(0, 1, 2, 3, 0));
        assertThat(colors.upperBoundExclusive()).isEqualTo(4);
        assertThat(colors.size()).isEqualTo(5);
        assertThatThrownBy(() -> IntegerAssignment.copyOf(4, List.of(0, 1, 4)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void binPackingStyleAssignmentUsesItemCountBound() {
        int[] weights = {7, 5, 9};
        IntegerAssignment bins = IntegerAssignment.of(weights.length, 2, 0, 2);
        assertThat(bins.upperBoundExclusive()).isEqualTo(weights.length);
        assertThat(bins.toArray()).containsExactly(2, 0, 2);
        assertThatThrownBy(() -> IntegerAssignment.of(weights.length, 3, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
