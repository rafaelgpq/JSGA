package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.PersistentIslandRunner.Best;
import com.rafaelgpq.jsga.PersistentIslandRunner.Boundary;
import com.rafaelgpq.jsga.PersistentIslandRunner.IslandSnapshot;
import com.rafaelgpq.jsga.PersistentIslandRunner.RestoredIsland;
import com.rafaelgpq.jsga.PersistentIslandRunner.Settings;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import com.rafaelgpq.jsga.model.SimplePopulation;
import com.rafaelgpq.jsga.util.DebugUtils;

import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Version-one persistent packed MaxOnes island checkpoint codec. Canonical LF-delimited ASCII-compatible records preserve parameters, initialization fingerprint, epoch, local RNG state, discovery history and clean survivors. SHA-256 checks record integrity, not authenticity. Reader and writer verify score/genome and state consistency; exact restart is supported only for this restricted policy. Output uses sibling temporary files and requires atomic replacement support.
 */
final class PersistentIslandCheckpoint {
    /**
     * Exact format header and version marker.
     */
    private static final String MAGIC = "JSGA_PERSISTENT_ISLANDS 1";
    /**
     * Maximum character count of bounded metadata records; genome-bearing records have a separate width-dependent limit.
     */
    private static final int METADATA_LIMIT = 512;

    /**
     * Configured island policy against which serialized state is checked.
     */
    private final Settings settings;
    /**
     * Immutable copy of the optional ordered manual genome list; null denotes random initialization.
     */
    private final List<String> manualGenes;
    /**
     * Canonical parameter record identifying the packed MaxOnes policy, dimensions, seed, migration and genetic operator settings.
     */
    private final String parameters;
    /**
     * Canonical initialization record with random marker or SHA-256 of ordered LF-terminated manual genomes.
     */
    private final String initialization;

    /**
     * Builds canonical parameter and initialization records for the expected settings. Copies manual genome list and hashes its exact ordered text.
     * @param settings validated island policy
     * @param manualGenes optional ordered manual genomes, null for random initialization
     */
    PersistentIslandCheckpoint(Settings settings, List<String> manualGenes) {
        this.settings = settings;
        this.manualGenes = manualGenes == null ? null : List.copyOf(manualGenes);
        parameters = "PARAMS packed-maxones-v1 " + settings.populationSize() + " " + settings.geneLength() + " "
                + settings.islandCount() + " " + settings.rootSeed() + " " + settings.migrationInterval() + " "
                + settings.migrationSize() + " " + rate(settings.selectionPressure()) + " "
                + rate(settings.crossoverRate()) + " " + settings.mutationType() + " " + rate(settings.mutationRate());
        if (this.manualGenes == null) {
            initialization = "INIT random -";
        } else {
            MessageDigest digest = sha256();
            this.manualGenes.forEach(gene -> hashLine(digest, gene));
            initialization = "INIT manual " + HexFormat.of().formatHex(digest.digest());
        }
    }

    /**
     * Reads and validates the versioned checkpoint against configured parameters and initialization. Checks epoch range, ordered island states, evaluation totals, best-history consistency, body digest and exact end of file before restoring the runner. Does not write the input file.
     * @param path incoming checkpoint
     * @param targetEpoch maximum permissible restored epoch
     * @return restored completed-boundary runner
     * @throws IOException for incompatible, malformed or unreadable checkpoint
     */
    PersistentIslandRunner read(Path path, int targetEpoch) throws IOException {
        try (InputStream input = new BufferedInputStream(Files.newInputStream(path))) {
            Records records = new Records(input);
            require(MAGIC.equals(records.body("header", METADATA_LIMIT)), "Unsupported persistent island checkpoint header or version.");
            require(parameters.equals(records.body("PARAMS", METADATA_LIMIT)), "Incompatible persistent island checkpoint PARAMS.");
            require(initialization.equals(records.body("INIT", METADATA_LIMIT)), "Incompatible persistent island checkpoint INIT.");
            String[] epochFields = records.fields("EPOCH", 3, METADATA_LIMIT);
            int epoch = integer(epochFields[1], "EPOCH");
            require(epoch >= 0 && epoch <= targetEpoch, "Checkpoint EPOCH must be within max.generations.");
            long expectedTotal = number(epochFields[2], "EPOCH evaluations");
            List<RestoredIsland> islands = new ArrayList<>();
            long total = 0;
            int minimum = 0;
            int best = 0;
            for (int id = 0; id < settings.islandCount(); id++) {
                RestoredIsland island = readIsland(records, id, epoch);
                minimum = Math.min(minimum, validateIsland(island, id, epoch));
                best = Math.min(best, island.best().rawScore());
                total += island.evaluations();
                islands.add(island);
            }
            require(total == expectedTotal, "Checkpoint EPOCH evaluations do not equal the island total.");
            require(best <= minimum, "Checkpoint BEST records omit a better current survivor.");
            records.finish();
            return PersistentIslandRunner.restore(settings, epoch, islands);
        }
    }

