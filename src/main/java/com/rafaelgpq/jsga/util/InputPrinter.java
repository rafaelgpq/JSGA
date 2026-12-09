package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.config.Constants;
import com.rafaelgpq.jsga.config.FlagConfigurator;
import com.rafaelgpq.jsga.problem.ProblemFactory;

import java.util.Locale;

/**
 * Console summary of selected packed-simulator properties and defaults. Uses root locale for numerical formatting and does not enumerate every accepted property.
 */
public class InputPrinter {

    /**
     * Prints the configured problem, population, genome length, initialization, generation limit, selection, variation rates, elitism, seed, trial/stagnation limits and DPE enable flag. Does not change configuration.
     * @param config property accessor for the run
     */
    public static void printConfiguration(FlagConfigurator config) {
        System.out.println("\n====== GA CONFIGURATION ======");
        System.out.printf(Locale.ROOT, "      Problem = %s%n",
                config.getString("problem", ProblemFactory.DEFAULT_PROBLEM));
        System.out.printf(Locale.ROOT, "  Population Size = %d%n", config.getInt("population.size", Constants.DEFAULT_POPSIZE));
        System.out.printf(Locale.ROOT, "     Gene Length = %d%n", config.getInt("gene.length", Constants.DEFAULT_LENGTH));
        System.out.printf(Locale.ROOT, " Initialization  = %s%n",
                config.getString("initialization.type", Constants.DEFAULT_INITIALIZATION_TYPE));
        System.out.printf(Locale.ROOT, " Maximum Gens    = %d%n",
                config.getInt("max.generations", Constants.DEFAULT_MAX_GENERATIONS));
        System.out.printf(Locale.ROOT, "   Selection     = %s%n",
                config.getString("selection.type", Constants.DEFAULT_SELECTION_TYPE));
        System.out.printf(Locale.ROOT, "   Gap Size      = %.4f%n",
                config.getDouble("gap.size", Constants.DEFAULT_GAP_SIZE));
        System.out.printf(Locale.ROOT, " Crossover       = %s (rate %.4f)%n",
                config.getString("crossover.type", Constants.DEFAULT_CROSSOVER_TYPE),
                config.getDouble("crossover.rate", Constants.DEFAULT_CROSSOVER_RATE));
        System.out.printf(Locale.ROOT, " Mutation        = %s (rate %.4f)%n",
                config.getString("mutation.type", Constants.DEFAULT_MUTATION_TYPE),
                config.getDouble("mutation.rate", Constants.DEFAULT_MUTATION_RATE));
        System.out.printf(Locale.ROOT, " Elitism         = %s%n",
                config.getBoolean("elitism.enabled", Constants.DEFAULT_ELITISM_ENABLED));
        System.out.printf(Locale.ROOT, " Random Seed     = %d%n", config.getLong("seed", Constants.DEFAULT_SEED));
        System.out.printf(Locale.ROOT, " Trial Limit     = %d%n",
                config.getLong("termination.trial_limit", Constants.DEFAULT_TRIAL_LIMIT));
        System.out.printf(Locale.ROOT, " Stagnation Limit = %d generations%n",
                config.getInt("termination.stagnation.generations", Constants.DEFAULT_STAGNATION_GENERATIONS));
        System.out.printf(Locale.ROOT, " DPE Enabled     = %s%n", config.getBoolean("dpe.enabled", false));
    }
}
