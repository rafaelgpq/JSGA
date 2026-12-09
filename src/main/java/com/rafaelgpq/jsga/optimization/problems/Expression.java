package com.rafaelgpq.jsga.optimization.problems;

import java.util.Random;

/**
 * Immutable scalar expression tree supporting arithmetic and trigonometric nodes. Subtree navigation uses zero-based preorder indices; depth counts nodes including the root. Trees can share immutable subtrees safely. Display text rounds constants and is not a lossless serialization.
 */
public final class Expression {

    /**
     * Internal node kinds with zero, one or two child references.
     */
    private enum Operator { /**
  * Scalar input variable x.
  */
    VARIABLE, /**
  * Finite numeric literal.
  */
    CONSTANT, /**
  * Binary addition.
  */
    ADD, /**
  * Binary subtraction.
  */
    SUBTRACT, /**
  * Binary multiplication.
  */
    MULTIPLY, /**
  * Protected division; near-zero denominator returns the numerator.
  */
    DIVIDE, /**
  * Unary sine in radians.
  */
    SIN, /**
  * Unary cosine in radians.
  */
    COS }

    /**
     * Node kind determining evaluation and arity.
     */
    private final Operator operator;
    /**
     * Literal value used only for constant nodes.
     */
    private final double constant;
    /**
     * First operand, or null at a leaf.
     */
    private final Expression left;
    /**
     * Second operand, null for unary operators and leaves.
     */
    private final Expression right;

    /**
     * Stores the node components; internal factories supply the correct arity.
     * @param operator node kind
     * @param constant literal payload
     * @param left first operand
     * @param right second operand
     */
    private Expression(Operator operator, double constant, Expression left, Expression right) {
        this.operator = operator;
        this.constant = constant;
        this.left = left;
        this.right = right;
    }

    /**
     * Creates an input-variable leaf.
     * @return immutable x node
     */
    public static Expression variable() {
        return new Expression(Operator.VARIABLE, 0.0, null, null);
    }

    /**
     * Creates a finite constant leaf.
     * @param value finite literal
     * @return immutable constant node
     * @throws IllegalArgumentException for nonfinite value
     */
    public static Expression constant(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Expression constant must be finite.");
        return new Expression(Operator.CONSTANT, value, null, null);
    }

    /**
     * Generates a random tree with at most maximumDepth edges from its root. At zero remaining depth a leaf is mandatory; otherwise a uniform draw below 0.3 chooses a leaf. Leaves are variable or a uniform constant in [-3, 3); internal operators are uniformly selected from six choices.
     * @param maximumDepth remaining edge depth from zero through 32
     * @param random nonnull caller-owned random source
     * @return immutable tree
     * @throws IllegalArgumentException for invalid depth or null stream
     */
    public static Expression random(int maximumDepth, Random random) {
        if (maximumDepth < 0 || maximumDepth > 32 || random == null) {
            throw new IllegalArgumentException("Expression depth must be non-negative and RNG must be present.");
        }
        if (maximumDepth == 0 || random.nextDouble() < 0.3) {
            return random.nextBoolean() ? variable() : constant(random.nextDouble() * 6.0 - 3.0);
        }
        switch (random.nextInt(6)) {
            case 0: return new Expression(Operator.ADD, 0, random(maximumDepth - 1, random),
                    random(maximumDepth - 1, random));
            case 1: return new Expression(Operator.SUBTRACT, 0, random(maximumDepth - 1, random),
                    random(maximumDepth - 1, random));
            case 2: return new Expression(Operator.MULTIPLY, 0, random(maximumDepth - 1, random),
                    random(maximumDepth - 1, random));
            case 3: return new Expression(Operator.DIVIDE, 0, random(maximumDepth - 1, random),
                    random(maximumDepth - 1, random));
            case 4: return new Expression(Operator.SIN, 0, random(maximumDepth - 1, random), null);
            default: return new Expression(Operator.COS, 0, random(maximumDepth - 1, random), null);
        }
    }

    /**
     * Recursively evaluates the expression at x. Division returns the numerator when the absolute denominator is below 1e-8; other operations follow Java double arithmetic and may produce nonfinite values.
     * @param x scalar input
     * @return raw expression value
     */
    public double evaluate(double x) {
        switch (operator) {
            case VARIABLE: return x;
            case CONSTANT: return constant;
            case ADD: return left.evaluate(x) + right.evaluate(x);
            case SUBTRACT: return left.evaluate(x) - right.evaluate(x);
            case MULTIPLY: return left.evaluate(x) * right.evaluate(x);
            case DIVIDE:
                double divisor = right.evaluate(x);
                return Math.abs(divisor) < 1e-8 ? left.evaluate(x) : left.evaluate(x) / divisor;
            case SIN: return Math.sin(left.evaluate(x));
            case COS: return Math.cos(left.evaluate(x));
            default: throw new IllegalStateException("Unsupported expression operator.");
        }
    }

    /**
     * Counts the root and all descendants, including repeated occurrences of shared subtrees.
     * @return node count
     */
    public int size() {
        return 1 + (left == null ? 0 : left.size()) + (right == null ? 0 : right.size());
    }

    /**
     * Measures the longest root-to-leaf path in nodes, so a leaf has depth one.
     * @return measured depth
     */
    public int depth() {
        return 1 + Math.max(left == null ? 0 : left.depth(), right == null ? 0 : right.depth());
    }

    /**
     * Finds the subtree at a zero-based preorder index: root, left subtree, then right subtree.
     * @param index preorder index
     * @return existing immutable subtree
     * @throws IllegalArgumentException for out-of-range index
     */
    public Expression nodeAt(int index) {
        if (index < 0 || index >= size()) throw new IllegalArgumentException("Expression node index is out of range.");
        if (index == 0) return this;
        int leftSize = left == null ? 0 : left.size();
        return index <= leftSize ? left.nodeAt(index - 1) : right.nodeAt(index - leftSize - 1);
    }

    /**
     * Functionally replaces a preorder-indexed subtree, rebuilding only the path to it and sharing other immutable branches.
     * @param index preorder target
     * @param replacement nonnull new subtree
     * @return immutable updated tree
     * @throws IllegalArgumentException for invalid index or null replacement
     */
    public Expression replaceAt(int index, Expression replacement) {
        if (replacement == null || index < 0 || index >= size()) {
            throw new IllegalArgumentException("Expression replacement target is invalid.");
        }
        if (index == 0) return replacement;
        int leftSize = left == null ? 0 : left.size();
        if (index <= leftSize) {
            return new Expression(operator, constant, left.replaceAt(index - 1, replacement), right);
        }
        return new Expression(operator, constant, left, right.replaceAt(index - leftSize - 1, replacement));
    }

    /**
     * Formats infix arithmetic and unary function calls using root locale and three decimal places for constants.
     * @return human-readable, lossy expression text
     */
    @Override
    public String toString() {
        switch (operator) {
            case VARIABLE: return "x";
            case CONSTANT: return String.format(java.util.Locale.ROOT, "%.3f", constant);
            case SIN: return "sin(" + left + ")";
            case COS: return "cos(" + left + ")";
            case ADD: return "(" + left + " + " + right + ")";
            case SUBTRACT: return "(" + left + " - " + right + ")";
            case MULTIPLY: return "(" + left + " * " + right + ")";
            case DIVIDE: return "(" + left + " / " + right + ")";
            default: throw new IllegalStateException("Unsupported expression operator.");
        }
    }
}
