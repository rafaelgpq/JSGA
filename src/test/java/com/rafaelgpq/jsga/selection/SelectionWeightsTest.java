package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests normalization, extreme-score stability and bit-for-bit compatibility of packed minimization weights.
 */
class SelectionWeightsTest {

    /**
     * Rejects null, empty and null-member populations with the corresponding input or finite-fitness diagnostic.
     */
    @Test
    void validatesSourcePopulationAndFitness() {
        assertThatThrownBy(() -> SelectionWeights.forMinimization(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be null");
        assertThatThrownBy(() -> SelectionWeights.forMinimization(PopulationFactory.create(0, 8)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
        Population withNullIndividual = PopulationFactory.create(1, 8);
        withNullIndividual.set(0, null);
        assertThatThrownBy(() -> SelectionWeights.forMinimization(withNullIndividual))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
    }

    /**
     * Requires uniform weights for zero and tied scores; at opposite finite double extremes requires strict ordering, finite values and total probability within 1e-12 of one.
     */
    @Test
    void producesNormalizedWeightsForZeroTiedAndExtremeFitnessValues() {
        Population zeroFitness = populationWithFitness(0.0, 0.0);
        assertThat(SelectionWeights.forMinimization(zeroFitness)).containsExactly(0.5, 0.5);

        Population tiedFitness = populationWithFitness(-3.0, -3.0, -3.0);
        assertThat(SelectionWeights.forMinimization(tiedFitness)).containsExactly(1.0 / 3.0,
                1.0 / 3.0, 1.0 / 3.0);

        Population extremeFitness = populationWithFitness(-Double.MAX_VALUE, 0.0, Double.MAX_VALUE);
        double[] weights = SelectionWeights.forMinimization(extremeFitness);
        assertThat(weights[0]).isGreaterThan(weights[1]);
        assertThat(weights[1]).isGreaterThan(weights[2]);
        assertThat(java.util.Arrays.stream(weights).allMatch(Double::isFinite)).isTrue();
        assertThat(weights[0] + weights[1] + weights[2]).isCloseTo(1.0,
                org.assertj.core.data.Offset.offset(1e-12));
    }

    /**
     * Compares the raw IEEE 754 weight bits for scores -50, -20 and -10 against the frozen oracle; checks both stored fitness fields are unchanged.
     */
    @Test
    void preservesLegacyMinimizationBitsAndFitnessFields() {
        double[] fitness = {-50.0, -20.0, -10.0};
        Population population = PopulationFactory.create(fitness.length, 8);
        for (int i = 0; i < fitness.length; i++) {
            population.get(i).setFitness(fitness[i]);
            population.get(i).setRawFitness(fitness[i] + 100.0);
        }

        double[] weights = SelectionWeights.forMinimization(population);

        long[] expectedBits = {4605380978949059121L, 4596373779694339745L, 4425954050701863993L};
        assertThat(weights).hasSize(expectedBits.length);
        for (int i = 0; i < weights.length; i++) {
            assertThat(Double.doubleToRawLongBits(weights[i])).isEqualTo(expectedBits[i]);
            assertThat(population.get(i).getFitness()).isEqualTo(fitness[i]);
            assertThat(population.get(i).getRawFitness()).isEqualTo(fitness[i] + 100.0);
        }
    }

    /**
     * Builds an eight-bit population and sets adjusted fitness by slot, without invoking an evaluator.
     * @param values adjusted fitness scores
     * @return test population
     */
    private static Population populationWithFitness(double... values) {
        Population population = PopulationFactory.create(values.length, 8);
        for (int i = 0; i < values.length; i++) {
            population.get(i).setFitness(values[i]);
        }
        return population;
    }
}
