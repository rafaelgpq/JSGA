package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.analysis.ConvergenceChecker;
import com.rafaelgpq.jsga.checkpoint.CheckpointState;
import com.rafaelgpq.jsga.checkpoint.CheckpointWriter;
import com.rafaelgpq.jsga.config.Constants;
import com.rafaelgpq.jsga.config.FlagConfigurator;
import com.rafaelgpq.jsga.core.DoneChecker;
import com.rafaelgpq.jsga.core.Recombination;
import com.rafaelgpq.jsga.diversity.CrowdingStrategy;
import com.rafaelgpq.jsga.diversity.DeterministicCrowding;
import com.rafaelgpq.jsga.diversity.DiversityStrategy;
import com.rafaelgpq.jsga.diversity.IslandModelStrategy;
import com.rafaelgpq.jsga.diversity.RandomImmigrantsStrategy;
import com.rafaelgpq.jsga.checkpoint.RestartManager;
import com.rafaelgpq.jsga.dpe.DPEConfiguration;
import com.rafaelgpq.jsga.dpe.DPEngine;
import com.rafaelgpq.jsga.elitism.ElitismHandler;
import com.rafaelgpq.jsga.evaluation.FitnessEvaluator;
import com.rafaelgpq.jsga.init.ManualInitializer;
import com.rafaelgpq.jsga.init.RandomInitializer;
import com.rafaelgpq.jsga.measure.MeasureEngine;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.problem.ParameterizedProblem;
import com.rafaelgpq.jsga.problem.Problem;
import com.rafaelgpq.jsga.problem.ProblemFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.recombine.crossover.*;
import com.rafaelgpq.jsga.recombine.mutation.*;
import com.rafaelgpq.jsga.report.GaOutputWriter;
import com.rafaelgpq.jsga.selection.*;
import com.rafaelgpq.jsga.schema.SchemaAnalyzer;
import com.rafaelgpq.jsga.track.BestSetManager;
import com.rafaelgpq.jsga.util.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

import static com.rafaelgpq.jsga.config.Constants.DEFAULT_MAX_GENERATIONS;

/**
 * Configuration-driven entry point for the packed-binary evolutionary engine. Dispatches persistent independent islands separately from ordinary generational evolution and deterministic crowding; the generic optimization catalog has its own entry point. Observations and checkpoint writes precede reproduction in the ordinary loop.
 */
public class MainSimulator {
    /**
     * Loads and validates the specified properties file, or jsga.properties when no argument is given, and runs the configured packed engine.
     * @param args zero or one configuration filename
     * @throws IOException if input, checkpoint or reporting I/O fails
     * @throws IllegalArgumentException for unsupported or invalid configuration
     */
    public static void main(String[] args) throws IOException {
        main(args, null);
    }

