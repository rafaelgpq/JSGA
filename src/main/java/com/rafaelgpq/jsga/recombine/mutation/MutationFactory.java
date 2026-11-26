package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;

import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;

public class MutationFactory {

    /**
     * Creates operators that resolve the legacy global generator when mutation runs.
     */
    public static Mutation create(String mutationType, double mutationRate, int geneLength, boolean adaptive) {
        GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        GeneticOperatorSupport.requireGeneLength(geneLength);
        switch (normalizeType(mutationType)) {
            case "bitflip":
                return new BitFlipMutation(mutationRate, geneLength);
            case "swap":
                return new SwapMutation(mutationRate, geneLength);
            case "gaussian":
                return new GaussianMutation(mutationRate, geneLength);
            case "adaptivebitflip":
                return new AdaptiveBitFlipMutation(mutationRate, geneLength, adaptive);
            default:
                throw unsupportedType(mutationType);
        }
    }

    /**
     * Creates operators that draw exclusively from the supplied generator.
     */
    public static Mutation create(String mutationType, double mutationRate, int geneLength,
                                  boolean adaptive, RandomGenerator random) {
        Objects.requireNonNull(random, "Random generator must not be null.");
        GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
        GeneticOperatorSupport.requireGeneLength(geneLength);
        switch (normalizeType(mutationType)) {
            case "bitflip":
                return new BitFlipMutation(mutationRate, geneLength, random);
            case "swap":
                return new SwapMutation(mutationRate, geneLength, random);
            case "gaussian":
                return new GaussianMutation(mutationRate, geneLength, random);
            case "adaptivebitflip":
                return new AdaptiveBitFlipMutation(mutationRate, geneLength, adaptive, random);
            default:
                throw unsupportedType(mutationType);
        }
    }

    private static String normalizeType(String mutationType) {
        return Objects.requireNonNull(mutationType, "Mutation type must not be null.")
                .trim().toLowerCase(Locale.ROOT);
    }

    private static IllegalArgumentException unsupportedType(String mutationType) {
        return new IllegalArgumentException("Unsupported mutation type: '" + mutationType + "'.");
    }
}
