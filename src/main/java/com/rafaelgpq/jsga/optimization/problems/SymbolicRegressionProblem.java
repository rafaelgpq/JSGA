package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;

import java.util.Random;

/**
 * Symbolic regression over immutable expression trees for scalar inputs. Minimizes mean squared training error plus a small node-count penalty. Variation uses subtree replacement and rejects trees exceeding the configured measured depth. No independent generalization assessment is performed.
 */
public final class SymbolicRegressionProblem implements OptimizationProblem<Expression> {

    /**
     * Private copy of finite scalar inputs.
     */
    private final double[] inputs;
    /**
     * Private copy of corresponding finite targets.
     */
    private final double[] targets;
    /**
     * Initial random generator depth argument (edge-depth limit).
     */
    private final int initialDepth;
    /**
     * Maximum permitted measured tree depth in nodes; a leaf has depth one.
     */
    private final int maximumDepth;

    /**
     * Copies nonempty matched finite samples and validates the relation between depth settings. Note that Expression.random counts remaining edges whereas Expression.depth counts nodes; initialization can exceed the evaluation depth when initialDepth equals maximumDepth. Expression.random separately rejects depths above 32.
     * @param inputs scalar samples
     * @param targets matching targets
     * @param initialDepth nonnegative random generator depth argument
     * @param maximumDepth measured depth limit, at least max(1, initialDepth)
     * @throws IllegalArgumentException for invalid samples or depth relation
     */
    public SymbolicRegressionProblem(double[] inputs, double[] targets, int initialDepth, int maximumDepth) {
        if (inputs == null || targets == null || inputs.length == 0 || inputs.length != targets.length
                || initialDepth < 0 || maximumDepth < Math.max(1, initialDepth)) {
            throw new IllegalArgumentException("Symbolic regression samples and tree depths are invalid.");
        }
        this.inputs = inputs.clone();
        this.targets = targets.clone();
        this.initialDepth = initialDepth;
        this.maximumDepth = maximumDepth;
        for (int i = 0; i < inputs.length; i++) {
            if (!Double.isFinite(inputs[i]) || !Double.isFinite(targets[i])) {
                throw new IllegalArgumentException("Symbolic regression samples must be finite.");
            }
        }
    }

    /**
     * Returns the catalog display name, Symbolic Regression.
     * @return stable display label
     */
    @Override public String name() { return "Symbolic Regression"; }
    /**
     * Generates an expression using the initial depth argument. It is not checked against the evaluation limit here.
     * @param random caller-owned random source
     * @return immutable random tree
     */
    @Override public Expression randomSolution(Random random) {
        return Expression.random(initialDepth, random);
    }

    /**
     * Rejects null or overly deep trees. Evaluates every training input; nonfinite predictions or accumulated squared error yield Double.MAX_VALUE. Otherwise returns mean squared error plus 1e-8 times node count.
     * @param expression candidate tree
     * @return penalized training error
     * @throws IllegalArgumentException for invalid expression depth or null
     */
    @Override
    public double evaluate(Expression expression) {
        if (expression == null || expression.depth() > maximumDepth) {
            throw new IllegalArgumentException("Expression is null or exceeds the maximum tree depth.");
        }
        double squaredError = 0.0;
        for (int i = 0; i < inputs.length; i++) {
            double prediction = expression.evaluate(inputs[i]);
            if (!Double.isFinite(prediction)) return Double.MAX_VALUE;
            double error = prediction - targets[i];
            squaredError += error * error;
            if (!Double.isFinite(squaredError)) return Double.MAX_VALUE;
        }
        return squaredError / inputs.length + expression.size() * 1e-8;
    }

    /**
     * Replaces a uniformly selected preorder node of the first tree with a uniformly selected subtree from the second; returns the first tree if the child exceeds the depth limit.
     * @param first first immutable parent
     * @param second second immutable parent
     * @param random caller-owned random source
     * @return accepted child or original first parent
     */
    @Override
    public Expression crossover(Expression first, Expression second, Random random) {
        Expression child = first.replaceAt(random.nextInt(first.size()),
                second.nodeAt(random.nextInt(second.size())));
        return child.depth() <= maximumDepth ? child : first;
    }

    /**
     * Draws one mutation gate for the entire expression. On success, chooses a preorder target and inserts a random tree generated with depth argument min(2, maximumDepth - 1); rejects an overly deep result.
     * @param expression immutable candidate
     * @param rate per-tree mutation probability
     * @param random caller-owned random source
     * @return accepted child or original tree
     */
    @Override
    public Expression mutate(Expression expression, double rate, Random random) {
        if (random.nextDouble() >= rate) return expression;
        int target = random.nextInt(expression.size());
        Expression replacement = Expression.random(Math.min(2, maximumDepth - 1), random);
        Expression child = expression.replaceAt(target, replacement);
        return child.depth() <= maximumDepth ? child : expression;
    }
}
