package com.rafaelgpq.jsga.init;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.DebugUtils;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression checks for cyclic manual initialization, validation and protection against partial updates on string-length failure.
 */
class ManualInitializerTest {

    /**
     * Initializes three five-bit members with two alternating strings and checks the exact cyclic result and first member's dirty flag.
     */
    @Test
    void initializesConfiguredGenes() {
        Population population = PopulationFactory.create(3, 5);

        new ManualInitializer(List.of("10101", "01010")).initialize(population);

        assertThat(DebugUtils.toBinaryString(population.get(0).getGene(), 5)).isEqualTo("10101");
        assertThat(DebugUtils.toBinaryString(population.get(1).getGene(), 5)).isEqualTo("01010");
        assertThat(DebugUtils.toBinaryString(population.get(2).getGene(), 5)).isEqualTo("10101");
        assertThat(population.get(0).needsEvaluation()).isTrue();
    }

    /**
     * Checks that an empty string list is rejected and a three-bit string cannot initialize a five-bit population.
     */
    @Test
    void rejectsAnEmptyGeneListAndMismatchedPopulationLength() {
        assertThatThrownBy(() -> new ManualInitializer(Collections.emptyList()))
                .isInstanceOf(IllegalArgumentException.class);

        Population population = PopulationFactory.create(1, 5);
        assertThatThrownBy(() -> new ManualInitializer(List.of("101")).initialize(population))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Expected gene length 5");
    }

    /**
     * Checks null lists and nonbinary strings are rejected. Supplies one valid-length and one short string and checks that failure leaves the first member's original genome unchanged.
     */
    @Test
    void rejectsNullAndMalformedGenesAndDoesNotPartiallyModifyPopulation() {
        assertThatThrownBy(() -> new ManualInitializer(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ManualInitializer(List.of("10x01")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid gene");

        Population population = PopulationFactory.create(2, 5);
        String firstBefore = DebugUtils.toBinaryString(population.get(0).getGene(), 5);
        assertThatThrownBy(() -> new ManualInitializer(List.of("11111", "101"))
                .initialize(population))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Expected gene length 5");
        assertThat(DebugUtils.toBinaryString(population.get(0).getGene(), 5)).isEqualTo(firstBefore);
    }

    /**
     * Checks null and zero-member destinations are rejected with diagnostic messages.
     */
    @Test
    void rejectsNullAndEmptyPopulations() {
        ManualInitializer initializer = new ManualInitializer(List.of("10101"));
        assertThatThrownBy(() -> initializer.initialize(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population");
        assertThatThrownBy(() -> initializer.initialize(PopulationFactory.create(0, 5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty population");
    }
}
