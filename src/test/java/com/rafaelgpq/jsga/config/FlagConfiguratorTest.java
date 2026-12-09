package com.rafaelgpq.jsga.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Configuration validation regressions for the packed simulator, legacy flags, deterministic crowding and persistent islands. Tests accepted settings and key-specific rejection diagnostics; does not execute evolution.
 */
class FlagConfiguratorTest {

    /**
     * Common valid deterministic-crowding configuration for three two-bit members with mixed-case strategy name, elitism and unrelated stopping disabled.
     */
    private static final String DETERMINISTIC_CROWDING_SETTINGS = """
            diversity.enabled=true
            diversity.strategy=DeTeRmInIsTiC_CrOwDiNg
            population.size=3
            gene.length=2
            elitism.enabled=false
            convergence.enabled=false
            termination.done.enabled=false
            """;

    /**
     * Accepts the five supplied compatible operator, reporting and manual-initialization variants and preserves the configured mixed-case strategy spelling.
     * @param options compatible property overrides
     * @throws IOException if fixture creation fails
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "crossover.type=onepoint\nmutation.type=bitflip",
            "crossover.type=twopoint\nmutation.type=swap",
            "crossover.type=uniform\nmutation.type=gaussian",
            "selection.type=roulette\nselection.parameter=0.25\nreport.enabled=true",
            "initialization.type=manual\ninitialization.genes=00,01,11"
    })
    void validatesDeterministicCrowdingOptionsAndKeepsSpelling(String options) throws IOException {
        FlagConfigurator config = configFile(DETERMINISTIC_CROWDING_SETTINGS + options + "\n");
        config.validate();
        assertThat(config.getString("diversity.strategy", "")).isEqualTo("DeTeRmInIsTiC_CrOwDiNg");
    }

    /**
     * Rejects each supplied incompatible deterministic-crowding setting, requiring the diagnostic to name its first property key.
     * @param option incompatible override or pair of overrides
     * @throws IOException if fixture creation fails
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "diversity.enabled=false", "gap.size=0.5", "problem=com.rafaelgpq.jsga.problem.SphereProblem",
            "elitism.enabled=true", "dpe.enabled=true", "fitness_sharing.enabled=true", "schema.enabled=true",
            "checkpoint.enabled=true", "restart.enabled=true", "convergence.enabled=true",
            "termination.done.enabled=true", "termination.trial_limit=1", "termination.stagnation.generations=1",
            "mutation.type=adaptivebitflip", "mutation.adaptive=true",
            "selection.type=unsupported", "selection.parameter=0",
            "initialization.genes=00,01\ninitialization.type=manual",
            "initialization.genes=00,01,10,11\ninitialization.type=manual"
    })
    void rejectsIncompatibleDeterministicCrowdingOptions(String option) throws IOException {
        FlagConfigurator config = configFile(DETERMINISTIC_CROWDING_SETTINGS + option + "\n");
        assertThatThrownBy(config::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(option.split("=", 2)[0]);
    }

    /**
     * Common valid persistent-island configuration for three two-bit members, mixed-case strategy name, elitism and unrelated stopping disabled.
     */
    private static final String PERSISTENT_SETTINGS = """
            diversity.enabled=true
            diversity.strategy=PeRsIsTeNt_IsLaNdS
            population.size=3
            gene.length=2
            elitism.enabled=false
            convergence.enabled=false
            termination.done.enabled=false
            """;

