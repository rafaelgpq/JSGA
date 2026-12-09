package com.rafaelgpq.jsga.dpe;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.util.DecodeUtils;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Stateful packed-genome dynamic parameter encoding. Uses smoothed counts of the first two segment bits to choose a zoom region, halves the scale and adjusts the base, rewrites encoded genomes and marks them dirty. Decoding uses the current ranges. This is a range-adaptation heuristic, not a global convergence guarantee; ordinary restart does not restore its adaptive history.
 */
public class DPEngine {

    /**
     * Signed absolute segment endpoints; negative entries skip adaptation while retaining a decodable segment.
     */
    private final int[] gaPosn;
    /**
     * Mutable scale factors used to convert encoded integers into real values.
     */
    private final double[] gaFact;
    /**
     * Mutable base offsets for each decoded parameter.
     */
    private final double[] gaBase;
    /**
     * Mutable pair of exponentially smoothed bit-count histories per segment.
     */
    private final double[] dpeHist;
    /**
     * Number of active parameter segments.
     */
    private final int gaGenes;
    /**
     * Positive smoothing divisor in the update h = h*(1-1/frequency)+count/frequency; not a modulo-based execution interval.
     */
    private final int dpeFreq;
    /**
     * Count threshold for choosing a rare boundary pattern.
     */
    private final int fewThreshold;
    /**
     * Required population size for observations and genome rewrites.
     */
    private final int popSize;
    /**
     * Destination for appended UTF-8 zoom records.
     */
    private final String dpeLogFile;
    /**
     * Supplier resolved on each apply; compatibility mode obtains the current global stream, injected mode retains a specific stream.
     */
    private final Supplier<RandomGenerator> randomSource;

    /**
     * Most recent generation where any segment zoomed; zero also represents the initial state.
     */
    private int lastZoom = 0;

    /**
     * Creates an engine retaining caller arrays and looking up the global compatibility RNG on each application.
     * @param gaPosn signed segment endpoints (retained by reference)
     * @param gaFact mutable parameter scales (retained by reference)
     * @param gaBase mutable base offsets (retained by reference)
     * @param dpeHist mutable two-count history per segment (retained by reference)
     * @param gaGenes active parameter count
     * @param dpeFreq positive smoothing divisor
     * @param fewThreshold positive rarity threshold
     * @param popSize positive required population size
     * @param dpeLogFile nonblank log filename
     */
    public DPEngine(int[] gaPosn, double[] gaFact, double[] gaBase, double[] dpeHist,
                    int gaGenes, int dpeFreq, int fewThreshold, int popSize, String dpeLogFile) {
        this(gaPosn, gaFact, gaBase, dpeHist, gaGenes, dpeFreq, fewThreshold, popSize, dpeLogFile,
                (Supplier<RandomGenerator>) () -> RandomUtils.getInstance());
    }

    /**
     * Creates an engine retaining caller arrays and using the supplied RNG for all applications.
     * @param gaPosn signed segment endpoints (retained by reference)
     * @param gaFact mutable parameter scales (retained by reference)
     * @param gaBase mutable base offsets (retained by reference)
     * @param dpeHist mutable two-count history per segment (retained by reference)
     * @param gaGenes active parameter count
     * @param dpeFreq positive smoothing divisor
     * @param fewThreshold positive rarity threshold
     * @param popSize positive required population size
     * @param dpeLogFile nonblank log filename
     * @param random nonnull generator
     */
    public DPEngine(int[] gaPosn, double[] gaFact, double[] gaBase, double[] dpeHist,
                    int gaGenes, int dpeFreq, int fewThreshold, int popSize, String dpeLogFile,
                    RandomGenerator random) {
        this(gaPosn, gaFact, gaBase, dpeHist, gaGenes, dpeFreq, fewThreshold, popSize, dpeLogFile,
                requireRandom(random));
    }

