package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.PersistentIslandRunner.Boundary;
import com.rafaelgpq.jsga.PersistentIslandRunner.Settings;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static com.rafaelgpq.jsga.PersistentIslandCheckpointTest.BITFLIP;
import static com.rafaelgpq.jsga.PersistentIslandCheckpointTest.MANUAL;
import static com.rafaelgpq.jsga.PersistentIslandCheckpointTest.assertSameBoundary;
import static com.rafaelgpq.jsga.PersistentIslandCheckpointTest.genomes;
import static com.rafaelgpq.jsga.PersistentIslandCheckpointTest.sha256;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CLI integration tests for persistent-island checkpointing: exact split-run equivalence, migration-boundary replay, Gaussian cache continuity, zero-step export, failure atomicity and legacy-format compatibility. Locks stdout and the shared global RNG.
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class PersistentIslandIntegrationTest {

    /**
     * Common five-member, four-bit, seed-zero fixture with two independent islands, tournament size one, zero crossover, bit-flip probability one and migration of one individual every two epochs.
     */
    private static final String COMMON = """
            diversity.enabled=true
            diversity.strategy=PeRsIsTeNt_IsLaNdS
            population.size=5
            gene.length=4
            seed=0
            initialization.type=manual
            initialization.genes=0000,1000,1100,1111,1110
            selection.type=tournament
            selection.parameter=1
            crossover.type=onepoint
            crossover.rate=0
            mutation.type=bitflip
            mutation.rate=1
            gap.size=1
            elitism.enabled=false
            convergence.enabled=false
            termination.done.enabled=false
            island.count=2
            island.migration.interval=2
            island.migration.size=1
            trace=true
            """;
    /**
     * Frozen SHA-256 oracles for canonical bit-flip checkpoint bytes at epochs zero through four, respectively.
     */
    private static final List<String> BITFLIP_HASHES = List.of(
            "b1c5e5a95cdd8dd08dd6f0f4662e392abfa60fae271800ddd3422e47209d3baa",
            "d8841b1314ca2f8f93b7886353bdf334665c29a2a69e5a91251d46f4b05936c6",
            "6652c5aa86ef4df15e54bb221274da05414a11a53e1982a057aa7947fafa9af9",
            "ab40c8a3dcb4007555292296ccbef4c46bf206324901744f063e5d1fa4582729",
            "8b93325038698896cee88f490f56415ca06ce2d5d057b623f52801cc67c6a927");

    /**
     * Per-test directory for configuration and checkpoint files.
     */
    @TempDir
    Path directory;

    /**
     * Splits a four-epoch bit-flip run at epochs one, two and three; compares checkpoint digests, every subsequent full boundary and the combined CLI trace. Requires identical final bytes, 25 evaluations, preserved global RNG, and unchanged incoming bytes except for the intentional same-file replacement at split two.
     * @param split completed epoch at restart
     * @throws Exception if fixture or run fails
     */
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void cliSplitBeforeOrAfterMigrationMatchesEverySubsequentBoundaryAndFinalBytes(int split) throws Exception {
        Path uninterrupted = directory.resolve("full.chk");
        Path part = directory.resolve("prefix.chk");
        // Also exercise atomic replacement of a successfully verified restart input.
        Path resumed = split == 2 ? part : directory.resolve("resumed.chk");
        long[] global = RandomUtils.snapshot();
        String wholeTrace = run(config("whole", COMMON, 4, uninterrupted, null, 1));
        String firstTrace = run(config("first", COMMON, split, part, null, 2));
        byte[] splitBytes = Files.readAllBytes(part);
        assertThat(sha256(splitBytes)).isEqualTo(BITFLIP_HASHES.get(split));
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(BITFLIP, MANUAL);
        PersistentIslandRunner reference = PersistentIslandRunner.manual(BITFLIP, MANUAL);
        assertResumesEachBoundary(codec, part, reference, split, 4);

        String restartTrace = run(config("resume", COMMON, 4, resumed, part, 3));
        assertTraceReplay(wholeTrace, firstTrace, restartTrace, 4);
        assertThat(wholeTrace).contains(
                "Persistent islands boundary epoch=2 aggregate size=5 evaluations=15 min=-4 max=-2 mean=-2.8",
                "Persistent islands complete epoch=4 aggregate size=5 evaluations=25 min=-4 max=-4 mean=-4.0");
        byte[] complete = Files.readAllBytes(uninterrupted);
        assertThat(Files.readAllBytes(resumed)).isEqualTo(complete);
        assertThat(sha256(complete)).isEqualTo(BITFLIP_HASHES.get(4));
        if (split != 2) {
            assertThat(Files.readAllBytes(part)).isEqualTo(splitBytes);
        }
        assertThat(RandomUtils.snapshot()).containsExactly(global);
        System.out.printf("Bit-flip split epoch %d checkpoint SHA-256 %s; final SHA-256 %s; all boundary states matched%n",
                split, sha256(splitBytes), sha256(complete));
    }

    /**
     * Runs the one-bit Gaussian fixture through a split at epoch one, verifies island zero has a pending cached variate and island one does not, then requires all resumed boundaries, combined traces and final bytes to match the uninterrupted three-epoch run.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void gaussianResumeKeepsNonemptyCacheAndMatchesAcrossMigration() throws Exception {
        String gaussian = COMMON + """
                gene.length=1
                initialization.genes=0,0,1,0,1
                mutation.type=gaussian
                """;
        Settings settings = new Settings(5, 1, 2, 0, 2, 1, 1, 0, "gaussian", 1);
        List<String> genes = List.of("0", "0", "1", "0", "1");
        Path uninterrupted = directory.resolve("gaussian-full.chk");
        Path part = directory.resolve("gaussian-prefix.chk");
        Path resumed = directory.resolve("gaussian-resumed.chk");
        String wholeTrace = run(config("gaussian-whole", gaussian, 3, uninterrupted, null, 1));
        String firstTrace = run(config("gaussian-first", gaussian, 1, part, null, 2));
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(settings, genes);
        Boundary saved = codec.read(part, 3).snapshot();
        assertThat(saved.islands().get(0).randomState()[2]).isOne();
        assertThat(saved.islands().get(1).randomState()[2]).isZero();
        assertThat(saved.islands().get(0).randomState()[3]).isNotZero();
        assertResumesEachBoundary(codec, part, PersistentIslandRunner.manual(settings, genes), 1, 3);

        String restartTrace = run(config("gaussian-resume", gaussian, 3, resumed, part, 3));
        assertTraceReplay(wholeTrace, firstTrace, restartTrace, 3);
        byte[] complete = Files.readAllBytes(uninterrupted);
        assertThat(Files.readAllBytes(resumed)).isEqualTo(complete);
        System.out.printf("Gaussian split epoch 1 has cache flag 1 on island 0; final SHA-256 %s; all boundary states matched%n",
                sha256(complete));
    }

    /**
     * Requires a zero-step resume at the saved epoch to export identical bytes without repeating a trace boundary, and rejects a smaller target before creating output.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void zeroStepResumeWritesSameStateWithoutRepeatingBoundaryAndRejectsEarlierTarget() throws Exception {
        Path finalCheckpoint = directory.resolve("complete.chk");
        run(config("whole", COMMON, 4, finalCheckpoint, null, 3));
        Path exported = directory.resolve("exported.chk");
        String trace = run(config("equal", COMMON + "trace=false\n", 4, exported, finalCheckpoint, 1));
        assertThat(trace.lines().toList()).containsExactly(
                "Persistent islands complete epoch=4 aggregate size=5 evaluations=25 min=-4 max=-4 mean=-4.0 "
                        + "best=1111 score=-4 foundEpoch=0 foundIsland=1 foundSlot=0");
        assertThat(Files.readAllBytes(exported)).isEqualTo(Files.readAllBytes(finalCheckpoint));
        Path absent = directory.resolve("early.chk");
        assertCliRejected(config("early", COMMON, 3, absent, finalCheckpoint, 1), IOException.class, "max.generations");
        assertThat(absent).doesNotExist();
    }

    /**
     * Checks unrelated existing output, malformed restart, changed migration parameters or initialization, missing output parent and configuration-path alias; requires early failure and preservation of pre-existing bytes.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void incompatibleOrMalformedRestartAndUnrelatedOutputFailBeforeAnyOutput() throws Exception {
        Path existing = directory.resolve("existing.chk");
        Files.writeString(existing, "keep this file\n");
        Path unused = directory.resolve("unused.chk");
        assertCliRejected(config("unrelated", COMMON, 1, existing, null, 1), IOException.class, "already exists");
        assertThat(Files.readString(existing)).isEqualTo("keep this file\n");
        assertCliRejected(config("malformed", COMMON, 1, unused, existing, 1), IOException.class, "header");
        assertThat(unused).doesNotExist();

        Path valid = directory.resolve("valid.chk");
        run(config("fresh", COMMON, 1, valid, null, 1));
        byte[] before = Files.readAllBytes(valid);
        assertCliRejected(config("new-settings", COMMON + "island.migration.interval=3\n", 4, valid, valid, 1),
                IOException.class, "PARAMS");
        assertThat(Files.readAllBytes(valid)).isEqualTo(before);
        assertCliRejected(config("new-init", COMMON + "initialization.type=random\n", 4, unused, valid, 1),
                IOException.class, "INIT");
        assertThat(unused).doesNotExist();

        Path missingDirectory = directory.resolve("missing/checkpoint.txt");
        assertCliRejected(config("missing-parent", COMMON, 1, missingDirectory, null, 1), IOException.class, "missing");
        assertThat(missingDirectory.getParent()).doesNotExist();
        Path alias = directory.resolve("alias.properties");
        config("alias", COMMON, 1, alias, null, 1);
        String configBytes = Files.readString(alias);
        assertCliRejected(alias, IOException.class, "alias the configuration");
        assertThat(Files.readString(alias)).isEqualTo(configBytes);
    }

    /**
     * Requires unsupported elitism in persistent mode to be rejected before checkpoint creation.
     * @throws Exception if fixture I/O fails
     */
    @Test
    void rejectsIncompatiblePersistentOptionsBeforeCreatingACheckpoint() throws Exception {
        Path output = directory.resolve("new.chk");
        assertCliRejected(config("unsupported", COMMON + "elitism.enabled=true\n", 1, output, null, 1),
                IllegalArgumentException.class, "elitism.enabled");
        assertThat(output).doesNotExist();
    }

    /**
     * Checks that default single-population execution still produces the legacy Generation and Population sections, accepts the three-field restart format and preserves the original restart input.
     * @throws Exception if fixture or execution fails
     */
    @Test
    void legacyCliStillWritesAndRestartsTheSinglePopulationFormat() throws Exception {
        String legacy = """
                population.size=2
                gene.length=4
                seed=0
                initialization.type=manual
                initialization.genes=1100,1000
                elitism.enabled=false
                convergence.enabled=false
                termination.done.enabled=false
                trace=true
                """;
        Path output = directory.resolve("legacy-fresh.chk");
        String defaultTrace = run(config("legacy-default", legacy, 1, output, null, 1));
        assertThat(defaultTrace).contains("Gen 0, Evaluations 2").doesNotContain("Persistent islands");
        assertThat(Files.readString(output)).startsWith("Generation: 0").contains("Population:");
        Path original = directory.resolve("legacy-three-field.chk");
        String bytes = "Generation: 0\n\nPopulation:\n1100 -2 0\n1000 -1 0\n";
        Files.writeString(original, bytes);
        Path saved = directory.resolve("legacy-resumed.chk");
        run(config("legacy-restart", legacy, 1, saved, original, 1));
        assertThat(Files.readString(original)).isEqualTo(bytes);
        assertThat(Files.readString(saved)).startsWith("Generation: 0").contains("Population:");
    }

    /**
     * Advances a fresh reference to the split, compares the decoded boundary, then advances both runs and compares every later boundary. For epoch four also checks that all genomes are 1111 and evaluations total 25.
     * @param codec checkpoint decoder
     * @param checkpoint saved input path
     * @param reference fresh runner
     * @param split saved epoch
     * @param last final epoch
     * @throws IOException if decoding fails
     */
    private static void assertResumesEachBoundary(PersistentIslandCheckpoint codec, Path checkpoint,
                                                  PersistentIslandRunner reference, int split, int last)
            throws IOException {
        for (int epoch = 0; epoch < split; epoch++) {
            reference.advance();
        }
        PersistentIslandRunner restored = codec.read(checkpoint, last);
        assertSameBoundary(reference.snapshot(), restored.snapshot());
        for (int epoch = split + 1; epoch <= last; epoch++) {
            reference.advance();
            restored.advance();
            assertSameBoundary(reference.snapshot(), restored.snapshot());
        }
        if (last == 4) {
            assertThat(genomes(restored.snapshot(), 0)).containsExactly("1111", "1111", "1111");
            assertThat(genomes(restored.snapshot(), 1)).containsExactly("1111", "1111");
            assertThat(restored.snapshot().statistics().evaluations()).isEqualTo(25);
        }
    }

    /**
     * Concatenates the prefix and restart boundary lines and requires exact equality with the complete trace of three lines per epoch including epoch zero.
     * @param full uninterrupted stdout
     * @param first prefix stdout
     * @param resume restarted stdout
     * @param target final epoch
     */
    private static void assertTraceReplay(String full, String first, String resume, int target) {
        List<String> resumedTrace = new ArrayList<>(boundaries(first));
        resumedTrace.addAll(boundaries(resume));
        assertThat(boundaries(full)).hasSize((target + 1) * 3);
        assertThat(resumedTrace).containsExactlyElementsOf(boundaries(full));
    }

    /**
     * Extracts only persistent-island boundary trace lines.
     * @param output captured stdout
     * @return ordered boundary lines
     */
    private static List<String> boundaries(String output) {
        return output.lines().filter(line -> line.startsWith("Persistent islands boundary")).toList();
    }

    /**
     * Writes a CLI fixture with checkpoint output, interval and optional restart path.
     * @param name configuration filename stem
     * @param settings shared property text
     * @param target final epoch
     * @param output checkpoint output path
     * @param restart optional incoming checkpoint
     * @param checkpointInterval output interval
     * @return configuration path
     * @throws IOException if fixture I/O fails
     */
    private Path config(String name, String settings, int target, Path output, Path restart, int checkpointInterval)
            throws IOException {
        Properties properties = new Properties();
        properties.load(new StringReader(settings + "max.generations=" + target
                + "\ncheckpoint.enabled=true\ncheckpoint.interval=" + checkpointInterval + "\n"));
        properties.setProperty("checkpoint.file", output.toString());
        if (restart != null) {
            properties.setProperty("restart.enabled", "true");
            properties.setProperty("restart.file", restart.toString());
        }
        Path config = directory.resolve(name + ".properties");
        try (var stream = Files.newOutputStream(config)) {
            properties.store(stream, null);
        }
        return config;
    }

    /**
     * Requires a rejected CLI invocation to throw the expected exception with the specified diagnostic and produce no stdout; restores the original stream.
     * @param config configuration path
     * @param error expected exception type
     * @param message expected message substring
     */
    private static void assertCliRejected(Path config, Class<? extends Throwable> error, String message) {
        ByteArrayOutputStream capture = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream printed = new PrintStream(capture, true, StandardCharsets.UTF_8)) {
            System.setOut(printed);
            assertThatThrownBy(() -> MainSimulator.main(new String[]{config.toString()}))
                    .isInstanceOf(error).hasMessageContaining(message);
        } finally {
            System.setOut(original);
        }
        assertThat(capture.toString(StandardCharsets.UTF_8)).isEmpty();
    }

    /**
     * Invokes the simulator and captures UTF-8 stdout with stream restoration in a finally block.
     * @param config configuration path
     * @return captured stdout
     * @throws IOException if the invocation fails
     */
    private static String run(Path config) throws IOException {
        ByteArrayOutputStream capture = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream printed = new PrintStream(capture, true, StandardCharsets.UTF_8)) {
            System.setOut(printed);
            MainSimulator.main(new String[]{config.toString()});
        } finally {
            System.setOut(original);
        }
        return capture.toString(StandardCharsets.UTF_8);
    }
}
