package com.rafaelgpq.jsga.optimization;

/**
 * Comparison direction for finite raw objective scores. A candidate improves an incumbent only when strictly better; equal values, including signed zeros, are ties. Direct comparison avoids overflow from subtracting extreme scores or negating an objective. Invalid nonfinite scores are rejected, not ranked.
 */
public enum ObjectiveDirection {
    /**
     * Minimization: a strictly smaller raw score wins.
     */
    MINIMIZE,
    /**
     * Maximization: a strictly larger raw score wins.
     */
    MAXIMIZE;

    /**
     * Validates candidate then incumbent and compares directly in this direction. No score transformation or tolerance is applied.
     * @param candidate proposed finite raw objective
     * @param incumbent finite reference objective
     * @return true only for strict improvement
     * @throws IllegalArgumentException if either score is NaN or infinite
     */
    public boolean isBetter(double candidate, double incumbent) {
        requireFinite(candidate, "candidate");
        requireFinite(incumbent, "incumbent");
        return this == MINIMIZE ? candidate < incumbent : candidate > incumbent;
    }

    /**
     * Validates one operand before comparison, retaining its role in the diagnostic.
     * @param value proposed objective score
     * @param role operand label used in the exception
     * @throws IllegalArgumentException if value is nonfinite
     */
    private static void requireFinite(double value, String role) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Objective " + role + " score must be finite: " + value);
        }
    }
}
