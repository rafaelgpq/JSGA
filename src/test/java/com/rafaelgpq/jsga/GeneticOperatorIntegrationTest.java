package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.checkpoint.CheckpointReader;
import com.rafaelgpq.jsga.checkpoint.CheckpointState;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.util.DebugUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end packed simulator wiring tests for crossover and mutation combinations, selection, diversity, convergence, report generation and seeded consensus-replacement compatibility. Locks stdout and the shared RNG.
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class GeneticOperatorIntegrationTest {

    /**
     * Temporary directory for configuration, checkpoint, report and schema fixtures.
     */
    @TempDir
    Path tempDir;

    /**
     * Exercises all twelve combinations of three crossover and four mutation policies, requiring correct displayed policy names, four initial evaluations and a subsequent generation. This checks integration, not comparative performance.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorRunsEveryConfiguredCrossoverAndMutationCombination() throws Exception {
        String[] crossoverTypes = {"onepoint", "twopoint", "uniform"};
        String[] mutationTypes = {"bitflip", "adaptivebitflip", "swap", "gaussian"};

        for (String crossoverType : crossoverTypes) {
            for (String mutationType : mutationTypes) {
                Path configPath = writeConfig(crossoverType, mutationType);
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                PrintStream originalOut = System.out;
                try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
                    System.setOut(capture);
                    MainSimulator.main(new String[]{configPath.toString()});
                } finally {
                    System.setOut(originalOut);
                }

                String text = output.toString(StandardCharsets.UTF_8);
                assertThat(text)
                        .contains("Crossover       = " + crossoverType)
                        .contains("Mutation        = " + mutationType)
                        .contains("Gen 0, Evaluations 4")
                        .contains("Gen 1,");
            }
        }
    }

    /**
     * Exercises tournament, roulette, rank and SUS through CLI configuration and requires the displayed selection and two generation traces.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorWiresEveryPhaseFourSelectionStrategy() throws Exception {
        for (String selectionType : new String[]{"tournament", "roulette", "rank", "sus"}) {
            Path configPath = writeBaseConfig("selection-" + selectionType);
            Properties properties = load(configPath);
            properties.setProperty("selection.type", selectionType);
            Path savedConfig = save(configPath, properties);

            String output = runSimulator(savedConfig);

            assertThat(output).contains("Selection     = " + selectionType)
                    .contains("Gen 0, Evaluations 4")
                    .contains("Gen 1,");
        }
    }

    /**
     * Sets a quarter-generation gap and disables variation; requires unchanged evaluation count four after one transition.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorAppliesPartialGenerationalGapAndReevaluatesImmigrants() throws Exception {
        Path configPath = writeBaseConfig("partial-gap");
        Properties properties = load(configPath);
        properties.setProperty("gap.size", "0.25");
        properties.setProperty("crossover.rate", "0");
        properties.setProperty("mutation.rate", "0");
        Path savedConfig = save(configPath, properties);

        String output = runSimulator(savedConfig);

        assertThat(output)
                .contains("Gap Size      = 0.2500")
                .contains("Gen 0, Evaluations 4")
                .contains("Gen 1, Evaluations 4");
    }

    /**
     * Introduces two random immigrants with a quarter gap and disabled variation, requiring evaluation count to rise from four to six.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorEvaluatesConfiguredRandomImmigrants() throws Exception {
        Path configPath = writeBaseConfig("immigrants");
        Properties properties = load(configPath);
        properties.setProperty("gap.size", "0.25");
        properties.setProperty("diversity.enabled", "true");
        properties.setProperty("diversity.strategy", "random_immigrants");
        properties.setProperty("random_immigrants.count", "2");
        properties.setProperty("crossover.rate", "0");
        properties.setProperty("mutation.rate", "0");
        Path savedConfig = save(configPath, properties);

        String output = runSimulator(savedConfig);

        assertThat(output)
                .contains("Gen 0, Evaluations 4")
                .contains("Gen 1, Evaluations 6");
    }

    /**
     * Configures two temporary islands and one migrant after a quarter-gap transition, requiring two generation traces with four evaluations and no additional objective evaluations in the fixture.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorMigratesIslandsAfterPartialGapCreatesTheNewGeneration() throws Exception {
        Path configPath = writeBaseConfig("island-model");
        Properties properties = load(configPath);
        properties.setProperty("gap.size", "0.25");
        properties.setProperty("diversity.enabled", "true");
        properties.setProperty("diversity.strategy", "island_model");
        properties.setProperty("island.count", "2");
        properties.setProperty("island.migration.interval", "1");
        properties.setProperty("island.migration.size", "1");
        Path savedConfig = save(configPath, properties);

        String output = runSimulator(savedConfig);

        assertThat(output)
                .contains("Gap Size      = 0.2500")
                .contains("Gen 0, Evaluations 4")
                .contains("Gen 1, Evaluations 4");
    }

    /**
     * Runs consensus crowding and fitness sharing separately, requiring successful initial and subsequent traces; exact operator effects are tested elsewhere.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorAppliesCrowdingAndFitnessSharingStrategies() throws Exception {
        Path crowdingConfig = writeBaseConfig("crowding");
        Properties crowdingProperties = load(crowdingConfig);
        crowdingProperties.setProperty("diversity.enabled", "true");
        crowdingProperties.setProperty("diversity.strategy", "crowding");
        crowdingProperties.setProperty("crowding.similarity.threshold", "0.3");
        String crowdingOutput = runSimulator(save(crowdingConfig, crowdingProperties));
        assertThat(crowdingOutput).contains("Gen 0, Evaluations 4", "Gen 1,");

        Path sharingConfig = writeBaseConfig("fitness-sharing");
        Properties sharingProperties = load(sharingConfig);
        sharingProperties.setProperty("fitness_sharing.enabled", "true");
        sharingProperties.setProperty("fitness_sharing.niche_radius", "3");
        String sharingOutput = runSimulator(save(sharingConfig, sharingProperties));
        assertThat(sharingOutput).contains("Gen 0, Evaluations 4", "Gen 1,");
    }

    /**
     * Requires byte-identical checkpoints for canonical consensus replacement and legacy crowding names at generations zero through two. Checks initial zero genomes and untouched seed 193, then literal replacement genomes and scores, seven evaluations and 24 primitive RNG draws at generation one.
     * @throws Exception if fixture or checkpoint I/O fails
     */
    @Test
    void consensusReplacementAndCrowdingProduceIdenticalSeededCheckpoints() throws Exception {
        CheckpointState initial = assertConsensusCheckpointParity(0);
        assertThat(initial.getEvaluationCount()).isEqualTo(4L);
        assertThat(initial.getRandomState()).containsExactly(193L, 0L, 0L, 0L);
        assertThat(initial.getPopulation().getAll()).extracting(
                individual -> DebugUtils.toBinaryString(individual.getGene(), 13))
                .containsExactly("0000000000000", "0000000000000", "0000000000000", "0000000000000");

        CheckpointState afterReplacement = assertConsensusCheckpointParity(1);
        // Rank selection and zero-rate variation leave the four zero genomes unchanged.
        // Consensus replacement keeps index zero and reevaluates the three new genomes.
        assertThat(afterReplacement.getPopulation().getAll()).extracting(
                individual -> DebugUtils.toBinaryString(individual.getGene(), 13))
                .containsExactly("0000000000000", "0000010001101", "1101000001001", "0111111010001");
        assertThat(afterReplacement.getPopulation().getAll()).extracting(Individual::getFitness)
                .containsExactly(0.0, -4.0, -5.0, -8.0);
        assertThat(afterReplacement.getEvaluationCount()).isEqualTo(7L);
        // Eight primitive rank draws, six draws across both shuffles, four crossover gate draws,
        // and six replacement byte draws.
        assertThat(afterReplacement.getRandomState()).containsExactly(-3084005441886510407L, 24L, 0L, 0L);

        assertConsensusCheckpointParity(2);
    }

    /**
     * Requires an unknown diversity policy to fail naming the configuration key, then verifies random initialization is wired and produces two generation traces.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorValidatesDiversityStrategyAndSupportsRandomInitialization() throws Exception {
        Path invalidConfig = writeBaseConfig("invalid-diversity");
        Properties invalidProperties = load(invalidConfig);
        invalidProperties.setProperty("diversity.enabled", "true");
        invalidProperties.setProperty("diversity.strategy", "unknown");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> MainSimulator.main(
                        new String[]{save(invalidConfig, invalidProperties).toString()}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("diversity.strategy");

        Path randomConfig = writeBaseConfig("random-initialization");
        Properties randomProperties = load(randomConfig);
        randomProperties.setProperty("initialization.type", "random");
        randomProperties.remove("initialization.genes");
        String output = runSimulator(save(randomConfig, randomProperties));
        assertThat(output).contains("Initialization  = random", "Gen 0, Evaluations 4", "Gen 1,");
    }

    /**
     * Uses uniform initial genomes to exercise distinct stopping diagnostics for configured convergence and low diversity.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorStopsOnConfiguredConvergenceAndLowDiversity() throws Exception {
        Path convergenceConfig = writeBaseConfig("convergence");
        Properties convergenceProperties = load(convergenceConfig);
        convergenceProperties.setProperty("initialization.genes",
                "0000000000000,0000000000000,0000000000000,0000000000000");
        convergenceProperties.setProperty("convergence.enabled", "true");
        convergenceProperties.setProperty("convergence.min_generations", "0");
        convergenceProperties.setProperty("convergence.maxconv", "1");
        convergenceProperties.setProperty("maxbias", "1.0");
        convergenceProperties.setProperty("sigma.factor", "0.0");
        String convergenceOutput = runSimulator(save(convergenceConfig, convergenceProperties));
        assertThat(convergenceOutput).contains("Convergence detected. Stopping early at generation 1");

        Path diversityConfig = writeBaseConfig("low-diversity");
        Properties diversityProperties = load(diversityConfig);
        diversityProperties.setProperty("initialization.genes",
                "0000000000000,0000000000000,0000000000000,0000000000000");
        diversityProperties.setProperty("convergence.enabled", "true");
        diversityProperties.setProperty("maxbias", "1.0");
        diversityProperties.setProperty("sigma.factor", "0.1");
        String diversityOutput = runSimulator(save(diversityConfig, diversityProperties));
        assertThat(diversityOutput).contains("Population diversity too low");
    }

    /**
     * Requests a report at each of four generations; verifies four rows, nine whitespace-delimited columns and consecutive generation indices, then independently checks ReportGenerator's row count.
     * @throws Exception if fixture or report I/O fails
     */
    @Test
    void simulatorWritesOptionalGaOutputReportThatReportGeneratorCanSummarize() throws Exception {
        Path reportPath = tempDir.resolve("ga_output.txt");
        Path configPath = writeBaseConfig("report");
        Properties properties = load(configPath);
        properties.setProperty("max.generations", "4");
        properties.setProperty("report.enabled", "true");
        properties.setProperty("report.file", reportPath.toString());
        properties.setProperty("report.interval", "1");
        Path savedConfig = save(configPath, properties);

        runSimulator(savedConfig);

        List<String> lines = Files.readAllLines(reportPath);
        assertThat(lines).hasSize(4);
        for (int generation = 0; generation < lines.size(); generation++) {
            String[] columns = lines.get(generation).trim().split("\\s+");
            assertThat(columns).hasSize(9);
            assertThat(Integer.parseInt(columns[0])).isEqualTo(generation);
        }

        com.rafaelgpq.jsga.report.ReportGenerator.Summary summary =
                com.rafaelgpq.jsga.report.ReportGenerator.summarize(reportPath);
        assertThat(summary.getRowCount()).isEqualTo(4);
    }

    /**
     * Enables schema tracking with a literal fixed-first-bit schema and requires a separate four-line output without changing the schema input file.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void simulatorWritesOptionalSchemaMeasurementsToSeparateFile() throws Exception {
        Path schemaPath = tempDir.resolve("schema.txt");
        Path resultsPath = tempDir.resolve("schema-results.txt");
        Files.writeString(schemaPath, "1############\n");
        Path configPath = writeBaseConfig("schema");
        Properties properties = load(configPath);
        properties.setProperty("schema.enabled", "true");
        properties.setProperty("schema.file", schemaPath.toString());
        properties.setProperty("schema.output", resultsPath.toString());
        properties.setProperty("schema.worst_fitness", "0");
        Path savedConfig = save(configPath, properties);

        runSimulator(savedConfig);

        assertThat(Files.readString(schemaPath)).isEqualTo("1############\n");
        assertThat(Files.readAllLines(resultsPath)).hasSize(4);
    }

    /**
     * Writes checkpoints for both configuration aliases and requires exact bytes, correct decoded generation, clean members and equality of raw and adjusted fitness.
     * @param generation target generation index
     * @return decoded canonical state
     * @throws Exception if fixture or checkpoint I/O fails
     */
    private CheckpointState assertConsensusCheckpointParity(int generation) throws Exception {
        Path canonical = writeConsensusCheckpoint("consensus_replacement", generation);
        Path legacy = writeConsensusCheckpoint("crowding", generation);
        // The checkpoint has no selector, timestamp, or path metadata. Compare every byte,
        // including ordered logical genomes, both fitness values, dirty flags and the RNG snapshot.
        assertThat(Files.readAllBytes(canonical)).as("checkpoint for generation %d", generation)
                .containsExactly(Files.readAllBytes(legacy));
        CheckpointState state = new CheckpointReader().readCheckpointState(canonical.toString(), 13, 4);
        assertThat(state.getGeneration()).isEqualTo(generation);
        assertThat(state.getPopulation().getAll()).allSatisfy(individual -> {
            assertThat(individual.needsEvaluation()).isFalse();
            assertThat(individual.getRawFitness()).isEqualTo(individual.getFitness());
        });
        return state;
    }

    /**
     * Writes a seed-193 manual zero-genome fixture with zero variation, fixed rank selection and the requested diversity alias; sets generation cap one above target and enables checkpointing each generation.
     * @param selector diversity configuration spelling
     * @param generation target generation index
     * @return written checkpoint path
     * @throws Exception if fixture or execution fails
     */
    private Path writeConsensusCheckpoint(String selector, int generation) throws Exception {
        Path checkpoint = tempDir.resolve(selector + "-" + generation + ".chk");
        Path config = tempDir.resolve(selector + "-" + generation + ".properties");
        // Successive generation limits expose each checkpoint. Bit-flip at rate zero is
        // independent of that limit, as are the other operators used in this fixture.
        Properties properties = new Properties();
        properties.load(new StringReader("""
                population.size=4
                gene.length=13
                max.generations=%d
                seed=193
                problem=com.rafaelgpq.jsga.problem.MaxOnesProblem
                initialization.type=manual
                initialization.genes=0000000000000,0000000000000,0000000000000,0000000000000
                selection.type=rank
                gap.size=1
                crossover.type=onepoint
                crossover.rate=0
                mutation.type=bitflip
                mutation.rate=0
                elitism.enabled=false
                convergence.enabled=false
                termination.done.enabled=false
                diversity.enabled=true
                diversity.strategy=%s
                crowding.similarity.threshold=0.3
                checkpoint.enabled=true
                checkpoint.interval=1
                """.formatted(generation + 1, selector)));
        properties.setProperty("checkpoint.file", checkpoint.toString());
        save(config, properties);
        runSimulator(config);
        return checkpoint;
    }

    /**
     * Writes the seeded four-member thirteen-bit fixture for an operator combination, with crossover and mutation probability one, adaptive mutation option enabled and unrelated stopping disabled.
     * @param crossoverType crossover configuration spelling
     * @param mutationType mutation configuration spelling
     * @return configuration path
     * @throws Exception if fixture I/O fails
     */
    private Path writeConfig(String crossoverType, String mutationType) throws Exception {
        Properties properties = new Properties();
        properties.setProperty("population.size", "4");
        properties.setProperty("gene.length", "13");
        properties.setProperty("max.generations", "2");
        properties.setProperty("seed", "193");
        properties.setProperty("initialization.type", "manual");
        properties.setProperty("initialization.genes", "0000000000000,1111111111111,0101010101010,1010101010101");
        properties.setProperty("selection.type", "rank");
        properties.setProperty("crossover.type", crossoverType);
        properties.setProperty("crossover.rate", "1");
        properties.setProperty("mutation.type", mutationType);
        properties.setProperty("mutation.rate", "1");
        properties.setProperty("mutation.adaptive", "true");
        properties.setProperty("elitism.enabled", "false");
        properties.setProperty("convergence.enabled", "false");
        properties.setProperty("termination.done.enabled", "false");
        properties.setProperty("trace", "true");

        Path configPath = tempDir.resolve(crossoverType + "-" + mutationType + ".properties");
        try (java.io.OutputStream output = Files.newOutputStream(configPath)) {
            properties.store(output, null);
        }
        return configPath;
    }

    /**
     * Writes the common seed-193 four-member thirteen-bit manual fixture with zero variation, two generations and unrelated stopping disabled.
     * @param name configuration filename stem
     * @return configuration path
     * @throws Exception if fixture I/O fails
     */
    private Path writeBaseConfig(String name) throws Exception {
        Properties properties = new Properties();
        properties.setProperty("population.size", "4");
        properties.setProperty("gene.length", "13");
        properties.setProperty("max.generations", "2");
        properties.setProperty("seed", "193");
        properties.setProperty("initialization.type", "manual");
        properties.setProperty("initialization.genes", "0000000000000,1111111111111,0101010101010,1010101010101");
        properties.setProperty("selection.type", "rank");
        properties.setProperty("crossover.type", "onepoint");
        properties.setProperty("crossover.rate", "0.0");
        properties.setProperty("mutation.type", "bitflip");
        properties.setProperty("mutation.rate", "0.0");
        properties.setProperty("elitism.enabled", "false");
        properties.setProperty("convergence.enabled", "false");
        properties.setProperty("termination.done.enabled", "false");
        properties.setProperty("trace", "true");
        return save(tempDir.resolve(name + ".properties"), properties);
    }

    /**
     * Reads Java properties using a managed input stream.
     * @param path properties file
     * @return loaded configuration
     * @throws Exception if reading fails
     */
    private Properties load(Path path) throws Exception {
        Properties properties = new Properties();
        try (java.io.InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        }
        return properties;
    }

    /**
     * Stores supplied Java properties at the target path using a managed output stream.
     * @param path target file
     * @param properties values to store
     * @return target path
     * @throws Exception if writing fails
     */
    private Path save(Path path, Properties properties) throws Exception {
        try (java.io.OutputStream output = Files.newOutputStream(path)) {
            properties.store(output, null);
        }
        return path;
    }

    /**
     * Runs the simulator, captures UTF-8 stdout and restores the original output stream even on failure.
     * @param configPath configuration path
     * @return captured output
     * @throws Exception if execution fails
     */
    private String runSimulator(Path configPath) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            MainSimulator.main(new String[]{configPath.toString()});
        } finally {
            System.setOut(originalOut);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
