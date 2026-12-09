package com.rafaelgpq.jsga.selection;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for ScriptedRandomGenerator test helper.
 *
 * Verifies that the test helper correctly:
 * - Tracks consumption of doubles and bounded integers
 * - Validates scripted values against bounds
 * - Records requested bounds for Fisher-Yates verification
 * - Defensively copies supplied arrays
 * - Rejects null inputs
 * - Fails clearly when scripts are exhausted
 */
class ScriptedRandomGeneratorTest {

    @Test
    void nextDoubleReturnsScriptedValues() {
        double[] draws = {0.1, 0.5, 0.9};
        var gen = new ScriptedRandomGenerator(draws);

        assertThat(gen.nextDouble()).isEqualTo(0.1);
        assertThat(gen.nextDouble()).isEqualTo(0.5);
        assertThat(gen.nextDouble()).isEqualTo(0.9);
    }

    @Test
    void nextDoubleThrowsWhenExhausted() {
        var gen = new ScriptedRandomGenerator(new double[]{0.1});
        gen.nextDouble();

        assertThatThrownBy(gen::nextDouble)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContainingAll("exhausted", "call #2", "only 1");
    }

    @Test
    void nextIntBoundReturnsScriptedValues() {
        int[] values = {0, 1, 2};
        var gen = new ScriptedRandomGenerator(new double[0], values);

        assertThat(gen.nextInt(3)).isEqualTo(0);
        assertThat(gen.nextInt(3)).isEqualTo(1);
        assertThat(gen.nextInt(3)).isEqualTo(2);
    }

    @Test
    void nextIntBoundValidatesValueAgainstBound() {
        int[] values = {0, 3, 2};  // 3 is outside [0,3)
        var gen = new ScriptedRandomGenerator(new double[0], values);

        gen.nextInt(3);
        assertThatThrownBy(() -> gen.nextInt(3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContainingAll("value 3", "outside", "[0,3)");
    }

    @Test
    void nextIntBoundRejectsZeroOrNegativeBound() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{0});

        assertThatThrownBy(() -> gen.nextInt(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContainingAll("bound must be positive");
    }

    @Test
    void nextIntBoundThrowsWhenExhausted() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{1});
        gen.nextInt(2);

        assertThatThrownBy(() -> gen.nextInt(2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContainingAll("exhausted", "call #2", "only 1");
    }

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

    @Test
    void assertIntConsumption() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{0, 1, 2});

        gen.nextInt(3);
        gen.assertIntConsumption(1);

        assertThatThrownBy(() -> gen.assertIntConsumption(2))
                .isInstanceOf(AssertionError.class)
                .hasMessageContainingAll("Expected 2", "consumed 1");
    }

    @Test
    void defensivelyCopiesToubles() {
        double[] original = {0.1, 0.5};
        var gen = new ScriptedRandomGenerator(original);
        original[0] = 0.9;  // Modify original

        // Generator still has the original copy
        assertThat(gen.nextDouble()).isEqualTo(0.1);
    }

    @Test
    void defensivelyCopiesToInts() {
        int[] original = {0, 1};
        var gen = new ScriptedRandomGenerator(new double[0], original);
        original[0] = 9;  // Modify original

        // Generator still has the original copy
        assertThat(gen.nextInt(2)).isEqualTo(0);
    }

    @Test
    void rejectsNullDoubleArray() {
        assertThatThrownBy(() -> new ScriptedRandomGenerator((double[]) null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("nextDoubles");
    }

    @Test
    void rejectsNullIntArray() {
        assertThatThrownBy(() -> new ScriptedRandomGenerator(new double[0], null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("nextInts");
    }

    @Test
    void getDoubleConsumption() {
        var gen = new ScriptedRandomGenerator(new double[]{0.1, 0.5, 0.9});

        assertThat(gen.getDoubleConsumption()).isEqualTo(0);
        gen.nextDouble();
        assertThat(gen.getDoubleConsumption()).isEqualTo(1);
        gen.nextDouble();
        assertThat(gen.getDoubleConsumption()).isEqualTo(2);
    }

    @Test
    void getIntConsumption() {
        var gen = new ScriptedRandomGenerator(new double[0], new int[]{0, 1, 2});

        assertThat(gen.getIntConsumption()).isEqualTo(0);
        gen.nextInt(3);
        assertThat(gen.getIntConsumption()).isEqualTo(1);
        gen.nextInt(3);
        assertThat(gen.getIntConsumption()).isEqualTo(2);
    }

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
