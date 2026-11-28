package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.representation.RealVector;
import java.util.Objects;
import java.util.Random;

/**
 * Opt-in finite-vector adapter for the existing continuous benchmarks. Delegates
 * objective/initialization/variation arithmetic, including zero-rate RNG gates,
 * to the unchanged list implementation. It introduces no independent optimizer.
 *
 * <p>Configured bounds are inclusive with finite endpoints and finite positive
 * span. Mutation rate must be finite and in [0,1]; all supplied RNGs are required.
 * These explicit typed-boundary checks do not change legacy list APIs. Finite
 * coordinates alone do not guarantee finite objective arithmetic; the runner's
 * existing nonfinite-score guard remains responsible for evaluated scores.
 */
public final class RealVectorContinuousProblem implements OptimizationProblem<RealVector> {
    private final ContinuousFunctionProblem delegate;

    public RealVectorContinuousProblem(int dimensions, double minimum, double maximum,
                                       ContinuousFunctionProblem.Function function) {
        delegate = new ContinuousFunctionProblem(dimensions, minimum, maximum, function);
        if (!Double.isFinite(maximum - minimum)) {
            throw new IllegalArgumentException("Continuous coordinate span must be finite.");
        }
    }

    @Override public String name() { return delegate.name(); }
    @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
    @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }

    @Override public RealVector randomSolution(Random random) {
        Objects.requireNonNull(random, "Run random must not be null.");
        return RealVector.copyOf(delegate.randomSolution(random));
    }

    @Override public double evaluate(RealVector solution) {
        return delegate.evaluate(Objects.requireNonNull(solution, "Solution must not be null.").toList());
    }

    @Override public RealVector crossover(RealVector first, RealVector second, Random random) {
        Objects.requireNonNull(first, "First parent must not be null.");
        Objects.requireNonNull(second, "Second parent must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        return RealVector.copyOf(delegate.crossover(first.toList(), second.toList(), random));
    }

    @Override public RealVector mutate(RealVector solution, double mutationRate, Random random) {
        Objects.requireNonNull(solution, "Solution must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0 || mutationRate > 1) {
            throw new IllegalArgumentException("Mutation rate must be finite and in [0, 1].");
        }
        return RealVector.copyOf(delegate.mutate(solution.toList(), mutationRate, random));
    }
}
