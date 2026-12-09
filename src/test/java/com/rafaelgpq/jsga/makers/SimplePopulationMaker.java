package com.rafaelgpq.jsga.makers;

import com.natpryce.makeiteasy.Instantiator;
import com.natpryce.makeiteasy.Maker;
import com.natpryce.makeiteasy.Property;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import com.rafaelgpq.jsga.model.SimplePopulation;

import java.util.List;
import java.util.stream.Collectors;

import static com.natpryce.makeiteasy.MakeItEasy.a;
import static com.natpryce.makeiteasy.MakeItEasy.with;

/**
 * Make-it-easy fixture factory for SimplePopulation; supplies a caller-selected member list rather than running initialization or evaluation.
 */
public class SimplePopulationMaker {
    /**
     * Property key used to inject the fixture individual list.
     */
    private static final Property<SimplePopulation, List<? extends Individual>> INDIVIDUALS = Property.newProperty();

    /**
     * Creates a SimplePopulation and assigns the supplied member list through its setter; the fallback is null.
     */
    public static final Instantiator<SimplePopulation> INSTANTIATOR = lookup -> {
        SimplePopulation population = new SimplePopulation();
        population.setIndividuals((List<Individual>) lookup.valueOf(INDIVIDUALS, (List<Individual>) null));
        return population;
    };

    /**
     * Reusable maker based on the list-injecting instantiator.
     */
    public static final Maker<SimplePopulation> VALID_SIMPLE_POPULATION = a(INSTANTIATOR);

    /**
     * Prevents instantiation of this static fixture utility.
     */
    private SimplePopulationMaker() {}

    /**
     * Constructs a population using the given SimpleIndividual list.
     * @param individuals members supplied to the maker
     * @return fixture population
     */
    public static SimplePopulation makeSimplePopulation(final List<SimpleIndividual> individuals) {
        return VALID_SIMPLE_POPULATION.but(with(INDIVIDUALS, individuals)).make();
    }

    /**
     * Converts each supplied packed genome to a SimpleIndividual using the individual maker, then wraps the resulting list.
     * @param genes ordered packed-genome fixtures
     * @return population fixture
     */
    public static Population createPopulationWithGenes(List<byte[]> genes) {
        List<SimpleIndividual> individuals = genes.stream()
                .map(SimpleIndividualMaker::buildSimpleIndividualByByteArray)
                .collect(Collectors.toList());
        return SimplePopulationMaker.makeSimplePopulation(individuals);
    }
}