    /**
     * Reads one ordered island record, local four-long RNG snapshot, discovery record and exact local member count. Reconstructs clean packed individuals; validateIsland subsequently checks semantic consistency.
     * @param records bounded canonical record reader
     * @param id expected island ID
     * @param epoch checkpoint completed epoch
     * @return decoded island state
     * @throws IOException for malformed records
     */
    private RestoredIsland readIsland(Records records, int id, int epoch) throws IOException {
        String[] island = records.fields("ISLAND", 4, METADATA_LIMIT);
        int size = settings.islandSize(id);
        require(integer(island[1], "ISLAND id") == id && integer(island[2], "ISLAND size") == size,
                "Checkpoint ISLAND id or size is invalid at island " + id + ".");
        long evaluations = number(island[3], "ISLAND evaluations");
        validateEvaluations(size, epoch, evaluations);
        String[] rng = records.fields("RNG", 5, METADATA_LIMIT);
        long[] state = {number(rng[1], "RNG state"), number(rng[2], "RNG draws"),
                number(rng[3], "RNG flag"), number(rng[4], "RNG Gaussian bits")};
        long limit = settings.geneLength() + 80L;
        String[] best = records.fields("BEST", 5, limit);
        Best history = new Best(id, integer(best[1], "BEST epoch"), integer(best[2], "BEST slot"),
                integer(best[3], "BEST score"), best[4]);
        List<Individual> members = new ArrayList<>();
        for (int slot = 0; slot < size; slot++) {
            String[] row = records.fields("MEMBER", 4, limit);
            require(integer(row[1], "MEMBER slot") == slot, "Checkpoint MEMBER slot is invalid in island " + id + ".");
            int score = integer(row[2], "MEMBER score");
            byte[] packed = pack(row[3]);
            SimpleIndividual member = new SimpleIndividual(packed, settings.geneLength());
            member.setFitness(score);
            member.setRawFitness(score);
            member.setNeedsEvaluation(false);
            members.add(member);
        }
        return new RestoredIsland(new SimplePopulation(members), state, evaluations, history);
    }

