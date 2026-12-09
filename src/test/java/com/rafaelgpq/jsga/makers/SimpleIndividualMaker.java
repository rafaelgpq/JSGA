package com.rafaelgpq.jsga.makers;

import com.natpryce.makeiteasy.Instantiator;
import com.natpryce.makeiteasy.Maker;
import com.natpryce.makeiteasy.Property;
import com.rafaelgpq.jsga.model.SimpleIndividual;

import static com.natpryce.makeiteasy.MakeItEasy.a;
import static com.natpryce.makeiteasy.MakeItEasy.with;

/**
 * Fixture builder for packed individuals using Make-it-easy property overrides; it does not perform objective evaluation or validate arbitrary genome strings.
 */
public class SimpleIndividualMaker {
    /**
     * Property key supplying the packed genome bytes.
     */
    private static final Property<SimpleIndividual, byte[]> GENE = Property.newProperty();
    /**
     * Property key supplying the logical genome width.
     */
    private static final Property<SimpleIndividual, Integer> GENE_LENGTH = Property.newProperty();
    /**
     * Property key supplying the stored fitness.
     */
    private static final Property<SimpleIndividual, Double> FITNESS = Property.newProperty();
    /**
     * Property key supplying the dirty evaluation flag.
     */
    private static final Property<SimpleIndividual, Boolean> NEEDS_EVALUATION = Property.newProperty();

    /**
     * Instantiates a SimpleIndividual from the four supplied properties; unspecified properties fall back to null and may fail during assignment.
     */
    public static final Instantiator<SimpleIndividual> INSTANTIATOR = lookup -> {
        SimpleIndividual individual = new SimpleIndividual();
        individual.setGene(lookup.valueOf(GENE, (byte[]) null));
        individual.setGeneLength(lookup.valueOf(GENE_LENGTH, (Integer) null));
        individual.setFitness(lookup.valueOf(FITNESS, (Double) null));
        individual.setNeedsEvaluation(lookup.valueOf(NEEDS_EVALUATION, (Boolean) null));
        return individual;
    };

    /**
     * Reusable maker backed by the property-injecting instantiator.
     */
    public static final Maker<SimpleIndividual> VALID_SIMPLE_INDIVIDUAL = a(INSTANTIATOR);

    /**
     * Prevents construction of this static fixture utility.
     */
    private SimpleIndividualMaker() {}

    /**
     * Packs the chromosome into a single byte, supplies its character count as logical width and marks the fixture clean with the supplied fitness. Intended for short binary fixtures.
     * @param chromosome binary characters in low-bit-first order
     * @param fitness cached fitness
     * @return constructed test individual
     */
    public static SimpleIndividual makeSimpleIndividual(String chromosome, double fitness) {
        return VALID_SIMPLE_INDIVIDUAL.but(
                with(GENE, toByteArray(chromosome)),
                with(GENE_LENGTH, chromosome.length()),
                with(FITNESS, fitness),
                with(NEEDS_EVALUATION, false)
        ).make();
    }

    /**
     * Sets bit i for each character equal to 1 and returns a single byte; other characters are ignored and widths beyond eight are not supported by this fixture.
     * @param binaryString short binary fixture
     * @return one packed byte
     */
    private static byte[] toByteArray(String binaryString) {
        byte result = 0;
        for (int i = 0; i < binaryString.length(); i++) {
            if (binaryString.charAt(i) == '1') {
                result |= (1 << i);
            }
        }
        return new byte[] { result };
    }

    /**
     * Constructs a byte-aligned clean individual with zero cached fitness, using the supplied byte array.
     * @param gene packed fixture bytes
     * @return test individual
     */
    public static SimpleIndividual buildSimpleIndividualByByteArray(byte[] gene) {
        return SimpleIndividualMaker.VALID_SIMPLE_INDIVIDUAL
                .but(with(GENE, gene),
                        with(GENE_LENGTH, gene.length * 8),
                        with(FITNESS, 0.0),
                        with(NEEDS_EVALUATION, false)
                ).make();
    }
}