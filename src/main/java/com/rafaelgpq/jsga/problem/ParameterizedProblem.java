package com.rafaelgpq.jsga.problem;

/**
 * Packed-engine objective whose phenotype is a decoded real-valued parameter vector. The engine must use the parameter-decoding path rather than call the raw packed-genome overload.
 */
public interface ParameterizedProblem extends Problem {

    /**
     * Evaluates the decoded parameter vector.
     * @param parameters decoded real-valued phenotype
     * @return raw minimization objective
     */
    double evaluateParameters(double[] parameters);

    /**
     * Rejects direct packed-genome evaluation by default because parameter decoding is required.
     * @param gene packed genome (unused)
     * @param geneLength logical length (unused)
     * @return no value; the default implementation always throws
     * @throws IllegalStateException because parameter decoding is required
     */
    @Override
    default double evaluate(byte[] gene, int geneLength) {
        throw new IllegalStateException("A parameterized problem requires DPE parameter decoding.");
    }
}
