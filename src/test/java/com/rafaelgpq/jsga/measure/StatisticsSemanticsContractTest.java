package com.rafaelgpq.jsga.measure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.evaluation.FitnessEvaluator;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Characterizes legacy MeasureEngine observation semantics, rolling history and separation of adjusted from raw fitness.
 */
class StatisticsSemanticsContractTest {

    /**
     * Requires equal weighting of observations despite different population sizes and a 100-evaluation delta; checks mean 4, online -1 and offline -3 after the second observation.
     */
    @Test
    void onlineAndOfflineGiveEachObservationOneVoteRegardlessOfSizeOrEvaluationDelta() {
        MeasureEngine measure = measure(0);
        measure.update(population(-8.0, -4.0), 2L);
        measure.update(population(2.0, 4.0, 6.0), 102L);
        assertThat(measure.getAverage()).isEqualTo(4.0);
        assertThat(measure.getOnline()).isEqualTo(-1.0);
        assertThat(measure.getOffline()).isEqualTo(-3.0);
        assertThat(measure.getWorst()).isEqualTo(6.0);
        assertThat(measure.getTrials()).isEqualTo(102L);
        assertThat(measure.getGeneration()).isEqualTo(2);
    }

    /**
     * Requires offline -6 from the two current population minima, rather than historical best -8; online is -5 and current mean -3.
     */
    @Test
    void offlineAveragesCurrentPopulationBestsRatherThanBestEverIncumbents() {
        MeasureEngine measure = measure(0);
        measure.update(population(-8.0, -6.0), 2L);
        measure.update(population(-4.0, -2.0), 4L);
        assertThat(measure.getOffline()).isEqualTo(-6.0);
        assertThat(measure.getOffline()).isNotEqualTo(-8.0);
        assertThat(measure.getOnline()).isEqualTo(-5.0);
        assertThat(measure.getAverage()).isEqualTo(-3.0);
    }

    /**
     * Compares a two-observation rolling maximum against unbounded history over four declining populations; requires expiry of old maxima only in the rolling case.
     */
    @Test
    void positiveWindowExpiresOldMaximaWhileZeroWindowKeepsTheHistoricalMaximum() {
        MeasureEngine rolling = measure(2);
        MeasureEngine historical = measure(0);
        double[] expectedRolling = {-2.0, -2.0, -4.0, -6.0};
        for (int observation = 0; observation < expectedRolling.length; observation++) {
            Population population = population(-4.0 - 2.0 * observation, -2.0 - 2.0 * observation);
            long evaluations = 2L * (observation + 1);
            rolling.update(population, evaluations);
            historical.update(population, evaluations);
            assertThat(rolling.getWorst()).isEqualTo(expectedRolling[observation]);
            assertThat(historical.getWorst()).isEqualTo(-2.0);
        }
        assertThat(rolling.getGeneration()).isEqualTo(4);
        assertThat(rolling.getTrials()).isEqualTo(8L);
    }

    /**
     * Uses scores -4 and -2 to check sample deviation sqrt(2) in the sigma reference; verifies singleton deviation is zero.
     */
    @Test
    void sigmaReferenceUsesSampleDeviationAndAZeroDeviationForSingletons() {
        MeasureEngine measure = new MeasureEngine(1.0, -1, false, false, false);
        measure.update(population(-4.0, -2.0), 2L);
        assertThat(measure.getAverage()).isEqualTo(-3.0);
        assertThat(measure.getWorst()).isEqualTo(-3.0 + Math.sqrt(2.0));
        assertThat(measure.getWorst()).isNotEqualTo(-2.0);
        measure.update(population(-5.0), 3L);
        assertThat(measure.getAverage()).isEqualTo(-5.0);
        assertThat(measure.getWorst()).isEqualTo(-5.0);
    }

    /**
     * Evaluates three individuals with sharing, then measures cached adjusted scores; checks no new objective calls and no dirty-state or fitness changes.
     */
    @Test
    void measurementReadsAdjustedFitnessWithoutReevaluatingOrChangingIndividuals() {
        Population population = PopulationFactory.create(3, 8);
        population.get(2).setGene(new byte[] {1});
        AtomicInteger calls = new AtomicInteger();
        FitnessEvaluator evaluator = new FitnessEvaluator(gene -> {
            calls.incrementAndGet();
            return gene[0] == 0 ? -8.0 : -4.0;
        }, true, 1.0);
        assertThat(evaluator.evaluate(population)).isEqualTo(3);
        MeasureEngine measure = measure(0);
        measure.update(population, 3L);
        assertThat(measure.getAverage()).isEqualTo(-16.0 / 3.0);
        assertThat(measure.getOnline()).isEqualTo(-16.0 / 3.0);
        assertThat(measure.getOffline()).isEqualTo(-6.0);
        assertThat(measure.getWorst()).isEqualTo(-4.0);
        assertThat(calls).hasValue(3);
        assertThat(population.get(0).getRawFitness()).isEqualTo(-8.0);
        assertThat(population.get(1).getRawFitness()).isEqualTo(-8.0);
        assertThat(population.get(2).getRawFitness()).isEqualTo(-4.0);
        assertThat(population.get(0).getFitness()).isEqualTo(-6.0);
        assertThat(population.get(1).getFitness()).isEqualTo(-6.0);
        assertThat(population.get(2).getFitness()).isEqualTo(-4.0);
        assertThat(population.get(0).getGene()).containsExactly((byte) 0);
        assertThat(population.get(1).getGene()).containsExactly((byte) 0);
        assertThat(population.get(2).getGene()).containsExactly((byte) 1);
        assertThat(population.getAll()).allSatisfy(individual -> assertThat(individual.needsEvaluation()).isFalse());
    }

