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

/** Canonical version-1 checkpoint codec for packed MaxOnes islands. */
final class PersistentIslandCheckpoint {
    private static final String MAGIC = "JSGA_PERSISTENT_ISLANDS 1";
    private static final int METADATA_LIMIT = 512;

    private final Settings settings;
    private final List<String> manualGenes;
    private final String parameters;
    private final String initialization;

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

    /** Decodes and checks every record before constructing a live runner. */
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

    /** Preflights the output path without touching it. An existing path must be the verified restart path. */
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

    /** Publishes complete boundaries atomically. The caller owns the destination for the run. */
    final class Output {
        private final Path target;
        private boolean ownsTarget;

        private Output(Path target, boolean ownsTarget) {
            this.target = target;
            this.ownsTarget = ownsTarget;
        }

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

    private static void validateEvaluations(int size, int epoch, long evaluations) throws IOException {
        // The largest possible product of these int-sized dimensions fits in a long.
        require(evaluations >= size && evaluations <= size * (epoch + 1L), "Invalid checkpoint ISLAND evaluations.");
    }

    private int byteCount() {
        return (int) ((settings.geneLength() + 7L) / Byte.SIZE);
    }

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

    private static String rate(double value) {
        return Double.toHexString(value == 0 ? 0 : value);
    }

    private static int integer(String token, String field) throws IOException {
        long value = number(token, field);
        require(value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE, "Invalid checkpoint " + field + " integer.");
        return (int) value;
    }

    private static long number(String token, String field) throws IOException {
        try {
            long value = Long.parseLong(token);
            require(Long.toString(value).equals(token), "Noncanonical checkpoint " + field + ".");
            return value;
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid checkpoint " + field + " number.", exception);
        }
    }

    private static void require(boolean condition, String message) throws IOException {
        if (!condition) {
            throw new IOException(message);
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the checkpoint format.", exception);
        }
    }

    private static void hashLine(MessageDigest digest, String line) {
        digest.update(line.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');
    }

    private static void writeLine(BufferedWriter writer, MessageDigest digest, String line) throws IOException {
        writer.write(line);
        writer.write('\n');
        hashLine(digest, line);
    }

    /** Version 1 records use only the ASCII subset of UTF-8 and require a terminating LF. */
    private static final class Records {
        private final InputStream input;
        private final MessageDigest digest = sha256();

        private Records(InputStream input) {
            this.input = input;
        }

        private String body(String field, long limit) throws IOException {
            String line = line(field, limit);
            hashLine(digest, line);
            return line;
        }

        private String[] fields(String type, int count, long limit) throws IOException {
            String[] columns = body(type, limit).split(" ", -1);
            require(columns.length == count && columns[0].equals(type), "Invalid checkpoint " + type + " record.");
            return columns;
        }

        private void finish() throws IOException {
            String expected = "END " + HexFormat.of().formatHex(digest.digest());
            require(line("END", METADATA_LIMIT).equals(expected), "Invalid checkpoint END digest.");
            require(input.read() == -1, "Trailing data after checkpoint END.");
        }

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
