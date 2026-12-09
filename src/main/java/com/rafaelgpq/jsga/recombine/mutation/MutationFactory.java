package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;

import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Maps normalized packed-binary mutation names to bitflip, swap, gaussian or adaptivebitflip. Validates probability and logical length before constructing an operator. The adaptive flag is used only by adaptivebitflip; the rate is not interpreted identically by every policy.
 */
public class MutationFactory {

    /**
     * Constructs a legacy mutation policy that resolves the current global RNG when executed.
     * @param mutationType bitflip, swap, gaussian or adaptivebitflip
     * @param mutationRate finite base probability in [0, 1]
     * @param geneLength positive logical bit count
     * @param adaptive whether adaptivebitflip samples an adjusted rate
     * @return configured mutation
     * @throws NullPointerException if type is null
     * @throws IllegalArgumentException if rate, length or type is invalid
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
     * Constructs a mutation policy bound to a caller-supplied RNG.
     * @param mutationType supported mutation name
     * @param mutationRate finite base probability in [0, 1]
     * @param geneLength positive logical bit count
     * @param adaptive whether adaptivebitflip samples an adjusted rate
     * @param random nonnull caller-owned generator
     * @return configured mutation
     * @throws NullPointerException if random or type is null
     * @throws IllegalArgumentException if rate, length or type is invalid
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

    /**
     * Normalizes the requested name by trimming and locale-independent lowercasing.
     * @param mutationType nonnull requested name
     * @return normalized key
     * @throws NullPointerException if type is null
     */
    private static String normalizeType(String mutationType) {
        return Objects.requireNonNull(mutationType, "Mutation type must not be null.")
                .trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Constructs an exception preserving the original unsupported name.
     * @param mutationType original requested name
     * @return exception for the caller to throw
     */
    private static IllegalArgumentException unsupportedType(String mutationType) {
        return new IllegalArgumentException("Unsupported mutation type: '" + mutationType + "'.");
    }
}
