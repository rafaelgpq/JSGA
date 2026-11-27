package com.rafaelgpq.jsga.optimization.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.rafaelgpq.jsga.evaluation.FitnessEvaluator;
import com.rafaelgpq.jsga.measure.MeasureEngine;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ObjectiveStatisticsTest {
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    @Test
    void minimizationHasFixedPopulationMetricsAndExplicitMetadata() {
        ObjectiveStatistics s = ObjectiveStatistics.fromObjectiveScores(3, 13L, MIN, new double[] {2, 4, 6, 8});
        assertThat(s.getCompletedGenerations()).isEqualTo(3);
        assertThat(s.getEvaluations()).isEqualTo(13L);
        assertThat(s.getPopulationSize()).isEqualTo(4);
        assertThat(s.getObjectiveDirection()).isSameAs(MIN);
        assertMetrics(s, 2, 8, 5, Math.sqrt(20.0 / 3.0));
    }

    @Test
    void maximizationReversesBestAndWorstWithoutChangingMeanOrDeviation() {
        ObjectiveStatistics s = summary(MAX, 2, 4, 6, 8);
        assertThat(s.getObjectiveDirection()).isSameAs(MAX);
        assertMetrics(s, 8, 2, 5, Math.sqrt(20.0 / 3.0));
    }

    @Test
    void negativeAndMixedScoresHaveLiteralArithmeticExpectations() {
        assertMetrics(summary(MIN, -8, -6, -4), -8, -4, -6, 2);
        assertMetrics(summary(MAX, -3, 1, 2), 2, -3, 0, Math.sqrt(7.0));
    }

    @Test
    void singletonHasZeroSampleDeviation() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            ObjectiveStatistics s = summary(direction, -7.0);
            assertThat(s.getPopulationSize()).isEqualTo(1);
            assertMetrics(s, -7, -7, -7, 0);
        }
    }

    @Test
    void repeatedLargestFiniteValuesDoNotOverflowTheMean() {
        ObjectiveStatistics s = summary(MIN, Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);
        assertThat(s.getMeanFitness()).isEqualTo(Double.MAX_VALUE);
        assertThat(s.getSampleStandardDeviation()).isZero();
        assertThat(s.getBestFitness()).isEqualTo(Double.MAX_VALUE);
        assertThat(s.getWorstFitness()).isEqualTo(Double.MAX_VALUE);
    }

    @Test
    void symmetricExtremeScoresHaveFiniteDeviationAtTheLargestRepresentableValue() {
        ObjectiveStatistics s = summary(MIN, -Double.MAX_VALUE, 0.0, Double.MAX_VALUE);
        assertThat(s.getMeanFitness()).isZero();
        assertThat(s.getSampleStandardDeviation()).isEqualTo(Double.MAX_VALUE);
        assertThat(s.getBestFitness()).isEqualTo(-Double.MAX_VALUE);
        assertThat(s.getWorstFitness()).isEqualTo(Double.MAX_VALUE);
    }

    @Test
    void overflowingRawDifferenceStillAllowsARepresentableSummary() {
        ObjectiveStatistics s = summary(MAX, -Double.MAX_VALUE, Double.MAX_VALUE,
                Double.MAX_VALUE, Double.MAX_VALUE);
        assertThat(s.getMeanFitness()).isEqualTo(Double.MAX_VALUE / 2.0);
        assertThat(s.getSampleStandardDeviation()).isEqualTo(Double.MAX_VALUE);
        assertThat(s.getBestFitness()).isEqualTo(Double.MAX_VALUE);
        assertThat(s.getWorstFitness()).isEqualTo(-Double.MAX_VALUE);
    }

    @Test
    void compensatedMeanRetainsTheSmallCancellationTermInBothOrders() {
        ObjectiveStatistics forward = summary(MIN, Double.MAX_VALUE, 1.0, -Double.MAX_VALUE);
        ObjectiveStatistics reverse = summary(MIN, -Double.MAX_VALUE, 1.0, Double.MAX_VALUE);
        for (ObjectiveStatistics s : new ObjectiveStatistics[] {forward, reverse}) {
            assertThat(s.getMeanFitness()).isCloseTo(1.0 / 3.0, within(4.0 * Math.ulp(1.0 / 3.0)));
            assertThat(s.getSampleStandardDeviation()).isEqualTo(Double.MAX_VALUE);
        }
    }

    @Test
    void largeOffsetDoesNotEraseTheSmallSampleSpread() {
        ObjectiveStatistics s = summary(MIN, 10_000_000_000_000_000.0, 10_000_000_000_000_002.0);
        assertThat(s.getMeanFitness()).isEqualTo(10_000_000_000_000_000.0);
        assertThat(s.getSampleStandardDeviation()).isCloseTo(Math.sqrt(2.0), within(1.0e-15));
    }

    @Test
    void subnormalScoresHaveRepresentableMeanAndDeviation() {
        ObjectiveStatistics repeated = summary(MIN, Double.MIN_VALUE, Double.MIN_VALUE, Double.MIN_VALUE);
        assertThat(repeated.getMeanFitness()).isEqualTo(Double.MIN_VALUE);
        assertThat(repeated.getSampleStandardDeviation()).isZero();
        ObjectiveStatistics symmetric = summary(MIN, -Double.MIN_VALUE, 0.0, Double.MIN_VALUE);
        assertThat(symmetric.getMeanFitness()).isZero();
        assertThat(symmetric.getSampleStandardDeviation()).isEqualTo(Double.MIN_VALUE);
    }

    @Test
    void signedZeroTiesKeepTheFirstScoreButAggregatesUsePositiveZero() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double first : new double[] {-0.0, 0.0}) {
                ObjectiveStatistics s = summary(direction, first, -first);
                assertThat(Double.doubleToRawLongBits(s.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(first));
                assertThat(Double.doubleToRawLongBits(s.getWorstFitness())).isEqualTo(Double.doubleToRawLongBits(first));
                assertThat(Double.doubleToRawLongBits(s.getMeanFitness())).isZero();
                assertThat(Double.doubleToRawLongBits(s.getSampleStandardDeviation())).isZero();
            }
        }
    }

    @Test
    void laterArrayEditsAndOtherSnapshotsDoNotAlterAnExistingSnapshot() {
        double[] scores = {2, 4, 6};
        ObjectiveStatistics first = ObjectiveStatistics.fromObjectiveScores(1, 7L, MIN, scores);
        for (int i = 0; i < scores.length; i++) scores[i] = 100.0;
        ObjectiveStatistics second = ObjectiveStatistics.fromObjectiveScores(2, 10L, MAX, scores);
        assertMetrics(first, 2, 6, 4, 2);
        assertThat(first.getCompletedGenerations()).isEqualTo(1);
        assertThat(first.getEvaluations()).isEqualTo(7L);
        assertThat(first.getObjectiveDirection()).isSameAs(MIN);
        assertMetrics(second, 100, 100, 100, 0);
        assertThat(second.getCompletedGenerations()).isEqualTo(2);
        assertThat(second.getEvaluations()).isEqualTo(10L);
        assertThat(second.getObjectiveDirection()).isSameAs(MAX);
    }

    @Test
    void metadataIsExplicitAndDoesNotInventEvaluationCounts() {
        ObjectiveStatistics zero = ObjectiveStatistics.fromObjectiveScores(0, 0L, MIN, new double[] {1, 2});
        assertThat(zero.getCompletedGenerations()).isZero();
        assertThat(zero.getEvaluations()).isZero();
        assertThat(zero.getPopulationSize()).isEqualTo(2);
        ObjectiveStatistics largest = ObjectiveStatistics.fromObjectiveScores(Integer.MAX_VALUE, Long.MAX_VALUE,
                MIN, new double[] {1});
        assertThat(largest.getCompletedGenerations()).isEqualTo(Integer.MAX_VALUE);
        assertThat(largest.getEvaluations()).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    void invalidMetadataNullsAndEmptyInputAreRejected() {
        assertThatThrownBy(() -> ObjectiveStatistics.fromObjectiveScores(-1, 0, MIN, new double[] {1}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ObjectiveStatistics.fromObjectiveScores(0, -1, MIN, new double[] {1}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ObjectiveStatistics.fromObjectiveScores(0, 0, null, new double[] {1}))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ObjectiveStatistics.fromObjectiveScores(0, 0, MIN, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ObjectiveStatistics.fromObjectiveScores(0, 0, MIN, new double[0]))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("empty");
        assertThatThrownBy(() -> summary(MIN, -Double.MAX_VALUE, Double.MAX_VALUE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("finite numeric range");
    }

    @Test
    void everyPositionRejectsNaNAndEitherInfinity() {
        for (double invalid : new double[] {Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            for (int position = 0; position < 3; position++) {
                double[] scores = {-2, 0, 3};
                scores[position] = invalid;
                assertThatThrownBy(() -> summary(MIN, scores)).isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("finite");
            }
        }
    }

    @Test
    void cachedRawObjectiveSnapshotRemainsDistinctFromLegacyAdjustedMeasurement() {
        Population population = PopulationFactory.create(3, 8);
        population.get(2).setGene(new byte[] {1});
        AtomicInteger calls = new AtomicInteger();
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> {
            calls.incrementAndGet();
            return gene[0] == 0 ? -8.0 : -4.0;
        }, true, 1.0);
        assertThat(evaluator.evaluate(population)).isEqualTo(3);
        double[] raw = {population.get(0).getRawFitness(), population.get(1).getRawFitness(),
                population.get(2).getRawFitness()};
        ObjectiveStatistics s = ObjectiveStatistics.fromObjectiveScores(0, 3L, MIN, raw);
        assertMetrics(s, -8, -4, -20.0 / 3.0, 4.0 / Math.sqrt(3.0));
        MeasureEngine legacy = new MeasureEngine(0.0, 0, false, false, false);
        legacy.update(population, 3L);
        assertThat(legacy.getAverage()).isEqualTo(-16.0 / 3.0);
        assertThat(legacy.getOffline()).isEqualTo(-6.0);
        assertThat(calls).hasValue(3);
        assertThat(s.getEvaluations()).isEqualTo(3L);
        assertThat(population.get(0).getFitness()).isEqualTo(-6.0);
        assertThat(population.get(0).getRawFitness()).isEqualTo(-8.0);
        assertThat(population.getAll()).allSatisfy(individual -> assertThat(individual.needsEvaluation()).isFalse());
    }

    @Test
    void extremeExponentSpreadPreservesARepresentableMeanAfterCancellation() {
        for (double[] scores : new double[][] {
                {Double.MAX_VALUE, Double.MIN_NORMAL, -Double.MAX_VALUE},
                {-Double.MAX_VALUE, Double.MIN_NORMAL, Double.MAX_VALUE}}) {
            ObjectiveStatistics s = summary(MIN, scores);
            assertThat(s.getMeanFitness()).isEqualTo(Double.MIN_NORMAL / 3.0);
            assertThat(s.getSampleStandardDeviation()).isEqualTo(Double.MAX_VALUE);
        }
    }

    @Test
    void smallIntegerGridMatchesTheIndependentPairwiseVarianceIdentity() {
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                for (int c = -3; c <= 3; c++) {
                    double mean = (a + b + c) / 3.0;
                    double variance = ((a - b) * (a - b) + (a - c) * (a - c)
                            + (b - c) * (b - c)) / 6.0;
                    double minimum = Math.min(a, Math.min(b, c));
                    double maximum = Math.max(a, Math.max(b, c));
                    assertMetrics(summary(MIN, a, b, c), minimum, maximum, mean, Math.sqrt(variance));
                    assertMetrics(summary(MAX, a, b, c), maximum, minimum, mean, Math.sqrt(variance));
                }
            }
        }
    }

    private static ObjectiveStatistics summary(ObjectiveDirection direction, double... values) {
        return ObjectiveStatistics.fromObjectiveScores(0, 0L, direction, values);
    }

    private static void assertMetrics(ObjectiveStatistics s, double best, double worst, double mean, double deviation) {
        assertThat(s.getBestFitness()).isEqualTo(best);
        assertThat(s.getWorstFitness()).isEqualTo(worst);
        assertThat(s.getMeanFitness()).isCloseTo(mean, within(4.0 * Math.ulp(mean)));
        assertThat(s.getSampleStandardDeviation()).isCloseTo(deviation, within(4.0 * Math.ulp(deviation)));
    }
}
