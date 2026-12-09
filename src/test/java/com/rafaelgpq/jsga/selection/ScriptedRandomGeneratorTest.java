package com.rafaelgpq.jsga.selection;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the deterministic random test double itself so operator tests can rely on its literal values, consumption counts and diagnostics.
 */
class ScriptedRandomGeneratorTest {

    /**
     * Requires three scripted doubles to be returned in order: 0.1, 0.5, 0.9.
     */
    @Test
    void nextDoubleReturnsScriptedValues() {
        double[] draws = {0.1, 0.5, 0.9};
        var gen = new ScriptedRandomGenerator(draws);

        assertThat(gen.nextDouble()).isEqualTo(0.1);
        assertThat(gen.nextDouble()).isEqualTo(0.5);
        assertThat(gen.nextDouble()).isEqualTo(0.9);
    }

    /**
     * Requires exhaustion on the second double call when only one was supplied, with the expected diagnostic fragments.
     */
    @Test
    void nextDoubleThrowsWhenExhausted() {
        var gen = new ScriptedRandomGenerator(new double[]{0.1});
        gen.nextDouble();

        assertThatThrownBy(gen::nextDouble)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContainingAll("exhausted", "call #2", "only 1");
    }

    /**
     * Requires integer script 0,1,2 under bound three to replay exactly.
     */
    @Test
    void nextIntBoundReturnsScriptedValues() {
        int[] values = {0, 1, 2};
        var gen = new ScriptedRandomGenerator(new double[0], values);

        assertThat(gen.nextInt(3)).isEqualTo(0);
        assertThat(gen.nextInt(3)).isEqualTo(1);
        assertThat(gen.nextInt(3)).isEqualTo(2);
    }

    /**
     * Requires rejection of value three under bound three after one successful draw.
     */
    @Test
    void nextIntBoundValidatesValueAgainstBound() {
        int[] values = {0, 3, 2};  // 3 is outside [0,3)
        var gen = new ScriptedRandomGenerator(new double[0], values);

        gen.nextInt(3);
        assertThatThrownBy(() -> gen.nextInt(3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContainingAll("value 3", "outside", "[0,3)");
    }

    /**
     * Requires rejection of zero bound with a positive-bound diagnostic.
     */
    @Test
    void nextIntBoundRejectsZeroOrNegativeBound() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{0});

        assertThatThrownBy(() -> gen.nextInt(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContainingAll("bound must be positive");
    }

    /**
     * Requires exhaustion on the second bounded integer call when only one was supplied.
     */
    @Test
    void nextIntBoundThrowsWhenExhausted() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{1});
        gen.nextInt(2);

        assertThatThrownBy(() -> gen.nextInt(2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContainingAll("exhausted", "call #2", "only 1");
    }

    /**
     * Requires requested bounds 5,4,3,2,5 in the original call order.
     */
    @Test
    void tracksBoundsSequence() {
        int[] values = {0, 1, 2, 0, 1};
        var gen = new ScriptedRandomGenerator(new double[0], values);

        gen.nextInt(5);
        gen.nextInt(4);
        gen.nextInt(3);
        gen.nextInt(2);
        gen.nextInt(5);

        assertThat(gen.getRequestedBounds()).containsExactly(5, 4, 3, 2, 5);
    }

    /**
     * Intentionally supplies an incorrect expected bound at position one and checks the mismatch diagnostic.
     */
    @Test
    void assertRequestedBoundsFailsOnMismatch() {
        int[] values = {0, 1, 2};
        var gen = new ScriptedRandomGenerator(new double[0], values);

        gen.nextInt(5);
        gen.nextInt(4);
        gen.nextInt(3);

        assertThatThrownBy(() -> gen.assertRequestedBounds(5, 3, 3))
                .isInstanceOf(AssertionError.class)
                .hasMessageContainingAll("position 1", "expected 3", "got 4");
    }

    /**
     * Checks exact consumption assertion succeeds at two draws and fails at three.
     */
    @Test
    void assertDoubleConsumption() {
        var gen = new ScriptedRandomGenerator(new double[]{0.1, 0.5, 0.9});

        gen.nextDouble();
        gen.nextDouble();
        gen.assertDoubleConsumption(2);

        assertThatThrownBy(() -> gen.assertDoubleConsumption(3))
                .isInstanceOf(AssertionError.class)
                .hasMessageContainingAll("Expected 3", "consumed 2");
    }

    /**
     * Checks exact integer consumption assertion succeeds at one draw and fails at two.
     */
    @Test
    void assertIntConsumption() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{0, 1, 2});

        gen.nextInt(3);
        gen.assertIntConsumption(1);

        assertThatThrownBy(() -> gen.assertIntConsumption(2))
                .isInstanceOf(AssertionError.class)
                .hasMessageContainingAll("Expected 2", "consumed 1");
    }

