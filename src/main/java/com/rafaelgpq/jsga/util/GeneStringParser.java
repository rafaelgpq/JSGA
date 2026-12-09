package com.rafaelgpq.jsga.util;

/**
 * Converts literal binary text into unpacked boolean loci and checks binary-string syntax. This utility does not encode parameters, allocate packed genomes or validate a requested chromosome length.
 */
public class GeneStringParser {

    /**
     * Converts each character in input order into a boolean locus, with 1 mapped to true and 0 to false. An empty string produces an empty array; whitespace and other characters are rejected.
     * @param bits nonnull binary text
     * @return newly allocated boolean array
     * @throws IllegalArgumentException if any character is not 0 or 1
     * @throws NullPointerException if bits is null
     */
    public static boolean[] parseBinaryString(String bits) {
        boolean[] result = new boolean[bits.length()];
        for (int i = 0; i < bits.length(); i++) {
            char c = bits.charAt(i);
            if (c == '1') result[i] = true;
            else if (c == '0') result[i] = false;
            else throw new IllegalArgumentException("Invalid gene character: " + c);
        }
        return result;
    }

    /**
     * Tests whether the entire input contains one or more binary digits. In contrast to parseBinaryString, empty input is not valid.
     * @param input nonnull text to test
     * @return true only for nonempty strings containing exclusively 0 and 1
     * @throws NullPointerException if input is null
     */
    public static boolean isValidGeneString(String input) {
        return input.matches("[01]+");
    }
}
