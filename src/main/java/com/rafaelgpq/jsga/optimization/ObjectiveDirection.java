package com.rafaelgpq.jsga.optimization;

/**
 * Direction in which a finite objective score improves.
 *
 * <p>An improvement is a strictly better score. Equal scores are ties, so an incumbent is
 * never replaced by a tie. Signed zeros are equal under this rule: {@code +0.0} and {@code -0.0}
 * tie. Nonfinite arguments are rejected rather than ordered.
 */
public enum ObjectiveDirection {
    /** Strictly smaller finite scores are better. */
    MINIMIZE,
    /** Strictly larger finite scores are better. */
    MAXIMIZE;

    /**
     * Returns whether {@code candidate} strictly improves on {@code incumbent}.
     *
     * @throws IllegalArgumentException if either argument is NaN or infinite
     */
    public boolean isBetter(double candidate, double incumbent) {
        requireFinite(candidate, "candidate");
        requireFinite(incumbent, "incumbent");
        return this == MINIMIZE ? candidate < incumbent : candidate > incumbent;
    }

    private static void requireFinite(double value, String role) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Objective " + role + " score must be finite: " + value);
        }
    }
}
