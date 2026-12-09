package com.rafaelgpq.jsga.problem;

/**
 * Continuous Sphere benchmark with objective equal to the sum of squared coordinates. The unconstrained real-valued optimum is zero at the origin; attainability in a packed run depends on the decoder and bounds.
 */
public class SphereProblem implements ParameterizedProblem {

    /**
     * Computes the squared Euclidean norm of the supplied decoded vector. Rejects nonfinite coordinates and overflow rather than returning an invalid objective.
     * @param parameters nonempty vector of finite decoded values
     * @return nonnegative sum of squares
     * @throws IllegalArgumentException if the vector is null, empty, contains nonfinite coordinates, or the sum overflows
     */
    @Override
    public double evaluateParameters(double[] parameters) {
        if (parameters == null || parameters.length == 0) {
            throw new IllegalArgumentException("At least one parameter is required.");
        }
        double sum = 0.0;
        for (double parameter : parameters) {
            if (!Double.isFinite(parameter)) {
                throw new IllegalArgumentException("Parameters must be finite.");
            }
            sum += parameter * parameter;
        }
        if (!Double.isFinite(sum)) {
            throw new IllegalArgumentException("Sphere objective overflowed.");
        }
        return sum;
    }
}
