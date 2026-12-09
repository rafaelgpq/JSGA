package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.Individual;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Simple descriptive statistics over cached packed-population values. Genotype dominance measures complete byte-array equality, while sigma measures population fitness dispersion. These are different from per-locus convergence and sample-standard-deviation statistics in other JSGA components.
 */
public class MeasureUtils {

    /**
     * Counts complete packed byte-array patterns and divides the largest count by population size. For a nonempty population the minimum possible value is 1/N and a uniform genotype population has value one. An empty population produces NaN (zero divided by zero). Padding bytes are included in genotype equality.
     * @param population population whose genome arrays are inspected
     * @return fraction occupied by the most common packed genotype, or NaN for an empty population
     */
    public static double calculateGeneticBias(Population population) {
        Map<String, Long> genotypeCounts = population.getAll().stream()
                .collect(Collectors.groupingBy(ind -> Arrays.toString(ind.getGene()), Collectors.counting()));

        long maxCount = genotypeCounts.values().stream().max(Long::compareTo).orElse(0L);
        return (double) maxCount / population.size();
    }

    /**
     * Computes the square root of the mean squared deviation from the arithmetic mean of cached fitness values, dividing by N rather than N-1. Returns zero for an empty population. Does not reevaluate individuals or reject nonfinite values; ordinary double arithmetic can propagate NaN or overflow.
     * @param population population whose cached fitness is inspected
     * @return population standard deviation, or zero for an empty population
     */
    public static double calculateSigma(Population population) {
        List<Individual> individuals = population.getAll();

        if (individuals.isEmpty()) {
            return 0.0;  // Avoid division by zero
        }

        double mean = individuals.stream()
                .mapToDouble(Individual::getFitness)
                .average()
                .orElse(0.0);

        double variance = individuals.stream()
                .mapToDouble(i -> Math.pow(i.getFitness() - mean, 2))
                .average()
                .orElse(0.0);

        return Math.sqrt(variance);
    }
}
