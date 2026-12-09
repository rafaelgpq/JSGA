package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.PersistentIslandRunner.Best;
import com.rafaelgpq.jsga.PersistentIslandRunner.Boundary;
import com.rafaelgpq.jsga.PersistentIslandRunner.IslandSnapshot;
import com.rafaelgpq.jsga.PersistentIslandRunner.Settings;
import com.rafaelgpq.jsga.PersistentIslandRunner.Statistics;
import com.rafaelgpq.jsga.init.ManualInitializer;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.DebugUtils;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistent independent island regression tests for local selection, isolated random streams, migration and ownership, literal boundary replay, cached fitness and historical best provenance. Uses a shared global RNG resource lock.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class PersistentIslandRunnerTest {

    /**
     * Ordered five-member manual four-bit population split into islands of size three and two.
     */
    private static final List<String> MANUAL = List.of("0000", "1000", "1100", "1111", "1110");
    /**
     * Ordered eight-member ring migration fixture with three islands of sizes three, three and two.
     */
    private static final List<String> RING = List.of(
            "11000000", "11111110", "11111111", "11100000",
            "11110000", "10000000", "00000000", "11111000");
    /**
     * Independent negative-one-count objective scores for the ring fixture, in genome order.
     */
    private static final List<Integer> RING_SCORES = List.of(-2, -7, -8, -3, -4, -1, 0, -5);

    /**
     * Requires full tournament selection to use only local candidates before migration, verifies exact initial and first-boundary genomes, statistics, historical best and RNG states, and changes only the second island to check first-island independence.
     */
    @Test
    void fullTournamentSelectsOnlyWithinItsIslandBeforeMigration() {
        Settings settings = manualSettings(0, 2, 1, 0.0);
        PersistentIslandRunner runner = PersistentIslandRunner.manual(settings, MANUAL);
        Boundary initialized = runner.snapshot();
        assertThat(initialized.islands()).extracting(IslandSnapshot::id).containsExactly(0, 1);
        assertRows(initialized.islands().get(0), List.of("0000", "1000", "1100"), 0, -1, -2);
        assertRows(initialized.islands().get(1), List.of("1111", "1110"), -4, -3);
        assertRng(initialized, 3246858695411730098L, 0, 8468297219712610898L, 0);
        assertThat(initialized.statistics()).isEqualTo(new Statistics(5, 5, -4, 0, -10));
        assertThat(initialized.statistics().mean()).isEqualTo(-2.0);
        assertThat(initialized.best()).isEqualTo(new Best(1, 0, 0, -4, "1111"));

        runner.advance();
        Boundary first = runner.snapshot();
        assertRows(first.islands().get(0), List.of("1100", "1100", "1100"), -2, -2, -2);
        assertRows(first.islands().get(1), List.of("1111", "1111"), -4, -4);
        assertCounts(first, 3, 2);
        assertRng(first, 8236884321873742829L, 15, 7440295405750440698L, 8);

        PersistentIslandRunner other = PersistentIslandRunner.manual(settings,
                List.of("0000", "1000", "1100", "1010", "1000"));
        other.advance();
        Boundary changedOtherIsland = other.snapshot();
        assertRows(changedOtherIsland.islands().get(1), List.of("1010", "1010"), -2, -2);
        assertIslandEquals(first.islands().get(0), changedOtherIsland.islands().get(0));
        assertCounts(changedOtherIsland, 3, 2);
        assertRng(changedOtherIsland, 8236884321873742829L, 15, 7440295405750440698L, 8);
    }

    /**
     * Compares separately evolved seed-zero and seed-one runs with interleaved sessions under deliberately changed global RNG states; requires full boundary equivalence and literal final seed-zero RNG words, restoring the global stream in finally.
     */
    @Test
    void interleavedSessionsOwnTheirStreamsAndLeaveTheGlobalGeneratorAlone() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            Settings zero = manualSettings(0, 2, 1, 1.0);
            Settings one = manualSettings(1, 2, 1, 1.0);
            PersistentIslandRunner separateZero = PersistentIslandRunner.manual(zero, MANUAL);
            separateZero.advance();
            separateZero.advance();
            PersistentIslandRunner separateOne = PersistentIslandRunner.manual(one, MANUAL);
            separateOne.advance();
            separateOne.advance();

            RandomUtils.initialize(390L);
            RandomUtils.nextGaussian();
            long[] firstGlobal = RandomUtils.snapshot();
            PersistentIslandRunner interleavedZero = PersistentIslandRunner.manual(zero, MANUAL);
            PersistentIslandRunner interleavedOne = PersistentIslandRunner.manual(one, MANUAL);
            assertThat(RandomUtils.snapshot()).containsExactly(firstGlobal);
            interleavedZero.advance();
            assertThat(RandomUtils.snapshot()).containsExactly(firstGlobal);
            interleavedOne.advance();
            assertThat(RandomUtils.snapshot()).containsExactly(firstGlobal);

            RandomUtils.initialize(900L);
            RandomUtils.nextInt(7);
            long[] secondGlobal = RandomUtils.snapshot();
            interleavedOne.advance();
            assertThat(RandomUtils.snapshot()).containsExactly(secondGlobal);
            interleavedZero.advance();
            assertThat(RandomUtils.snapshot()).containsExactly(secondGlobal);

            Boundary zeroEnd = interleavedZero.snapshot();
            assertRng(zeroEnd, 7058899064562734360L, 78, 2300286335939589698L, 48);
            assertBoundaryEquals(separateZero.snapshot(), zeroEnd);
            assertBoundaryEquals(separateOne.snapshot(), interleavedOne.snapshot());
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Checks the literal five seeded thirteen-bit initial genomes and scores, per-island evaluations and RNG states; all packed arrays have two bytes and the three unused high bits are cleared.
     */
    @Test
    void randomInitializationUsesLiteralIslandStreamsAndClearsTailPadding() {
        PersistentIslandRunner runner = PersistentIslandRunner.random(
                new Settings(5, 13, 2, 0, 2, 1, 1.0, 0.0, "bitflip", 0.0));
        Boundary initial = runner.snapshot();
        assertRows(initial.islands().get(0), List.of("0101110011011", "1001001100010", "0001111000011"),
                -8, -5, -6);
        assertRows(initial.islands().get(1), List.of("0001000110000", "0011100000110"), -3, -5);
        assertCounts(initial, 3, 2);
        assertRng(initial, 555515005962222321L, 3, -5623761289060095364L, 2);
        for (IslandSnapshot island : initial.islands()) {
            assertThat(island.population().getAll()).allSatisfy(member -> {
                assertThat(member.getGene()).hasSize(2);
                assertThat(member.getGene()[1] & 0xe0).isZero();
            });
        }
    }

    /**
     * Uses two one-member one-bit islands; after one epoch requires the two genomes to exchange islands, one evaluation per island and one primitive RNG draw per island, without pairing.
     */
    @Test
    void singletonIslandsSelectTheirOnlyParentAndMigrateWithoutPairing() {
        Settings settings = new Settings(2, 1, 2, 0, 1, 1, 1.0, 1.0, "bitflip", 0.0);
        PersistentIslandRunner runner = PersistentIslandRunner.manual(settings, List.of("0", "1"));
        runner.advance();
        Boundary first = runner.snapshot();
        assertRows(first.islands().get(0), List.of("1"), -1);
        assertRows(first.islands().get(1), List.of("0"), 0);
        assertCounts(first, 1, 1);
        assertThat(first.islands().get(0).randomState()).containsExactly(-3799170558974623033L, 1, 0, 0);
        assertThat(first.islands().get(1).randomState()).containsExactly(1422267965326257767L, 1, 0, 0);
    }

    /**
     * Mutates an exported population member and RNG array, verifying sibling ownership, earlier history, live population, historical best, RNG state and evaluation counts remain intact.
     */
    @Test
    void snapshotChangesCannotReachSiblingsHistoryOrTheLiveRun() {
        PersistentIslandRunner runner = PersistentIslandRunner.manual(manualSettings(0, 2, 1, 0.0), MANUAL);
        Boundary initial = runner.snapshot();
        runner.advance();
        Boundary owned = runner.snapshot();
        IslandSnapshot first = owned.islands().get(0);
        Individual edited = first.population().get(0);
        assertThat(edited).isNotSameAs(first.population().get(1));
        assertThat(edited.getGene()).isNotSameAs(first.population().get(1).getGene());
        edited.getGene()[0] = 0;
        edited.setFitness(50);
        edited.setNeedsEvaluation(true);
        first.randomState()[0] = 0;

        assertThat(genome(first.population().get(1))).isEqualTo("1100");
        assertRows(initial.islands().get(0), List.of("0000", "1000", "1100"), 0, -1, -2);
        Boundary live = runner.snapshot();
        assertRows(live.islands().get(0), List.of("1100", "1100", "1100"), -2, -2, -2);
        assertThat(live.islands().get(0).best()).isEqualTo(new Best(0, 0, 2, -2, "1100"));
        assertRng(live, 8236884321873742829L, 15, 7440295405750440698L, 8);
        assertCounts(live, 3, 2);
    }

    /**
     * Compares migration enabled and disabled at the same seed, requiring exact population rows, ten direct evaluations in both cases and identical RNG states. Migrated caches remain clean, and the historical best minus four survives as provenance even when absent from the current population.
     */
    @Test
    void migrationUsesCleanCachesAndKeepsDirectEvaluationHistory() {
        PersistentIslandRunner swapping = PersistentIslandRunner.manual(manualSettings(0, 1, 1, 1.0), MANUAL);
        PersistentIslandRunner isolated = PersistentIslandRunner.manual(manualSettings(0, 1, 0, 1.0), MANUAL);
        swapping.advance();
        isolated.advance();
        Boundary migrated = swapping.snapshot();
        Boundary noMigration = isolated.snapshot();

        assertRows(migrated.islands().get(0), List.of("0000", "0011", "0011"), 0, -2, -2);
        assertRows(migrated.islands().get(1), List.of("0011", "0000"), -2, 0);
        assertRows(noMigration.islands().get(0), List.of("0011", "0011", "0011"), -2, -2, -2);
        assertRows(noMigration.islands().get(1), List.of("0000", "0000"), 0, 0);
        assertCounts(migrated, 6, 4);
        assertCounts(noMigration, 6, 4);
        assertRng(migrated, 5152878879987232229L, 39, 5384291777826100298L, 24);
        assertRng(noMigration, 5152878879987232229L, 39, 5384291777826100298L, 24);
        assertThat(migrated.statistics()).isEqualTo(new Statistics(10, 5, -2, 0, -6));
        assertThat(migrated.statistics().mean()).isEqualTo(-1.2);
        assertThat(migrated.islands().get(0).statistics().mean()).isEqualTo(-4.0 / 3);
        assertThat(migrated.islands().get(1).statistics().mean()).isEqualTo(-1.0);
        assertThat(migrated.islands()).extracting(IslandSnapshot::best)
                .containsExactly(new Best(0, 0, 2, -2, "1100"), new Best(1, 0, 0, -4, "1111"));
        assertThat(migrated.best()).isEqualTo(new Best(1, 0, 0, -4, "1111"));
    }

    /**
     * Tests simultaneous ring migration on uneven island sizes with literal genome IDs and cached scores, retained source references and detached copies. Also checks caps at migration size three and reference-preserving no-op at size zero.
     */
    @Test
    void ringUsesFrozenOutboundRowsPreservesSourcesAndHonorsBothSizeCaps() {
        List<Population> populations = ringFixture();
        Individual sourceThree = populations.get(0).get(2);
        Individual sourceFive = populations.get(1).get(1);
        Individual originalEight = populations.get(2).get(1);
        PersistentIslandRunner.migrateRing(populations, 2);

        assertRing(populations, List.of(8, 7, 3), List.of(2, 5, 3), List.of(5, 4));
        assertThat(populations.get(0).get(2)).isSameAs(sourceThree);
        assertThat(populations.get(1).get(1)).isSameAs(sourceFive);
        Individual copiedThree = populations.get(1).get(2);
        Individual copiedEight = populations.get(0).get(0);
        assertThat(copiedThree).isNotSameAs(sourceThree);
        assertThat(copiedThree.getGene()).isNotSameAs(sourceThree.getGene());
        assertThat(copiedEight).isNotSameAs(originalEight);
        assertThat(copiedEight.getGene()).isNotSameAs(originalEight.getGene());
        copiedThree.flipBit(0);
        originalEight.flipBit(0);
        assertThat(genome(sourceThree)).isEqualTo("11111111");
        assertThat(genome(copiedEight)).isEqualTo("11111000");

        List<Population> capped = ringFixture();
        PersistentIslandRunner.migrateRing(capped, 3);
        assertRing(capped, List.of(8, 7, 3), List.of(2, 1, 3), List.of(5, 4));

        List<Population> disabled = ringFixture();
        List<Individual> originalSlots = disabled.stream().flatMap(population -> population.getAll().stream()).toList();
        PersistentIslandRunner.migrateRing(disabled, 0);
        List<Individual> after = disabled.stream().flatMap(population -> population.getAll().stream()).toList();
        assertThat(after).hasSize(originalSlots.size());
        for (int i = 0; i < after.size(); i++) {
            assertThat(after.get(i)).isSameAs(originalSlots.get(i));
        }
    }

    /**
     * Sets adjusted fitness to values that reverse raw-score rankings; requires migration to use raw scores and local slot order for source cutoff and recipient ties, yielding the exact two resulting genome lists.
     */
    @Test
    void migrationBreaksSourceCutoffAndRecipientTiesInLocalSlotOrder() {
        Population first = evaluated(List.of("100", "010", "110"), List.of(-1, -1, -2));
        Population second = evaluated(List.of("001", "011", "101"), List.of(-1, -2, -2));
        // Scaled values would change both rankings. The ring uses only raw scores.
        first.get(0).setFitness(3);
        first.get(1).setFitness(2);
        first.get(2).setFitness(1);
        second.get(0).setFitness(1);
        second.get(1).setFitness(2);
        second.get(2).setFitness(3);
        PersistentIslandRunner.migrateRing(List.of(first, second), 2);
        assertThat(first.getAll()).extracting(PersistentIslandRunnerTest::genome)
                .containsExactly("011", "101", "110");
        assertThat(second.getAll()).extracting(PersistentIslandRunnerTest::genome)
                .containsExactly("110", "100", "101");
    }

    /**
     * Checks every literal replay boundary from epoch zero through four, including exact genomes, per-island counts, RNG words and historical best records; final current population all has score minus four with 25 evaluations.
     */
    @Test
    void uninterruptedEvolutionMatchesEveryLiteralReplayBoundary() {
        PersistentIslandRunner runner = PersistentIslandRunner.manual(manualSettings(0, 2, 1, 1.0), MANUAL);
        assertEpoch(runner, 0, MANUAL.subList(0, 3), MANUAL.subList(3, 5),
                3246858695411730098L, 0, 8468297219712610898L, 0);
        runner.advance();
        assertEpoch(runner, 1, List.of("0011", "0011", "0011"), List.of("0000", "0000"),
                5152878879987232229L, 39, 5384291777826100298L, 24);
        runner.advance();
        Boundary second = assertEpoch(runner, 2, List.of("1111", "1100", "1100"), List.of("1100", "1111"),
                7058899064562734360L, 78, 2300286335939589698L, 48);
        assertThat(second.statistics().mean()).isEqualTo(-14.0 / 5);
        runner.advance();
        assertEpoch(runner, 3, List.of("0000", "0000", "0000"), List.of("0000", "0000"),
                8964919249138236491L, 117, -783719105946920902L, 72);
        runner.advance();
        Boundary fourth = assertEpoch(runner, 4, List.of("1111", "1111", "1111"), List.of("1111", "1111"),
                -7575804639995812994L, 156, -3867724547833431502L, 96);
        assertThat(fourth.statistics()).isEqualTo(new Statistics(25, 5, -4, -4, -20));
        assertThat(fourth.statistics().mean()).isEqualTo(-4.0);
    }

    /**
     * Uses Gaussian mutation on islands of sizes three and two; after one epoch requires the first island to retain a cached Gaussian and the second to have no cached variate.
     */
    @Test
    void gaussianMutationKeepsEachIslandsCacheInItsOwnSnapshot() {
        Settings settings = new Settings(5, 1, 2, 0, 2, 1, 1.0, 0.0, "gaussian", 1.0);
        PersistentIslandRunner runner = PersistentIslandRunner.manual(settings, List.of("0", "0", "1", "0", "1"));
        runner.advance();
        Boundary boundary = runner.snapshot();
        assertThat(boundary.islands().get(0).randomState()[2]).isEqualTo(1);
        assertThat(boundary.islands().get(1).randomState()[2]).isZero();
    }

    /**
     * Rejects invalid island count, zero gene width, zero migration interval, excessive migration size, NaN selection pressure, out-of-range rates, unsupported mutation and invalid manual genomes before running.
     */
    @Test
    void rejectsInvalidShapeRatesAndManualGenomesBeforeRun() {
        assertThatThrownBy(() -> new Settings(2, 1, 3, 0, 1, 1, 1.0, 0, "bitflip", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Island count");
        assertThatThrownBy(() -> new Settings(2, 0, 2, 0, 1, 1, 1.0, 0, "bitflip", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Gene length");
        assertThatThrownBy(() -> new Settings(2, 1, 2, 0, 0, 1, 1.0, 0, "bitflip", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("interval");
        assertThatThrownBy(() -> new Settings(2, 1, 2, 0, 1, 3, 1.0, 0, "bitflip", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Migration size");
        assertThatThrownBy(() -> new Settings(2, 1, 2, 0, 1, 1, Double.NaN, 0, "bitflip", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("pressure");
        assertThatThrownBy(() -> new Settings(2, 1, 2, 0, 1, 1, 1.0, -0.1, "bitflip", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Crossover rate");
        assertThatThrownBy(() -> new Settings(2, 1, 2, 0, 1, 1, 1.0, 0, "bitflip", 1.1))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Mutation rate");
        assertThatThrownBy(() -> new Settings(2, 1, 2, 0, 1, 1, 1.0, 0, "swap", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("bitflip and gaussian");
        Settings settings = manualSettings(0, 1, 1, 0);
        assertThatThrownBy(() -> PersistentIslandRunner.manual(settings, MANUAL.subList(0, 4)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("one genome per");
        assertThatThrownBy(() -> PersistentIslandRunner.manual(settings, List.of("0000", "1000", "1100", "1111", "10x0")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("binary strings");
    }

    /**
     * Constructs the common five-member four-bit two-island fixture with full tournament pressure, zero crossover and bit-flip mutation.
     * @param seed run seed
     * @param interval migration epoch interval
     * @param migrants requested migrants per island
     * @param mutationRate per-locus mutation probability
     * @return settings fixture
     */
    private static Settings manualSettings(long seed, int interval, int migrants, double mutationRate) {
        return new Settings(5, 4, 2, seed, interval, migrants, 1.0, 0.0, "bitflip", mutationRate);
    }

    /**
     * Checks epoch, literal island genomes, independently counted scores, evaluations proportional to epoch plus one, exact RNG words and historical best provenance; returns the checked boundary for further assertions.
     * @param runner source runner
     * @param epoch expected completed epoch
     * @param first first island genomes
     * @param second second island genomes
     * @param firstState first island RNG state
     * @param firstDraws first island primitive draw count
     * @param secondState second island RNG state
     * @param secondDraws second island primitive draw count
     * @return checked snapshot
     */
    private static Boundary assertEpoch(PersistentIslandRunner runner, int epoch, List<String> first, List<String> second,
                                        long firstState, long firstDraws, long secondState, long secondDraws) {
        Boundary boundary = runner.snapshot();
        assertThat(boundary.completedEpoch()).isEqualTo(epoch);
        assertRows(boundary.islands().get(0), first, rawScores(first));
        assertRows(boundary.islands().get(1), second, rawScores(second));
        assertCounts(boundary, 3L * (epoch + 1), 2L * (epoch + 1));
        assertRng(boundary, firstState, firstDraws, secondState, secondDraws);
        Best expectedFirst = epoch == 4 ? new Best(0, 4, 0, -4, "1111") : new Best(0, 0, 2, -2, "1100");
        Best expectedSecond = new Best(1, 0, 0, -4, "1111");
        assertThat(boundary.islands()).extracting(IslandSnapshot::best).containsExactly(expectedFirst, expectedSecond);
        assertThat(boundary.best()).isEqualTo(expectedSecond);
        return boundary;
    }

    /**
     * Computes independent negative one-bit counts from logical strings.
     * @param genes ordered logical genomes
     * @return objective score per genome
     */
    private static int[] rawScores(List<String> genes) {
        return genes.stream().mapToInt(gene -> -(int) gene.chars().filter(bit -> bit == '1').count()).toArray();
    }

    /**
     * Checks genome order, score count and both clean cached objective values per island slot.
     * @param island observed island
     * @param genes expected logical strings
     * @param scores expected negative one-count scores
     */
    private static void assertRows(IslandSnapshot island, List<String> genes, int... scores) {
        assertThat(island.population().getAll()).extracting(PersistentIslandRunnerTest::genome)
                .containsExactlyElementsOf(genes);
        assertThat(scores).hasSize(genes.size());
        for (int slot = 0; slot < scores.length; slot++) {
            assertCleanScore(island.population().get(slot), scores[slot]);
        }
    }

    /**
     * Requires equal raw and adjusted fitness and a clear evaluation-needed flag.
     * @param member observed individual
     * @param score expected objective
     */
    private static void assertCleanScore(Individual member, int score) {
        assertThat(member.getRawFitness()).isEqualTo(score);
        assertThat(member.getFitness()).isEqualTo(score);
        assertThat(member.needsEvaluation()).isFalse();
    }

    /**
     * Checks per-island evaluation totals in order and their sum in global statistics.
     * @param boundary observed boundary
     * @param first first island count
     * @param second second island count
     */
    private static void assertCounts(Boundary boundary, long first, long second) {
        assertThat(boundary.islands()).extracting(island -> island.statistics().evaluations())
                .containsExactly(first, second);
        assertThat(boundary.statistics().evaluations()).isEqualTo(first + second);
    }

    /**
     * Checks four-word random states for both islands, including zero Gaussian-cache flag and payload.
     * @param boundary observed boundary
     * @param firstState first state word
     * @param firstDraws first draw count
     * @param secondState second state word
     * @param secondDraws second draw count
     */
    private static void assertRng(Boundary boundary, long firstState, long firstDraws,
                                  long secondState, long secondDraws) {
        assertThat(boundary.islands().get(0).randomState()).containsExactly(firstState, firstDraws, 0, 0);
        assertThat(boundary.islands().get(1).randomState()).containsExactly(secondState, secondDraws, 0, 0);
    }

    /**
     * Compares completed epoch, historical best, aggregate statistics and all islands in order through the island assertion helper.
     * @param expected reference boundary
     * @param actual observed boundary
     */
    private static void assertBoundaryEquals(Boundary expected, Boundary actual) {
        assertThat(actual.completedEpoch()).isEqualTo(expected.completedEpoch());
        assertThat(actual.best()).isEqualTo(expected.best());
        assertThat(actual.statistics()).isEqualTo(expected.statistics());
        assertThat(actual.islands()).hasSize(expected.islands().size());
        for (int i = 0; i < expected.islands().size(); i++) {
            assertIslandEquals(expected.islands().get(i), actual.islands().get(i));
        }
    }

    /**
     * Compares island ID, historical best, statistics, RNG words and ordered logical genomes with independently computed clean scores.
     * @param expected reference island
     * @param actual observed island
     */
    private static void assertIslandEquals(IslandSnapshot expected, IslandSnapshot actual) {
        assertThat(actual.id()).isEqualTo(expected.id());
        assertThat(actual.best()).isEqualTo(expected.best());
        assertThat(actual.statistics()).isEqualTo(expected.statistics());
        assertThat(actual.randomState()).containsExactly(expected.randomState());
        List<String> genes = expected.population().getAll().stream().map(PersistentIslandRunnerTest::genome).toList();
        assertRows(actual, genes, rawScores(genes));
    }

    /**
     * Constructs three freshly evaluated populations from the ring genome and score fixtures, using contiguous partitions of sizes three, three and two.
     * @return fixture populations in ring order
     */
    private static List<Population> ringFixture() {
        return List.of(evaluated(RING.subList(0, 3), RING_SCORES.subList(0, 3)),
                evaluated(RING.subList(3, 6), RING_SCORES.subList(3, 6)),
                evaluated(RING.subList(6, 8), RING_SCORES.subList(6, 8)));
    }

    /**
     * Initializes a packed population from the supplied logical genomes and assigns both cached scores with clean flags.
     * @param genomes ordered logical genomes
     * @param scores corresponding objective scores
     * @return evaluated population fixture
     */
    private static Population evaluated(List<String> genomes, List<Integer> scores) {
        Population population = PopulationFactory.create(genomes.size(), genomes.get(0).length());
        new ManualInitializer(genomes).initialize(population);
        for (int slot = 0; slot < genomes.size(); slot++) {
            Individual member = population.get(slot);
            member.setRawFitness(scores.get(slot));
            member.setFitness(scores.get(slot));
            member.setNeedsEvaluation(false);
        }
        return population;
    }

    /**
     * Checks each island's genome order against one-based fixture IDs and verifies the matching cached objective scores and clean flags.
     * @param populations observed island populations
     * @param first expected first island IDs
     * @param second expected second island IDs
     * @param third expected third island IDs
     */
    private static void assertRing(List<Population> populations, List<Integer> first, List<Integer> second,
                                   List<Integer> third) {
        List<List<Integer>> islandIds = List.of(first, second, third);
        for (int islandId = 0; islandId < populations.size(); islandId++) {
            Population population = populations.get(islandId);
            List<Integer> expected = islandIds.get(islandId);
            assertThat(population.getAll()).extracting(PersistentIslandRunnerTest::genome)
                    .containsExactlyElementsOf(expected.stream().map(id -> RING.get(id - 1)).toList());
            for (int slot = 0; slot < expected.size(); slot++) {
                assertCleanScore(population.get(slot), RING_SCORES.get(expected.get(slot) - 1));
            }
        }
    }

    /**
     * Converts the member's packed genome to a logical bit string, excluding padding.
     * @param individual source member
     * @return logical genome string
     */
    private static String genome(Individual individual) {
        return DebugUtils.toBinaryString(individual.getGene(), individual.getGeneLength());
    }
}
