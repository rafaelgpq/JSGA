package com.rafaelgpq.jsga.init;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import com.rafaelgpq.jsga.util.DebugUtils;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression checks for seeded initialization, packed-array dimensions and zeroed padding.
 */
class RandomInitializerTest {

    /**
     * Initializes two eight-member ten-bit populations with seed 17, checks each logical genome matches its counterpart, checks high padding bits of the second byte are zero and confirms dirty flags.
     */
    @Test
    void initializationIsRepeatableAndClearsUnusedPaddingBits() {
        Population first = PopulationFactory.create(8, 10);
        Population second = PopulationFactory.create(8, 10);

        new RandomInitializer(17L).initialize(first);
        new RandomInitializer(17L).initialize(second);

        for (int i = 0; i < first.size(); i++) {
            assertThat(DebugUtils.toBinaryString(first.get(i).getGene(), 10))
                    .isEqualTo(DebugUtils.toBinaryString(second.get(i).getGene(), 10));
            assertThat(first.get(i).getGene()[1] & 0xFC).isZero();
            assertThat(first.get(i).needsEvaluation()).isTrue();
        }
    }

    /**
     * Exercises lengths 1, 7, 8, 9, 16 and 17; checks rounded-up byte counts, exact logical string length and zero padding wherever applicable.
     */
    @Test
    void producesExactlyTheRequestedNumberOfBitsForAlignedAndUnalignedLengths() {
        for (int geneLength : new int[]{1, 7, 8, 9, 16, 17}) {
            Population population = PopulationFactory.create(3, geneLength);
            new RandomInitializer(17L).initialize(population);

            for (int i = 0; i < population.size(); i++) {
                assertThat(population.get(i).getGene()).hasSize((geneLength + 7) / 8);
                assertThat(DebugUtils.toBinaryString(population.get(i).getGene(), geneLength))
                        .hasSize(geneLength);
                int slopBits = geneLength % 8;
                if (slopBits != 0) {
                    int paddingMask = 0xFF << slopBits;
                    assertThat(population.get(i).getGene()[
                            population.get(i).getGene().length - 1] & paddingMask).isZero();
                }
            }
        }
    }

    /**
     * Checks null population and null RNG are rejected, then forces a zero logical length in a member and checks initialization rejects it.
     */
    @Test
    void rejectsNullInputsAndInvalidIndividualGeneLength() {
        RandomInitializer initializer = new RandomInitializer(1L);
        assertThatThrownBy(() -> initializer.initialize(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Population");
        assertThatThrownBy(() -> new RandomInitializer((java.util.Random) null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Random");

        Population invalidPopulation = PopulationFactory.create(1, 1);
        ((SimpleIndividual) invalidPopulation.get(0)).setGeneLength(0);
        assertThatThrownBy(() -> initializer.initialize(invalidPopulation))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Gene length");
    }
}
