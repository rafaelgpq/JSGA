package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * Binary feature subset selection using leave-one-out nearest-neighbor classification on the supplied data. Minimizes classification error plus 0.001 times selected-feature fraction. This is an internal training-data estimate, not independent test-set accuracy; no feature scaling is applied.
 */
public final class FeatureSelectionProblem implements OptimizationProblem<List<Boolean>> {

    /**
     * Private row-wise defensive copy of finite feature values.
     */
    private final double[][] features;
    /**
     * Private copy of class labels; equality defines the class match.
     */
    private final int[] labels;
    /**
     * Number of features per row and Boolean decision variables.
     */
    private final int featureCount;

    /**
     * Copies and validates a rectangular finite data matrix with at least two rows and a matching label per row.
     * @param features sample-by-feature matrix
     * @param labels class identifiers
     * @throws IllegalArgumentException for invalid shape or nonfinite feature values
     */
    public FeatureSelectionProblem(double[][] features, int[] labels) {
        if (features == null || labels == null || features.length < 2 || features.length != labels.length
                || features[0] == null || features[0].length == 0) {
            throw new IllegalArgumentException("Feature data and labels are invalid.");
        }
        this.featureCount = features[0].length;
        this.features = new double[features.length][featureCount];
        this.labels = labels.clone();
        for (int row = 0; row < features.length; row++) {
            if (features[row] == null || features[row].length != featureCount) {
                throw new IllegalArgumentException("Every feature row must have the same positive width.");
            }
            this.features[row] = features[row].clone();
            for (double value : this.features[row]) {
                if (!Double.isFinite(value)) throw new IllegalArgumentException("Feature values must be finite.");
            }
        }
    }

    /**
     * Returns the catalog display name, Feature Selection.
     * @return stable display label
     */
    @Override public String name() { return "Feature Selection"; }
    /**
     * Initializes one inclusion flag per feature independently with one Boolean draw per locus.
     * @param random caller-owned random source
     * @return unmodifiable bit vector; feasibility is not enforced by initialization
     */
    @Override public List<Boolean> randomSolution(Random random) {
        return OptimizationUtils.randomBits(featureCount, random);
    }

    /**
     * For a nonempty feature set, finds each sample's nearest other sample using squared Euclidean distance restricted to selected features. Equal distances retain the first candidate in row order. Returns misclassification fraction plus 0.001 times selected fraction; empty selection scores 1.0.
     * @param selected feature inclusion flags
     * @return penalized classification error
     * @throws IllegalArgumentException for invalid vector
     */
    @Override
    public double evaluate(List<Boolean> selected) {
        OneMaxProblem.requireLength(selected, featureCount);
        int count = 0;
        for (boolean include : selected) if (include) count++;
        if (count == 0) return 1.0;

        int errors = 0;
        for (int row = 0; row < features.length; row++) {
            int nearest = -1;
            double nearestDistance = Double.POSITIVE_INFINITY;
            for (int candidate = 0; candidate < features.length; candidate++) {
                if (candidate == row) continue;
                double distance = 0.0;
                for (int feature = 0; feature < featureCount; feature++) {
                    if (selected.get(feature)) {
                        double delta = features[row][feature] - features[candidate][feature];
                        distance += delta * delta;
                    }
                }
                if (nearest < 0 || distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = candidate;
                }
            }
            if (labels[row] != labels[nearest]) errors++;
        }
        return errors / (double) features.length + 0.001 * count / featureCount;
    }

    /**
     * Validates both feature masks and selects each child bit independently from one of the parents using a Boolean draw.
     * @param first first valid parent
     * @param second second valid parent
     * @param random caller-owned random source
     * @return unmodifiable child; neither parent is modified
     */
    @Override public List<Boolean> crossover(List<Boolean> first, List<Boolean> second, Random random) {
        OneMaxProblem.requireLength(first, featureCount);
        OneMaxProblem.requireLength(second, featureCount);
        return OptimizationUtils.uniformBits(first, second, random);
    }

    /**
     * Validates the feature mask and flips each bit when a uniform draw is strictly below the rate; draws occur even at rate zero or one. No constraint repair is performed.
     * @param selected valid candidate
     * @param rate per-locus probability, expected in [0, 1] (not checked here)
     * @param random caller-owned random source
     * @return unmodifiable mutated vector
     */
    @Override public List<Boolean> mutate(List<Boolean> selected, double rate, Random random) {
        OneMaxProblem.requireLength(selected, featureCount);
        return OptimizationUtils.mutateBits(selected, rate, random);
    }
}
