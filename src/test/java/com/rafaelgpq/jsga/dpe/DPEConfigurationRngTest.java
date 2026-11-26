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

@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class DPEConfigurationRngTest {

    private static final double[] ZOOM_DRAWS = {0.1, 0.5, 0.49, 0.9};
    private static final byte[] FIXED_GENE = {0x03};

    @TempDir
    Path tempDir;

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

    @Test
    void injectedFactoryRejectsNullGeneratorWithoutConsumingDraws() throws Exception {
        DPEConfiguration configuration = zoomConfiguration();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(ZOOM_DRAWS);

        assertThatThrownBy(() -> configuration.createEngine(1, 2, 4,
                tempDir.resolve("null.log").toString(), (RandomGenerator) null))
                .isInstanceOf(NullPointerException.class);
        random.assertDoubleConsumption(0);
    }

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

    private DPEConfiguration zoomConfiguration() throws Exception {
        return DPEConfiguration.from(config("dpe.positions=3\ndpe.factors=1\ndpe.bases=0\n"), 8);
    }

    private FlagConfigurator config(String settings) throws Exception {
        Path path = tempDir.resolve("dpe-config.properties");
        Files.writeString(path, settings);
        return new FlagConfigurator(path.toString());
    }

    private static Population zeroPopulation(int size, int geneLength) {
        Population population = PopulationFactory.create(size, geneLength);
        for (int i = 0; i < population.size(); i++) {
            population.get(i).setGene(new byte[]{0});
            population.get(i).setNeedsEvaluation(false);
        }
        return population;
    }

    private static byte[] genes(Population population) {
        byte[] values = new byte[population.size()];
        for (int i = 0; i < population.size(); i++) {
            values[i] = population.get(i).getGene()[0];
        }
        return values;
    }
}