    /**
     * Validates array capacity, positive scalar settings, finite scales and bases, and finite nonnegative history, then retains arrays directly. Segment positions are checked against actual genome width during operations.
     * @param gaPosn signed segment endpoints (retained by reference)
     * @param gaFact mutable parameter scales (retained by reference)
     * @param gaBase mutable base offsets (retained by reference)
     * @param dpeHist mutable two-count history per segment (retained by reference)
     * @param gaGenes active parameter count
     * @param dpeFreq positive smoothing divisor
     * @param fewThreshold positive rarity threshold
     * @param popSize positive required population size
     * @param dpeLogFile nonblank log filename
     * @param randomSource nonnull generator supplier
     * @throws IllegalArgumentException for invalid dimensions or numeric settings
     * @throws NullPointerException for null state or supplier
     */
    private DPEngine(int[] gaPosn, double[] gaFact, double[] gaBase, double[] dpeHist,
                     int gaGenes, int dpeFreq, int fewThreshold, int popSize, String dpeLogFile,
                     Supplier<RandomGenerator> randomSource) {
        Objects.requireNonNull(gaPosn, "DPE positions must not be null.");
        Objects.requireNonNull(gaFact, "DPE factors must not be null.");
        Objects.requireNonNull(gaBase, "DPE bases must not be null.");
        Objects.requireNonNull(dpeHist, "DPE history must not be null.");
        if (gaGenes <= 0 || gaPosn.length < gaGenes || gaFact.length < gaGenes || gaBase.length < gaGenes
                || dpeHist.length < 2 * gaGenes) {
            throw new IllegalArgumentException("DPE arrays must contain state for every configured gene.");
        }
        if (dpeFreq <= 0 || fewThreshold <= 0 || popSize <= 0) {
            throw new IllegalArgumentException("DPE frequency, few threshold, and population size must be positive.");
        }
        if (dpeLogFile == null || dpeLogFile.trim().isEmpty()) {
            throw new IllegalArgumentException("DPE log file must not be empty.");
        }
        for (int i = 0; i < gaGenes; i++) {
            if (!Double.isFinite(gaFact[i]) || gaFact[i] <= 0 || !Double.isFinite(gaBase[i])) {
                throw new IllegalArgumentException("DPE factors must be positive and bases must be finite.");
            }
        }
        for (double history : dpeHist) {
            if (!Double.isFinite(history) || history < 0) {
                throw new IllegalArgumentException("DPE history values must be finite and non-negative.");
            }
        }
        this.gaPosn = gaPosn;
        this.gaFact = gaFact;
        this.gaBase = gaBase;
        this.dpeHist = dpeHist;
        this.gaGenes = gaGenes;
        this.dpeFreq = dpeFreq;
        this.fewThreshold = fewThreshold;
        this.popSize = popSize;
        this.dpeLogFile = dpeLogFile;
        this.randomSource = Objects.requireNonNull(randomSource, "Random source must not be null.");
    }

    /**
     * Validates an injected RNG and returns a supplier of that same instance.
     * @param random nonnull generator
     * @return fixed-instance supplier
     * @throws NullPointerException for null generator
     */
    private static Supplier<RandomGenerator> requireRandom(RandomGenerator random) {
        RandomGenerator validatedRandom = Objects.requireNonNull(random, "Random generator must not be null.");
        return () -> validatedRandom;
    }

