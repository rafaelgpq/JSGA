package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GaussianMutationRngTest {

    @Test
    void gaussianCallOrderAndThresholdEqualityMatchTheContract() {
        Individual parent = individual(5, new byte[]{0});
        RecordingGaussianRandom random = new RecordingGaussianRandom(
                new double[]{0.0, 0.5, -0.5, 1.0, -2.0}, new double[]{0.39, 0.4});

        Individual mutated = new GaussianMutation(0.4, 5, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x08);
        assertThat(random.events()).containsExactly("G", "G", "G", "G", "D", "G", "D");
        assertThat(random.gaussianConsumption()).isEqualTo(5);
        random.assertDoubleConsumption(2);
        random.assertIntConsumption(0);
        assertThat(mutated.needsEvaluation()).isTrue();
        assertThat(parent.getGene()).containsExactly((byte) 0);
    }

    @Test
    void zeroRateConsumesNoRandomnessAndKeepsCleanParentUnchanged() {
        Individual parent = individual(5, new byte[]{0x03});
        RecordingGaussianRandom random = new RecordingGaussianRandom(new double[0], new double[0]);

        Individual mutated = new GaussianMutation(0.0, 5, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x03);
        assertThat(mutated.needsEvaluation()).isFalse();
        assertThat(random.events()).isEmpty();
    }

    @Test
    void allPerturbationsAtOrBelowThresholdConsumeGaussiansOnly() {
        Individual parent = individual(5, new byte[]{0});
        RecordingGaussianRandom random = new RecordingGaussianRandom(
                new double[]{0.5, -0.5, 0.0, 0.49, -0.49}, new double[0]);

        Individual mutated = new GaussianMutation(0.9, 5, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0);
        assertThat(random.events()).containsExactly("G", "G", "G", "G", "G");
        assertThat(mutated.needsEvaluation()).isFalse();
    }

    @Test
    void rateOneRetainsConditionalDoubleDraws() {
        Individual parent = individual(3, new byte[]{0});
        RecordingGaussianRandom random = new RecordingGaussianRandom(
                new double[]{1.0, 0.0, -1.0}, new double[]{0.999, 0.999});

        Individual mutated = new GaussianMutation(1.0, 3, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x05);
        assertThat(random.events()).containsExactly("G", "D", "G", "G", "D");
        random.assertDoubleConsumption(2);
    }

    @Test
    void dirtyParentWithoutPerturbationKeepsGeneAndState() {
        Individual parent = individual(5, new byte[]{0x1f});
        parent.setNeedsEvaluation(true);
        RecordingGaussianRandom random = new RecordingGaussianRandom(
                new double[]{0.0, 0.0, 0.0, 0.0, 0.0}, new double[0]);

        Individual mutated = new GaussianMutation(0.5, 5, random).mutate(parent);

        assertThat(mutated.getGene()).containsExactly((byte) 0x1f);
        assertThat(mutated.needsEvaluation()).isTrue();
        assertThat(parent.needsEvaluation()).isTrue();
    }

    @Test
    void invalidInputsRejectBeforeAnyDrawAndNullRandomIsRejected() {
        RecordingGaussianRandom random = new RecordingGaussianRandom(new double[0], new double[0]);
        Individual parent = individual(5, new byte[]{0});

        assertThatThrownBy(() -> new GaussianMutation(0.5, 5, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GaussianMutation(-0.1, 5, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GaussianMutation(Double.NaN, 5, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GaussianMutation(0.5, 0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GaussianMutation(0.5, 7, random).mutate(parent))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(random.events()).isEmpty();
    }

    /**
     * Records Gaussian and probability draws in call order and fails clearly when a script is exhausted.
     */
    static final class RecordingGaussianRandom extends ScriptedRandomGenerator {
        private final double[] gaussians;
        private final List<String> events = new ArrayList<>();
        private int gaussianIndex;

        RecordingGaussianRandom(double[] gaussians, double[] doubles) {
            super(doubles);
            this.gaussians = gaussians.clone();
        }

        @Override
        public double nextGaussian() {
            if (gaussianIndex >= gaussians.length) {
                throw new IllegalStateException("Gaussian script exhausted at call #" + (gaussianIndex + 1));
            }
            events.add("G");
            return gaussians[gaussianIndex++];
        }

        @Override
        public double nextDouble() {
            events.add("D");
            return super.nextDouble();
        }

        List<String> events() {
            return List.copyOf(events);
        }

        int gaussianConsumption() {
            return gaussianIndex;
        }
    }

    private static Individual individual(int geneLength, byte[] gene) {
        Individual individual = PopulationFactory.create(1, geneLength).get(0);
        individual.setGene(gene);
        individual.setFitness(-2.0);
        individual.setNeedsEvaluation(false);
        return individual;
    }
}