    /**
     * Runs the packed simulator with an optional observation hook for ordinary generation boundaries. The hook receives the live population and a random-state snapshot; it must not mutate the population if observation-only behavior is desired. It is not called for persistent islands.
     * @param args zero or one configuration filename
     * @param observeBoundary optional synchronous callback
     * @throws IOException for configuration or output I/O failure
     */
    static void main(String[] args, BiConsumer<Population, long[]> observeBoundary) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: MainSimulator [path/to/jsga.properties]");
        }
        String configPath = args.length == 0 ? "jsga.properties" : args[0];
        FlagConfigurator config = new FlagConfigurator(configPath);
        config.validate();
        if ("persistent_islands".equalsIgnoreCase(config.getString("diversity.strategy", ""))) {
            runPersistentIslands(config, Path.of(configPath));
        } else {
            run(config, observeBoundary);
        }
    }

    /**
     * Builds fixed-island settings, validates any restart through the versioned checkpoint codec before creating the output destination, and advances to the requested absolute epoch. Unlike the ordinary simulator, the target is a completed epoch and zero denotes the initialized state.
     * @param config validated configuration
     * @param configPath source properties path used in output alias checks
     * @throws IOException for checkpoint or output failure
     */
    private static void runPersistentIslands(FlagConfigurator config, Path configPath) throws IOException {
        PersistentIslandRunner.Settings settings = new PersistentIslandRunner.Settings(
                config.getInt("population.size", Constants.DEFAULT_POPSIZE),
                config.getInt("gene.length", Constants.DEFAULT_LENGTH),
                config.getInt("island.count", 2),
                config.getLong("seed", Constants.DEFAULT_SEED),
                config.getInt("island.migration.interval", 10),
                config.getInt("island.migration.size", 1),
                config.getDouble("selection.parameter", Constants.DEFAULT_SELECTION_PARAMETER),
                config.getDouble("crossover.rate", Constants.DEFAULT_CROSSOVER_RATE),
                config.getString("mutation.type", Constants.DEFAULT_MUTATION_TYPE).toLowerCase(Locale.ROOT),
                config.getDouble("mutation.rate", Constants.DEFAULT_MUTATION_RATE));
        List<String> genes = "manual".equalsIgnoreCase(config.getString("initialization.type", Constants.DEFAULT_INITIALIZATION_TYPE))
                ? Arrays.stream(config.getString("initialization.genes", "").split(",", -1)).map(String::trim).toList()
                : null;
        int target = config.getInt("max.generations", DEFAULT_MAX_GENERATIONS);
        Path restart = config.getBoolean("restart.enabled", false) ? Path.of(config.getString("restart.file", "")) : null;
        PersistentIslandCheckpoint codec = new PersistentIslandCheckpoint(settings, genes);
        PersistentIslandRunner runner = restart == null ? null : codec.read(restart, target);
        boolean checkpointEnabled = config.getBoolean("checkpoint.enabled", false);
        PersistentIslandCheckpoint.Output output = checkpointEnabled
                ? codec.output(Path.of(config.getString("checkpoint.file", "")), configPath, restart) : null;
        if (runner == null) {
            runner = genes == null ? PersistentIslandRunner.random(settings) : PersistentIslandRunner.manual(settings, genes);
        }
        runner.runTo(target, restart == null, config.isTraceEnabled(),
                checkpointEnabled ? config.getInt("checkpoint.interval", 1) : 1, output);
    }

    /**
     * Runs the ordinary packed engine from initialization or a restored generation. Each observed generation measures stored fitness, updates the best archive and optionally emits a checkpoint and report, then evaluates enabled termination conditions. Reproduction uses selection, gap replacement, recombination, optional DPE, selective evaluation, optional diversity replacement and elitism; deterministic crowding instead performs its own evaluation and survivor competition. Evaluation limits are checked at boundaries, not enforced as hard per-call budgets. Ordinary restart does not reconstruct all observation or adaptive histories.
     * @param config validated configuration
     * @param observeBoundary optional callback receiving the live population and a random-state snapshot
     * @throws IOException for checkpoint, schema, DPE or report I/O failure
     */
    private static void run(FlagConfigurator config, BiConsumer<Population, long[]> observeBoundary) throws IOException {
        InputPrinter.printConfiguration(config);

        int popSize = config.getInt("population.size", Constants.DEFAULT_POPSIZE);
        int geneLength = config.getInt("gene.length", Constants.DEFAULT_LENGTH);
        double gapSize = config.getDouble("gap.size", Constants.DEFAULT_GAP_SIZE);
        int maxGenerations = config.getInt("max.generations", DEFAULT_MAX_GENERATIONS);
        double mutationRate = config.getDouble("mutation.rate", Constants.DEFAULT_MUTATION_RATE);
        double crossoverRate = config.getDouble("crossover.rate", Constants.DEFAULT_CROSSOVER_RATE);
        boolean elitismEnabled = config.getBoolean("elitism.enabled", Constants.DEFAULT_ELITISM_ENABLED);
        long seed = config.getLong("seed", Constants.DEFAULT_SEED);
        StatefulRandom runRandom = new StatefulRandom(seed);

        int fewThreshold = config.getInt("convergence.few.threshold", Constants.DEFAULT_FEW_THRESHOLD);
        boolean convergenceEnabled = config.getBoolean("convergence.enabled", Constants.DEFAULT_CONV_ENABLED);
        int minGenBeforeCheck = config.getInt("convergence.min_generations", Constants.DEFAULT_MINGEN_BEFORE_CHECK);
        double convergenceThreshold = config.getDouble(
                "convergence.threshold", Constants.DEFAULT_CONV_THRESHOLD);
        int maxConsecutiveStagnantGenerations = config.getInt(
                "convergence.maxconv", Constants.DEFAULT_MAXCONV);
        double maxBias = config.getDouble("maxbias", Constants.DEFAULT_MAXBIAS);
        double sigmaFactor = config.getDouble("sigma.factor", Constants.DEFAULT_SIGMA_FACTOR);
        boolean doneTerminationEnabled = config.getBoolean(
                "termination.done.enabled", Constants.DEFAULT_DONE_TERMINATION_ENABLED);
        int stagnationLimit = config.getInt(
                "termination.stagnation.generations", Constants.DEFAULT_STAGNATION_GENERATIONS);
        long trialLimit = config.getLong("termination.trial_limit", Constants.DEFAULT_TRIAL_LIMIT);

        Population population;
        int firstGeneration = 0;
        long restoredEvaluationCount = -1L;
        if (config.getBoolean("restart.enabled", false)) {
            CheckpointState state = new RestartManager(config.getString("restart.file", ""))
                    .restartState(geneLength, popSize);
            population = state.getPopulation();
            firstGeneration = state.getGeneration();
            restoredEvaluationCount = state.getEvaluationCount();
            if (state.getRandomState() != null) {
                runRandom = StatefulRandom.restore(state.getRandomState());
            }
            if (firstGeneration >= maxGenerations) {
                throw new IllegalArgumentException("Checkpoint generation must be less than max.generations.");
            }
        } else {
            population = PopulationFactory.create(popSize, geneLength);
            String initializationType = config.getString(
                    "initialization.type", Constants.DEFAULT_INITIALIZATION_TYPE).toLowerCase(Locale.ROOT);
            if ("manual".equals(initializationType)) {
                List<String> initialGenes = new ArrayList<>();
                Arrays.stream(config.getString("initialization.genes", "").split(",", -1))
                        .map(String::trim)
                        .forEach(initialGenes::add);
                new ManualInitializer(initialGenes).initialize(population);
            } else {
                new RandomInitializer(runRandom).initialize(population);
            }
        }

        DiversityStrategy diversityStrategy = null;
        String diversityType = config.getString("diversity.strategy", "").toLowerCase(Locale.ROOT);
        boolean deterministicCrowding = "deterministic_crowding".equals(diversityType);
        if (config.getBoolean("diversity.enabled", false) && !deterministicCrowding
                && !"fitness_sharing".equals(diversityType)) {
            switch (diversityType) {
                case "random_immigrants":
                    diversityStrategy = new RandomImmigrantsStrategy(
                            config.getInt("random_immigrants.count", 0), geneLength, runRandom);
                    break;
                case "consensus_replacement":
                case "crowding":
                    diversityStrategy = new CrowdingStrategy(geneLength,
                            config.getDouble("crowding.similarity.threshold", 0.3), runRandom);
                    break;
                case "island_model":
                    diversityStrategy = new IslandModelStrategy(
                            config.getInt("island.count", 2),
                            config.getInt("island.migration.interval", 10),
                            config.getInt("island.migration.size", 1),
                            geneLength, popSize);
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported diversity strategy: " + diversityType);
            }
        }

        Crossover crossover = CrossoverFactory.create(
                config.getString("crossover.type", Constants.DEFAULT_CROSSOVER_TYPE).toLowerCase(Locale.ROOT),
                geneLength, runRandom);
        Mutation mutation = MutationFactory.create(
                config.getString("mutation.type", Constants.DEFAULT_MUTATION_TYPE).toLowerCase(Locale.ROOT),
                mutationRate,
                geneLength,
                config.getBoolean("mutation.adaptive", false),
                runRandom
        );
        String selectionType = config.getString("selection.type", Constants.DEFAULT_SELECTION_TYPE)
                .toLowerCase(Locale.ROOT);
        double selectionParam = config.getDouble("selection.parameter", Constants.DEFAULT_SELECTION_PARAMETER);
        Selection selection = deterministicCrowding ? null : SelectionFactory.create(selectionType, selectionParam);

        Recombination recombination = new Recombination(runRandom);
        recombination.configure(crossover, crossoverRate, mutation);

        ElitismHandler elitism = new ElitismHandler(elitismEnabled);
        Problem problem = ProblemFactory.create(config.getString("problem", ProblemFactory.DEFAULT_PROBLEM));
        boolean dpeEnabled = config.getBoolean("dpe.enabled", false);
        ParameterizedProblem parameterizedProblem = problem instanceof ParameterizedProblem
                ? (ParameterizedProblem) problem : null;
        if (dpeEnabled != (parameterizedProblem != null)) {
            throw new IllegalArgumentException(dpeEnabled
                    ? "DPE requires a configured problem that implements ParameterizedProblem."
                    : "ParameterizedProblem objectives require dpe.enabled=true.");
        }
        DPEngine dpeEngine = null;
        boolean grayEncoded = config.getBoolean("dpe.gray", false);
        if (dpeEnabled) {
            DPEConfiguration dpeConfiguration = DPEConfiguration.from(config, geneLength);
            dpeEngine = dpeConfiguration.createEngine(
                    config.getInt("dpe.frequency", 10),
                    config.getInt("dpe.few.threshold", Constants.DEFAULT_FEW_THRESHOLD),
                    popSize,
                    config.getString("dpe.log", "dpe.log"), runRandom);
        }
        final DPEngine activeDpeEngine = dpeEngine;
        boolean sharingEnabled = config.getBoolean("fitness_sharing.enabled", false);
        double nicheRadius = config.getDouble("fitness_sharing.niche_radius", 0.3);
        FitnessEvaluator evaluator;
        if (parameterizedProblem != null) {
            DPEngine configuredDpeEngine = java.util.Objects.requireNonNull(activeDpeEngine);
            evaluator = new FitnessEvaluator(gene -> parameterizedProblem.evaluateParameters(
                    configuredDpeEngine.decodeParameters(gene, geneLength, grayEncoded)),
                    sharingEnabled, nicheRadius);
        } else {
            evaluator = new FitnessEvaluator(gene -> problem.evaluate(gene, geneLength),
                    sharingEnabled, nicheRadius);
        }

        ConvergenceChecker convergenceChecker = new ConvergenceChecker(
                geneLength, fewThreshold, convergenceEnabled, minGenBeforeCheck,
                convergenceThreshold, maxConsecutiveStagnantGenerations);

        BestSetManager bestSet = new BestSetManager(5, false);
        MeasureEngine measure = new MeasureEngine(-1.0, 0, config.isTraceEnabled(), true, true);
        DoneChecker doneChecker = new DoneChecker(stagnationLimit, trialLimit, false);
        SchemaAnalyzer schemaAnalyzer = null;
        if (config.getBoolean("schema.enabled", false)) {
            String schemaFile = config.getString("schema.file", "");
            schemaAnalyzer = new SchemaAnalyzer(schemaFile,
                    config.getString("schema.output", schemaFile + ".analysis"),
                    config.getDouble("schema.worst_fitness", 0.0));
        }

        Population nextGen = deterministicCrowding ? null : PopulationFactory.create(popSize, geneLength);
        GapHandler gapHandler = new GapHandler();
        int evaluationsOnLoad = evaluator.evaluate(population);
        long totalEvaluations = restoredEvaluationCount >= 0
                ? restoredEvaluationCount + evaluationsOnLoad : evaluationsOnLoad;

        boolean checkpointEnabled = config.getBoolean("checkpoint.enabled", false);
        int checkpointInterval = config.getInt("checkpoint.interval", 1);
        CheckpointWriter checkpointWriter = checkpointEnabled ? new CheckpointWriter() : null;
        String checkpointPath = config.getString("checkpoint.file", "");

        boolean reportEnabled = config.getBoolean("report.enabled", Constants.DEFAULT_REPORT_ENABLED);
        String reportPath = config.getString("report.file", Constants.DEFAULT_REPORT_FILE);
        int reportInterval = config.getInt("report.interval", Constants.DEFAULT_REPORT_INTERVAL);
        if (reportEnabled) {
            GaOutputWriter.initialize(reportPath);
        }

        for (int generation = firstGeneration; generation < maxGenerations; generation++) {
            measure.update(population, totalEvaluations);
            if (schemaAnalyzer != null) {
                schemaAnalyzer.analyze(population, generation);
            }
            int bestIndex = getBestIndex(population);
            double bestFitness = population.get(bestIndex).getFitness();
            bestSet.trySave(population.get(bestIndex), generation, totalEvaluations);
            DebugUtils.printPopulation(population, generation);
            if (observeBoundary != null) {
                observeBoundary.accept(population, runRandom.snapshot());
            }

            if (checkpointWriter != null && (generation % checkpointInterval == 0
                    || generation + 1 >= maxGenerations)) {
                checkpointWriter.writeCheckpoint(checkpointPath, population, generation,
                        null, runRandom.snapshot(), 0, null, true, totalEvaluations);
            }

            if (reportEnabled && (generation % reportInterval == 0 || generation + 1 >= maxGenerations)) {
                convergenceChecker.analyze(population);
                GaOutputWriter.appendGeneration(reportPath, generation, totalEvaluations,
                        convergenceChecker.getLostBits(), convergenceChecker.getConvergedBits(),
                        convergenceChecker.getBias(), measure.getOnline(), measure.getOffline(),
                        bestFitness, measure.getAverage());
            }

            if (doneTerminationEnabled) {
                doneChecker.update(bestFitness, totalEvaluations);
            }
            if (doneTerminationEnabled && doneChecker.isDone()) {
                System.out.println("Done termination condition met at generation " + generation);
                break;
            }

            if (convergenceEnabled) {
                if (convergenceChecker.hasConverged(population, generation)) {
                    System.out.println("Convergence detected. Stopping early at generation " + generation);
                    break;
                }

                double bias = MeasureUtils.calculateGeneticBias(population);
                if (bias > maxBias) {
                    System.out.println("Population bias too high (" + bias + "). Stopping early.");
                    break;
                }

                double sigma = MeasureUtils.calculateSigma(population);
                if (sigma < sigmaFactor) {
                    System.out.println("Population diversity too low (sigma = " + sigma + "). Stopping early.");
                    break;
                }
            }

            if (generation + 1 >= maxGenerations) {
                break;
            }

            if (deterministicCrowding) {
                DeterministicCrowding.Result result = DeterministicCrowding.evolve(
                        population, crossover, crossoverRate, mutation, problem, runRandom);
                population = result.survivors();
                totalEvaluations += result.evaluations();
                continue;
            }

            selection.select(population, nextGen, runRandom);
            int offspringCount = gapHandler.applyGap(population, nextGen, gapSize, runRandom);
            recombination.apply(nextGen, generation, maxGenerations, offspringCount);
            if (activeDpeEngine != null) {
                activeDpeEngine.apply(nextGen, generation + 1, totalEvaluations);
            }
            totalEvaluations += evaluator.evaluate(nextGen);
            if (diversityStrategy != null) {
                diversityStrategy.apply(nextGen, generation);
                totalEvaluations += evaluator.evaluate(nextGen);
            }
            if (elitism.isEnabled()) {
                elitism.apply(population, nextGen);
            }

            Population temp = population;
            population = nextGen;
            nextGen = temp;
        }

        DebugUtils.printBestSet(bestSet);
    }

    /**
     * Finds the first slot with the minimum finite stored fitness; ties retain the earliest slot. Uses adjusted fitness, not raw fitness.
     * @param population nonempty population with finite stored fitness
     * @return zero-based best slot
     * @throws IllegalArgumentException for null, empty or nonfinite input
     */
    static int getBestIndex(Population population) {
        if (population == null) {
            throw new IllegalArgumentException("Population must not be null.");
        }
        if (population.size() == 0) {
            throw new IllegalArgumentException("Cannot find the best individual in an empty population.");
        }
        int bestIndex = 0;
        double bestFitness = population.get(0).getFitness();
        if (!Double.isFinite(bestFitness)) {
            throw new IllegalArgumentException("Population fitness values must be finite.");
        }
        for (int i = 1; i < population.size(); i++) {
            double fitness = population.get(i).getFitness();
            if (!Double.isFinite(fitness)) {
                throw new IllegalArgumentException("Population fitness values must be finite.");
            }
            if (fitness < bestFitness) {
                bestFitness = fitness;
                bestIndex = i;
            }
        }
        return bestIndex;
    }

    /**
     * Computes the negative count of one bits across every supplied byte, including any padding. This helper does not accept a logical gene length.
     * @param gene nonnull packed bytes
     * @return negated count as a double
     * @throws IllegalArgumentException for null input
     */
    static double countOnes(byte[] gene) {
        if (gene == null) {
            throw new IllegalArgumentException("Gene must not be null.");
        }
        int count = 0;
        for (byte b : gene)
            for (int i = 0; i < 8; i++)
                if ((b & (1 << i)) != 0) count++;
        return -count;
    }
}
