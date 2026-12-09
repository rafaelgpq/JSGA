package com.rafaelgpq.jsga.representation;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression oracles for order-sensitive immutable permutations and universe compatibility, including arbitrary integer identifiers and defensive copies.
 */
class PermutationTest {

    /**
     * First seven-city order used as a fixed expected sequence.
     */
    private static final int[] SEVEN_CITY_FIRST = {3, 5, 7, 2, 1, 4, 6};
    /**
     * Second seven-city order, sharing exactly the first fixture's identifier set.
     */
    private static final int[] SEVEN_CITY_SECOND = {1, 3, 2, 6, 7, 5, 4};

    /**
     * Checks the exact stored order of both seven-city fixtures and that their universes agree although their values differ.
     */
    @Test
    void sevenCityExamplesKeepExactOrderAndShareUniverseButNotValue() {
        Permutation first = Permutation.of(SEVEN_CITY_FIRST);
        Permutation second = Permutation.of(SEVEN_CITY_SECOND);

        assertThat(first.size()).isEqualTo(7);
        assertThat(first.get(0)).isEqualTo(3);
        assertThat(first.get(6)).isEqualTo(6);
        assertThat(second.get(0)).isEqualTo(1);
        assertThat(second.get(6)).isEqualTo(4);
        assertThat(first.toArray()).containsExactly(SEVEN_CITY_FIRST);
        assertThat(second.toArray()).containsExactly(SEVEN_CITY_SECOND);

        assertThat(first.hasSameElementsAs(second)).isTrue();
        assertThat(second.hasSameElementsAs(first)).isTrue();
        assertThat(first).isNotEqualTo(second);
    }

    /**
     * Mutates the input after construction, including introducing a repeated identifier, and verifies the original stored order remains valid.
     */
    @Test
    void constructorCopiesInputSoLaterMutationCannotChangeOrDuplicateStoredValue() {
        int[] input = SEVEN_CITY_FIRST.clone();
        Permutation permutation = Permutation.of(input);
        Permutation fresh = Permutation.of(SEVEN_CITY_FIRST);
        int hash = permutation.hashCode();

        input[0] = 99;
        input[1] = input[2];

        assertThat(permutation.toArray()).containsExactly(SEVEN_CITY_FIRST);
        assertThat(permutation).isEqualTo(fresh);
        assertThat(permutation.hashCode()).isEqualTo(hash);
        assertThat(permutation.hasSameElementsAs(fresh)).isTrue();
    }

    /**
     * Changes one exported array and checks fresh exports retain the original order without sharing mutable storage.
     */
    @Test
    void exportsAreFreshArraysThatCannotChangeTheValue() {
        Permutation permutation = Permutation.of(SEVEN_CITY_FIRST);
        int[] first = permutation.toArray();
        int[] second = permutation.toArray();

        assertThat(first).isNotSameAs(second);
        first[0] = 99;
        assertThat(second).containsExactly(SEVEN_CITY_FIRST);
        assertThat(permutation.get(0)).isEqualTo(3);
        assertThat(permutation.toArray()).containsExactly(SEVEN_CITY_FIRST);
    }

    /**
     * Checks valid empty and singleton permutations, distinct sizes and stored values.
     */
    @Test
    void emptyAndSingletonAreValidWithDistinctValues() {
        Permutation empty = Permutation.of();
        Permutation singleton = Permutation.of(0);

        assertThat(empty.size()).isZero();
        assertThat(empty.toArray()).isEmpty();
        assertThat(empty.toString()).isEqualTo("[]");
        assertThat(empty).isEqualTo(Permutation.of());
        assertThat(empty.hasSameElementsAs(Permutation.of())).isTrue();

        assertThat(singleton.size()).isOne();
        assertThat(singleton.toArray()).containsExactly(0);
        assertThat(singleton.toString()).isEqualTo("[0]");
        assertThat(singleton.hasSameElementsAs(Permutation.of(0))).isTrue();

        assertThat(empty).isNotEqualTo(singleton);
    }

    /**
     * Checks exact retention of negative and extreme integer identifiers without normalization.
     */
    @Test
    void negativeAndIntegerLimitIdentifiersAreRetainedExactly() {
        Permutation extremes = Permutation.of(-1, Integer.MIN_VALUE, 0, Integer.MAX_VALUE);

        assertThat(extremes.size()).isEqualTo(4);
        assertThat(extremes.get(0)).isEqualTo(-1);
        assertThat(extremes.get(1)).isEqualTo(Integer.MIN_VALUE);
        assertThat(extremes.get(2)).isZero();
        assertThat(extremes.get(3)).isEqualTo(Integer.MAX_VALUE);
        assertThat(extremes.toArray()).containsExactly(-1, Integer.MIN_VALUE, 0, Integer.MAX_VALUE);
    }

