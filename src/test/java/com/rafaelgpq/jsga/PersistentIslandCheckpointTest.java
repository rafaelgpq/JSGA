package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.PersistentIslandRunner.Boundary;
import com.rafaelgpq.jsga.PersistentIslandRunner.IslandSnapshot;
import com.rafaelgpq.jsga.PersistentIslandRunner.Settings;
import com.rafaelgpq.jsga.checkpoint.CheckpointReader;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.util.DebugUtils;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistent-island version-one checkpoint regression tests: canonical bytes, signed-but-invalid records, corrupt input, Gaussian cache restoration, ownership and incompatible format rejection. Locks the shared global RNG resource.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class PersistentIslandCheckpointTest {

    /**
     * Five literal four-bit initial genomes, ordered across the two island partitions.
     */
    static final List<String> MANUAL = List.of("0000", "1000", "1100", "1111", "1110");
    /**
     * Fixed two-island bit-flip settings for the canonical checkpoint fixture.
     */
    static final Settings BITFLIP = new Settings(5, 4, 2, 0, 2, 1, 1, 0, "bitflip", 1);
    /**
     * Literal version-one checkpoint including parameter and initialization records, epoch-zero evaluation total, ordered member scores, independent RNG snapshots, best provenance and payload SHA-256.
     */
    static final String CANONICAL = """
            JSGA_PERSISTENT_ISLANDS 1
            PARAMS packed-maxones-v1 5 4 2 0 2 1 0x1.0p0 0x0.0p0 bitflip 0x1.0p0
            INIT manual 6be806fc93a03f0d3f3bf76cfb4820e5316435b273e0999b26ead33daa1a2003
            EPOCH 0 5
            ISLAND 0 3 3
            RNG 3246858695411730098 0 0 0
            BEST 0 2 -2 1100
            MEMBER 0 0 0000
            MEMBER 1 -1 1000
            MEMBER 2 -2 1100
            ISLAND 1 2 2
            RNG 8468297219712610898 0 0 0
            BEST 0 0 -4 1111
            MEMBER 0 -4 1111
            MEMBER 1 -3 1110
            END b27fc4429a5dccaf6245603bbbeb6cea78e9557bfb35f87ecc2b648eb495a628
            """;

    /**
     * Temporary directory for input, output and path-guard fixtures.
     */
    @TempDir
    Path directory;

    /**
     * Requires the writer to match the complete canonical text, restores and compares every boundary field, requires byte-identical re-export, then advances one epoch and checks the updated boundary and ten evaluations.
     * @throws Exception if fixture, checkpoint or execution fails
     */
    @Test
    void writesLiteralVersionOneBytesAndReadsBackIndependentOrderedState() throws Exception {
        Path config = configPath();
        Path checkpoint = directory.resolve("initial.chk");
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(BITFLIP, MANUAL);
        PersistentIslandRunner runner = PersistentIslandRunner.manual(BITFLIP, MANUAL);
        PersistentIslandCheckpoint.Output output = codec.output(checkpoint, config, null);
        output.write(runner.snapshot());
        assertThat(Files.readString(checkpoint)).isEqualTo(CANONICAL);
        PersistentIslandRunner decoded = codec.read(checkpoint, 4);
        assertSameBoundary(runner.snapshot(), decoded.snapshot());
        Path exported = directory.resolve("export.chk");
        codec.output(exported, config, null).write(decoded.snapshot());
        assertThat(Files.readAllBytes(exported)).isEqualTo(Files.readAllBytes(checkpoint));

        runner.advance();
        output.write(runner.snapshot());
        assertSameBoundary(runner.snapshot(), codec.read(checkpoint, 4).snapshot());
        assertThat(Files.readString(checkpoint)).contains("\nEPOCH 1 10\n");
    }

    /**
     * Independently substitutes 25 malformed record values and recomputes the payload digest, requiring semantic validation to reject them even with a valid checksum. Covers version, parameters, initialization, counters, island and slot identifiers, genomes, scores, best provenance and RNG state.
     * @param original canonical text fragment
     * @param replacement invalid replacement
     * @param error required diagnostic substring
     * @throws Exception if fixture I/O fails
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "JSGA_PERSISTENT_ISLANDS 1 | JSGA_PERSISTENT_ISLANDS 2 | version",
            "5 4 2 0 2 1 | 5 2147483647 2 0 2 1 | PARAMS",
            "5 4 2 0 2 1 | 5 4 2 1 2 1 | PARAMS",
            "INIT manual | INIT random | INIT",
            "EPOCH 0 5 | EPOCH 00 5 | EPOCH",
            "EPOCH 0 5 | EPOCH 0 6 | EPOCH evaluations",
            "ISLAND 0 3 3 | ISLAND 0 3 2 | ISLAND evaluations",
            "ISLAND 0 3 3 | ISLAND 0 3 4 | ISLAND evaluations",
            "ISLAND 1 2 2 | ISLAND 0 2 2 | ISLAND id",
            "ISLAND 1 2 2 | ISLAND 1 3 2 | ISLAND id or size",
            "MEMBER 1 -1 1000 | MEMBER 0 -1 1000 | MEMBER slot",
            "MEMBER 2 -2 1100 | MEMBER 2 -2 110 | genome length",
            "MEMBER 2 -2 1100 | MEMBER 2 -2 11x0 | genome bit",
            "MEMBER 2 -2 1100 | MEMBER 2 -1 1100 | fitness",
            "MEMBER 2 -2 1100 | MEMBER 2 -5 1100 | fitness",
            "MEMBER 2 -2 1100 | MEMBER 2 NaN 1100 | score",
            "BEST 0 2 -2 1100 | BEST 1 2 -2 1100 | BEST provenance",
            "BEST 0 2 -2 1100 | BEST 0 3 -2 1100 | BEST provenance",
            "BEST 0 2 -2 1100 | BEST 0 2 -2 1000 | BEST score",
            "BEST 0 2 -2 1100 | BEST 0 1 -1 1000 | first minimum",
            "RNG 3246858695411730098 0 0 0 | RNG 3246858695411730098 0 0 | RNG record",
            "RNG 3246858695411730098 0 0 0 | RNG 3246858695411730098 -1 0 0 | RNG snapshot",
            "RNG 3246858695411730098 0 0 0 | RNG 3246858695411730098 0 2 0 | RNG snapshot",
            "RNG 3246858695411730098 0 0 0 | RNG 3246858695411730098 0 0 9218868437227405312 | RNG snapshot",
            "RNG 3246858695411730098 0 0 0 | RNG 3246858695411730099 0 0 0 | RNG snapshot"
    })
    void rejectsMalformedRecordsEvenWithAValidPayloadDigest(String original, String replacement, String error)
            throws Exception {
        String body = body();
        String changed = body.replace(original, replacement);
        assertThat(changed).isNotEqualTo(body);
        assertRejected(sign(changed), error);
    }

    /**
     * Requires rejection of truncated members or END, trailing bytes, digest mismatch, oversized member lines and CRLF records.
     * @throws Exception if fixture I/O fails
     */
    @Test
    void rejectsTruncationTrailingBytesUnboundedLinesAndDigestMismatch() throws Exception {
        assertRejected(CANONICAL.substring(0, CANONICAL.indexOf("MEMBER 1 -3 1110")), "Truncated checkpoint MEMBER");
        assertRejected(CANONICAL + "\n", "Trailing data");
        assertRejected(CANONICAL.stripTrailing(), "Truncated checkpoint END");
        assertRejected(CANONICAL.replace("END b27f", "END a27f"), "END digest");
        assertRejected(CANONICAL.replace("MEMBER 2 -2 1100", "MEMBER 2 -2 " + "1".repeat(300)),
                "MEMBER record length");
        assertRejected(CANONICAL.replace("\n", "\r\n"), "record length or character");
    }

    /**
     * Restores the exact four RNG words for a Gaussian checkpoint with a cached value of 0.5, requires the next Gaussian to return the cache without advancing the primitive-draw counter, and requires byte-identical re-export.
     * @throws Exception if fixture or codec I/O fails
     */
    @Test
    void restoresAllFourGaussianFieldsIncludingCacheValueWithoutConsumingTheNextDraw() throws Exception {
        Settings gaussian = new Settings(5, 4, 2, 0, 2, 1, 1, 0, "gaussian", 1);
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(gaussian, MANUAL);
        String changed = body().replace(" bitflip ", " gaussian ").replace("EPOCH 0 5", "EPOCH 1 5")
                .replace("RNG 3246858695411730098 0 0 0",
                        "RNG -6490514248424130810 4 1 4602678819172646912");
        Path checkpoint = directory.resolve("gaussian.chk");
        Files.writeString(checkpoint, sign(changed));
        Boundary boundary = codec.read(checkpoint, 3).snapshot();
        long[] restored = boundary.islands().get(0).randomState();
        assertThat(restored).containsExactly(-6490514248424130810L, 4, 1, 4602678819172646912L);
        StatefulRandom rng = StatefulRandom.restore(restored);
        assertThat(rng.nextGaussian()).isEqualTo(0.5);
        assertThat(rng.snapshot()).containsExactly(-6490514248424130810L, 4, 0, 4602678819172646912L);
        Path copy = directory.resolve("gaussian-copy.chk");
        codec.output(copy, configPath(), null).write(boundary);
        assertThat(Files.readAllBytes(copy)).isEqualTo(Files.readAllBytes(checkpoint));
    }

    /**
     * Checks random initialization for two 13-bit singleton islands with known genomes; restored runs must agree, invalid padding must fail without replacing the valid file or leaving extra files, and advancing one restore must not advance another or the global stream.
     * @throws Exception if fixture or checkpoint I/O fails
     */
    @Test
    void randomSingletonsRoundTripWithoutMigrationAndRestoresOwnTheirPaddedArrays() throws Exception {
        Settings settings = new Settings(2, 13, 2, 0, 1, 0, 1, 0, "bitflip", 0);
        PersistentIslandRunner original = PersistentIslandRunner.random(settings);
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(settings, null);
        Path checkpoint = directory.resolve("random.chk");
        PersistentIslandCheckpoint.Output output = codec.output(checkpoint, configPath(), null);
        output.write(original.snapshot());
        assertThat(Files.readString(checkpoint)).contains("\nINIT random -\n",
                "\nMEMBER 0 -8 0101110011011\n", "\nMEMBER 0 -3 0001000110000\n");
        long[] global = RandomUtils.snapshot();
        PersistentIslandRunner first = codec.read(checkpoint, 2);
        PersistentIslandRunner second = codec.read(checkpoint, 2);
        assertSameBoundary(original.snapshot(), first.snapshot());
        assertSameBoundary(first.snapshot(), second.snapshot());
        Boundary edited = first.snapshot();
        edited.islands().get(0).population().get(0).getGene()[1] |= (byte) 0x80;
        byte[] valid = Files.readAllBytes(checkpoint);
        assertThatThrownBy(() -> output.write(edited)).isInstanceOf(IOException.class).hasMessageContaining("padding");
        assertThat(Files.readAllBytes(checkpoint)).isEqualTo(valid);
        try (var files = Files.list(directory)) {
            assertThat(files.map(path -> path.getFileName().toString()).toList())
                    .containsExactlyInAnyOrder("config.properties", "random.chk");
        }
        first.advance();
        assertThat(second.snapshot().completedEpoch()).isZero();
        second.advance();
        original.advance();
        assertSameBoundary(original.snapshot(), first.snapshot());
        assertSameBoundary(first.snapshot(), second.snapshot());
        assertThat(RandomUtils.snapshot()).containsExactly(global);
    }

    /**
     * Requires incompatible manual initialization and both directions of legacy-format incompatibility to fail while preserving a pre-existing live runner boundary and the global RNG state.
     * @throws Exception if fixture or checkpoint I/O fails
     */
    @Test
    void incompatibleInitializationAndLegacyFormatsCannotMutateAnExistingRun() throws Exception {
        PersistentIslandRunner live = PersistentIslandRunner.manual(BITFLIP, MANUAL);
        live.advance();
        Boundary existing = live.snapshot();
        long[] global = RandomUtils.snapshot();
        Path checkpoint = directory.resolve("incoming.chk");
        Files.writeString(checkpoint, CANONICAL);
        PersistentIslandCheckpoint other = new PersistentIslandCheckpoint(BITFLIP,
                List.of("1000", "0000", "1100", "1111", "1110"));
        assertThatThrownBy(() -> other.read(checkpoint, 4)).isInstanceOf(IOException.class).hasMessageContaining("INIT");
        assertThatThrownBy(() -> new CheckpointReader().readCheckpoint(checkpoint.toString(), 4, 5))
                .isInstanceOf(IOException.class).hasMessageContaining("Population section");
        Files.writeString(checkpoint, "Generation: 0\n\nPopulation:\n1100 -2 0\n");
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(BITFLIP, MANUAL);
        assertThatThrownBy(() -> codec.read(checkpoint, 4)).isInstanceOf(IOException.class).hasMessageContaining("header");
        assertSameBoundary(existing, live.snapshot());
        assertThat(RandomUtils.snapshot()).containsExactly(global);
    }

    /**
     * Creates a minimal configuration file for checkpoint output path guards.
     * @return configuration path
     * @throws IOException if writing fails
     */
    private Path configPath() throws IOException {
        return Files.writeString(directory.resolve("config.properties"), "# checkpoint path guard\n");
    }

    /**
     * Writes a malformed input and requires an IOException containing the expected diagnostic, with input text unchanged.
     * @param text checkpoint fixture
     * @param error expected diagnostic substring
     * @throws IOException if fixture writing fails
     */
    private void assertRejected(String text, String error) throws IOException {
        Path path = directory.resolve("bad.chk");
        Files.writeString(path, text);
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(BITFLIP, MANUAL);
        assertThatThrownBy(() -> codec.read(path, 4)).isInstanceOf(IOException.class).hasMessageContaining(error);
        assertThat(Files.readString(path)).isEqualTo(text);
    }

    /**
     * Removes the END record from the literal canonical checkpoint.
     * @return exact payload body
     */
    private static String body() {
        return CANONICAL.substring(0, CANONICAL.indexOf("END "));
    }

    /**
     * Appends a canonical END record with SHA-256 over UTF-8 payload bytes and a final newline.
     * @param body checkpoint payload including its final newline
     * @return signed checkpoint text
     */
    private static String sign(String body) {
        return body + "END " + sha256(body.getBytes(StandardCharsets.UTF_8)) + "\n";
    }

    /**
     * Computes lower-case hexadecimal SHA-256 for the supplied bytes.
     * @param bytes data to hash
     * @return SHA-256 digest
     * @throws AssertionError if SHA-256 is unavailable
     */
    static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError(exception);
        }
    }

    /**
     * Compares epoch, aggregate statistics, best provenance, island ordering, island statistics, RNG words and each member's width, packed bytes, raw and adjusted fitness and dirty flag. This is a full boundary-value oracle, not a reference identity assertion.
     * @param expected reference boundary
     * @param actual observed boundary
     */
    static void assertSameBoundary(Boundary expected, Boundary actual) {
        assertThat(actual.completedEpoch()).isEqualTo(expected.completedEpoch());
        assertThat(actual.statistics()).isEqualTo(expected.statistics());
        assertThat(actual.best()).isEqualTo(expected.best());
        assertThat(actual.islands()).hasSize(expected.islands().size());
        for (int id = 0; id < expected.islands().size(); id++) {
            IslandSnapshot a = expected.islands().get(id);
            IslandSnapshot b = actual.islands().get(id);
            assertThat(b.id()).isEqualTo(a.id());
            assertThat(b.best()).isEqualTo(a.best());
            assertThat(b.statistics()).isEqualTo(a.statistics());
            assertThat(b.randomState()).containsExactly(a.randomState());
            assertThat(b.population().size()).isEqualTo(a.population().size());
            for (int slot = 0; slot < a.population().size(); slot++) {
                Individual first = a.population().get(slot);
                Individual second = b.population().get(slot);
                assertThat(second.getGeneLength()).isEqualTo(first.getGeneLength());
                assertThat(second.getGene()).containsExactly(first.getGene());
                assertThat(second.getRawFitness()).isEqualTo(first.getRawFitness());
                assertThat(second.getFitness()).isEqualTo(first.getFitness());
                assertThat(second.needsEvaluation()).isEqualTo(first.needsEvaluation());
            }
        }
    }

    /**
     * Extracts logical genomes from an island in member order.
     * @param boundary observed boundary
     * @param id island index
     * @return ordered logical bit strings
     */
    static List<String> genomes(Boundary boundary, int id) {
        return boundary.islands().get(id).population().getAll().stream()
                .map(member -> DebugUtils.toBinaryString(member.getGene(), member.getGeneLength())).toList();
    }
}