    /**
     * Accepts uppercase Gaussian mutation and three islands, preserving the configured mixed-case persistent-island strategy string.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validatesMixedCasePersistentIslandsAndKeepsItsConfiguredSpelling() throws IOException {
        FlagConfigurator config = configFile(PERSISTENT_SETTINGS + "mutation.type=GAUSSIAN\nisland.count=3\n");
        config.validate();
        assertThat(config.getString("diversity.strategy", "")).isEqualTo("PeRsIsTeNt_IsLaNdS");
    }

    /**
     * Rejects incompatible persistent-island overrides, including unsupported operators, migration sizes and stateful extensions; diagnostic must identify the property, or island.count for population size one.
     * @param option incompatible override
     * @throws IOException if fixture creation fails
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "diversity.enabled=false", "population.size=1", "island.count=4", "island.migration.size=4",
            "problem=com.rafaelgpq.jsga.problem.SphereProblem", "selection.type=rank",
            "crossover.type=uniform", "mutation.type=swap", "gap.size=0.5", "elitism.enabled=true",
            "convergence.enabled=true", "termination.done.enabled=true", "termination.trial_limit=1",
            "termination.stagnation.generations=1", "dpe.enabled=true", "fitness_sharing.enabled=true",
            "schema.enabled=true", "report.enabled=true"
    })
    void rejectsIncompatiblePersistentIslandOptions(String option) throws IOException {
        FlagConfigurator config = configFile(PERSISTENT_SETTINGS + option + "\n");
        String field = option.startsWith("population.size=") ? "island.count" : option.split("=", 2)[0];
        assertThatThrownBy(config::validate).isInstanceOf(IllegalArgumentException.class).hasMessageContaining(field);
    }

    /**
     * Rejects two manual genomes for a three-slot persistent-island population with a diagnostic identifying initialization.genes.
     * @throws IOException if fixture creation fails
     */
    @Test
    void persistentManualInitializationRequiresExactlyOneGenomePerSlot() throws IOException {
        FlagConfigurator config = configFile(PERSISTENT_SETTINGS
                + "initialization.type=manual\ninitialization.genes=00,01\n");
        assertThatThrownBy(config::validate)
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("initialization.genes");
    }

