package com.rafaelgpq.jsga.util;

/**
 * Encodes integer bit patterns, least-significant-first Gray code and packed genomes. The array orientation is least-significant-first for integer/Gray operations; DecodeUtils.degray uses a different orientation. Packing takes a complete-byte count, while DecodeUtils.unpack takes a complete-bit count.
 */
public class EncodeUtils {

    /**
     * Extracts the low requested bits of the int using unsigned shifts, least-significant bit first. Negative inputs preserve their two's-complement low bits.
     * @param value input bit pattern
     * @param length number of bits, zero through 32
     * @return new binary array
     * @throws IllegalArgumentException for invalid length
     */
    public static boolean[] intToBinary(int value, int length) {
        if (length < 0 || length > Integer.SIZE) {
            throw new IllegalArgumentException("Binary length must be between zero and 32.");
        }
        boolean[] result = new boolean[length];
        for (int i = 0; i < length; i++) {
            result[i] = ((value >>> i) & 1) != 0;
        }
        return result;
    }

    /**
     * Converts least-significant-first binary to Gray code by XOR with the next higher bit, treating the missing bit above the array as zero.
     * @param binary binary array
     * @return new Gray-coded array
     * @throws IllegalArgumentException for null input
     */
    public static boolean[] binaryToGray(boolean[] binary) {
        requireBits(binary, "Binary input");
        boolean[] gray = new boolean[binary.length];
        for (int i = 0; i < binary.length; i++) {
            gray[i] = binary[i] ^ (i + 1 < binary.length && binary[i + 1]);
        }
        return gray;
    }

    /**
     * Decodes least-significant-first Gray code using cumulative XOR from the highest index down.
     * @param gray Gray-coded array
     * @return new binary array
     * @throws IllegalArgumentException for null input
     */
    public static boolean[] grayToBinary(boolean[] gray) {
        requireBits(gray, "Gray-coded input");
        boolean[] binary = new boolean[gray.length];
        boolean decoded = false;
        for (int i = gray.length - 1; i >= 0; i--) {
            decoded ^= gray[i];
            binary[i] = decoded;
        }
        return binary;
    }

    /**
     * Packs sequential logical loci into low-to-high bit positions of each byte. Requires the array length to match eight times full plus slop; unused final high bits remain zero.
     * @param unpacked logical bits
     * @param full number of complete bytes (not bits)
     * @param slop final logical bit count from zero through seven
     * @return fresh packed bytes
     * @throws IllegalArgumentException for null bits or mismatched counts
     */
    public static byte[] pack(boolean[] unpacked, int full, int slop) {
        requireBits(unpacked, "Unpacked input");
        if (full < 0 || slop < 0 || slop >= Byte.SIZE
                || unpacked.length != full * Byte.SIZE + slop) {
            throw new IllegalArgumentException("Full-byte and slop counts must match the unpacked bit length.");
        }
        int totalBytes = full + (slop > 0 ? 1 : 0);
        byte[] packed = new byte[totalBytes];
        int index = 0;

        for (int i = 0; i < full; i++) {
            byte b = 0;
            for (int j = 0; j < 8; j++) {
                if (unpacked[index++]) b |= (1 << j);
            }
            packed[i] = b;
        }

        if (slop > 0) {
            byte b = 0;
            for (int j = 0; j < slop; j++) {
                if (unpacked[index++]) b |= (1 << j);
            }
            packed[full] = b;
        }

        return packed;
    }

    /**
     * Interprets up to 32 least-significant-first bits as a Java int bit pattern. A set bit at index 31 yields a negative signed result. Empty input yields zero.
     * @param binary binary array
     * @return reconstructed int
     * @throws IllegalArgumentException for null input or more than 32 bits
     */
    public static int binaryToInt(boolean[] binary) {
        requireBits(binary, "Binary input");
        if (binary.length > Integer.SIZE) {
            throw new IllegalArgumentException("Binary input must not exceed 32 bits.");
        }
        int value = 0;
        for (int i = binary.length - 1; i >= 0; i--) {
            value = (value << 1) | (binary[i] ? 1 : 0);
        }
        return value;
    }

    /**
     * Rejects null arrays using the supplied diagnostic name; empty arrays are permitted.
     * @param bits proposed input
     * @param name diagnostic name
     * @throws IllegalArgumentException for null input
     */
    private static void requireBits(boolean[] bits, String name) {
        if (bits == null) {
            throw new IllegalArgumentException(name + " must not be null.");
        }
    }
}
