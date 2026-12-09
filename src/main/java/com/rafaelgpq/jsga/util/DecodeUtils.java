package com.rafaelgpq.jsga.util;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Packed-byte and numeric decoding utilities. Unpacking visits least-significant bits first within each byte; degray and numeric accumulation instead interpret their Boolean arrays in most-significant-first order. Callers must choose the correct orientation.
 */
public class DecodeUtils {

    /**
     * Validates exact packed byte count and returns a fresh Boolean array of logical bits, low-bit first within each byte. Ignores unused high bits of the last byte.
     * @param packed packed genome
     * @param fullBits bit count from complete bytes, a nonnegative multiple of eight
     * @param slopBits number of remaining logical bits, zero through seven
     * @return unpacked logical loci
     * @throws IllegalArgumentException for invalid shape
     */
    public static boolean[] unpack(byte[] packed, int fullBits, int slopBits) {
        if (packed == null) {
            throw new IllegalArgumentException("Packed gene must not be null.");
        }
        if (fullBits < 0 || fullBits % Byte.SIZE != 0) {
            throw new IllegalArgumentException("Full bit count must be a non-negative multiple of eight.");
        }
        if (slopBits < 0 || slopBits >= Byte.SIZE) {
            throw new IllegalArgumentException("Slop bit count must be between zero and seven.");
        }
        int expectedBytes = fullBits / Byte.SIZE + (slopBits == 0 ? 0 : 1);
        if (packed.length != expectedBytes) {
            throw new IllegalArgumentException("Packed gene must contain exactly " + expectedBytes + " bytes.");
        }

        boolean[] unpacked = new boolean[fullBits + slopBits];
        int index = 0;

        for (int i = 0; i < fullBits / Byte.SIZE; i++) {
            for (int j = 0; j < Byte.SIZE; j++) {
                unpacked[index++] = (packed[i] & (1 << j)) != 0;
            }
        }

        if (slopBits > 0) {
            byte lastByte = packed[fullBits / Byte.SIZE];
            for (int j = 0; j < slopBits; j++) {
                unpacked[index++] = (lastByte & (1 << j)) != 0;
            }
        }

        return unpacked;
    }

    /**
     * Derives complete-byte and remainder bit counts from the logical length and delegates unpacking.
     * @param packed packed genome
     * @param geneLength nonnegative logical bit length
     * @return new unpacked array
     * @throws IllegalArgumentException for invalid length or byte count
     */
    public static boolean[] unpack(byte[] packed, int geneLength) {
        if (geneLength < 0) {
            throw new IllegalArgumentException("Gene length must not be negative.");
        }
        int fullBits = geneLength - geneLength % Byte.SIZE;
        return unpack(packed, fullBits, geneLength % Byte.SIZE);
    }

    /**
     * Decodes a most-significant-first Gray bit sequence by cumulative XOR from left to right. Does not mutate the input; differs in orientation from EncodeUtils.grayToBinary.
     * @param input Gray-coded bits
     * @return new binary array
     * @throws IllegalArgumentException for null input
     */
    public static boolean[] degray(boolean[] input) {
        if (input == null) {
            throw new IllegalArgumentException("Gray-coded input must not be null.");
        }
        boolean[] output = new boolean[input.length];
        boolean last = false;

        for (int i = 0; i < input.length; i++) {
            output[i] = input[i] ? !last : last;
            last = output[i];
        }

        return output;
    }

    /**
     * Interprets bits most-significant first as an unsigned numeric value and optionally adds one uniform fractional alias from the legacy global random stream.
     * @param bits binary bits
     * @param aliasFlag whether to draw and add a fractional alias
     * @return decoded value, subject to double precision
     * @throws IllegalArgumentException for null bits
     */
    public static double binaryToDouble(boolean[] bits, boolean aliasFlag) {
        double value = accumulateBits(bits);
        if (aliasFlag) {
            value += RandomUtils.nextDouble();
        }
        return value;
    }

    /**
     * Interprets bits most-significant first, requiring a nonnull supplied stream even if aliasing is disabled. Consumes exactly one uniform draw only when aliasFlag is true.
     * @param bits binary bits
     * @param aliasFlag whether to add a fractional alias
     * @param random nonnull caller-owned generator
     * @return decoded value
     * @throws IllegalArgumentException for null bits
     * @throws NullPointerException for null generator
     */
    public static double binaryToDouble(boolean[] bits, boolean aliasFlag, RandomGenerator random) {
        double value = accumulateBits(bits);
        Objects.requireNonNull(random, "Random generator must not be null.");
        if (aliasFlag) {
            value += random.nextDouble();
        }
        return value;
    }

    /**
     * Accumulates a most-significant-first unsigned sequence via repeated doubling and addition. Very long inputs may overflow or lose integer precision.
     * @param bits binary array
     * @return numeric value
     * @throws IllegalArgumentException for null input
     */
    private static double accumulateBits(boolean[] bits) {
        if (bits == null) {
            throw new IllegalArgumentException("Binary input must not be null.");
        }
        double value = 0.0;
        for (boolean bit : bits) {
            value = value * 2 + (bit ? 1 : 0);
        }
        return value;
    }
}