    /**
     * Resolves the real parent directory and rejects symbolic-link destinations, configuration aliases and existing files other than the verified restart path. A separate new output is supported without changing the restart input.
     * @param path requested output file
     * @param config actual configuration file
     * @param verifiedRestart optional successfully read restart path
     * @return stateful validated output destination
     * @throws IOException for invalid or inaccessible paths
     */
    Output output(Path path, Path config, Path verifiedRestart) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        require(absolute.getParent() != null, "checkpoint.file must identify a file.");
        Path parent = absolute.getParent().toRealPath();
        require(Files.isDirectory(parent) && Files.isWritable(parent), "checkpoint.file requires a writable directory.");
        Path target = parent.resolve(absolute.getFileName());
        require(!Files.isSymbolicLink(target), "checkpoint.file must not be a symbolic link.");
        boolean exists = Files.exists(target, LinkOption.NOFOLLOW_LINKS);
        Path configFile = config.toRealPath();
        require(!target.equals(configFile) && !(exists && Files.isSameFile(target, configFile)),
                "checkpoint.file must not alias the configuration.");
        require(!exists || (verifiedRestart != null && Files.isRegularFile(target)
                        && target.equals(verifiedRestart.toRealPath())),
                "checkpoint.file already exists and is not the verified restart path.");
        return new Output(target, exists);
    }

    /**
     * A validated destination tracking whether the writer already owns the target. Each write rechecks destination availability before atomic replacement; caller must not concurrently manipulate these paths.
     */
    final class Output {
        /**
         * Normalized target beneath the resolved parent directory.
         */
        private final Path target;
        /**
         * Whether the target is the verified restart file or has already been written by this output instance.
         */
        private boolean ownsTarget;

        /**
         * Stores the validated destination and initial ownership status.
         * @param target resolved destination
         * @param ownsTarget true only for previously verified existing destination
         */
        private Output(Path target, boolean ownsTarget) {
            this.target = target;
            this.ownsTarget = ownsTarget;
        }

        /**
         * Writes a fully validated boundary to a sibling temporary file, rechecks that the target is not a symlink or an unowned existing file, then atomically replaces it. No non-atomic fallback is used; temporary file is deleted on exit.
         * @param boundary completed detached snapshot
         * @throws IOException for state validation or file failure
         */
        void write(Boundary boundary) throws IOException {
            Path temporary = Files.createTempFile(target.getParent(), ".jsga-islands-", ".tmp");
            try {
                try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                    writeBoundary(writer, boundary);
                }
                require(!Files.isSymbolicLink(target) && (ownsTarget || Files.notExists(target, LinkOption.NOFOLLOW_LINKS)),
                        "checkpoint.file is no longer an available destination.");
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                ownsTarget = true;
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }

    /**
     * Serializes canonical records in ascending island and slot order while hashing LF-terminated body records. Validates local state, aggregate evaluation total and historical best consistency, then writes the END digest outside the hashed body.
     * @param writer open temporary-file writer
     * @param boundary completed snapshot
     * @throws IOException for invalid state or output failure
     */
    private void writeBoundary(BufferedWriter writer, Boundary boundary) throws IOException {
        int epoch = boundary.completedEpoch();
        require(epoch >= 0 && boundary.islands().size() == settings.islandCount(), "Invalid checkpoint boundary shape.");
        MessageDigest digest = sha256();
        writeLine(writer, digest, MAGIC);
        writeLine(writer, digest, parameters);
        writeLine(writer, digest, initialization);
        long expectedTotal = boundary.statistics().evaluations();
        writeLine(writer, digest, "EPOCH " + epoch + " " + expectedTotal);
        long total = 0;
        int minimum = 0;
        int best = 0;
        for (int id = 0; id < settings.islandCount(); id++) {
            IslandSnapshot row = boundary.islands().get(id);
            require(row.id() == id, "Invalid checkpoint ISLAND order.");
            RestoredIsland state = new RestoredIsland(row.population(), row.randomState(),
                    row.statistics().evaluations(), row.best());
            minimum = Math.min(minimum, validateIsland(state, id, epoch));
            best = Math.min(best, state.best().rawScore());
            total += state.evaluations();
            writeIsland(writer, digest, id, state);
        }
        require(total == expectedTotal, "Checkpoint EPOCH evaluations do not equal the island total.");
        require(best <= minimum, "Checkpoint BEST records omit a better current survivor.");
        writer.write("END " + HexFormat.of().formatHex(digest.digest()) + "\n");
    }

    /**
     * Writes one validated island's ID, size and evaluation count, RNG snapshot, historical best and each current survivor. All body lines contribute to the checksum.
     * @param writer open output
     * @param digest running body checksum
     * @param id island ID
     * @param island validated state
     * @throws IOException for write failure
     */
    private void writeIsland(BufferedWriter writer, MessageDigest digest, int id, RestoredIsland island)
            throws IOException {
        writeLine(writer, digest, "ISLAND " + id + " " + island.population().size() + " " + island.evaluations());
        long[] rng = island.randomState();
        writeLine(writer, digest, "RNG " + rng[0] + " " + rng[1] + " " + rng[2] + " " + rng[3]);
        Best best = island.best();
        writeLine(writer, digest, "BEST " + best.epoch() + " " + best.slot() + " " + best.rawScore() + " " + best.genome());
        for (int slot = 0; slot < island.population().size(); slot++) {
            Individual member = island.population().get(slot);
            writeLine(writer, digest, "MEMBER " + slot + " " + (int) member.getRawFitness() + " "
                    + DebugUtils.toBinaryString(member.getGene(), settings.geneLength()));
        }
    }

    /**
     * Validates size and evaluation bounds, RNG shape, draw-count/state relation to the derived seed, cache rules and epoch-zero draw count. Recomputes historical and member scores, validates discovery provenance and local best consistency before migration; checks manual initialization where applicable. These checks constrain state consistency but do not replay the entire evolutionary history.
     * @param island decoded or captured local state
     * @param id expected island ID
     * @param epoch completed epoch
     * @return smallest current member score
     * @throws IOException for inconsistent state
     */
    private int validateIsland(RestoredIsland island, int id, int epoch) throws IOException {
        int size = settings.islandSize(id);
        require(island.population().size() == size, "Invalid checkpoint ISLAND population size at island " + id + ".");
        validateEvaluations(size, epoch, island.evaluations());
        long[] rng = island.randomState();
        require(rng != null && rng.length == 4 && rng[1] >= 0 && (rng[2] == 0 || rng[2] == 1)
                        && Double.isFinite(Double.longBitsToDouble(rng[3]))
                        && (settings.mutationType().equals("gaussian") || (rng[2] == 0 && rng[3] == 0))
                        && (rng[1] != 0 || (rng[2] == 0 && rng[3] == 0))
                        && rng[0] == PersistentIslandRunner.seedForIsland(settings.rootSeed(), id)
                                + PersistentIslandRunner.RNG_INCREMENT * rng[1],
                "Invalid checkpoint RNG snapshot at island " + id + ".");
        if (epoch == 0) {
            long initialDraws = manualGenes == null ? (byteCount() + 3L) / 4 * size : 0;
            require(rng[1] == initialDraws && rng[2] == 0 && rng[3] == 0, "Invalid epoch-zero RNG snapshot.");
        }

        Best best = island.best();
        require(best != null && best.islandId() == id && best.epoch() >= 0 && best.epoch() <= epoch
                        && best.slot() >= 0 && best.slot() < size
                        && (best.epoch() == 0 || island.evaluations() > size),
                "Invalid checkpoint BEST provenance at island " + id + ".");
        require(best.rawScore() == score(best.genome(), "BEST"), "Checkpoint BEST score does not match its genome.");
        int minimum = 1;
        int firstMinimum = 0;
        for (int slot = 0; slot < size; slot++) {
            int raw = validateMember(island.population().get(slot), slot);
            if (raw < minimum) {
                minimum = raw;
                firstMinimum = slot;
            }
        }
        if (epoch == 0) {
            require(best.slot() == firstMinimum && best.rawScore() == minimum
                            && best.genome().equals(DebugUtils.toBinaryString(island.population().get(firstMinimum).getGene(),
                                    settings.geneLength())),
                    "Checkpoint BEST is not the first minimum at epoch zero.");
        }
        if (settings.migrationSize() == 0 || epoch < settings.migrationInterval()) {
            require(best.rawScore() <= minimum, "Checkpoint BEST omits a better local survivor before migration.");
        }
        if (manualGenes != null) {
            validateManualHistory(island, id, epoch);
        }
        return minimum;
    }

    /**
     * Checks the configured manual slice and its first best. At epoch zero every member must match the initial genome; a later historical best must strictly improve on the initial minimum, or equal the exact initial discovery record if found at epoch zero.
     * @param island local state
     * @param id expected island ID
     * @param epoch completed epoch
     * @throws IOException for inconsistent manual initialization or history
     */
    private void validateManualHistory(RestoredIsland island, int id, int epoch) throws IOException {
        int base = settings.populationSize() / settings.islandCount();
        int offset = id * base + Math.min(id, settings.populationSize() % settings.islandCount());
        Best initial = null;
        for (int slot = 0; slot < island.population().size(); slot++) {
            String gene = manualGenes.get(offset + slot);
            int raw = score(gene, "INIT");
            if (initial == null || raw < initial.rawScore()) {
                initial = new Best(id, 0, slot, raw, gene);
            }
            if (epoch == 0) {
                require(gene.equals(DebugUtils.toBinaryString(island.population().get(slot).getGene(), settings.geneLength())),
                        "Checkpoint MEMBER differs from manual INIT at epoch zero.");
            }
        }
        Best best = island.best();
        require(best.epoch() == 0 ? best.equals(initial) : best.rawScore() < initial.rawScore(),
                "Checkpoint BEST is inconsistent with manual INIT.");
    }

    /**
     * Checks logical width, packed byte count, zero padding and clean evaluation state. Independently counts one bits and requires stored and raw fitness to equal the negated count.
     * @param member candidate member
     * @param slot local slot for diagnostics
     * @return recomputed raw MaxOnes score
     * @throws IOException for inconsistent genome or fitness
     */
    private int validateMember(Individual member, int slot) throws IOException {
        byte[] gene = member.getGene();
        int slop = settings.geneLength() % Byte.SIZE;
        require(member.getGeneLength() == settings.geneLength() && gene != null && gene.length == byteCount()
                        && (slop == 0 || (Byte.toUnsignedInt(gene[gene.length - 1]) >>> slop) == 0),
                "Invalid checkpoint MEMBER dimensions or padding at slot " + slot + ".");
        int ones = 0;
        for (byte value : gene) {
            ones += Integer.bitCount(Byte.toUnsignedInt(value));
        }
        require(!member.needsEvaluation() && Double.compare(member.getFitness(), -ones) == 0
                        && Double.compare(member.getRawFitness(), -ones) == 0,
                "Checkpoint MEMBER fitness or dirty flag is inconsistent at slot " + slot + ".");
        return -ones;
    }

    /**
     * Requires at least the initialization size evaluations and at most size times epoch plus one, using long arithmetic for the product.
     * @param size local population size
     * @param epoch completed epoch
     * @param evaluations cumulative local objective evaluations
     * @throws IOException for counts outside the bounds
     */
    private static void validateEvaluations(int size, int epoch, long evaluations) throws IOException {
        // The largest possible product of these int-sized dimensions fits in a long.
        require(evaluations >= size && evaluations <= size * (epoch + 1L), "Invalid checkpoint ISLAND evaluations.");
    }

    /**
     * Computes the ceiling of logical genome width divided by eight using long arithmetic.
     * @return packed byte count
     */
    private int byteCount() {
        return (int) ((settings.geneLength() + 7L) / Byte.SIZE);
    }

    /**
     * Validates a logical binary string of configured width and packs it least-significant-bit first within each byte, with zero padding.
     * @param bits logical genome text
     * @return independent packed genome
     * @throws IOException for incorrect length or nonbinary digit
     */
    private byte[] pack(String bits) throws IOException {
        require(bits.length() == settings.geneLength(), "Invalid checkpoint MEMBER genome length.");
        byte[] packed = new byte[byteCount()];
        for (int bit = 0; bit < bits.length(); bit++) {
            char digit = bits.charAt(bit);
            require(digit == '0' || digit == '1', "Invalid checkpoint MEMBER genome bit.");
            if (digit == '1') {
                packed[bit / Byte.SIZE] |= (byte) (1 << (bit % Byte.SIZE));
            }
        }
        return packed;
    }

    /**
     * Validates the logical genome text and computes the negative count of one bits independently of the evaluator.
     * @param bits logical genome text
     * @param record record name for diagnostics
     * @return raw integer MaxOnes score
     * @throws IOException for malformed genome
     */
    private int score(String bits, String record) throws IOException {
        require(bits.length() == settings.geneLength(), "Invalid checkpoint " + record + " genome length.");
        int raw = 0;
        for (int i = 0; i < bits.length(); i++) {
            char bit = bits.charAt(i);
            if (bit == '1') {
                raw--;
            } else if (bit != '0') {
                throw new IOException("Invalid checkpoint " + record + " genome bit.");
            }
        }
        return raw;
    }

    /**
     * Formats a rate using canonical hexadecimal double text; normalizes either signed zero to positive zero.
     * @param value configured rate
     * @return canonical numeric token
     */
    private static String rate(double value) {
        return Double.toHexString(value == 0 ? 0 : value);
    }

    /**
     * Parses a canonical decimal long and additionally checks the signed int range.
     * @param token numeric record token
     * @param field field name for diagnostics
     * @return parsed int
     * @throws IOException for malformed or out-of-range token
     */
    private static int integer(String token, String field) throws IOException {
        long value = number(token, field);
        require(value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE, "Invalid checkpoint " + field + " integer.");
        return (int) value;
    }

    /**
     * Parses a signed decimal long and requires its exact Long.toString spelling, excluding redundant zeros, plus signs and negative zero.
     * @param token numeric token
     * @param field field name for diagnostics
     * @return parsed long
     * @throws IOException for malformed, overflowing or noncanonical number
     */
    private static long number(String token, String field) throws IOException {
        try {
            long value = Long.parseLong(token);
            require(Long.toString(value).equals(token), "Noncanonical checkpoint " + field + ".");
            return value;
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid checkpoint " + field + " number.", exception);
        }
    }

    /**
     * Rejects a failed format or state validation using an I/O exception.
     * @param condition required invariant
     * @param message diagnostic
     * @throws IOException when invariant is false
     */
    private static void require(boolean condition, String message) throws IOException {
        if (!condition) {
            throw new IOException(message);
        }
    }

    /**
     * Creates a fresh SHA-256 digest for body or initialization checks.
     * @return new digest instance
     * @throws IllegalStateException if required algorithm unavailable
     */
    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the checkpoint format.", exception);
        }
    }

    /**
     * Feeds the UTF-8 record bytes and one LF byte into the digest.
     * @param digest running checksum
     * @param line record text without terminator
     */
    private static void hashLine(MessageDigest digest, String line) {
        digest.update(line.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');
    }

    /**
     * Writes a record followed by literal LF and updates the digest with matching bytes.
     * @param writer open output
     * @param digest running checksum
     * @param line record text without terminator
     * @throws IOException for output failure
     */
    private static void writeLine(BufferedWriter writer, MessageDigest digest, String line) throws IOException {
        writer.write(line);
        writer.write('\n');
        hashLine(digest, line);
    }

    /**
     * Bounded record reader that enforces printable ASCII characters, LF separators, canonical record shape and trailing EOF. Hashes body lines as consumed; END is verified separately.
     */
    private static final class Records {
        /**
         * Underlying buffered input stream, owned by the enclosing read operation.
         */
        private final InputStream input;
        /**
         * Running SHA-256 of consumed body records.
         */
        private final MessageDigest digest = sha256();

        /**
         * Wraps the input for sequential checkpoint parsing.
         * @param input open underlying stream
         */
        private Records(InputStream input) {
            this.input = input;
        }

        /**
         * Reads one bounded body record and adds its canonical line bytes to the digest.
         * @param field record name for diagnostics
         * @param limit maximum permitted character count
         * @return record text
         * @throws IOException for malformed or truncated line
         */
        private String body(String field, long limit) throws IOException {
            String line = line(field, limit);
            hashLine(digest, line);
            return line;
        }

        /**
         * Reads and hashes a record, splits on literal spaces preserving empty tokens, and requires exact field count and type.
         * @param type expected record tag
         * @param count expected number of tokens including tag
         * @param limit maximum record length
         * @return ordered tokens
         * @throws IOException for malformed record
         */
        private String[] fields(String type, int count, long limit) throws IOException {
            String[] columns = body(type, limit).split(" ", -1);
            require(columns.length == count && columns[0].equals(type), "Invalid checkpoint " + type + " record.");
            return columns;
        }

        /**
         * Compares the exact END record against the calculated body SHA-256, then requires immediate EOF.
         * @throws IOException for missing or wrong checksum or trailing bytes
         */
        private void finish() throws IOException {
            String expected = "END " + HexFormat.of().formatHex(digest.digest());
            require(line("END", METADATA_LIMIT).equals(expected), "Invalid checkpoint END digest.");
            require(input.read() == -1, "Trailing data after checkpoint END.");
        }

        /**
         * Reads a single LF-terminated record, allowing only printable ASCII and the specified maximum character count. Rejects CR, other control bytes and EOF before LF.
         * @param field record name for diagnostics
         * @param limit maximum permitted character count
         * @return record text excluding LF
         * @throws IOException for truncated or noncanonical record
         */
        private String line(String field, long limit) throws IOException {
            StringBuilder value = new StringBuilder();
            int next;
            while ((next = input.read()) != '\n') {
                require(next != -1, "Truncated checkpoint " + field + " record.");
                if (value.length() >= limit || next < ' ' || next > '~') {
                    throw new IOException("Invalid checkpoint " + field + " record length or character.");
                }
                value.append((char) next);
            }
            return value.toString();
        }
    }
}
