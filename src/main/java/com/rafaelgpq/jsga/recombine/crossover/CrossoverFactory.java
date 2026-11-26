package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;

import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;

public class CrossoverFactory {

    /**
     * Creates operators that resolve the legacy global generator when crossover runs.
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
     * Creates operators that draw exclusively from the supplied generator.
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

    private static String normalizeType(String crossoverType) {
        return Objects.requireNonNull(crossoverType, "Crossover type must not be null.")
                .trim().toLowerCase(Locale.ROOT);
    }

    private static IllegalArgumentException unsupportedType(String crossoverType) {
        return new IllegalArgumentException("Unsupported crossover type: '" + crossoverType + "'.");
    }
}
