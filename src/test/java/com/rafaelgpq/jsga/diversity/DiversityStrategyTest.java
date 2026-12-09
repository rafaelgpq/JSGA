package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

/**
 * Regression tests for random immigrants, consensus crowding, transient island migration and fitness sharing, covering exact cached state, ordering, ownership and malformed inputs. Uses the global RNG resource lock.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class DiversityStrategyTest {

    /**
     * Reseeds the legacy RNG to 271 before each test for reproducible fixture behavior.
     */
    @BeforeEach
    void seedRandomGenerator() {
        RandomUtils.initialize(271L);
    }

    /**
     * Requires exactly three of five slots to receive distinct dirty individuals with valid thirteen-bit packed padding; unreplaced slots retain their original references.
     */
    @Test
    void randomImmigrantsReplaceDistinctIndividualsWithDirtyValidGenomes() {
        Population population = population(5, 13);
        Individual[] oldIndividuals = population.getAll().toArray(new Individual[0]);

        new RandomImmigrantsStrategy(3, 13).apply(population, 0);

        int replaced = 0;
        for (int i = 0; i < population.size(); i++) {
            if (population.get(i).needsEvaluation()) {
                replaced++;
                assertThat(population.get(i)).isNotSameAs(oldIndividuals[i]);
                assertThat(population.get(i).getGene()).hasSize(2);
                assertThat(population.get(i).getGene()[1] & 0b11100000).isZero();
            } else {
                assertThat(population.get(i)).isSameAs(oldIndividuals[i]);
            }
        }
        assertThat(replaced).isEqualTo(3);
    }

    /**
     * Requires consensus crowding of four identical nine-bit genomes to protect the best reference, mark three replacements dirty and preserve valid padding.
     */
    @Test
    void crowdingReplacesConsensusClonesButPreservesAtLeastTheBestIndividual() {
        Population population = population(4, 9);
        set(population.get(0), new byte[]{0, 0}, -1.0);
        set(population.get(1), new byte[]{0, 0}, -2.0);
        set(population.get(2), new byte[]{0, 0}, -3.0);
        set(population.get(3), new byte[]{0, 0}, -4.0);
        Individual best = population.get(3);

        new CrowdingStrategy(9, 0.3).apply(population, 0);

        assertThat(population.getAll()).contains(best);
        assertThat(population.getAll().stream().filter(Individual::needsEvaluation).count()).isEqualTo(3);
        assertThat(population.getAll()).allMatch(individual ->
                (individual.getGene()[1] & 0b11111110) == 0);
    }

    /**
     * Migrates one elite per temporary island and requires population size four with all resulting genome IDs drawn from one and two; exercises simultaneous rather than chained migration.
     */
    @Test
    void islandMigrationMovesElitesSimultaneouslyAndPreservesPopulationSize() {
        Population population = population(4, 8);
        set(population.get(0), new byte[]{1}, -10.0);
        set(population.get(1), new byte[]{2}, -9.0);
        set(population.get(2), new byte[]{3}, -1.0);
        set(population.get(3), new byte[]{4}, 0.0);

        new IslandModelStrategy(2, 1, 1, 8, 4).apply(population, 0);

        assertThat(population.size()).isEqualTo(4);
        assertThat(population.getAll()).extracting(individual -> individual.getGene()[0])
                .contains((byte) 1, (byte) 2);
        assertThat(population.getAll().stream().filter(individual ->
                individual.getGene()[0] == 1 || individual.getGene()[0] == 2).count()).isEqualTo(4);
    }

    /**
     * Uses uneven islands and two migrants to require an exact eight-slot state oracle including adjusted score, raw score and dirty flag. Checks detached ownership, unchanged original state and RNG snapshot.
     */
    @Test
    void unevenRingMigratesTwoFrozenElitesAndPreservesCachedStateAndOwnership() {
        Population population = islandFixture(40, 25, 90, -20, 10, 5, -30, 55);
        population.get(1).setNeedsEvaluation(true);
        population.get(3).setNeedsEvaluation(true);
        population.get(5).setNeedsEvaluation(true);
        population.get(6).setNeedsEvaluation(true);
        List<Individual> originals = List.copyOf(population.getAll());
        List<Tuple> originalState = originals.stream().map(DiversityStrategyTest::islandState).toList();
        long[] randomBefore = RandomUtils.snapshot();

        new IslandModelStrategy(3, 2, 2, 8, 8).apply(population, 1);

        // A sends 7,4 to B, B sends 5,2 to C, and C sends 6,3 to A.
        // Selecting B's outbound members after A's arrivals would send 7,4 onward instead.
        assertThat(population.size()).isEqualTo(8);
        assertThat(population.getAll()).extracting(DiversityStrategyTest::islandState).containsExactly(
                tuple(6, 5.0, -6.0, true), tuple(3, 90.0, -3.0, false), tuple(7, -30.0, -7.0, true),
                tuple(4, -20.0, -4.0, true), tuple(5, 10.0, -5.0, false), tuple(7, -30.0, -7.0, true),
                tuple(5, 10.0, -5.0, false), tuple(2, 25.0, -2.0, true));
        assertThat(originals).extracting(DiversityStrategyTest::islandState).containsExactlyElementsOf(originalState);
        assertIndependentIslandCopies(originals, population);
        assertThat(RandomUtils.snapshot()).containsExactly(randomBefore);
    }

    /**
     * Requires stable local-slot tie handling at both source selection and destination replacement boundaries through the exact merged genome ID sequence.
     */
    @Test
    void migrationBreaksSourceCutoffAndDestinationTiesByLocalSlotOrder() {
        Population population = islandFixture(10, 20, 6, 10, 40, 6, 0, 40);

        new IslandModelStrategy(3, 1, 2, 8, 8).apply(population, 0);

        assertThat(population.getAll()).extracting(DiversityStrategyTest::genomeId)
                .containsExactly(3, 6, 7, 2, 7, 1, 2, 5);
    }

    /**
     * Requests more migrants than the local partition can supply or receive and checks the exact capped merged genome sequence.
     */
    @Test
    void migrationSizeIsLimitedByEachSourceAndDestinationSize() {
        Population population = islandFixture(40, 25, 90, -20, 10, 5, -30, 55);

        new IslandModelStrategy(3, 1, 3, 8, 8).apply(population, 0);

        assertThat(population.getAll()).extracting(DiversityStrategyTest::genomeId)
                .containsExactly(6, 3, 7, 4, 1, 7, 5, 2);
    }

    /**
     * Rejects invalid island counts, migration size, genome width, NaN similarity threshold, excessive immigrant count and mismatched population size.
     */
    @Test
    void islandModelValidatesConfigurationAndPopulationShape() {
        assertThatThrownBy(() -> new IslandModelStrategy(0, 1, 0, 8, 4))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new IslandModelStrategy(2, 1, 5, 8, 4))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(8, Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(3, 8).apply(population(2, 8), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not exceed");
        assertThatThrownBy(() -> new IslandModelStrategy(2, 1, 1, 8, 4)
                .apply(population(3, 8), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population size");
    }

    /**
     * Requires raw-fitness sharing to give scores minus six, minus six and minus four, and verifies repeated application does not compound penalties.
     */
    @Test
    void fitnessSharingUsesRawFitnessAndCanBeRepeatedWithoutCompounding() {
        Population population = population(3, 8);
        setRaw(population.get(0), new byte[]{0}, -8.0);
        setRaw(population.get(1), new byte[]{0}, -8.0);
        setRaw(population.get(2), new byte[]{1}, -4.0);

        FitnessSharingStrategy sharing = new FitnessSharingStrategy(1.0);
        sharing.apply(population, 0);
        assertThat(population.get(0).getFitness()).isEqualTo(-6.0);
        assertThat(population.get(1).getFitness()).isEqualTo(-6.0);
        assertThat(population.get(2).getFitness()).isEqualTo(-4.0);
        sharing.apply(population, 1);
        assertThat(population.get(0).getFitness()).isEqualTo(-6.0);
        assertThat(population.get(2).getFitness()).isEqualTo(-4.0);
    }

    /**
     * Checks positive minimization scores of five, five and eight after sharing, and finite saturation behavior for extreme objectives.
     */
    @Test
    void fitnessSharingPenalizesCrowdedMinimizationNichesForPositiveAndNegativeObjectives() {
        Population positive = population(3, 8);
        setRaw(positive.get(0), new byte[]{0}, 2.0);
        setRaw(positive.get(1), new byte[]{0}, 2.0);
        setRaw(positive.get(2), new byte[]{1}, 8.0);
        new FitnessSharingStrategy(1.0).apply(positive, 0);

        assertThat(positive.get(0).getFitness()).isEqualTo(5.0);
        assertThat(positive.get(1).getFitness()).isEqualTo(5.0);
        assertThat(positive.get(2).getFitness()).isEqualTo(8.0);

        Population extreme = population(2, 8);
        setRaw(extreme.get(0), new byte[]{0}, -Double.MAX_VALUE);
        setRaw(extreme.get(1), new byte[]{0}, Double.MAX_VALUE);
        new FitnessSharingStrategy(1.0).apply(extreme, 0);
        assertThat(extreme.get(0).getFitness()).isFinite();
        assertThat(extreme.get(1).getFitness()).isEqualTo(Double.MAX_VALUE);
    }

    /**
     * Requires null populations to be rejected by immigrant and crowding policies and an empty population to be rejected by fitness sharing.
     */
    @Test
    void diversityStrategiesRejectInvalidPopulations() {
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(1, 8).apply(null, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(8, 0.3).apply(null, 0))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new FitnessSharingStrategy(1.0)
                .apply(PopulationFactory.create(0, 8), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-empty");
    }

    /**
     * Checks empty and disabled crowding paths, invalid constructor settings, malformed or nonfinite members and null slots; tied identical candidates retain one clean member and one dirty replacement.
     */
    @Test
    void crowdingHandlesEmptyAndDisabledCasesAndValidatesGenomeAndFitness() {
        Population empty = PopulationFactory.create(0, 8);
        new CrowdingStrategy(8, 0.5).apply(empty, 0);
        Population unchanged = population(2, 8);
        Individual first = unchanged.get(0);
        new CrowdingStrategy(8, 0.0).apply(unchanged, 0);
        assertThat(unchanged.get(0)).isSameAs(first);

        assertThatThrownBy(() -> new CrowdingStrategy(0, 0.5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(8, -0.1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(8, 1.1))
                .isInstanceOf(IllegalArgumentException.class);
        Population malformed = population(1, 8);
        malformed.get(0).setGene(new byte[0]);
        assertThatThrownBy(() -> new CrowdingStrategy(8, 0.5).apply(malformed, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
        Population nonFinite = population(1, 8);
        nonFinite.get(0).setFitness(Double.NaN);
        assertThatThrownBy(() -> new CrowdingStrategy(8, 0.5).apply(nonFinite, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
        Population nullMember = population(2, 8);
        nullMember.set(1, null);
        assertThatThrownBy(() -> new CrowdingStrategy(8, 0.5).apply(nullMember, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");

        Population tied = population(2, 8);
        set(tied.get(0), new byte[]{0}, -1);
        set(tied.get(1), new byte[]{0}, -1);
        new CrowdingStrategy(8, 1.0).apply(tied, 0);
        assertThat(tied.getAll()).hasSize(2);
        assertThat(tied.getAll().stream().filter(Individual::needsEvaluation).count()).isEqualTo(1);
    }

    /**
     * Requires zero immigrant replacements to preserve references, and rejects negative counts, wrong logical widths and null members even with count zero.
     */
    @Test
    void immigrantsAllowZeroReplacementsAndRejectMalformedPopulation() {
        Population unchanged = population(2, 8);
        Individual original = unchanged.get(0);
        new RandomImmigrantsStrategy(0, 8).apply(unchanged, 0);
        assertThat(unchanged.get(0)).isSameAs(original);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(-1, 8))
                .isInstanceOf(IllegalArgumentException.class);
        Population malformed = population(1, 8);
        ((com.rafaelgpq.jsga.model.SimpleIndividual) malformed.get(0)).setGeneLength(7);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(0, 8).apply(malformed, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gene length");
        Population nullMember = population(1, 8);
        nullMember.set(0, null);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(0, 8).apply(nullMember, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gene length");
    }

    /**
     * Requires invalid sharing radii and null population to fail; zero raw score remains zero, and malformed packed bytes, NaN raw score, zero width and null member are rejected.
     */
    @Test
    void fitnessSharingHandlesZeroFitnessAndRejectsInvalidConfigurationAndGenomes() {
        assertThatThrownBy(() -> new FitnessSharingStrategy(0.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FitnessSharingStrategy(Double.POSITIVE_INFINITY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FitnessSharingStrategy(1.0).apply(null, 0))
                .isInstanceOf(NullPointerException.class);
        Population zeroFitness = population(1, 8);
        setRaw(zeroFitness.get(0), new byte[]{0}, 0.0);
        new FitnessSharingStrategy(1.0).apply(zeroFitness, 0);
        assertThat(zeroFitness.get(0).getFitness()).isZero();

        Population invalidGenome = population(1, 8);
        invalidGenome.get(0).setGene(new byte[0]);
        assertThatThrownBy(() -> new FitnessSharingStrategy(1.0).apply(invalidGenome, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
        Population invalidRawFitness = population(1, 8);
        invalidRawFitness.get(0).setRawFitness(Double.NaN);
        assertThatThrownBy(() -> new FitnessSharingStrategy(1.0).apply(invalidRawFitness, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
        Population invalidLength = population(1, 8);
        ((com.rafaelgpq.jsga.model.SimpleIndividual) invalidLength.get(0)).setGeneLength(0);
        assertThatThrownBy(() -> new FitnessSharingStrategy(1.0).apply(invalidLength, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Gene length");
        Population nullMember = population(2, 8);
        nullMember.set(1, null);
        assertThatThrownBy(() -> new FitnessSharingStrategy(1.0).apply(nullMember, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
    }

    /**
     * Checks no migration at the tested non-due generations or zero migration size, and one-island ordering; rejects invalid population size, null population, negative generation, invalid interval, count or width and malformed members.
     */
    @Test
    void islandModelSkipsMigrationWhenNotDueDisabledOrOnlyOneIsland() {
        IslandModelStrategy interval = new IslandModelStrategy(2, 2, 1, 8, 4);
        for (int generation : new int[]{0, 2}) {
            Population population = islandFixture(4, 1, 3, 2);
            interval.apply(population, generation);
            assertThat(population.getAll()).extracting(DiversityStrategyTest::genomeId)
                    .containsExactly(1, 3, 2, 4);
        }
        Population disabled = islandFixture(4, 1, 3, 2);
        new IslandModelStrategy(2, 1, 0, 8, 4).apply(disabled, 0);
        assertThat(disabled.getAll()).extracting(DiversityStrategyTest::genomeId).containsExactly(1, 3, 2, 4);
        Population singleIsland = islandFixture(4, 1, 3, 2);
        new IslandModelStrategy(1, 1, 1, 8, 4).apply(singleIsland, 0);
        assertThat(singleIsland.getAll()).extracting(DiversityStrategyTest::genomeId).containsExactly(1, 2, 3, 4);

        assertThatThrownBy(() -> new IslandModelStrategy(1, 1, 0, 8, 1).apply(singleIsland, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population size");
        assertThatThrownBy(() -> new IslandModelStrategy(1, 1, 0, 8, 4).apply(null, 0))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new IslandModelStrategy(1, 1, 0, 8, 4).apply(singleIsland, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Generation");
        assertThatThrownBy(() -> new IslandModelStrategy(1, 0, 0, 8, 4))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new IslandModelStrategy(1, 1, -1, 8, 4))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new IslandModelStrategy(1, 1, 0, 0, 4))
                .isInstanceOf(IllegalArgumentException.class);

        Population malformed = population(4, 8);
        malformed.get(2).setFitness(Double.NEGATIVE_INFINITY);
        assertThatThrownBy(() -> new IslandModelStrategy(2, 1, 1, 8, 4).apply(malformed, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
        Population nullMember = population(4, 8);
        nullMember.set(2, null);
        assertThatThrownBy(() -> new IslandModelStrategy(2, 1, 1, 8, 4).apply(nullMember, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");
    }

    /**
     * Builds clean eight-bit members whose genome IDs are one-based slot indexes, adjusted scores are supplied and raw scores are negative IDs.
     * @param fitness adjusted scores in slot order
     * @return island fixture
     */
    private static Population islandFixture(double... fitness) {
        Population population = population(fitness.length, 8);
        for (int i = 0; i < fitness.length; i++) {
            int id = i + 1;
            Individual individual = population.get(i);
            set(individual, new byte[]{(byte) id}, fitness[i]);
            individual.setRawFitness(-id);
        }
        return population;
    }

    /**
     * Checks one-byte eight-bit shape and converts its byte to an unsigned identifier.
     * @param individual source member
     * @return unsigned genome ID
     */
    private static int genomeId(Individual individual) {
        assertThat(individual.getGeneLength()).isEqualTo(8);
        assertThat(individual.getGene()).hasSize(1);
        return Byte.toUnsignedInt(individual.getGene()[0]);
    }

    /**
     * Captures the genome ID, adjusted score, raw score and dirty flag for exact state comparisons.
     * @param individual source member
     * @return assertion tuple
     */
    private static Tuple islandState(Individual individual) {
        return tuple(genomeId(individual), individual.getFitness(), individual.getRawFitness(),
                individual.needsEvaluation());
    }

    /**
     * Uses identity sets seeded with all original members and genome arrays, requiring every merged member and its array to be distinct from the originals and other merged results.
     * @param originals pre-migration references
     * @param merged merged result
     */
    private static void assertIndependentIslandCopies(List<Individual> originals, Population merged) {
        Set<Individual> individuals = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<byte[]> genomes = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Individual original : originals) {
            individuals.add(original);
            genomes.add(original.getGene());
        }
        for (Individual result : merged.getAll()) {
            assertThat(individuals.add(result)).as("distinct individual for genome %d", genomeId(result)).isTrue();
            assertThat(genomes.add(result.getGene())).as("distinct array for genome %d", genomeId(result)).isTrue();
        }
    }

    /**
     * Creates a population of the requested size and width and marks every member clean.
     * @param size number of members
     * @param geneLength logical bit width
     * @return fixture population
     */
    private static Population population(int size, int geneLength) {
        Population population = PopulationFactory.create(size, geneLength);
        for (int i = 0; i < size; i++) {
            population.get(i).setNeedsEvaluation(false);
        }
        return population;
    }

    /**
     * Sets packed genome and equal raw and adjusted fitness and marks the member clean.
     * @param individual target member
     * @param gene packed genome
     * @param fitness raw and adjusted score
     */
    private static void set(Individual individual, byte[] gene, double fitness) {
        individual.setGene(gene);
        individual.setFitness(fitness);
        individual.setRawFitness(fitness);
        individual.setNeedsEvaluation(false);
    }

    /**
     * Installs packed genome, equal raw and adjusted scores, and a clean evaluation flag for sharing tests.
     * @param individual target member
     * @param gene packed genome
     * @param rawFitness unadjusted objective score
     */
    private static void setRaw(Individual individual, byte[] gene, double rawFitness) {
        individual.setGene(gene);
        individual.setRawFitness(rawFitness);
        individual.setFitness(rawFitness);
        individual.setNeedsEvaluation(false);
    }
}
