package com.rafaelgpq.jsga.report;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Summarizes the nine-column whitespace-separated packed simulator report using online means and sample variances. Input is UTF-8; this utility does not recover evolutionary state.
 */
public final class ReportGenerator {

    /**
     * Number of numeric columns summarized; additional fields are ignored.
     */
    private static final int COLUMNS = 9;

    /**
     * Prevents instantiation of this stateless utility.
     */
    private ReportGenerator() {
    }

    /**
     * Reads the specified report or ga_output.txt, and prints per-column mean and variance. An empty report produces a diagnostic instead of statistics.
     * @param args zero or one input filename
     * @throws IOException on read or numeric-format failure
     * @throws IllegalArgumentException if more than one argument is supplied
     */
    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: ReportGenerator [path/to/report.txt]");
        }
        Path input = Path.of(args.length == 0 ? "ga_output.txt" : args[0]);
        Summary summary = summarize(input);
        if (summary.getRowCount() == 0) {
            System.err.println("No data found in output file.");
            return;
        }

        System.out.println("\n=== GA Summary Report ===");
        double[] means = summary.getMeans();
        double[] variances = summary.getSampleVariances();
        for (int i = 0; i < COLUMNS; i++) {
            System.out.printf("Col %d: Avg = %.5f | Var = %.5f%n",
                    i + 1, means[i], variances[i]);
        }
    }

    /**
     * Computes per-column mean and sample variance using Welford updates. Skips blank and comment lines and nonnumeric first fields before the first observation. Rejects malformed data rows; variance is zero for fewer than two observations.
     * @param input UTF-8 report path
     * @return immutable summary with defensive array copies
     * @throws IOException on read failure, malformed data or nonfinite aggregate
     * @throws IllegalArgumentException if input is null
     */
    public static Summary summarize(Path input) throws IOException {
        if (input == null) {
            throw new IllegalArgumentException("Report path must not be null.");
        }
        double[] means = new double[COLUMNS];
        double[] sumSquaredDifferences = new double[COLUMNS];
        int rows = 0;
        try (BufferedReader reader = Files.newBufferedReader(input, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                String[] tokens = trimmed.split("\\s+");
                double[] values = parseRow(tokens, rows, lineNumber);
                if (values == null) continue;
                rows++;
                for (int i = 0; i < COLUMNS; i++) {
                    double delta = values[i] - means[i];
                    means[i] += delta / rows;
                    sumSquaredDifferences[i] += delta * (values[i] - means[i]);
                }
            }
        }

        double[] variances = new double[COLUMNS];
        if (rows > 1) {
            for (int i = 0; i < COLUMNS; i++) {
                variances[i] = sumSquaredDifferences[i] / (rows - 1);
                if (!Double.isFinite(means[i]) || !Double.isFinite(variances[i])) {
                    throw new IOException("Report statistics overflowed for column " + (i + 1) + ".");
                }
            }
        }
        return new Summary(rows, means, variances);
    }

    /**
     * Parses the first nine fields as finite doubles. A nonnumeric first field is ignored only before the first data row; numeric rows with too few fields are rejected.
     * @param tokens whitespace-delimited fields
     * @param rowsRead number of preceding accepted rows
     * @param lineNumber physical line number for diagnostics
     * @return nine numeric values or null for a pre-data header
     * @throws IOException for malformed data
     */
    private static double[] parseRow(String[] tokens, int rowsRead, int lineNumber) throws IOException {
        boolean firstFieldIsNumeric;
        try {
            Double.parseDouble(tokens[0]);
            firstFieldIsNumeric = true;
        } catch (NumberFormatException exception) {
            if (rowsRead == 0) return null;
            throw new IOException("Unexpected non-numeric report row at line " + lineNumber + ".", exception);
        }

        if (tokens.length < COLUMNS) {
            if (!firstFieldIsNumeric && rowsRead == 0) return null;
            throw new IOException("Report row at line " + lineNumber + " has fewer than "
                    + COLUMNS + " columns.");
        }
        double[] values = new double[COLUMNS];
        for (int i = 0; i < COLUMNS; i++) {
            try {
                values[i] = Double.parseDouble(tokens[i]);
            } catch (NumberFormatException exception) {
                throw new IOException("Invalid number in report column " + (i + 1)
                        + " at line " + lineNumber + ".", exception);
            }
            if (!Double.isFinite(values[i])) {
                throw new IOException("Non-finite number in report column " + (i + 1)
                        + " at line " + lineNumber + ".");
            }
        }
        return values;
    }

    /**
     * Immutable summary of accepted data rows and nine independent column statistics.
     */
    public static final class Summary {
        /**
         * Number of accepted numeric observations.
         */
        private final int rowCount;
        /**
         * Per-column arithmetic means in report order.
         */
        private final double[] means;
        /**
         * Per-column sample variances in report order, zero for fewer than two rows.
         */
        private final double[] sampleVariances;

        /**
         * Copies both statistic arrays to isolate the summary from its caller.
         * @param rowCount accepted observation count
         * @param means per-column means
         * @param sampleVariances per-column sample variances
         */
        private Summary(int rowCount, double[] means, double[] sampleVariances) {
            this.rowCount = rowCount;
            this.means = Arrays.copyOf(means, means.length);
            this.sampleVariances = Arrays.copyOf(sampleVariances, sampleVariances.length);
        }

        /**
         * Returns the number of accepted numeric rows, excluding headers and comments.
         * @return observation count
         */
        public int getRowCount() {
            return rowCount;
        }

        /**
         * Returns a defensive copy of the arithmetic means.
         * @return independent array in report column order
         */
        public double[] getMeans() {
            return Arrays.copyOf(means, means.length);
        }

        /**
         * Returns a defensive copy of the sample variances.
         * @return independent array in report column order
         */
        public double[] getSampleVariances() {
            return Arrays.copyOf(sampleVariances, sampleVariances.length);
        }
    }
}