    /**
     * Changes a member score after observing the population and requires published average, online, offline and worst metrics to remain cached.
     */
    @Test
    void cachedMeasurementsDoNotTrackLaterPopulationEditsUntilAnotherObservation() {
        Population population = population(2.0, 4.0);
        MeasureEngine measure = measure(0);
        measure.update(population, 2L);
        population.get(0).setFitness(100.0);
        assertThat(measure.getAverage()).isEqualTo(3.0);
        assertThat(measure.getOnline()).isEqualTo(3.0);
        assertThat(measure.getOffline()).isEqualTo(2.0);
        assertThat(measure.getWorst()).isEqualTo(4.0);
        measure.update(population, 2L);
        assertThat(measure.getAverage()).isEqualTo(52.0);
        assertThat(measure.getOnline()).isEqualTo(27.5);
        assertThat(measure.getOffline()).isEqualTo(3.0);
        assertThat(measure.getWorst()).isEqualTo(100.0);
        assertThat(measure.getTrials()).isEqualTo(2L);
        assertThat(measure.getGeneration()).isEqualTo(2);
    }

    /**
     * Compares an engine exposed to invalid updates with an untouched reference; verifies metrics and subsequent rolling history are not corrupted.
     */
    @Test
    void rejectedObservationsLeaveAllPublishedMetricsAndTheRollingHistoryUnchanged() {
        MeasureEngine actual = measure(2);
        MeasureEngine reference = measure(2);
        actual.update(population(-8.0, -6.0), 2L);
        reference.update(population(-8.0, -6.0), 2L);
        Population nullIndividual = PopulationFactory.create(1, 8);
        nullIndividual.set(0, null);
        List<Runnable> rejected = List.of(
                () -> actual.update(null, 9L),
                () -> actual.update(PopulationFactory.create(0, 8), 9L),
                () -> actual.update(nullIndividual, 9L),
                () -> actual.update(population(-4.0, Double.NaN), 9L),
                () -> actual.update(population(-Double.MAX_VALUE, Double.MAX_VALUE), 9L),
                () -> actual.update(population(-4.0, -2.0), 1L));
        for (Runnable observation : rejected) {
            assertThatThrownBy(observation::run).isInstanceOf(IllegalArgumentException.class);
            assertSameMetrics(actual, reference);
        }
        actual.update(population(-4.0, -2.0), 9L);
        reference.update(population(-4.0, -2.0), 9L);
        assertSameMetrics(actual, reference);
        actual.update(population(-12.0, -10.0), 9L);
        reference.update(population(-12.0, -10.0), 9L);
        assertSameMetrics(actual, reference);
        assertThat(actual.getWorst()).isEqualTo(-2.0);
    }

    /**
     * Compares engines with observation-output flags disabled and enabled; checks both compute identical metrics.
     */
    @Test
    void onlineAndOfflineOutputFlagsDoNotDisableTheirComputation() {
        MeasureEngine hidden = new MeasureEngine(0.0, 0, false, false, false);
        MeasureEngine selected = new MeasureEngine(0.0, 0, false, true, true);
        for (MeasureEngine measure : List.of(hidden, selected)) {
            measure.update(population(-8.0, -4.0), 2L);
            measure.update(population(2.0, 4.0, 6.0), 102L);
        }
        assertSameMetrics(hidden, selected);
        assertThat(hidden.getOnline()).isEqualTo(-1.0);
        assertThat(hidden.getOffline()).isEqualTo(-3.0);
    }

    /**
     * Creates a legacy engine with the requested history window and optional output disabled.
     * @param window number of observations retained, zero for historical maximum
     * @return fixture engine
     */
    private static MeasureEngine measure(int window) {
        return new MeasureEngine(0.0, window, false, false, false);
    }

    /**
     * Constructs a population with matching raw and adjusted scores and clean evaluation flags.
     * @param scores scores in slot order
     * @return test population
     */
    private static Population population(double... scores) {
        Population population = PopulationFactory.create(scores.length, 8);
        for (int index = 0; index < scores.length; index++) {
            population.get(index).setFitness(scores[index]);
            population.get(index).setRawFitness(scores[index]);
            population.get(index).setNeedsEvaluation(false);
        }
        return population;
    }

    /**
     * Compares published observation metrics of two engines, including cumulative trials and generation state.
     * @param actual engine under test
     * @param expected reference engine
     */
    private static void assertSameMetrics(MeasureEngine actual, MeasureEngine expected) {
        assertThat(actual.getAverage()).isEqualTo(expected.getAverage());
        assertThat(actual.getOnline()).isEqualTo(expected.getOnline());
        assertThat(actual.getOffline()).isEqualTo(expected.getOffline());
        assertThat(actual.getWorst()).isEqualTo(expected.getWorst());
        assertThat(actual.getTrials()).isEqualTo(expected.getTrials());
        assertThat(actual.getGeneration()).isEqualTo(expected.getGeneration());
    }
}
