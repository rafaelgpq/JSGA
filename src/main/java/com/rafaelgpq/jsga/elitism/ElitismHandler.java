package com.rafaelgpq.jsga.elitism;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Preserves a previous generation's minimum-fitness elite in the next packed population. Uses cached selection-facing fitness and full packed-genome equality. Assumes supplied fitness values are valid; this handler does not reevaluate the elite.
 */
public class ElitismHandler {

    /**
     * Whether elite preservation is enabled.
     */
    private final boolean enabled;

    /**
     * Constructs a handler with the chosen policy flag.
     * @param enabled true to preserve the previous elite
     */
    public ElitismHandler(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Reports whether the handler is active.
     * @return configured policy flag
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * When enabled, locates the previous minimum-fitness member. If the first matching packed genome is already present, replaces it only if its cached selection fitness is worse. Otherwise inserts an elite copy in a maximum-fitness slot. Disabled calls return immediately even for null populations.
     * @param oldPopulation previous nonempty population
     * @param newPopulation next nonempty population, modified in place when necessary
     * @throws NullPointerException if an enabled call receives a null population
     * @throws IllegalArgumentException if an enabled call receives an empty population
     */
    public void apply(Population oldPopulation, Population newPopulation) {
        if (!enabled) return;
        Objects.requireNonNull(oldPopulation, "Old population must not be null.");
        Objects.requireNonNull(newPopulation, "New population must not be null.");
        if (oldPopulation.size() == 0 || newPopulation.size() == 0) {
            throw new IllegalArgumentException("Elitism requires non-empty old and new populations.");
        }

        Individual elite = oldPopulation.getBestIndividual();
        byte[] eliteGene = elite.getGene();

        int matchingEliteIndex = -1;
        for (int i = 0; i < newPopulation.size(); i++) {
            if (Arrays.equals(newPopulation.get(i).getGene(), eliteGene)) {
                matchingEliteIndex = i;
                break;
            }
        }

        if (matchingEliteIndex >= 0) {
            if (newPopulation.get(matchingEliteIndex).getFitness() > elite.getFitness()) {
                newPopulation.set(matchingEliteIndex, copyElite(elite));
            }
            return;
        }

        int worstIndex = IntStream.range(0, newPopulation.size())
                .boxed().max(Comparator.comparingDouble(index -> newPopulation.get(index).getFitness()))
                .orElseThrow(() -> new IllegalStateException("New population is unexpectedly empty."));
        newPopulation.set(worstIndex, copyElite(elite));
        System.out.printf(Locale.ROOT, "[Elitist] Injected elite individual with fitness: %e\n", elite.getFitness());
    }

    /**
     * Copies the elite and detaches its packed genome; explicitly marks the copy as already evaluated.
     * @param elite previous member with valid cached fitness
     * @return elite copy for insertion into the next population
     */
    private Individual copyElite(Individual elite) {
        Individual eliteCopy = elite.clone();
        eliteCopy.setGene(Arrays.copyOf(elite.getGene(), elite.getGene().length));
        eliteCopy.setNeedsEvaluation(false);
        return eliteCopy;
    }
}
