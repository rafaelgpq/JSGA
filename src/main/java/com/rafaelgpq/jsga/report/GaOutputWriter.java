package com.rafaelgpq.jsga.report;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/**
 * Writes the packed simulator's nine-column, whitespace-separated generation report in UTF-8 and root-locale numeric notation. This diagnostic file is not a restart checkpoint. Initialization truncates the destination; appending opens and closes it for each record.
 */
public final class GaOutputWriter {

    /**
     * Prevents construction of the stateless writer.
     */
    private GaOutputWriter() {
    }

    /**
     * Creates parent directories as needed and creates or truncates the report to zero bytes.
     * @param path output filename
     * @throws IOException if directory creation or writing fails
     */
    public static void initialize(String path) throws IOException {
        Path file = requirePath(path);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            // Intentionally empty: truncates any pre-existing report file.
        }
    }

    /**
     * Appends one record in order: generation, trials, lost, converged, bias, online, offline, best, average. Checks nonnegative generation and trials and finite floating-point values; does not validate the two count columns. Uses five decimal digits in the specified fixed/scientific formats.
     * @param path report filename
     * @param generation generation index
     * @param trials cumulative objective trials
     * @param lost lost count
     * @param converged converged count
     * @param bias genotype bias
     * @param online online performance
     * @param offline offline performance
     * @param best best score
     * @param average average score
     * @throws IOException on output failure
     * @throws IllegalArgumentException for invalid path, counts or floating-point values
     */
    public static void appendGeneration(String path, int generation, long trials, int lost, int converged,
                                         double bias, double online, double offline, double best,
                                         double average) throws IOException {
        Path file = requirePath(path);
        if (generation < 0) {
            throw new IllegalArgumentException("Generation must not be negative.");
        }
        if (trials < 0) {
            throw new IllegalArgumentException("Trials must not be negative.");
        }
        if (!Double.isFinite(bias) || !Double.isFinite(online) || !Double.isFinite(offline)
                || !Double.isFinite(best) || !Double.isFinite(average)) {
            throw new IllegalArgumentException("Report values must be finite.");
        }
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND, StandardOpenOption.WRITE)) {
            writer.write(String.format(Locale.ROOT, "%d %d %d %d %.5f %.5e %.5e % .5e % .5e",
                    generation, trials, lost, converged, bias, online, offline, best, average));
            writer.newLine();
        }
    }

    /**
     * Rejects absent or blank paths and creates parent directories, then returns the resolved Path object.
     * @param path filename
     * @return filesystem path
     * @throws IOException on directory creation failure
     * @throws IllegalArgumentException for absent or blank path
     */
    private static Path requirePath(String path) throws IOException {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Report output path must not be empty.");
        }
        Path file = Path.of(path);
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        return file;
    }
}