    /**
     * Validates the complete population shape before updating history. For each zoomable segment, smooths counts, chooses a zoom region, halves scale, adjusts base, shifts packed bits and draws once per member to randomize the tail. Marks changed members for re-evaluation. Appends generation, trials, segment, bounds and scale for each zoom. I/O failure after a zoom can leave state already modified; no rollback is provided.
     * @param population mutable packed population of configured size
     * @param generation nonnegative generation index
     * @param trials nonnegative evaluation count for logging
     * @throws IOException for log failure
     * @throws IllegalArgumentException for invalid dimensions or counters
     */
    public void apply(Population population, int generation, long trials) throws IOException {
        Objects.requireNonNull(population, "Population must not be null.");
        if (generation < 0 || trials < 0) {
            throw new IllegalArgumentException("Generation and trial count must not be negative.");
        }
        if (population.size() != popSize) {
            throw new IllegalArgumentException("Population size does not match the configured DPE population size.");
        }
        if (population.size() == 0) {
            throw new IllegalArgumentException("DPE requires a non-empty population.");
        }
        Individual firstIndividual = Objects.requireNonNull(population.get(0),
                "Population individual at index 0 must not be null.");
        int geneLength = firstIndividual.getGeneLength();
        if (geneLength <= 0) {
            throw new IllegalArgumentException("DPE gene length must be greater than zero.");
        }
        validatePositions(geneLength);
        for (int i = 0; i < popSize; i++) {
            Individual individual = Objects.requireNonNull(population.get(i),
                    "Population individual at index " + i + " must not be null.");
            if (individual.getGeneLength() != geneLength || individual.getGene() == null
                    || individual.getGene().length != (geneLength + 7) / 8) {
                throw new IllegalArgumentException("Population individual at index " + i
                        + " has an invalid genome shape.");
            }
        }

        RandomGenerator random = randomSource.get();
        int posn = 0;

        for (int j = 0; j < gaGenes; j++) {
            if (gaPosn[j] < 1) {
                posn = -gaPosn[j];
                continue;
            }

            int bit1 = posn % 8;
            int focus1 = posn / 8;
            posn++;
            int bit2 = posn % 8;
            int focus2 = posn / 8;

            int one = 0, two = 0;
            for (int i = 0; i < popSize; i++) {
                byte[] gene = population.get(i).getGene();
                if ((gene[focus1] & (1 << bit1)) != 0) one++;
                if ((gene[focus2] & (1 << bit2)) == 0) two++;
            }

            dpeHist[2 * j] = dpeHist[2 * j] * (1.0 - 1.0 / dpeFreq) + one / (double) dpeFreq;
            dpeHist[2 * j + 1] = dpeHist[2 * j + 1] * (1.0 - 1.0 / dpeFreq) + two / (double) dpeFreq;

            one = (int) dpeHist[2 * j];
            two = (int) dpeHist[2 * j + 1];

            int zoom = 0;
            if (one < fewThreshold) zoom = 1;
            else {
                one = popSize - one + 1;
                if (one < fewThreshold) zoom = 3;
                else one = fewThreshold;
            }
            if (two < one) {
                zoom = 2;
                bit1 = bit2;
                focus1 = focus2;
            }

            double range = Math.pow(2, gaPosn[j] - posn) * gaFact[j];
            posn = gaPosn[j];

            if (zoom > 0) {
                lastZoom = generation;
                dpeHist[2 * j] = dpeHist[2 * j + 1] = popSize / 2.0;
                range /= 2.0;
                gaFact[j] /= 2.0;
                gaBase[j] += (zoom - 1) * (range / 2.0);

                int bitTail = (posn - 1) % 8;
                int focusTail = (posn - 1) / 8;

                for (int i = 0; i < popSize; i++) {
                    Individual ind = population.get(i);
                    byte[] gene = ind.getGene();
                    int focus = focus1;
                    int twoBits = (gene[focus] & ((1 << bit1) - 1)) << 1;
                    if (zoom > 1) twoBits ^= (1 << bit1);

                    while (focus < focusTail) {
                        if ((gene[focus + 1] & 0x01) != 0) twoBits ^= 1;
                        gene[focus] = (byte) twoBits;
                        twoBits = gene[++focus] << 1;
                    }
                    gene[focus] &= ~(1 << bitTail);
                    gene[focus] |= twoBits & (1 << bitTail);

                    if (random.nextDouble() < 0.5) gene[focus] ^= (1 << bitTail);
                    ind.setNeedsEvaluation(true);
                }

                try (BufferedWriter log = Files.newBufferedWriter(Path.of(dpeLogFile), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                    log.write(String.format(java.util.Locale.ROOT, "%4d %7d %3d   % .17g % .17g   %.17g%n",
                            generation, trials, j, gaBase[j], gaBase[j] + range, gaFact[j]));
                }
            }
        }
    }

    /**
     * Reports the last generation recorded during a zoom; zero alone cannot distinguish no zoom from a zoom at generation zero.
     * @return last zoom generation
     */
    public int getLastZoomGeneration() {
        return lastZoom;
    }

    /**
     * Unpacks each segment, optionally converts Gray code to binary, and calculates base plus encoded integer times current scale. Leaves the genome and engine state unchanged; rejects nonfinite results.
     * @param gene packed genome
     * @param geneLength logical bits
     * @param grayEncoded whether segment values use Gray encoding
     * @return new decoded parameter array
     * @throws IllegalArgumentException for invalid shape, segments or nonfinite result
     */
    public double[] decodeParameters(byte[] gene, int geneLength, boolean grayEncoded) {
        if (gene == null || geneLength <= 0 || gene.length != (geneLength + 7) / 8) {
            throw new IllegalArgumentException("Genome shape does not match the configured gene length.");
        }
        validatePositions(geneLength);
        boolean[] bits = DecodeUtils.unpack(gene, geneLength);
        double[] parameters = new double[gaGenes];
        int position = 0;
        for (int i = 0; i < gaGenes; i++) {
            int endpoint = Math.abs(gaPosn[i]);
            if (endpoint <= position) {
                throw new IllegalArgumentException("DPE parameter segments must have positive widths.");
            }
            boolean[] encoded = java.util.Arrays.copyOfRange(bits, position, endpoint);
            boolean[] binary = grayEncoded ? DecodeUtils.degray(encoded) : encoded;
            double integer = DecodeUtils.binaryToDouble(binary, false);
            parameters[i] = gaBase[i] + integer * gaFact[i];
            if (!Double.isFinite(parameters[i])) {
                throw new IllegalArgumentException("Decoded DPE parameter is not finite.");
            }
            position = endpoint;
        }
        return parameters;
    }

    /**
     * Checks that absolute endpoints increase within logical width and positive zoomable segments contain at least two bits. Negative segments may be one bit wide.
     * @param geneLength logical genome width
     * @throws IllegalArgumentException for invalid endpoints
     */
    private void validatePositions(int geneLength) {
        int position = 0;
        for (int i = 0; i < gaGenes; i++) {
            long endpointLong = Math.abs((long) gaPosn[i]);
            if (endpointLong <= position || endpointLong > geneLength) {
                throw new IllegalArgumentException("DPE parameter segments must fit within the configured gene length.");
            }
            int endpoint = (int) endpointLong;
            if (gaPosn[i] > 0) {
                if (endpoint - position < 2) {
                    throw new IllegalArgumentException("DPE segment positions must fit within the configured gene length.");
                }
            }
            position = endpoint;
        }
    }
}
