package com.rafaelgpq.jsga.dpe;

import com.rafaelgpq.jsga.config.FlagConfigurator;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests DPE configuration factory ownership, injected versus legacy random streams and exact range-adjustment fixtures. Locks the shared global RNG resource.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class DPEConfigurationRngTest {

    /**
     * Four scripted zoom draws for the four-member fixture.
     */
    private static final double[] ZOOM_DRAWS = {0.1, 0.5, 0.49, 0.9};
    /**
     * Fixed packed gene whose decoded value changes from six to three after the tested zoom.
     */
    private static final byte[] FIXED_GENE = {0x03};

    /**
     * JUnit-managed directory for independent configuration and log files.
     */
    @TempDir
    Path tempDir;

    /**
     * Applies the injected engine at generation two and trial 17; requires genes 04,00,04,00, decoded value three and exactly four uniform draws.
     * @throws Exception for fixture or log failure
     */
    @Test
    void injectedFactoryEngineReproducesExactZoomWithSuppliedDraws() throws Exception {
        DPEConfiguration configuration = zoomConfiguration();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(ZOOM_DRAWS);
        DPEngine engine = configuration.createEngine(1, 2, 4, tempDir.resolve("factory.log").toString(), random);
        Population population = zeroPopulation(4, 8);

        engine.apply(population, 2, 17);

        assertThat(genes(population)).containsExactly((byte) 0x04, (byte) 0x00, (byte) 0x04, (byte) 0x00);
        assertThat(engine.decodeParameters(FIXED_GENE, 8, false)).containsExactly(3.0);
        random.assertDoubleConsumption(4);
        random.assertIntConsumption(0);
    }

    /**
     * Requires null generator rejection before any scripted draws.
     * @throws Exception for fixture failure
     */
    @Test
    void injectedFactoryRejectsNullGeneratorWithoutConsumingDraws() throws Exception {
        DPEConfiguration configuration = zoomConfiguration();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(ZOOM_DRAWS);

        assertThatThrownBy(() -> configuration.createEngine(1, 2, 4,
                tempDir.resolve("null.log").toString(), (RandomGenerator) null))
                .isInstanceOf(NullPointerException.class);
        random.assertDoubleConsumption(0);
    }

    /**
     * Creates legacy engines before restore or reseed and compares their output and stream state with independent StatefulRandom references; restores the original global state.
     * @throws Exception for fixture or engine failure
     */
    @Test
    void legacyFactoryEngineIsLateBoundToGlobalStream() throws Exception {
        DPEConfiguration configuration = zoomConfiguration();
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(5L);
            RandomUtils.nextDouble();
            long[] advanced = RandomUtils.snapshot();
            DPEngine legacy = configuration.createEngine(1, 2, 4, tempDir.resolve("legacy-restore.log").toString());

            RandomUtils.restore(advanced);
            Population actual = zeroPopulation(4, 8);
            legacy.apply(actual, 2, 17);

            Population expected = zeroPopulation(4, 8);
            StatefulRandom restoredReference = StatefulRandom.restore(advanced);
            configuration.createEngine(1, 2, 4, tempDir.resolve("legacy-reference.log").toString(),
                    restoredReference).apply(expected, 2, 17);
            assertThat(genes(actual)).containsExactly(genes(expected));
            assertThat(RandomUtils.snapshot()).containsExactly(restoredReference.snapshot());

            DPEngine reseeded = configuration.createEngine(1, 2, 4, tempDir.resolve("legacy-reseed.log").toString());
            RandomUtils.initialize(991L);
            Population reseededActual = zeroPopulation(4, 8);
            reseeded.apply(reseededActual, 2, 17);

            Population reseededExpected = zeroPopulation(4, 8);
            configuration.createEngine(1, 2, 4, tempDir.resolve("legacy-reseed-reference.log").toString(),
                    new StatefulRandom(991L)).apply(reseededExpected, 2, 17);
            assertThat(genes(reseededActual)).containsExactly(genes(reseededExpected));
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Creates two injected engines and adjusts only one; requires its decoded value three while the untouched and fresh engines still decode six.
     * @throws Exception for fixture or engine failure
     */
    @Test
    void configurationEnginesOwnIndependentMutableState() throws Exception {
        DPEConfiguration configuration = zoomConfiguration();
        DPEngine a = configuration.createEngine(1, 2, 4, tempDir.resolve("a.log").toString(),
                new ScriptedRandomGenerator(ZOOM_DRAWS));
        DPEngine b = configuration.createEngine(1, 2, 4, tempDir.resolve("b.log").toString(),
                new ScriptedRandomGenerator(new double[0]));
        assertThat(b.decodeParameters(FIXED_GENE, 8, false)).containsExactly(6.0);

        a.apply(zeroPopulation(4, 8), 2, 17);

        assertThat(a.decodeParameters(FIXED_GENE, 8, false)).containsExactly(3.0);
        assertThat(b.decodeParameters(FIXED_GENE, 8, false)).containsExactly(6.0);
        DPEngine fresh = configuration.createEngine(1, 2, 4, tempDir.resolve("fresh.log").toString(),
                new ScriptedRandomGenerator(new double[0]));
        assertThat(fresh.decodeParameters(FIXED_GENE, 8, false)).containsExactly(6.0);
    }

    /**
     * Repeats the state-isolation check with legacy engines under seed 42 and restores the global stream.
     * @throws Exception for fixture or engine failure
     */
    @Test
    void legacyFactoryEnginesAlsoKeepConfigurationStateIsolated() throws Exception {
        DPEConfiguration configuration = zoomConfiguration();
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            DPEngine a = configuration.createEngine(
                    1, 2, 4, tempDir.resolve("legacy-a.log").toString());
            DPEngine b = configuration.createEngine(
                    1, 2, 4, tempDir.resolve("legacy-b.log").toString());
            assertThat(b.decodeParameters(FIXED_GENE, 8, false))
                    .containsExactly(6.0);

            RandomUtils.initialize(42L);
            a.apply(zeroPopulation(4, 8), 2, 17);

            assertThat(a.decodeParameters(FIXED_GENE, 8, false))
                    .containsExactly(3.0);
            assertThat(b.decodeParameters(FIXED_GENE, 8, false))
                    .containsExactly(6.0);
            DPEngine fresh = configuration.createEngine(
                    1, 2, 4, tempDir.resolve("legacy-c.log").toString());
            assertThat(fresh.decodeParameters(FIXED_GENE, 8, false))
                    .containsExactly(6.0);
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Creates an eight-bit configuration with one three-bit endpoint, factor one and base zero.
     * @return validated DPE configuration
     * @throws Exception for file or parsing failure
     */
    private DPEConfiguration zoomConfiguration() throws Exception {
        return DPEConfiguration.from(config("dpe.positions=3\ndpe.factors=1\ndpe.bases=0\n"), 8);
    }

    /**
     * Writes supplied property contents to a temporary file and constructs a flag reader.
     * @param settings fixture property text
     * @return parsed settings
     * @throws Exception for file or parsing failure
     */
    private FlagConfigurator config(String settings) throws Exception {
        Path path = tempDir.resolve("dpe-config.properties");
        Files.writeString(path, settings);
        return new FlagConfigurator(path.toString());
    }

    /**
     * Creates a population with a single zero byte in each member and clean flags; intended for the eight-bit fixture.
     * @param size member count
     * @param geneLength logical width
     * @return test population
     */
    private static Population zeroPopulation(int size, int geneLength) {
        Population population = PopulationFactory.create(size, geneLength);
        for (int i = 0; i < population.size(); i++) {
            population.get(i).setGene(new byte[]{0});
            population.get(i).setNeedsEvaluation(false);
        }
        return population;
    }

    /**
     * Collects the first packed byte of each individual in slot order.
     * @param population fixture population
     * @return detached byte array
     */
    private static byte[] genes(Population population) {
        byte[] values = new byte[population.size()];
        for (int i = 0; i < population.size(); i++) {
            values[i] = population.get(i).getGene()[0];
        }
        return values;
    }
}
