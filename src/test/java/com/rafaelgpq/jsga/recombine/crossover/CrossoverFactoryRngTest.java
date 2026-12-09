package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks packed crossover factory routing, normalized type names, injected streams and late-bound legacy randomness.
 */
class CrossoverFactoryRngTest {

    /**
     * Logical width thirteen, exercising a partially occupied final byte.
     */
    private static final int GENE_LENGTH = 13;
    /**
     * Thirteen uniform draws straddling the half-probability boundary.
     */
    private static final double[] UNIFORM_SCRIPT = {
            0.1, 0.9, 0.49, 0.5, 0.0, 0.999, 0.25,
            0.75, 0.1, 0.6, 0.2, 0.8, 0.3
    };

    /**
     * Scripts one cut with bound 12 and checks exact offspring bytes without uniform draws.
     */
    @Test
    void onePointTypeForwardsSuppliedGeneratorExactly() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{4});
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});

        Individual[] children = CrossoverFactory.create("onepoint", GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertRequestedBounds(12);
        random.assertIntConsumption(1);
        random.assertDoubleConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0xe0, (byte) 0x1f);
        assertThat(children[1].getGene()).containsExactly((byte) 0x1f, (byte) 0x00);
    }

    /**
     * Scripts two cuts with bounds 14 and 13 and checks exact offspring bytes without uniform draws.
     */
    @Test
    void twoPointTypeForwardsSuppliedGeneratorExactly() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{3, 8});
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});

        Individual[] children = CrossoverFactory.create("twopoint", GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertRequestedBounds(14, 13);
        random.assertIntConsumption(2);
        random.assertDoubleConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0xf8, (byte) 0x01);
        assertThat(children[1].getGene()).containsExactly((byte) 0x07, (byte) 0x1e);
    }

    /**
     * Scripts thirteen uniform draws and no integers; checks exact complementary offspring bytes.
     */
    @Test
    void uniformTypeForwardsSuppliedGeneratorExactly() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(UNIFORM_SCRIPT, new int[0]);
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});

        Individual[] children = CrossoverFactory.create("uniform", GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));

        random.assertDoubleConsumption(13);
        random.assertIntConsumption(0);
        assertThat(children[0].getGene()).containsExactly((byte) 0x55, (byte) 0x15);
        assertThat(children[1].getGene()).containsExactly((byte) 0xaa, (byte) 0x0a);
    }

    /**
     * Checks trimmed case-insensitive names in both factory overloads and the expected injected uniform result.
     */
    @Test
    void typeNamesAreTrimmedAndCaseInsensitiveInBothOverloads() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(UNIFORM_SCRIPT, new int[0]);
        Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});

        Individual[] injected = CrossoverFactory.create("  UNIFORM ", GENE_LENGTH, random)
                .crossover(parents.get(0), parents.get(1));
        assertThat(injected[0].getGene()).containsExactly((byte) 0x55, (byte) 0x15);

        assertThat(CrossoverFactory.create(" TwoPoint ", GENE_LENGTH))
                .isInstanceOf(TwoPointCrossover.class);
        assertThat(CrossoverFactory.create("OnePoint", GENE_LENGTH))
                .isInstanceOf(OnePointCrossover.class);
    }

    /**
     * Rejects null type or RNG, invalid width and unsupported names before consuming supplied draws.
     */
    @Test
    void invalidInputsRejectClearlyWithoutConsumingSuppliedRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(UNIFORM_SCRIPT, new int[]{0, 0});

        assertThatThrownBy(() -> CrossoverFactory.create("uniform", GENE_LENGTH, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> CrossoverFactory.create(null, GENE_LENGTH, random))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> CrossoverFactory.create("uniform", 0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CrossoverFactory.create("bogus", GENE_LENGTH, random))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bogus");

        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Creates a legacy operator before reseeding; compares offspring and global state against independent seeded reference streams and restores prior state.
     */
    @ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
    @Test
    void legacyFactoryOperatorsStayLateBoundAfterReseeding() {
        long[] before = RandomUtils.snapshot();
        try {
            Population parents = parents(GENE_LENGTH, new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f});
            Crossover legacy = CrossoverFactory.create("uniform", GENE_LENGTH);

            for (long seed : new long[]{11L, 12L}) {
                RandomUtils.initialize(seed);
                StatefulRandom reference = new StatefulRandom(seed);
                boolean[] swap = new boolean[GENE_LENGTH];
                for (int bit = 0; bit < GENE_LENGTH; bit++) {
                    swap[bit] = reference.nextDouble() < 0.5;
                }

                Individual[] children = legacy.crossover(parents.get(0), parents.get(1));

                assertThat(children[0].getGene()).containsExactly(
                        childGene(new byte[]{0x00, 0x00}, new byte[]{(byte) 0xff, 0x1f}, swap));
                assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());
            }
        } finally {
            RandomUtils.restore(before);
        }
    }

    /**
     * Builds an independent logical-bit offspring oracle selecting from head or tail per locus; leaves padding zero.
     * @param head first source bytes
     * @param tail second source bytes
     * @param fromTail per-locus source flags
     * @return packed oracle
     */
    private static byte[] childGene(byte[] head, byte[] tail, boolean[] fromTail) {
        byte[] child = new byte[(GENE_LENGTH + 7) / 8];
        for (int bit = 0; bit < GENE_LENGTH; bit++) {
            byte[] source = fromTail[bit] ? tail : head;
            int value = (source[bit / 8] >>> (bit % 8)) & 1;
            child[bit / 8] |= (byte) (value << (bit % 8));
        }
        return child;
    }

    /**
     * Creates a two-parent population of the requested logical width.
     * @param geneLength logical width
     * @param first first genome
     * @param second second genome
     * @return fixture population
     */
    private static Population parents(int geneLength, byte[] first, byte[] second) {
        Population population = PopulationFactory.create(2, geneLength);
        setIndividual(population.get(0), first);
        setIndividual(population.get(1), second);
        return population;
    }

    /**
     * Assigns packed bytes and clean zero cached fitness.
     * @param individual member
     * @param gene fixture genome
     */
    private static void setIndividual(Individual individual, byte[] gene) {
        individual.setGene(gene);
        individual.setFitness(0.0);
        individual.setNeedsEvaluation(false);
    }
}
