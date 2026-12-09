package com.rafaelgpq.jsga.elitism;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression checks for minimization-based elite preservation, duplicate-genome handling and disabled behavior.
 */
@ResourceLock(Resources.SYSTEM_OUT)
class ElitismHandlerTest {

    /**
     * Uses parent fitnesses 10 and -3 and child fitnesses -1 and 7. Checks that the worst child receives the genome and fitness of the second parent as a distinct, clean individual.
     */
    @Test
    void preservesLowestFitnessIndividualRegardlessOfItsPositionAndReplacesWorstChild() {
        Population parents = PopulationFactory.create(2, 8);
        setIndividual(parents.get(0), 4, 10.0);
        setIndividual(parents.get(1), 9, -3.0);
        Population children = PopulationFactory.create(2, 8);
        setIndividual(children.get(0), 1, -1.0);
        setIndividual(children.get(1), 2, 7.0);

        new ElitismHandler(true).apply(parents, children);

        assertThat(children.get(1).getFitness()).isEqualTo(-3.0);
        assertThat(children.get(1).getGene()).containsExactly((byte) 9);
        assertThat(children.get(1).needsEvaluation()).isFalse();
        assertThat(children.get(1)).isNotSameAs(parents.get(1));
    }

    /**
     * Checks a matching elite with equal fitness retains the expected fitness and that a disabled handler leaves an unrelated child's genome and fitness unchanged.
     */
    @Test
    void doesNotReplaceExistingEliteOrModifyPopulationWhenDisabled() {
        Population parents = PopulationFactory.create(1, 8);
        setIndividual(parents.get(0), 9, -3.0);
        Population hasElite = PopulationFactory.create(1, 8);
        setIndividual(hasElite.get(0), 9, -3.0);
        new ElitismHandler(true).apply(parents, hasElite);
        assertThat(hasElite.get(0).getFitness()).isEqualTo(-3.0);

        Population children = PopulationFactory.create(1, 8);
        setIndividual(children.get(0), 1, 1.0);
        new ElitismHandler(false).apply(parents, children);
        assertThat(children.get(0).getGene()).containsExactly((byte) 1);
        assertThat(children.get(0).getFitness()).isEqualTo(1.0);
    }

    /**
     * Supplies the elite genome with worse cached fitness in the child and checks that the old elite value is restored using a distinct individual.
     */
    @Test
    void restoresEliteFitnessWhenMatchingGenomeHasWorseAdjustedFitness() {
        Population parents = PopulationFactory.create(1, 8);
        setIndividual(parents.get(0), 9, -3.0);
        Population children = PopulationFactory.create(1, 8);
        setIndividual(children.get(0), 9, -1.0);

        new ElitismHandler(true).apply(parents, children);

        assertThat(children.get(0).getFitness()).isEqualTo(-3.0);
        assertThat(children.get(0).getGene()).containsExactly((byte) 9);
        assertThat(children.get(0)).isNotSameAs(parents.get(0));
    }

    /**
     * Checks that enabled handling rejects null old and empty old or new populations; verifies disabled handling accepts null arguments without error.
     */
    @Test
    void rejectsNullAndEmptyPopulationsWhenEnabled() {
        ElitismHandler handler = new ElitismHandler(true);
        assertThatThrownBy(() -> handler.apply(null, PopulationFactory.create(1, 8)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> handler.apply(PopulationFactory.create(0, 8), PopulationFactory.create(1, 8)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> handler.apply(PopulationFactory.create(1, 8), PopulationFactory.create(0, 8)))
                .isInstanceOf(IllegalArgumentException.class);

        new ElitismHandler(false).apply(null, null);
    }

    /**
     * Configures a fixture member with one packed byte, cached selection fitness, and a clean evaluation flag.
     * @param individual fixture member
     * @param gene byte value
     * @param fitness cached selection fitness
     */
    private static void setIndividual(Individual individual, int gene, double fitness) {
        individual.setGene(new byte[]{(byte) gene});
        individual.setFitness(fitness);
        individual.setNeedsEvaluation(false);
    }
}
