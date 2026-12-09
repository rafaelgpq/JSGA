package com.rafaelgpq.jsga.init;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.util.EncodeUtils;
import com.rafaelgpq.jsga.util.GeneStringParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Initializes packed genomes from a cyclic list of binary strings. Useful for deterministic fixtures and controlled initial populations; no random numbers are consumed. All supplied string lengths are checked before any member is changed.
 */
public class ManualInitializer implements PopulationInitializer {

    /**
     * Private copy of the supplied binary strings, in cycling order.
     */
    private final List<String> geneStrings;

    /**
     * Copies and validates a nonempty list of binary strings. Length agreement with the population is checked during initialization.
     * @param geneStrings binary strings used in order, repeating as necessary
     * @throws IllegalArgumentException if the list is null or empty, or contains a null or malformed binary string
     */
    public ManualInitializer(List<String> geneStrings) {
        if (geneStrings == null || geneStrings.isEmpty()) {
            throw new IllegalArgumentException("At least one gene string is required.");
        }
        this.geneStrings = new ArrayList<>(geneStrings);
        for (String geneString : this.geneStrings) {
            if (geneString == null || !GeneStringParser.isValidGeneString(geneString)) {
                throw new IllegalArgumentException("[ManualInitializer] Invalid gene string: " + geneString);
            }
        }
    }

    /**
     * Packs each selected string into the destination member's genome and marks that member dirty. Uses the first member's logical length for all strings; assumes a consistently allocated population.
     * @param population nonempty allocated population
     * @throws IllegalArgumentException if the population is null or empty, its first logical length is not positive, or any configured string has a different length
     */
    @Override
    public void initialize(Population population) {
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        if (population.size() == 0) {
            throw new IllegalArgumentException("Cannot initialize an empty population.");
        }
        int geneLength = population.get(0).getGeneLength();
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Gene length must be greater than zero.");
        }
        int full = geneLength / 8;
        int slop = geneLength % 8;

        for (String gene : geneStrings) {
            if (gene.length() != geneLength) {
                throw new IllegalArgumentException("[ManualInitializer] Expected gene length " + geneLength
                        + " but got " + gene.length() + ": " + gene);
            }
        }

        for (int i = 0; i < population.size(); i++) {
            String binary = geneStrings.get(i % geneStrings.size());

            boolean[] unpacked = GeneStringParser.parseBinaryString(binary);
            byte[] packed = EncodeUtils.pack(unpacked, full, slop);

            Individual individual = population.get(i);
            individual.setGene(packed);
            individual.setNeedsEvaluation(true);
        }
    }
}
