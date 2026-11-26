package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class DecodeUtilsRngTest {

    private static final boolean[] BITS = {true, false, true};

    @Test
    void aliasDrawAddsExactlyOneSuppliedDouble() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.25});

        assertThat(DecodeUtils.binaryToDouble(BITS, true, random)).isEqualTo(5.25);

        random.assertDoubleConsumption(1);
        random.assertIntConsumption(0);
    }

    @Test
    void nonAliasDecodingConsumesNoDraws() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0]);

        assertThat(DecodeUtils.binaryToDouble(BITS, false, random)).isEqualTo(5.0);

        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    @Test
    void emptyBitsDecodeToZeroAndAliasAddsOnlyTheSuppliedDraw() {
        ScriptedRandomGenerator noAlias = new ScriptedRandomGenerator(new double[0]);
        assertThat(DecodeUtils.binaryToDouble(new boolean[0], false, noAlias)).isZero();
        noAlias.assertDoubleConsumption(0);

        ScriptedRandomGenerator alias = new ScriptedRandomGenerator(new double[]{0.25});
        assertThat(DecodeUtils.binaryToDouble(new boolean[0], true, alias)).isEqualTo(0.25);
        alias.assertDoubleConsumption(1);
    }

    @Test
    void rejectsNullBitsAndNullGeneratorWithoutConsumingDraws() {
        ScriptedRandomGenerator nullBits = new ScriptedRandomGenerator(new double[]{0.25});
        assertThatThrownBy(() -> DecodeUtils.binaryToDouble(null, true, nullBits))
                .isInstanceOf(IllegalArgumentException.class);
        nullBits.assertDoubleConsumption(0);

        assertThatThrownBy(() -> DecodeUtils.binaryToDouble(BITS, true, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> DecodeUtils.binaryToDouble(BITS, false, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void leavesInputBitsUnchanged() {
        boolean[] bits = {true, false, true};

        DecodeUtils.binaryToDouble(bits, true, new ScriptedRandomGenerator(new double[]{0.5}));

        assertThat(bits).containsExactly(true, false, true);
    }

    @Test
    void suppliedGeneratorDoesNotAdvanceGlobalState() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(42L);
            long[] before = RandomUtils.snapshot();

            DecodeUtils.binaryToDouble(BITS, true, new ScriptedRandomGenerator(new double[]{0.75}));

            assertThat(RandomUtils.snapshot()).containsExactly(before);
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    @Test
    void legacyAliasUsesCurrentGlobalStreamAfterReseed() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(991L);

            double actual = DecodeUtils.binaryToDouble(BITS, true);

            assertThat(actual).isEqualTo(5.0 + new StatefulRandom(991L).nextDouble());
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    @Test
    void legacyAliasUsesRestoredAdvancedGlobalStream() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(7L);
            RandomUtils.nextDouble();
            RandomUtils.nextDouble();
            long[] advanced = RandomUtils.snapshot();
            double expected = 5.0 + StatefulRandom.restore(advanced).nextDouble();

            RandomUtils.restore(advanced);
            double actual = DecodeUtils.binaryToDouble(BITS, true);

            assertThat(actual).isEqualTo(expected);
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }
}
