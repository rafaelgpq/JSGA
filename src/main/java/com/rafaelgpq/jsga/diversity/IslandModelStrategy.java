package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Legacy transient island partition-and-migration hook. Each application clones and partitions one population by slot modulo island count, optionally migrates best cached-fitness members around a directed ring, and merges in island order. No separate persistent island populations, independent RNG streams or within-island evolution are established by this hook; use the persistent island runner for those capabilities.
 */
public class IslandModelStrategy implements DiversityStrategy {
    /**
     * Number of transient partitions; partitions may be empty when this exceeds population size.
     */
    private final int numIslands;
    /**
     * Positive interval in generations; generation zero is treated as the first completed generation for scheduling.
     */
    private final int migrationInterval;
    /**
     * Maximum outgoing and incoming count per edge; actual count is limited by source and destination sizes.
     */
    private final int migrationSize;
    /**
     * Positive logical genome length required for all members.
     */
    private final int geneLength;
    /**
     * Exact total population size required on application.
     */
    private final int populationSize;

    /**
     * Configures a transient ring migration policy.
     * @param numIslands positive partition count
     * @param migrationInterval positive migration interval
     * @param migrationSize nonnegative requested count, no greater than total population size
     * @param geneLength positive logical genome length
     * @param popSize positive total population size
     * @throws IllegalArgumentException for invalid settings
     */
    public IslandModelStrategy(int numIslands, int migrationInterval, int migrationSize, int geneLength, int popSize) {
        if (numIslands <= 0 || migrationInterval <= 0 || migrationSize < 0
                || geneLength <= 0 || popSize <= 0) {
            throw new IllegalArgumentException("Island settings must have positive sizes and a non-negative migration size.");
        }
        if (migrationSize > popSize) {
            throw new IllegalArgumentException("Migration size must not exceed population size.");
        }
        this.numIslands = numIslands;
        this.migrationInterval = migrationInterval;
        this.migrationSize = migrationSize;
        this.geneLength = geneLength;
        this.populationSize = popSize;
    }

    /**
     * Validates the population and generation, clones members into round-robin partitions, optionally migrates when generation plus one is divisible by the interval, then flattens partitions in island order. This can reorder slots even when migration is disabled. Finite current fitness is required but no objective is called.
     * @param nextGen population to replace with cloned, merged members
     * @param generation nonnegative zero-based generation index
     * @throws NullPointerException for null population
     * @throws IllegalArgumentException for invalid generation, size or member state
     * @throws IllegalStateException if the merge changes total size
     */
    @Override
    public void apply(Population nextGen, int generation) {
        Objects.requireNonNull(nextGen, "Population must not be null.");
        if (generation < 0) {
            throw new IllegalArgumentException("Generation must not be negative.");
        }
        if (nextGen.size() != populationSize) {
            throw new IllegalArgumentException("Population size does not match the configured island model.");
        }

        List<List<Individual>> islands = new ArrayList<>(numIslands);
        for (int i = 0; i < numIslands; i++) {
            islands.add(new ArrayList<>());
        }
        for (int i = 0; i < populationSize; i++) {
            Individual individual = nextGen.get(i);
            if (individual == null || individual.getGeneLength() != geneLength
                    || individual.getGene() == null
                    || individual.getGene().length != (geneLength + 7) / 8
                    || !Double.isFinite(individual.getFitness())) {
                throw new IllegalArgumentException("Population individual at index " + i + " is invalid.");
            }
            islands.get(i % numIslands).add(individual.clone());
        }

        if ((generation + 1) % migrationInterval == 0 && migrationSize > 0 && numIslands > 1) {
            migrate(islands);
        }

        List<Individual> merged = new ArrayList<>(populationSize);
        for (List<Individual> island : islands) {
            merged.addAll(island);
        }
        if (merged.size() != populationSize) {
            throw new IllegalStateException("Island partitioning changed the population size.");
        }
        nextGen.setIndividuals(merged);
    }

    /**
     * Snapshots the best outgoing candidates of every partition before modifying destinations. Each source sends to the next island modulo island count; incoming clones replace worst cached-fitness destination slots, without requiring improvement. Sorting is stable for equal comparator scores. Empty partitions yield zero migration along affected edges.
     * @param islands mutable transient partitions
     */
    private void migrate(List<List<Individual>> islands) {
        List<List<Individual>> migrants = new ArrayList<>(numIslands);
        for (List<Individual> island : islands) {
            List<Individual> best = new ArrayList<>(island);
            best.sort(Comparator.comparingDouble(Individual::getFitness));
            migrants.add(new ArrayList<>(best.subList(0, Math.min(migrationSize, best.size()))));
        }

        for (int sourceIndex = 0; sourceIndex < numIslands; sourceIndex++) {
            List<Individual> destination = islands.get((sourceIndex + 1) % numIslands);
            List<Integer> worstIndices = new ArrayList<>(destination.size());
            for (int i = 0; i < destination.size(); i++) {
                worstIndices.add(i);
            }
            worstIndices.sort((left, right) -> Double.compare(
                    destination.get(right).getFitness(), destination.get(left).getFitness()));
            List<Individual> incoming = migrants.get(sourceIndex);
            int count = Math.min(incoming.size(), worstIndices.size());
            for (int i = 0; i < count; i++) {
                destination.set(worstIndices.get(i), incoming.get(i).clone());
            }
        }
    }
}
