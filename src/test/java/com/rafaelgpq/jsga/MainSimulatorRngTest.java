package com.rafaelgpq.jsga;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import com.rafaelgpq.jsga.checkpoint.CheckpointReader;
import com.rafaelgpq.jsga.checkpoint.CheckpointState;
import com.rafaelgpq.jsga.checkpoint.CheckpointWriter;
import com.rafaelgpq.jsga.init.ManualInitializer;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.util.DebugUtils;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock(Resources.LOCALE)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class MainSimulatorRngTest {

    private static final long[] EXPECTED_ORACLE_RNG = {-899900660093029572L, 330L, 0L, 0L};

    @TempDir
    Path tempDir;

    private long[] savedGlobalState;

    @BeforeEach
    void saveGlobalRng() {
        savedGlobalState = RandomUtils.snapshot();
    }

    @AfterEach
    void restoreGlobalRng() {
        RandomUtils.restore(savedGlobalState);
    }

    @Test
    void retainedPreChangeOracleCheckpointIsReproduced() throws Exception {
        Path checkpoint = tempDir.resolve("oracle.chk");
        long[] global = advancedGlobalState(9001L);
        Properties properties = oracleProperties(42L);
        properties.setProperty("checkpoint.file", checkpoint.toString());

        runSimulator(writeConfig(properties));

        assertThat(RandomUtils.snapshot()).containsExactly(global);
        CheckpointState state = readState(checkpoint, 13, 5);
        assertThat(state.getGeneration()).isEqualTo(3);
        assertThat(state.getEvaluationCount()).isEqualTo(17L);
        assertThat(state.getRandomState()).containsExactly(EXPECTED_ORACLE_RNG);
        assertThat(state.getPopulation().size()).isEqualTo(5);

        String[] expectedGenes = {
                "1100110111101", "0110011010001", "1000101001010", "1100110001101", "0110010001001"};
        double[] expectedFitness = {-9.0, -6.0, -5.0, -7.0, -5.0};
        for (int i = 0; i < 5; i++) {
            Individual individual = state.getPopulation().get(i);
            assertThat(DebugUtils.toBinaryString(individual.getGene(), 13)).isEqualTo(expectedGenes[i]);
            assertThat(individual.getFitness()).isEqualTo(expectedFitness[i]);
            assertThat(individual.getRawFitness()).isEqualTo(expectedFitness[i]);
            assertThat(individual.needsEvaluation()).isFalse();
        }
    }

    @Test
    void repeatedRunsAreIdenticalAcrossUnrelatedRunsAndGlobalReplacement() throws Exception {
        Path firstA = tempDir.resolve("a1.chk");
        Path secondA = tempDir.resolve("a2.chk");

        Properties a1 = oracleProperties(42L);
        a1.setProperty("checkpoint.file", firstA.toString());
        long[] globalBeforeA1 = advancedGlobalState(1L);
        String outputA1 = runSimulator(writeConfig(a1));
        assertThat(RandomUtils.snapshot()).containsExactly(globalBeforeA1);

        Properties b = oracleProperties(7L);
        b.setProperty("checkpoint.file", tempDir.resolve("b.chk").toString());
        long[] globalBeforeB = advancedGlobalState(2L);
        runSimulator(writeConfig(b));
        assertThat(RandomUtils.snapshot()).containsExactly(globalBeforeB);

        Properties a2 = oracleProperties(42L);
        a2.setProperty("checkpoint.file", secondA.toString());
        long[] globalBeforeA2 = advancedGlobalState(3L);
        String outputA2 = runSimulator(writeConfig(a2));
        assertThat(RandomUtils.snapshot()).containsExactly(globalBeforeA2);

        assertThat(normalizeLineEndings(outputA2)).isEqualTo(normalizeLineEndings(outputA1));
        assertCheckpointsEqual(readState(firstA, 13, 5), readState(secondA, 13, 5));
    }

    @Test
    void twoPointSwapCrowdingReplacesZeroPopulationWithNonzeroGenome() throws Exception {
        Path checkpoint = tempDir.resolve("crowding.chk");
        Properties properties = baseProperties();
        properties.setProperty("initialization.genes", "0000000000000,0000000000000,0000000000000,0000000000000");
        properties.setProperty("max.generations", "2");
        properties.setProperty("crossover.type", "twopoint");
        properties.setProperty("crossover.rate", "1");
        properties.setProperty("mutation.type", "swap");
        properties.setProperty("mutation.rate", "0");
        properties.setProperty("diversity.enabled", "true");
        properties.setProperty("diversity.strategy", "crowding");
        properties.setProperty("checkpoint.enabled", "true");
        properties.setProperty("checkpoint.file", checkpoint.toString());
        properties.setProperty("checkpoint.interval", "1");
        long[] global = advancedGlobalState(11L);

        runSimulator(writeConfig(properties));

        assertThat(RandomUtils.snapshot()).containsExactly(global);
        CheckpointState state = readState(checkpoint, 13, 4);
        assertThat(state.getGeneration()).isEqualTo(1);
        boolean anyNonzero = false;
        for (int i = 0; i < 4; i++) {
            if (DebugUtils.toBinaryString(state.getPopulation().get(i).getGene(), 13).contains("1")) {
                anyNonzero = true;
            }
        }
        assertThat(anyNonzero).isTrue();
    }

    @Test
    void uniformCrossoverWithGaussianMutationCompletesAndCheckpoints() throws Exception {
        assertVariantCompletes(variant -> {
            variant.setProperty("crossover.type", "uniform");
            variant.setProperty("crossover.rate", "1");
            variant.setProperty("mutation.type", "gaussian");
            variant.setProperty("mutation.rate", "0.2");
        }, 21L);
    }

    @Test
    void adaptiveBitFlipAdaptiveCompletesAndCheckpoints() throws Exception {
        assertVariantCompletes(variant -> {
            variant.setProperty("mutation.type", "adaptivebitflip");
            variant.setProperty("mutation.rate", "0.2");
            variant.setProperty("mutation.adaptive", "true");
        }, 31L);
    }

    @Test
    void adaptiveBitFlipNonAdaptiveCompletesAndCheckpoints() throws Exception {
        assertVariantCompletes(variant -> {
            variant.setProperty("mutation.type", "adaptivebitflip");
            variant.setProperty("mutation.rate", "0.2");
            variant.setProperty("mutation.adaptive", "false");
        }, 41L);
    }

    @Test
    void dpeZoomRecordsSegmentsAndFactorsForGenerationOne() throws Exception {
        Path dpeLog = tempDir.resolve("zoom.log");
        Path checkpoint = tempDir.resolve("dpe.chk");
        Properties properties = baseProperties();
        properties.setProperty("population.size", "4");
        properties.setProperty("gene.length", "8");
        properties.setProperty("initialization.genes", "00000000,00000000,00000000,00000000");
        properties.setProperty("problem", "com.rafaelgpq.jsga.problem.SphereProblem");
        properties.setProperty("max.generations", "2");
        properties.setProperty("crossover.rate", "0");
        properties.setProperty("mutation.rate", "0");
        properties.setProperty("dpe.enabled", "true");
        properties.setProperty("dpe.positions", "4,8");
        properties.setProperty("dpe.factors", "0.1,0.1");
        properties.setProperty("dpe.bases", "-1,-1");
        properties.setProperty("dpe.frequency", "1");
        properties.setProperty("dpe.few.threshold", "2");
        properties.setProperty("dpe.gray", "true");
        properties.setProperty("dpe.log", dpeLog.toString());
        properties.setProperty("checkpoint.enabled", "true");
        properties.setProperty("checkpoint.file", checkpoint.toString());
        long[] global = advancedGlobalState(51L);

        runSimulator(writeConfig(properties));

        assertThat(RandomUtils.snapshot()).containsExactly(global);
        assertThat(Files.exists(checkpoint)).isTrue();
        List<String[]> zoomRecords = new ArrayList<>();
        for (String line : Files.readAllLines(dpeLog, StandardCharsets.UTF_8)) {
            String[] tokens = line.trim().split("\\s+");
            if (tokens.length == 6 && tokens[0].matches("-?\\d+") && tokens[0].equals("1")) {
                zoomRecords.add(tokens);
            }
        }
        assertThat(zoomRecords).hasSize(2);
        assertThat(zoomRecords.get(0)[2]).isEqualTo("0");
        assertThat(zoomRecords.get(1)[2]).isEqualTo("1");
        for (String[] record : zoomRecords) {
            assertThat(Double.parseDouble(record[5])).isCloseTo(0.05, within(1e-12));
        }
    }

    @Test
    void gaussianCacheSurvivesRestartAndMatchesUninterruptedRun() throws Exception {
        Path firstSegment = tempDir.resolve("segment1.chk");
        Path resumed = tempDir.resolve("resumed.chk");
        Path uninterrupted = tempDir.resolve("uninterrupted.chk");

        Properties first = oracleProperties(42L);
        first.setProperty("mutation.type", "gaussian");
        first.setProperty("max.generations", "2");
        first.setProperty("checkpoint.file", firstSegment.toString());
        long[] global = advancedGlobalState(61L);
        runSimulator(writeConfig(first));
        assertThat(RandomUtils.snapshot()).containsExactly(global);
        assertThat(readState(firstSegment, 13, 5).getRandomState()[2]).isEqualTo(1L);

        Properties resume = oracleProperties(999L);
        resume.setProperty("mutation.type", "gaussian");
        resume.setProperty("max.generations", "4");
        resume.setProperty("restart.enabled", "true");
        resume.setProperty("restart.file", firstSegment.toString());
        resume.setProperty("checkpoint.file", resumed.toString());
        runSimulator(writeConfig(resume));
        assertThat(RandomUtils.snapshot()).containsExactly(global);

        Properties full = oracleProperties(42L);
        full.setProperty("mutation.type", "gaussian");
        full.setProperty("max.generations", "4");
        full.setProperty("checkpoint.file", uninterrupted.toString());
        runSimulator(writeConfig(full));
        assertThat(RandomUtils.snapshot()).containsExactly(global);

        assertCheckpointsEqual(readState(uninterrupted, 13, 5), readState(resumed, 13, 5));
    }

    @Test
    void oldCheckpointWithoutRngSnapshotFallsBackToConfiguredSeed() throws Exception {
        Path oldCheckpoint = tempDir.resolve("old.chk");
        Path written = tempDir.resolve("fallback.chk");
        Population population = PopulationFactory.create(4, 13);
        new ManualInitializer(List.of(
                "0000000000000", "1111111111111", "0101010101010", "1010101010101")).initialize(population);
        new CheckpointWriter().writeCheckpoint(oldCheckpoint.toString(), population, 0,
                null, null, 0, null, false);

        Properties properties = baseProperties();
        properties.setProperty("seed", "773");
        properties.setProperty("max.generations", "1");
        properties.setProperty("restart.enabled", "true");
        properties.setProperty("restart.file", oldCheckpoint.toString());
        properties.setProperty("checkpoint.enabled", "true");
        properties.setProperty("checkpoint.file", written.toString());
        long[] global = advancedGlobalState(71L);

        runSimulator(writeConfig(properties));

        assertThat(RandomUtils.snapshot()).containsExactly(global);
        assertThat(readState(written, 13, 4).getRandomState())
                .containsExactly(new StatefulRandom(773L).snapshot());
    }

    @Test
    void failureAfterSetupLeavesGlobalRngUntouched() throws Exception {
        Properties properties = baseProperties();
        properties.setProperty("initialization.type", "random");
        properties.setProperty("problem", "com.rafaelgpq.jsga.problem.DoesNotExistProblem");
        Path config = writeConfig(properties);
        long[] global = advancedGlobalState(81L);

        assertThatThrownBy(() -> runSimulator(config))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unable to create configured problem")
                .hasMessageContaining("DoesNotExistProblem");

        assertThat(RandomUtils.snapshot()).containsExactly(global);
    }

    private void assertVariantCompletes(java.util.function.Consumer<Properties> variant, long seed)
            throws Exception {
        Path checkpoint = tempDir.resolve("variant-" + seed + ".chk");
        Properties properties = baseProperties();
        properties.setProperty("seed", Long.toString(seed));
        properties.setProperty("max.generations", "2");
        properties.setProperty("checkpoint.enabled", "true");
        properties.setProperty("checkpoint.file", checkpoint.toString());
        properties.setProperty("checkpoint.interval", "1");
        variant.accept(properties);
        long[] global = advancedGlobalState(seed + 1);

        String output = runSimulator(writeConfig(properties));

        assertThat(output).contains("Generation 1 population:");
        assertThat(RandomUtils.snapshot()).containsExactly(global);
        assertThat(readState(checkpoint, 13, 4).getGeneration()).isEqualTo(1);
    }

    private static void assertCheckpointsEqual(CheckpointState expected, CheckpointState actual) {
        assertThat(actual.getGeneration()).isEqualTo(expected.getGeneration());
        assertThat(actual.getEvaluationCount()).isEqualTo(expected.getEvaluationCount());
        assertThat(actual.getRandomState()).containsExactly(expected.getRandomState());
        assertThat(actual.getPopulation().size()).isEqualTo(expected.getPopulation().size());
        for (int i = 0; i < expected.getPopulation().size(); i++) {
            Individual e = expected.getPopulation().get(i);
            Individual a = actual.getPopulation().get(i);
            assertThat(a.getGene()).containsExactly(e.getGene());
            assertThat(a.getFitness()).isEqualTo(e.getFitness());
            assertThat(a.getRawFitness()).isEqualTo(e.getRawFitness());
            assertThat(a.needsEvaluation()).isEqualTo(e.needsEvaluation());
        }
    }

    private static String normalizeLineEndings(String text) {
        return text.replace("\r\n", "\n");
    }

    private static long[] advancedGlobalState(long seed) {
        RandomUtils.initialize(seed);
        for (int i = 0; i < 100; i++) {
            RandomUtils.nextDouble();
        }
        return RandomUtils.snapshot();
    }

    private CheckpointState readState(Path path, int geneLength, int populationSize) throws Exception {
        return new CheckpointReader().readCheckpointState(path.toString(), geneLength, populationSize);
    }

    private Properties oracleProperties(long seed) {
        Properties properties = new Properties();
        properties.setProperty("population.size", "5");
        properties.setProperty("gene.length", "13");
        properties.setProperty("max.generations", "4");
        properties.setProperty("seed", Long.toString(seed));
        properties.setProperty("problem", "com.rafaelgpq.jsga.problem.MaxOnesProblem");
        properties.setProperty("initialization.type", "random");
        properties.setProperty("selection.type", "rank");
        properties.setProperty("selection.parameter", "0.2");
        properties.setProperty("gap.size", "0.6");
        properties.setProperty("crossover.type", "onepoint");
        properties.setProperty("crossover.rate", "0.9");
        properties.setProperty("mutation.type", "bitflip");
        properties.setProperty("mutation.rate", "0.2");
        properties.setProperty("mutation.adaptive", "false");
        properties.setProperty("elitism.enabled", "false");
        properties.setProperty("convergence.enabled", "false");
        properties.setProperty("termination.done.enabled", "false");
        properties.setProperty("dpe.enabled", "false");
        properties.setProperty("diversity.enabled", "true");
        properties.setProperty("diversity.strategy", "random_immigrants");
        properties.setProperty("random_immigrants.count", "1");
        properties.setProperty("checkpoint.enabled", "true");
        properties.setProperty("checkpoint.interval", "1");
        properties.setProperty("report.enabled", "false");
        properties.setProperty("schema.enabled", "false");
        return properties;
    }

    private Properties baseProperties() {
        Properties properties = new Properties();
        properties.setProperty("population.size", "4");
        properties.setProperty("gene.length", "13");
        properties.setProperty("max.generations", "2");
        properties.setProperty("seed", "193");
        properties.setProperty("initialization.type", "manual");
        properties.setProperty("initialization.genes",
                "0000000000000,1111111111111,0101010101010,1010101010101");
        properties.setProperty("selection.type", "rank");
        properties.setProperty("crossover.rate", "0");
        properties.setProperty("mutation.rate", "0");
        properties.setProperty("elitism.enabled", "false");
        properties.setProperty("convergence.enabled", "false");
        properties.setProperty("termination.done.enabled", "false");
        return properties;
    }

    private Path writeConfig(Properties properties) throws Exception {
        Path config = Files.createTempFile(tempDir, "config", ".properties");
        try (OutputStream output = Files.newOutputStream(config)) {
            properties.store(output, null);
        }
        return config;
    }

    private String runSimulator(Path config) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        Locale originalLocale = Locale.getDefault();
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            Locale.setDefault(Locale.US);
            System.setOut(capture);
            MainSimulator.main(new String[]{config.toString()});
        } finally {
            System.setOut(originalOut);
            Locale.setDefault(originalLocale);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
