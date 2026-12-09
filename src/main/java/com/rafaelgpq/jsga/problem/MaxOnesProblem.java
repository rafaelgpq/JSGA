package com.rafaelgpq.jsga.problem;

import com.rafaelgpq.jsga.util.DecodeUtils;

/**
 * Packed-binary OneMax expressed as a minimization objective: negative count of logical one bits. The all-ones genome is optimal with objective equal to the negative logical length. Padding bits do not contribute.
 */
public class MaxOnesProblem implements Problem {

    /**
     * Unpacks the logical bits, counts ones and negates the count.
     * @param gene packed genome storage
     * @param geneLength positive logical bit count
     * @return negative number of one bits
     * @throws IllegalArgumentException if the genome is null or logical length is nonpositive
     */
    @Override
    public double evaluate(byte[] gene, int geneLength) {
        if (gene == null || geneLength <= 0) {
            throw new IllegalArgumentException("Genome must be non-null and have positive length.");
        }
        boolean[] bits = DecodeUtils.unpack(gene, geneLength);
        int ones = 0;
        for (boolean bit : bits) {
            if (bit) ones++;
        }
        return -ones;
    }
}
