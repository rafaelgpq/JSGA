package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;

import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Maps packed-binary crossover names to one-point, two-point or uniform operators. Normalizes names with a locale-independent lowercase conversion. Constructors do not consume random draws; each resulting operator defines its own draw schedule.
 */
public class CrossoverFactory {

    /**
     * Selects a legacy operator whose random source is resolved at execution time.
     * @param crossoverType onepoint, twopoint or uniform (case-insensitive, surrounding whitespace ignored)
     * @param geneLength positive logical chromosome length
     * @return configured crossover
     * @throws NullPointerException if crossoverType is null
     * @throws IllegalArgumentException for nonpositive length or unknown type
     */
    public static Crossover create(String crossoverType, int geneLength) {
        GeneticOperatorSupport.requireGeneLength(geneLength);
        switch (normalizeType(crossoverType)) {
            case "onepoint":
                return new OnePointCrossover(geneLength);
            case "twopoint":
                return new TwoPointCrossover(geneLength);
            case "uniform":
                return new UniformCrossover(geneLength);
            default:
                throw unsupportedType(crossoverType);
        }
    }

    /**
     * Selects an operator that uses the supplied generator rather than the global random stream.
     * @param crossoverType onepoint, twopoint or uniform
     * @param geneLength positive logical bit count
     * @param random nonnull caller-owned generator
     * @return configured crossover
     * @throws NullPointerException if random or crossoverType is null
     * @throws IllegalArgumentException for nonpositive length or unknown type
     */
    public static Crossover create(String crossoverType, int geneLength, RandomGenerator random) {
        Objects.requireNonNull(random, "Random generator must not be null.");
        GeneticOperatorSupport.requireGeneLength(geneLength);
        switch (normalizeType(crossoverType)) {
            case "onepoint":
                return new OnePointCrossover(geneLength, random);
            case "twopoint":
                return new TwoPointCrossover(geneLength, random);
            case "uniform":
                return new UniformCrossover(geneLength, random);
            default:
                throw unsupportedType(crossoverType);
        }
    }

    /**
     * Trims surrounding whitespace and lowercases using Locale.ROOT, avoiding locale-specific name interpretation.
     * @param crossoverType requested nonnull name
     * @return normalized lookup key
     * @throws NullPointerException if the name is null
     */
    private static String normalizeType(String crossoverType) {
        return Objects.requireNonNull(crossoverType, "Crossover type must not be null.")
                .trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Creates a diagnostic exception retaining the original spelling of the unsupported name.
     * @param crossoverType original requested name
     * @return exception for the caller to throw
     */
    private static IllegalArgumentException unsupportedType(String crossoverType) {
        return new IllegalArgumentException("Unsupported crossover type: '" + crossoverType + "'.");
    }
}