    /**
     * Rejects a whitespace-only path, checks explicit trace, log, best and options flags, then verifies default log disabled and best enabled.
     * @throws IOException if fixture creation fails
     */
    @Test
    void requiresNonEmptyConfigurationPathAndExposesLegacyFlags() throws IOException {
        assertThatThrownBy(() -> new FlagConfigurator(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("path must not be empty");

        FlagConfigurator config = configFile("trace=true\nlog=true\nbest=false\noptions=Ax\n");
        assertThat(config.isTraceEnabled()).isTrue();
        assertThat(config.isLogEnabled()).isTrue();
        assertThat(config.isBestEnabled()).isFalse();
        assertThat(config.getOptions()).isEqualTo("Ax");
        FlagConfigurator defaults = configFile("");
        assertThat(defaults.isLogEnabled()).isFalse();
        assertThat(defaults.isBestEnabled()).isTrue();
    }

    /**
     * Accepts whitespace around property assignments and defaults for omitted settings; requires parsed population size four and preserved uppercase ONEPOINT spelling.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateAcceptsDefaultsAndTrimsValues() throws IOException {
        FlagConfigurator config = configFile("population.size = 4\n"
                + "crossover.type = ONEPOINT\n");

        config.validate();

        assertThat(config.getInt("population.size", 1)).isEqualTo(4);
        assertThat(config.getString("crossover.type", "twopoint")).isEqualTo("ONEPOINT");
    }

    /**
     * Rejects mutation rate 1.01 and unsupported packed PMX crossover, requiring the relevant key in each diagnostic.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateRejectsInvalidRatesAndUnsupportedOperators() throws IOException {
        FlagConfigurator invalidRate = configFile("mutation.rate=1.01\n");
        assertThatThrownBy(invalidRate::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mutation.rate");

        FlagConfigurator invalidCrossover = configFile("crossover.type=pmx\n");
        assertThatThrownBy(invalidCrossover::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("crossover.type");
    }

    /**
     * Requires malformed Boolean perhaps and integer ten to fail rather than silently return defaults.
     * @throws IOException if fixture creation fails
     */
    @Test
    void typedGettersRejectMalformedValues() throws IOException {
        FlagConfigurator invalidBoolean = configFile("elitism.enabled=perhaps\n");
        assertThatThrownBy(() -> invalidBoolean.getBoolean("elitism.enabled", true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("expected true or false");

        FlagConfigurator invalidNumber = configFile("population.size=ten\n");
        assertThatThrownBy(() -> invalidNumber.getInt("population.size", 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("population.size");
    }

    /**
     * Parses a large signed long seed and finite rate 0.25 exactly, rejects NaN, infinity and malformed long input with descriptive diagnostics.
     * @throws IOException if fixture creation fails
     */
    @Test
    void typedGettersParseLongAndFiniteDoubleAndRejectNonFiniteValues() throws IOException {
        FlagConfigurator config = configFile("seed=9223372036854775000\n"
                + "rate=0.25\n");
        assertThat(config.getLong("seed", 0L)).isEqualTo(9223372036854775000L);
        assertThat(config.getDouble("rate", 0.0)).isEqualTo(0.25);

        FlagConfigurator notANumber = configFile("rate=NaN\n");
        assertThatThrownBy(() -> notANumber.getDouble("rate", 0.0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
        FlagConfigurator infinity = configFile("rate=Infinity\n");
        assertThatThrownBy(() -> infinity.getDouble("rate", 0.0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");

        FlagConfigurator invalidLong = configFile("seed=not-a-long\n");
        assertThatThrownBy(() -> invalidLong.getLong("seed", 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("seed");
    }

    /**
     * Requires each supplied invalid numeric or enumerated setting to fail validation. The parameterized fixture isolates one invalid setting at a time.
     * @param setting invalid property assignment
     * @throws IOException if fixture creation fails
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "population.size=0",
            "gene.length=0",
            "max.generations=-1",
            "crossover.rate=-0.01",
            "mutation.rate=1.01",
            "selection.type=roulettee",
            "selection.parameter=0",
            "selection.parameter=1.01",
            "gap.size=-0.01",
            "gap.size=1.01",
            "mutation.type=uniform",
            "initialization.type=seeded",
            "elitism.enabled=yes",
            "random_immigrants.count=-1",
            "crowding.similarity.threshold=1.1",
            "fitness_sharing.niche_radius=0",
            "island.count=0",
            "island.migration.interval=0",
            "island.migration.size=-1",
            "convergence.few.threshold=-1",
            "convergence.min_generations=-1",
            "convergence.threshold=-0.1",
            "convergence.maxconv=-1",
            "maxbias=1.1",
            "sigma.factor=-1",
            "termination.trial_limit=-1",
            "termination.stagnation.generations=-1"
    })
    void validateRejectsOutOfRangeAndUnsupportedSettings(String setting) throws IOException {
        FlagConfigurator config = configFile(setting + "\n");

        assertThatThrownBy(config::validate)
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Rejects selecting fitness sharing without enabling its dedicated toggle, identifying fitness_sharing.enabled.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateRequiresFitnessSharingToggleForItsDiversityStrategy() throws IOException {
        FlagConfigurator invalidSharing = configFile("diversity.enabled=true\n"
                + "diversity.strategy=fitness_sharing\n");

        assertThatThrownBy(invalidSharing::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fitness_sharing.enabled");
    }

    /**
     * Rejects enabling diversity without specifying a strategy, requiring a diversity.strategy diagnostic.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateRequiresDiversityStrategyWhenDiversityIsEnabled() throws IOException {
        FlagConfigurator config = configFile("diversity.enabled=true\n");

        assertThatThrownBy(config::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("diversity.strategy");
    }

    /**
     * Accepts both canonical consensus-replacement and historical crowding spellings in mixed case with thresholds zero and one; rejects negative, above-one, NaN and infinite thresholds while preserving configured spelling.
     * @param selector accepted diversity strategy spelling
     * @throws IOException if fixture creation fails
     */
    @ParameterizedTest
    @ValueSource(strings = {"consensus_replacement", "crowding", "CoNsEnSuS_RePlAcEmEnT", "CROWDING"})
    void validatesConsensusReplacementNamesAndThresholds(String selector) throws IOException {
        String settings = "diversity.enabled=true\ndiversity.strategy=" + selector + "\n";
        for (String threshold : new String[]{"0", "1"}) {
            FlagConfigurator config = configFile(settings + "crowding.similarity.threshold=" + threshold + "\n");
            config.validate();
            assertThat(config.getString("diversity.strategy", "")).isEqualTo(selector);
        }
        for (String threshold : new String[]{"-0.01", "1.01", "NaN", "Infinity"}) {
            FlagConfigurator config = configFile(settings + "crowding.similarity.threshold=" + threshold + "\n");
            assertThatThrownBy(config::validate)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("crowding.similarity.threshold");
        }
    }

    /**
     * Validates configured strategy and threshold even when diversity is disabled; accepts missing or recognized strategy, rejects an invalid threshold and unsupported strategy whether enabled or disabled.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validatesConfiguredDiversitySettingsEvenWhenDisabled() throws IOException {
        configFile("diversity.enabled=false\n").validate();
        configFile("diversity.enabled=false\ndiversity.strategy=consensus_replacement\n").validate();
        configFile("diversity.enabled=false\ndiversity.strategy=crowding\n").validate();
        FlagConfigurator invalidThreshold = configFile("diversity.enabled=false\n"
                + "diversity.strategy=consensus_replacement\ncrowding.similarity.threshold=-0.01\n");
        assertThatThrownBy(invalidThreshold::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("crowding.similarity.threshold");
        for (boolean enabled : new boolean[]{true, false}) {
            FlagConfigurator unsupported = configFile("diversity.enabled=" + enabled
                    + "\ndiversity.strategy=unsupported\n");
            assertThatThrownBy(unsupported::validate)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("diversity.strategy");
        }
    }

    /**
     * Accepts two four-bit DPE segments with finite scales and bases, rejects a final position nine for gene length eight.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateChecksDpeParameterSegmentsAndScales() throws IOException {
        FlagConfigurator validDpe = configFile("population.size=4\n"
                + "gene.length=8\n"
                + "dpe.enabled=true\n"
                + "dpe.positions=4,8\n"
                + "dpe.factors=0.1,0.1\n"
                + "dpe.bases=-1,0\n");
        validDpe.validate();

        FlagConfigurator invalidDpe = configFile("gene.length=8\n"
                + "dpe.enabled=true\n"
                + "dpe.positions=4,9\n"
                + "dpe.factors=0.1,0.1\n"
                + "dpe.bases=-1,0\n");
        assertThatThrownBy(invalidDpe::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gene.length");
    }

    /**
     * Rejects legacy restart with stagnation termination or convergence stagnation because the corresponding history is not represented in that restart state.
     * @throws IOException if fixture creation fails
     */
    @Test
    void restartRejectsStatefulTerminationHistory() throws IOException {
        FlagConfigurator stagnationRestart = configFile("restart.enabled=true\n"
                + "restart.file=checkpoint.txt\n"
                + "termination.stagnation.generations=3\n");
        assertThatThrownBy(stagnationRestart::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("stagnation termination");

        FlagConfigurator convergenceRestart = configFile("restart.enabled=true\n"
                + "restart.file=checkpoint.txt\n"
                + "convergence.enabled=true\n"
                + "convergence.maxconv=2\n");
        assertThatThrownBy(convergenceRestart::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("convergence stagnation");
    }

    /**
     * Accepts comma-separated four-bit manual genomes including whitespace; rejects a three-bit entry with the expected-width diagnostic.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateChecksManualInitializationGenes() throws IOException {
        FlagConfigurator validGenes = configFile("gene.length=4\n"
                + "initialization.type=manual\n"
                + "initialization.genes=0101, 1010\n");
        validGenes.validate();

        FlagConfigurator invalidGenes = configFile("gene.length=4\n"
                + "initialization.type=manual\n"
                + "initialization.genes=010,1010\n");
        assertThatThrownBy(invalidGenes::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("initialization.genes")
                .hasMessageContaining("length 4");
    }

    /**
     * Requires a restart file, rejects restart with DPE or schema tracking, requires a schema input file and prohibits schema output from overwriting the normalized input path.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateRequiresRestartCheckpointAndValidSchemaOutput() throws IOException {
        FlagConfigurator missingCheckpoint = configFile("restart.enabled=true\n");
        assertThatThrownBy(missingCheckpoint::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("restart.file");

        FlagConfigurator restartWithDpe = configFile("restart.enabled=true\nrestart.file=state\n"
                + "dpe.enabled=true\ndpe.positions=4,8\ndpe.factors=1,1\ndpe.bases=0,0\n");
        assertThatThrownBy(restartWithDpe::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DPE");

        FlagConfigurator restartWithSchema = configFile("restart.enabled=true\nrestart.file=state\n"
                + "schema.enabled=true\nschema.file=schema\n");
        assertThatThrownBy(restartWithSchema::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("schema tracking");

        FlagConfigurator missingSchema = configFile("schema.enabled=true\n");
        assertThatThrownBy(missingSchema::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("schema.file");

        FlagConfigurator schemaOverwrite = configFile("schema.enabled=true\nschema.file=same\n"
                + "schema.output=./same\n");
        assertThatThrownBy(schemaOverwrite::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("overwrite");
    }

    /**
     * Requires a checkpoint path when checkpointing is enabled, a nonblank DPE log path when configured and a nonblank problem name.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateChecksRequiredCheckpointDpeAndProblemOptions() throws IOException {
        FlagConfigurator missingCheckpointPath = configFile("checkpoint.enabled=true\n");
        assertThatThrownBy(missingCheckpointPath::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("checkpoint.file");

        FlagConfigurator missingDpeLog = configFile("population.size=4\ngene.length=8\n"
                + "dpe.enabled=true\ndpe.positions=4,8\ndpe.factors=1,1\ndpe.bases=0,0\ndpe.log= \n");
        assertThatThrownBy(missingDpeLog::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dpe.log");

        FlagConfigurator emptyProblem = configFile("problem= \n");
        assertThatThrownBy(emptyProblem::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("problem");
    }

    /**
     * Accepts a blank report path when reporting is disabled; when enabled rejects blank path and zero or negative interval, accepting a valid path with interval five.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateChecksReportOutputSettingsOnlyWhenReportingIsEnabled() throws IOException {
        FlagConfigurator reportDisabled = configFile("report.enabled=false\nreport.file= \n");
        reportDisabled.validate();

        FlagConfigurator missingReportFile = configFile("report.enabled=true\nreport.file= \n");
        assertThatThrownBy(missingReportFile::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("report.file");

        FlagConfigurator invalidInterval = configFile("report.enabled=true\nreport.interval=0\n");
        assertThatThrownBy(invalidInterval::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("report.interval");

        FlagConfigurator negativeInterval = configFile("report.enabled=true\nreport.interval=-1\n");
        assertThatThrownBy(negativeInterval::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("report.interval");

        FlagConfigurator validReport = configFile("report.enabled=true\nreport.file=out.txt\nreport.interval=5\n");
        validReport.validate();
    }

    /**
     * Rejects trailing empty manual-genome entry, nonbinary characters and missing genome list with corresponding diagnostics.
     * @throws IOException if fixture creation fails
     */
    @Test
    void validateRejectsMalformedManualGenomeLists() throws IOException {
        FlagConfigurator emptyEntry = configFile("gene.length=4\n"
                + "initialization.type=manual\n"
                + "initialization.genes=0101,\n");
        assertThatThrownBy(emptyEntry::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("initialization.genes");

        FlagConfigurator badCharacter = configFile("gene.length=4\n"
                + "initialization.type=manual\n"
                + "initialization.genes=01x1\n");
        assertThatThrownBy(badCharacter::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("binary");

        FlagConfigurator manualMissingGenes = configFile("initialization.type=manual\n");
        assertThatThrownBy(manualMissingGenes::validate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("initialization.genes");
    }

    /**
     * Creates a temporary properties file, schedules deletion on JVM exit, writes the supplied text and constructs the configurator from its path.
     * @param contents raw properties text
     * @return configurator for the temporary file
     * @throws IOException if creation or writing fails
     */
    private FlagConfigurator configFile(String contents) throws IOException {
        Path path = Files.createTempFile("jsga-config", ".properties");
        path.toFile().deleteOnExit();
        Files.writeString(path, contents);
        return new FlagConfigurator(path.toString());
    }
}
