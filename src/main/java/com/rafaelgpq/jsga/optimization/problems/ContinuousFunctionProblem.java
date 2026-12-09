package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Bounded continuous minimization over a list of finite coordinates. Implements Sphere, Rastrigin and Rosenbrock objectives, arithmetic crossover and Gaussian perturbations. Bounds need not contain the unconstrained optimum; finite inputs do not guarantee finite arithmetic results.
 */
public final class ContinuousFunctionProblem implements OptimizationProblem<List<Double>> {

    /**
     * Objective function evaluated on the complete vector.
     */
    public enum Function { /**
  * Sum of squared coordinates; unconstrained minimum zero at the origin.
  */
    SPHERE, /**
  * Multimodal sum of squared coordinates and cosine terms; unconstrained minimum zero at the origin.
  */
    RASTRIGIN, /**
  * Sum of adjacent-pair Rosenbrock terms; unconstrained minimum zero at all ones. A one-dimensional instance has no pairs and returns zero everywhere.
  */
    ROSENBROCK }

    /**
     * Positive vector length.
     */
    private final int dimensions;
    /**
     * Inclusive lower coordinate bound.
     */
    private final double minimum;
    /**
     * Inclusive upper coordinate bound.
     */
    private final double maximum;
    /**
     * Selected objective function.
     */
    private final Function function;

    /**
     * Validates dimensions, finite strictly ordered bounds and objective choice.
     * @param dimensions positive vector length
     * @param minimum inclusive lower bound
     * @param maximum inclusive upper bound
     * @param function objective function
     * @throws IllegalArgumentException for invalid settings
     */
    public ContinuousFunctionProblem(int dimensions, double minimum, double maximum, Function function) {
        if (dimensions <= 0 || !Double.isFinite(minimum) || !Double.isFinite(maximum)
                || minimum >= maximum || function == null) {
            throw new IllegalArgumentException("Continuous optimization settings are invalid.");
        }
        this.dimensions = dimensions;
        this.minimum = minimum;
        this.maximum = maximum;
        this.function = function;
    }

    /**
     * Identifies the chosen function.
     * @return Continuous followed by the function name
     */
    @Override public String name() { return "Continuous " + function; }
    /**
     * Samples each coordinate through the shared bounded initialization helper.
     * @param random caller-owned random source
     * @return immutable coordinate list
     */
    @Override public List<Double> randomSolution(Random random) {
        return OptimizationUtils.randomValues(dimensions, minimum, maximum, random);
    }

    /**
     * Validates the vector and computes the selected minimization objective: sum of squares for Sphere, 10n plus sum of squared coordinates minus 10 cos(2 pi x) for Rastrigin, or sum of 100(y-x squared) squared plus (1-x) squared over consecutive pairs for Rosenbrock.
     * @param values finite bounded coordinates
     * @return raw objective, potentially nonfinite on overflow
     * @throws IllegalArgumentException for invalid vector
     */
    @Override
    public double evaluate(List<Double> values) {
        validate(values);
        double score = 0.0;
        switch (function) {
            case SPHERE:
                for (double value : values) score += value * value;
                break;
            case RASTRIGIN:
                score = 10.0 * dimensions;
                for (double value : values) score += value * value - 10.0 * Math.cos(2.0 * Math.PI * value);
                break;
            case ROSENBROCK:
                for (int i = 0; i + 1 < values.size(); i++) {
                    double first = values.get(i);
                    double second = values.get(i + 1);
                    score += 100.0 * Math.pow(second - first * first, 2) + Math.pow(1.0 - first, 2);
                }
                break;
            default:
                throw new IllegalStateException("Unsupported continuous function: " + function);
        }
        return score;
    }

    /**
     * Blends corresponding coordinates with an independent uniform coefficient per locus, then clamps to the bounds.
     * @param first valid first vector
     * @param second valid second vector
     * @param random caller-owned random source
     * @return immutable offspring
     */
    @Override
    public List<Double> crossover(List<Double> first, List<Double> second, Random random) {
        validate(first);
        validate(second);
        List<Double> child = new ArrayList<>(dimensions);
        for (int i = 0; i < dimensions; i++) {
            double alpha = random.nextDouble();
            child.add(clamp(alpha * first.get(i) + (1.0 - alpha) * second.get(i)));
        }
        return List.copyOf(child);
    }

    /**
     * Draws a uniform gate at every coordinate and adds Gaussian noise with standard deviation 10 percent of the coordinate span on success, then clamps changed values.
     * @param values valid vector
     * @param rate per-coordinate mutation probability, expected in [0, 1]
     * @param random caller-owned random source
     * @return immutable mutated vector
     */
    @Override
    public List<Double> mutate(List<Double> values, double rate, Random random) {
        validate(values);
        List<Double> child = new ArrayList<>(dimensions);
        for (double value : values) {
            if (random.nextDouble() < rate) {
                value = clamp(value + random.nextGaussian() * (maximum - minimum) * 0.1);
            }
            child.add(value);
        }
        return List.copyOf(child);
    }

    /**
     * Only Sphere has a stopping threshold here: score at most 1e-8. The other objectives always return false even at their known unconstrained minima.
     * @param fitness raw score
     * @return whether the Sphere threshold is met
     */
    @Override
    public boolean isSolved(double fitness) {
        return function == Function.SPHERE && fitness <= 1e-8;
    }

    /**
     * Checks vector length, null elements, finite coordinates and inclusive bounds.
     * @param values vector to validate
     * @throws IllegalArgumentException for invalid vector
     */
    private void validate(List<Double> values) {
        if (values == null || values.size() != dimensions) {
            throw new IllegalArgumentException("Continuous solution must contain " + dimensions + " values.");
        }
        for (Double value : values) {
            if (value == null || !Double.isFinite(value) || value < minimum || value > maximum) {
                throw new IllegalArgumentException("Continuous solution values must be finite and within bounds.");
            }
        }
    }

    /**
     * Clamps a value to the configured interval; NaN propagates through Math.min and Math.max.
     * @param value coordinate
     * @return clamped coordinate
     */
    private double clamp(double value) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
