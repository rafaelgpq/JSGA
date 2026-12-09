package com.rafaelgpq.jsga.dpe;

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
import java.util.List;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Dynamic Parameter Encoding random-stream contracts tested with strict scripted and seeded sources, including tail randomization, disabled segments, deterministic decoding and injected versus legacy global-stream ownership.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class DPEngineRngTest {

    /**
     * Four scripted uniform variates straddling the strict one-half gate, including its exact boundary.
     */
    private static final double[] ZOOM_DRAWS = {0.1, 0.5, 0.49, 0.9};

    /**
     * Per-test directory for DPE log files.
     */
    @TempDir
    Path tempDir;

    /**
     * Requires a zoom to set packed bytes 04, 00, 04, 00, halve scale, keep base zero, update history to [2,2], mark all members dirty and consume four uniform draws but no integer draws. Checks the six recorded log fields.
     * @throws IOException if log I/O fails
     */
    @Test
    void zoomTailUsesSuppliedDrawsAndKeepsBoundaryUnflipped() throws IOException {
        Population population = zeroPopulation(4, 8);
        double[] factors = {1.0};
        double[] bases = {0.0};
        double[] history = new double[2];
        Path log = tempDir.resolve("zoom.log");
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(ZOOM_DRAWS);
        DPEngine engine = new DPEngine(new int[]{3}, factors, bases, history,
                1, 1, 2, 4, log.toString(), random);

        engine.apply(population, 2, 17);

        assertThat(genes(population)).containsExactly((byte) 0x04, (byte) 0x00, (byte) 0x04, (byte) 0x00);
        assertThat(factors[0]).isEqualTo(0.5);
        assertThat(bases[0]).isEqualTo(0.0);
        assertThat(history).containsExactly(2.0, 2.0);
        assertThat(engine.getLastZoomGeneration()).isEqualTo(2);
        assertThat(population.getAll()).allMatch(individual -> individual.needsEvaluation());
        random.assertDoubleConsumption(4);
        random.assertIntConsumption(0);

        List<String> lines = Files.readAllLines(log);
        assertThat(lines).hasSize(1);
        String[] fields = lines.get(0).trim().split("\\s+");
        assertThat(fields[0]).isEqualTo("2");
        assertThat(fields[1]).isEqualTo("17");
        assertThat(fields[2]).isEqualTo("0");
        assertThat(Double.parseDouble(fields[3])).isEqualTo(0.0);
        assertThat(Double.parseDouble(fields[4])).isEqualTo(2.0);
        assertThat(Double.parseDouble(fields[5])).isEqualTo(0.5);
    }

    /**
     * Uses a diverse four-member fixture and requires no zoom, no genome or scale changes, no dirty flags, no log and no draws.
     * @throws IOException if execution fails
     */
    @Test
    void activeSegmentWithoutZoomConsumesNoDrawsAndLeavesStateUnchanged() throws IOException {
        Population population = population(4, 8, new byte[]{0, 1, 2, 3});
        double[] factors = {1.0};
        double[] bases = {0.0};
        double[] history = new double[2];
        Path log = tempDir.resolve("no-zoom.log");
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0]);
        DPEngine engine = new DPEngine(new int[]{3}, factors, bases, history,
                1, 1, 1, 4, log.toString(), random);

        engine.apply(population, 2, 17);

        assertThat(genes(population)).containsExactly((byte) 0, (byte) 1, (byte) 2, (byte) 3);
        assertThat(factors[0]).isEqualTo(1.0);
        assertThat(bases[0]).isEqualTo(0.0);
        assertThat(population.getAll()).noneMatch(individual -> individual.needsEvaluation());
        assertThat(engine.getLastZoomGeneration()).isZero();
        assertThat(log).doesNotExist();
        random.assertDoubleConsumption(0);
    }

    /**
     * Requires a disabled negative endpoint to produce no zoom, log or uniform draws.
     * @throws IOException if execution fails
     */
    @Test
    void disabledSegmentNeverDrawsOrWritesLog() throws IOException {
        Population population = zeroPopulation(4, 8);
        Path log = tempDir.resolve("disabled.log");
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0]);
        DPEngine engine = new DPEngine(new int[]{-3}, new double[]{1.0}, new double[]{0.0},
                new double[2], 1, 1, 1, 4, log.toString(), random);

        engine.apply(population, 2, 17);

        assertThat(engine.getLastZoomGeneration()).isZero();
        assertThat(log).doesNotExist();
        random.assertDoubleConsumption(0);
    }

    /**
     * Checks ordinary binary decoding [7.5,-1] and Gray decoding [5.5,-1] from the same packed byte, with neither integer nor uniform draws consumed.
     */
    @Test
    void decodeParametersIsDeterministicAndConsumesNoDraws() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0]);
        DPEngine engine = new DPEngine(new int[]{4, 8}, new double[]{0.5, 2.0}, new double[]{1.0, -1.0},
                new double[4], 2, 1, 1, 2, tempDir.resolve("unused.log").toString(), random);

        assertThat(engine.decodeParameters(new byte[]{0x0B}, 8, false)).containsExactly(7.5, -1.0);
        assertThat(engine.decodeParameters(new byte[]{0x0B}, 8, true)).containsExactly(5.5, -1.0);
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Requires null RNG, invalid configuration and mismatched population size to be rejected, with no uniform consumption on the supplied script.
     * @throws IOException if execution fails
     */
    @Test
    void rejectsNullGeneratorAndInvalidStateWithoutConsumingDraws() throws IOException {
        assertThatThrownBy(() -> new DPEngine(new int[]{3}, new double[]{1.0}, new double[]{0.0},
                new double[2], 1, 1, 2, 4, tempDir.resolve("null.log").toString(), (RandomGenerator) null))
                .isInstanceOf(NullPointerException.class);

        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0.1});
        assertThatThrownBy(() -> new DPEngine(new int[]{3}, new double[]{1.0}, new double[]{0.0},
                new double[2], 1, 0, 2, 4, tempDir.resolve("bad.log").toString(), random))
                .isInstanceOf(IllegalArgumentException.class);

        DPEngine engine = new DPEngine(new int[]{3}, new double[]{1.0}, new double[]{0.0},
                new double[2], 1, 1, 2, 4, tempDir.resolve("valid.log").toString(), random);
        assertThatThrownBy(() -> engine.apply(zeroPopulation(3, 8), 2, 17))
                .isInstanceOf(IllegalArgumentException.class);
        random.assertDoubleConsumption(0);
    }

    /**
     * Constructs an injected engine before replacing the global stream by reseed or restore; requires the exact genome outputs of an independent seed-42 reference and no advancement of the replacement global stream. Restores the original global state.
     * @throws IOException if execution fails
     */
    @Test
    void injectedEngineBuiltBeforeGlobalReplacementUsesOnlySuppliedRng() throws IOException {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            for (int scenario = 0; scenario < 2; scenario++) {
                StatefulRandom supplied = new StatefulRandom(42L);
                DPEngine injected = zoomEngine(supplied, tempDir.resolve("injected-" + scenario + ".log"));
                Population expectedPopulation = zeroPopulation(4, 8);
                Population actualPopulation = zeroPopulation(4, 8);
                DPEngine reference = zoomEngine(new StatefulRandom(42L),
                        tempDir.resolve("reference-" + scenario + ".log"));
                reference.apply(expectedPopulation, 2, 17);

                if (scenario == 0) {
                    RandomUtils.initialize(991L);
                } else {
                    RandomUtils.restore(new StatefulRandom(7L).snapshot());
                }
                long[] globalBeforeApply = RandomUtils.snapshot();

                injected.apply(actualPopulation, 2, 17);

                assertThat(genes(actualPopulation)).containsExactly(genes(expectedPopulation));
                assertThat(RandomUtils.snapshot()).containsExactly(globalBeforeApply);
            }
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Requires a preconstructed legacy engine to follow the current global RNG after restoration or reseeding, matching a separately restored or seeded reference; compares the full RNG state for the restore scenario and restores original global state.
     * @throws IOException if execution fails
     */
    @Test
    void legacyEngineBuiltBeforeGlobalReplacementUsesCurrentGlobalStream() throws IOException {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(5L);
            RandomUtils.nextDouble();
            long[] advanced = RandomUtils.snapshot();
            DPEngine legacy = new DPEngine(new int[]{3}, new double[]{1.0}, new double[]{0.0},
                    new double[2], 1, 1, 2, 4, tempDir.resolve("legacy-restore.log").toString());

            RandomUtils.restore(advanced);
            Population actualPopulation = zeroPopulation(4, 8);
            legacy.apply(actualPopulation, 2, 17);

            Population expectedPopulation = zeroPopulation(4, 8);
            StatefulRandom restoredReference = StatefulRandom.restore(advanced);
            zoomEngine(restoredReference, tempDir.resolve("legacy-reference.log"))
                    .apply(expectedPopulation, 2, 17);
            assertThat(genes(actualPopulation)).containsExactly(genes(expectedPopulation));
            assertThat(RandomUtils.snapshot()).containsExactly(restoredReference.snapshot());

            Population reseededPopulation = zeroPopulation(4, 8);
            DPEngine reseededLegacy = new DPEngine(new int[]{3}, new double[]{1.0}, new double[]{0.0},
                    new double[2], 1, 1, 2, 4, tempDir.resolve("legacy-reseed.log").toString());
            RandomUtils.initialize(991L);
            reseededLegacy.apply(reseededPopulation, 2, 17);
            Population reseedReference = zeroPopulation(4, 8);
            zoomEngine(new StatefulRandom(991L), tempDir.resolve("legacy-reseed-reference.log"))
                    .apply(reseedReference, 2, 17);
            assertThat(genes(reseededPopulation)).containsExactly(genes(reseedReference));
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Constructs the fixed one-segment zoom fixture using the supplied RNG and output path.
     * @param random caller-owned source
     * @param log destination for zoom records
     * @return configured engine
     */
    private DPEngine zoomEngine(RandomGenerator random, Path log) {
        return new DPEngine(new int[]{3}, new double[]{1.0}, new double[]{0.0},
                new double[2], 1, 1, 2, 4, log.toString(), random);
    }

    /**
     * Creates a clean population of zero-filled one-byte genomes.
     * @param size population size
     * @param geneLength logical bit width
     * @return initialized fixture
     */
    private static Population zeroPopulation(int size, int geneLength) {
        return population(size, geneLength, new byte[]{0});
    }

    /**
     * Creates a population with either a repeated byte or one supplied byte per member, explicitly marking all members clean.
     * @param size population size
     * @param geneLength logical bit width
     * @param genes one shared byte or slot-specific bytes
     * @return initialized fixture
     */
    private static Population population(int size, int geneLength, byte[] genes) {
        Population population = PopulationFactory.create(size, geneLength);
        for (int i = 0; i < population.size(); i++) {
            population.get(i).setGene(new byte[]{genes.length == 1 ? genes[0] : genes[i]});
            population.get(i).setNeedsEvaluation(false);
        }
        return population;
    }

    /**
     * Copies the first packed byte of each member into a new array in slot order.
     * @param population source population
     * @return first-byte sequence
     */
    private static byte[] genes(Population population) {
        byte[] values = new byte[population.size()];
        for (int i = 0; i < population.size(); i++) {
            values[i] = population.get(i).getGene()[0];
        }
        return values;
    }
}
