package com.rafaelgpq.jsga.problem;

/**
 * Objective function for the packed-binary minimization path. Unlike the typed optimization API, this interface does not carry an independent objective direction. Implementations should interpret only the logical genome bits.
 */
public interface Problem {
    /**
     * Evaluates the packed candidate's objective.
     * @param gene packed genome bytes
     * @param geneLength logical number of bits to interpret
     * @return raw objective value, with smaller values preferred by the packed engine
     */
    double evaluate(byte[] gene, int geneLength);
}