    /**
     * Requires repeated identifiers to be rejected, including adjacent and nonadjacent repeats, while leaving source arrays unchanged.
     */
    @Test
    void duplicateIdentifiersAreRejectedAndInputIsNotModified() {
        int[] adjacent = {5, 5, 1};
        int[] nonadjacent = {1, 2, 1};
        int[] negative = {-3, 7, -3};
        int[] extreme = {Integer.MAX_VALUE, 0, Integer.MAX_VALUE};

        assertThatThrownBy(() -> Permutation.of(adjacent))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Permutation.of(nonadjacent))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Permutation.of(negative))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Permutation.of(extreme))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(adjacent).containsExactly(5, 5, 1);
        assertThat(nonadjacent).containsExactly(1, 2, 1);
        assertThat(negative).containsExactly(-3, 7, -3);
        assertThat(extreme).containsExactly(Integer.MAX_VALUE, 0, Integer.MAX_VALUE);
    }

    /**
     * Requires NullPointerException for null factory input and null universe-comparison input.
     */
    @Test
    void nullInputAndNullComparisonAreRejected() {
        Permutation permutation = Permutation.of(SEVEN_CITY_FIRST);

        assertThatThrownBy(() -> Permutation.of((int[]) null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> permutation.hasSameElementsAs(null))
                .isInstanceOf(NullPointerException.class);
    }

    /**
     * Checks negative and upper-bound accesses and access to an empty sequence throw IndexOutOfBoundsException.
     */
    @Test
    void indexAccessRejectsOutOfRangeIndexes() {
        Permutation permutation = Permutation.of(SEVEN_CITY_FIRST);
        Permutation empty = Permutation.of();

        assertThatThrownBy(() -> permutation.get(-1))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> permutation.get(permutation.size()))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> empty.get(0))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }

    /**
     * Checks reflexivity, symmetry, transitivity, and inequality for null, unrelated type, different order, length and membership.
     */
    @Test
    void equalityFollowsOrderSensitiveValueContract() {
        Permutation a = Permutation.of(SEVEN_CITY_FIRST);
        Permutation b = Permutation.of(SEVEN_CITY_FIRST);
        Permutation c = Permutation.of(SEVEN_CITY_FIRST);

        assertThat(a).isEqualTo(a);
        assertThat(a).isEqualTo(b);
        assertThat(b).isEqualTo(a);
        assertThat(b).isEqualTo(c);
        assertThat(a).isEqualTo(c);
        assertThat(a).isNotEqualTo(null);
        assertThat(a).isNotEqualTo("[3, 5, 7, 2, 1, 4, 6]");

        assertThat(a).isNotEqualTo(Permutation.of(SEVEN_CITY_SECOND));
        assertThat(a).isNotEqualTo(Permutation.of(3, 5, 7));
        assertThat(a).isNotEqualTo(Permutation.of(3, 5, 7, 2, 1, 4, 8));
    }

    /**
     * Stores a permutation in a map and set, attempts mutations via the original and exported arrays, and verifies lookup by an equal fresh value still succeeds.
     */
    @Test
    void hashLookupStillFindsEqualValueAfterAttemptedMutations() {
        int[] input = SEVEN_CITY_FIRST.clone();
        Permutation stored = Permutation.of(input);
        Map<Permutation, String> map = new HashMap<>();
        Set<Permutation> set = new HashSet<>();
        map.put(stored, "tour");
        set.add(stored);

        input[0] = 99;
        stored.toArray()[1] = 99;

        Permutation lookup = Permutation.of(SEVEN_CITY_FIRST);
        assertThat(map.get(lookup)).isEqualTo("tour");
        assertThat(set.contains(lookup)).isTrue();
    }

    /**
     * Checks universe comparison in both directions for reorderings, unequal lengths and different membership, plus two empty permutations.
     */
    @Test
    void sameUniverseComparisonIgnoresOrderAndDetectsDifferentMembership() {
        Permutation first = Permutation.of(SEVEN_CITY_FIRST);
        Permutation second = Permutation.of(SEVEN_CITY_SECOND);
        Permutation shorter = Permutation.of(3, 5, 7);
        Permutation sameLengthOtherUniverse = Permutation.of(1, 2, 3, 4, 5, 6, 8);

        assertThat(first.hasSameElementsAs(second)).isTrue();
        assertThat(second.hasSameElementsAs(first)).isTrue();
        assertThat(first.hasSameElementsAs(shorter)).isFalse();
        assertThat(shorter.hasSameElementsAs(first)).isFalse();
        assertThat(first.hasSameElementsAs(sameLengthOtherUniverse)).isFalse();
        assertThat(sameLengthOtherUniverse.hasSameElementsAs(first)).isFalse();
        assertThat(Permutation.of().hasSameElementsAs(Permutation.of())).isTrue();
    }

    /**
     * Calls universe comparison in both directions and verifies neither operand changes its order.
     */
    @Test
    void universeComparisonLeavesBothOperandsUnchanged() {
        Permutation first = Permutation.of(SEVEN_CITY_FIRST);
        Permutation second = Permutation.of(SEVEN_CITY_SECOND);

        first.hasSameElementsAs(second);
        second.hasSameElementsAs(first);

        assertThat(first.toArray()).containsExactly(SEVEN_CITY_FIRST);
        assertThat(second.toArray()).containsExactly(SEVEN_CITY_SECOND);
    }

    /**
     * Checks exact diagnostic text for seven-city, empty and extreme-identifier permutations.
     */
    @Test
    void textFormIsDeterministic() {
        assertThat(Permutation.of(SEVEN_CITY_FIRST).toString()).isEqualTo("[3, 5, 7, 2, 1, 4, 6]");
        assertThat(Permutation.of().toString()).isEqualTo("[]");
        assertThat(Permutation.of(-1, Integer.MIN_VALUE, 0, Integer.MAX_VALUE).toString())
                .isEqualTo("[-1, -2147483648, 0, 2147483647]");
    }
}
