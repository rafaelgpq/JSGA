package com.rafaelgpq.jsga.random;

import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression oracles for exact primitive and Gaussian sequences, state restoration, ownership and legacy facade delegation. Constants were recorded from the generator before extraction from RandomUtils; tests protect reproducibility, not statistical randomness quality.
 */
class StatefulRandomTest {

    /**
     * Exclusive upper bound for the recorded bounded integer sequence.
     */
    private static final int BOUND = 1_000_000;
    /**
     * Ten frozen bounded integer outputs for seed 42.
     */
    private static final int[] SEED_42_INTS = {
            498451, 404953, 291371, 143935, 669165,
            505597, 21582, 343863, 996347, 180124
    };
    // Recorded from the original nested generator at commit 1ab2b70:
    // seed 42; ten nextInt(1_000_000) calls; then ten nextDouble calls.
    /**
     * Raw double bits of ten draws after the ten bounded integer calls, guarding exact sequence continuity.
     */
    private static final long[] SEED_42_DOUBLE_BITS_AFTER_TEN_INTS = {
            4596550386974101824L,
            4602799480711478459L,
            4604166442863075990L,
            4592127731104628736L,
            4591396592587092608L,
            4606798038698401078L,
            4603577884491473838L,
            4590008269736749560L,
            4604858375057486832L,
            4606659346637368568L
    };
    /**
     * Raw double bits of the first three Gaussian draws from seed 42.
     */
    private static final long[] SEED_42_FIRST_GAUSSIAN_BITS = {
            4606808325700806431L, -4617284408814775713L, -4619775757283865103L
    };
    /**
     * Four-word snapshot after the first Gaussian draw, including the cached second variate and primitive draw count.
     */
    private static final long[] SEED_42_SNAPSHOT_AFTER_ONE_GAUSSIAN = {
            8709371129873690750L, 4L, 1L, -4617284408814775713L
    };
    /**
     * Expected diagnostic for malformed restoration snapshots.
     */
    private static final String INVALID_STATE = "Random generator state is invalid.";

    /**
     * Checks ten bounded integers and ten raw double bit patterns against the frozen oracle, then verifies the exact four-word state with 30 primitive draws.
     */
    @Test
    void primitiveSequenceMatchesRecordedOracle() {
        StatefulRandom random = new StatefulRandom(42L);

        for (int expected : SEED_42_INTS) {
            assertThat(random.nextInt(BOUND)).isEqualTo(expected);
        }
        for (long expectedBits : SEED_42_DOUBLE_BITS_AFTER_TEN_INTS) {
            assertThat(Double.doubleToRawLongBits(random.nextDouble()))
                    .isEqualTo(expectedBits);
        }
        assertThat(random.snapshot())
                .containsExactly(-8466692820785526112L, 30L, 0L, 0L);
    }

    /**
     * Consumes Gaussian and integer draws, reseeds to 42, checks the cleared cache and zero draw count, then replays the frozen integer sequence.
     */
    @Test
    void reseedingResetsStateDrawCountAndGaussianCache() {
        StatefulRandom random = new StatefulRandom(42L);
        random.nextGaussian();
        random.nextInt(BOUND);

        random.setSeed(42L);

        assertThat(random.snapshot()).containsExactly(42L, 0L, 0L, 0L);
        for (int expected : SEED_42_INTS) {
            assertThat(random.nextInt(BOUND)).isEqualTo(expected);
        }
    }

    /**
     * Interleaves two differently seeded streams and checks that the first still produces the frozen sequence while the second tracks its own draw count.
     */
    @Test
    void independentInstancesDoNotShareState() {
        StatefulRandom first = new StatefulRandom(42L);
        StatefulRandom second = new StatefulRandom(7L);

        for (int expected : SEED_42_INTS) {
            assertThat(first.nextInt(BOUND)).isEqualTo(expected);
            second.nextInt(BOUND);
        }
        assertThat(second.snapshot()[1]).isEqualTo(SEED_42_INTS.length);
    }

    /**
     * Captures a snapshot after five draws, records the next five, restores an independent stream and checks both the continuation and original frozen oracle.
     */
    @Test
    void snapshotContinuesPrimitiveSequenceAfterRestore() {
        StatefulRandom random = new StatefulRandom(42L);
        for (int i = 0; i < 5; i++) {
            random.nextInt(BOUND);
        }
        long[] snapshot = random.snapshot();

        int[] continued = new int[5];
        for (int i = 0; i < continued.length; i++) {
            continued[i] = random.nextInt(BOUND);
        }
        StatefulRandom restored = StatefulRandom.restore(snapshot);

        for (int i = 0; i < continued.length; i++) {
            assertThat(restored.nextInt(BOUND)).isEqualTo(continued[i]);
        }
        assertThat(continued).containsExactly(
                SEED_42_INTS[5], SEED_42_INTS[6], SEED_42_INTS[7], SEED_42_INTS[8], SEED_42_INTS[9]);
    }

