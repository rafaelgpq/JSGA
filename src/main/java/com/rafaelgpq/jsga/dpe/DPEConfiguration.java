package com.rafaelgpq.jsga.dpe;

import com.rafaelgpq.jsga.config.FlagConfigurator;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Validated starting parameters for dynamic parameter encoding (DPE). Stores signed segment endpoints, positive scale factors and finite bases, then creates independent adaptive engines with cloned arrays and zero-filled histories.
 */
public final class DPEConfiguration {

    /**
     * Signed absolute endpoints; negative endpoints describe segments exempt from zooming.
     */
    private final int[] positions;
    /**
     * Starting parameter scale factors, strictly positive and finite.
     */
    private final double[] factors;
    /**
     * Starting finite parameter base offsets.
     */
    private final double[] bases;

    /**
     * Retains newly parsed arrays supplied by the private factory; not exposed to callers.
     * @param positions validated signed endpoints
     * @param factors validated positive scales
     * @param bases validated finite offsets
     */
    private DPEConfiguration(int[] positions, double[] factors, double[] bases) {
        this.positions = positions;
        this.factors = factors;
        this.bases = bases;
    }

    /**
     * Parses the three required comma-separated property lists. Requires equal nonzero lengths, strictly increasing absolute endpoints within the logical genome, at least two bits per zoomable positive segment and positive scales. Does not require the last endpoint to equal the full genome width.
     * @param config configuration containing DPE properties
     * @param geneLength logical genome width
     * @return validated initial configuration
     * @throws IllegalArgumentException for malformed or inconsistent lists
     */
    public static DPEConfiguration from(FlagConfigurator config, int geneLength) {
        int[] positions = parseInts(config.getString("dpe.positions", ""), "dpe.positions");
        double[] factors = parseDoubles(config.getString("dpe.factors", ""), "dpe.factors");
        double[] bases = parseDoubles(config.getString("dpe.bases", ""), "dpe.bases");
        if (positions.length == 0 || factors.length != positions.length || bases.length != positions.length) {
            throw new IllegalArgumentException(
                    "DPE positions, factors, and bases must have the same non-zero number of entries.");
        }

        int previousEndpoint = 0;
        for (int i = 0; i < positions.length; i++) {
            long endpointLong = Math.abs((long) positions[i]);
            if (endpointLong <= previousEndpoint || endpointLong > geneLength) {
                throw new IllegalArgumentException("Each absolute DPE position must increase and fit within gene.length.");
            }
            if (positions[i] > 0 && endpointLong - previousEndpoint < 2) {
                throw new IllegalArgumentException("DPE-enabled parameter segments must contain at least two bits.");
            }
            if (factors[i] <= 0.0) {
                throw new IllegalArgumentException("DPE factors must be greater than zero.");
            }
            previousEndpoint = (int) endpointLong;
        }
        return new DPEConfiguration(positions, factors, bases);
    }

    /**
     * Creates an independent engine using the compatibility global RNG supplier. Clones all starting arrays and initializes history to zero.
     * @param frequency positive history smoothing divisor
     * @param fewThreshold positive rarity count threshold
     * @param populationSize positive expected size
     * @param logFile nonblank output filename
     * @return new mutable DPE engine
     */
    public DPEngine createEngine(int frequency, int fewThreshold, int populationSize, String logFile) {
        return new DPEngine(positions.clone(), factors.clone(), bases.clone(), new double[positions.length * 2],
                positions.length, frequency, fewThreshold, populationSize, logFile);
    }

    /**
     * Creates an independent engine bound to the supplied random generator. Clones all starting arrays and initializes history to zero.
     * @param frequency positive history smoothing divisor
     * @param fewThreshold positive rarity count threshold
     * @param populationSize positive expected size
     * @param logFile nonblank output filename
     * @param random nonnull caller-owned generator
     * @return new mutable DPE engine
     * @throws NullPointerException for null generator
     */
    public DPEngine createEngine(int frequency, int fewThreshold, int populationSize, String logFile,
                                 RandomGenerator random) {
        Objects.requireNonNull(random, "Random generator must not be null.");
        return new DPEngine(positions.clone(), factors.clone(), bases.clone(), new double[positions.length * 2],
                positions.length, frequency, fewThreshold, populationSize, logFile, random);
    }

    /**
     * Parses a required comma-separated list of trimmed signed int values; empty elements are invalid.
     * @param value property text
     * @param key property name for diagnostics
     * @return parsed integer array
     * @throws IllegalArgumentException for missing or malformed entries
     */
    private static int[] parseInts(String value, String key) {
        String[] entries = value.split(",", -1);
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("Configuration '" + key + "' is required when DPE is enabled.");
        }
        int[] parsed = new int[entries.length];
        for (int i = 0; i < entries.length; i++) {
            try {
                parsed[i] = Integer.parseInt(entries[i].trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid integer in configuration '" + key + "'.", exception);
            }
        }
        return parsed;
    }

    /**
     * Parses a required comma-separated list of trimmed finite doubles; empty elements and nonfinite numbers are rejected.
     * @param value property text
     * @param key property name for diagnostics
     * @return parsed double array
     * @throws IllegalArgumentException for missing or invalid entries
     */
    private static double[] parseDoubles(String value, String key) {
        String[] entries = value.split(",", -1);
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("Configuration '" + key + "' is required when DPE is enabled.");
        }
        double[] parsed = new double[entries.length];
        for (int i = 0; i < entries.length; i++) {
            try {
                parsed[i] = Double.parseDouble(entries[i].trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid number in configuration '" + key + "'.", exception);
            }
            if (!Double.isFinite(parsed[i])) {
                throw new IllegalArgumentException("Values in configuration '" + key + "' must be finite.");
            }
        }
        return parsed;
    }
}