    /**
     * Mutates the original double script after construction and requires the original first value to be returned.
     */
    @Test
    void defensivelyCopiesToubles() {
        double[] original = {0.1, 0.5};
        var gen = new ScriptedRandomGenerator(original);
        original[0] = 0.9;  // Modify original

        // Generator still has the original copy
        assertThat(gen.nextDouble()).isEqualTo(0.1);
    }

    /**
     * Mutates the original integer script after construction and requires the original first value to be returned.
     */
    @Test
    void defensivelyCopiesToInts() {
        int[] original = {0, 1};
        var gen = new ScriptedRandomGenerator(new double[0], original);
        original[0] = 9;  // Modify original

        // Generator still has the original copy
        assertThat(gen.nextInt(2)).isEqualTo(0);
    }

    /**
     * Requires null double-array rejection identifying nextDoubles.
     */
    @Test
    void rejectsNullDoubleArray() {
        assertThatThrownBy(() -> new ScriptedRandomGenerator((double[]) null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("nextDoubles");
    }

    /**
     * Requires null integer-array rejection identifying nextInts.
     */
    @Test
    void rejectsNullIntArray() {
        assertThatThrownBy(() -> new ScriptedRandomGenerator(new double[0], null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("nextInts");
    }

    /**
     * Checks the double counter advances from zero through two as values are consumed.
     */
    @Test
    void getDoubleConsumption() {
        var gen = new ScriptedRandomGenerator(new double[]{0.1, 0.5, 0.9});

        assertThat(gen.getDoubleConsumption()).isEqualTo(0);
        gen.nextDouble();
        assertThat(gen.getDoubleConsumption()).isEqualTo(1);
        gen.nextDouble();
        assertThat(gen.getDoubleConsumption()).isEqualTo(2);
    }

    /**
     * Checks the integer counter advances from zero through two as values are consumed.
     */
    @Test
    void getIntConsumption() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{0, 1, 2});

        assertThat(gen.getIntConsumption()).isEqualTo(0);
        gen.nextInt(3);
        assertThat(gen.getIntConsumption()).isEqualTo(1);
        gen.nextInt(3);
        assertThat(gen.getIntConsumption()).isEqualTo(2);
    }

    /**
     * Interleaves double and integer calls and checks independent counters and final exact consumption.
     */
    @Test
    void mixedDoubleAndIntConsumption() {
        double[] doubles = {0.1, 0.5};
        int[] ints = {0, 1};
        var gen = new ScriptedRandomGenerator(doubles, ints);

        gen.nextDouble();
        assertThat(gen.getDoubleConsumption()).isEqualTo(1);
        assertThat(gen.getIntConsumption()).isEqualTo(0);

        gen.nextInt(2);
        assertThat(gen.getDoubleConsumption()).isEqualTo(1);
        assertThat(gen.getIntConsumption()).isEqualTo(1);

        gen.nextDouble();
        gen.nextInt(2);
        gen.assertDoubleConsumption(2);
        gen.assertIntConsumption(2);
    }
}