    /**
     * Verifies the first Gaussian and its snapshot, restores the cached second variate without increasing the primitive count, then verifies the third variate and the count of 12.
     */
    @Test
    void cachedGaussianIsReturnedWithoutConsumingPrimitiveDraws() {
        StatefulRandom random = new StatefulRandom(42L);
        assertThat(random.nextGaussian()).isEqualTo(Double.longBitsToDouble(SEED_42_FIRST_GAUSSIAN_BITS[0]));
        long[] snapshot = random.snapshot();
        assertThat(snapshot).containsExactly(SEED_42_SNAPSHOT_AFTER_ONE_GAUSSIAN);

        StatefulRandom restored = StatefulRandom.restore(snapshot);
        double cached = restored.nextGaussian();

        assertThat(cached).isEqualTo(Double.longBitsToDouble(SEED_42_FIRST_GAUSSIAN_BITS[1]));
        assertThat(restored.snapshot()).containsExactly(8709371129873690750L, 4L, 0L, -4617284408814775713L);
        assertThat(restored.nextGaussian()).isEqualTo(Double.longBitsToDouble(SEED_42_FIRST_GAUSSIAN_BITS[2]));
        assertThat(restored.snapshot()[1]).isEqualTo(12L);
    }

    /**
     * Mutates a returned snapshot and verifies that a fresh snapshot still equals the original oracle.
     */
    @Test
    void snapshotsAreFreshCopies() {
        StatefulRandom random = new StatefulRandom(42L);
        random.nextGaussian();

        long[] returned = random.snapshot();
        returned[0] = 0L;
        returned[2] = 0L;

        assertThat(random.snapshot()).containsExactly(SEED_42_SNAPSHOT_AFTER_ONE_GAUSSIAN);
    }

    /**
     * Mutates the caller-owned snapshot after restore and checks that the restored stream continues the recorded integer sequence independently.
     */
    @Test
    void restoreDoesNotRetainInputArray() {
        StatefulRandom source = new StatefulRandom(42L);
        for (int i = 0; i < 5; i++) {
            source.nextInt(BOUND);
        }
        long[] input = source.snapshot();

        StatefulRandom restored = StatefulRandom.restore(input);
        input[0] = 0L;
        input[1] = 0L;

        for (int i = 5; i < SEED_42_INTS.length; i++) {
            assertThat(restored.nextInt(BOUND)).isEqualTo(SEED_42_INTS[i]);
        }
    }

    /**
     * Checks null, short and long arrays, negative counts, invalid cache flags and nonfinite Gaussian bits; each must throw the expected IllegalArgumentException diagnostic.
     */
    @Test
    void rejectsInvalidSnapshots() {
        assertThatThrownBy(() -> StatefulRandom.restore(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[3]))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[5]))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[]{1L, -1L, 0L, 0L}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[]{1L, 0L, 2L, 0L}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[]{1L, 0L, -1L, 0L}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[]{1L, 0L, 1L, Double.doubleToRawLongBits(Double.NaN)}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
        assertThatThrownBy(() -> StatefulRandom.restore(new long[]{1L, 0L, 1L, Double.doubleToRawLongBits(Double.POSITIVE_INFINITY)}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(INVALID_STATE);
    }

    /**
     * Under the RandomUtils resource lock, verifies that facade and direct instance draws share the expected stream and that Gaussian state matches the oracle. Restores previous global state in a finally block.
     */
    @Test
    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    void legacyFacadeDelegatesToStatefulRandom() {
        long[] saved = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(42L);
            Random instance = RandomUtils.getInstance();

            assertThat(instance).isInstanceOf(StatefulRandom.class);
            assertThat(RandomUtils.nextInt(BOUND)).isEqualTo(SEED_42_INTS[0]);
            assertThat(instance.nextInt(BOUND)).isEqualTo(SEED_42_INTS[1]);

            RandomUtils.initialize(42L);
            assertThat(RandomUtils.nextGaussian()).isEqualTo(Double.longBitsToDouble(SEED_42_FIRST_GAUSSIAN_BITS[0]));
            assertThat(RandomUtils.snapshot()).containsExactly(SEED_42_SNAPSHOT_AFTER_ONE_GAUSSIAN);
        } finally {
            RandomUtils.restore(saved);
        }
    }
}
