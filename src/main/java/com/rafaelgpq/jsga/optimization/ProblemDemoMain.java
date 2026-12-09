package com.rafaelgpq.jsga.optimization;

import java.util.List;
import java.util.Locale;

/**
 * Command-line demonstration of the generic optimization engine on one catalog problem or all 15. Prints seed-specific best solutions and objective accounting followed by minimum, mean and maximum best scores across runs; catalog problems use minimization. It is a teaching entry point rather than a controlled comparative experiment.
 */
public final class ProblemDemoMain {

    /**
     * Prevents instantiation of the command-line utility.
     */
    private ProblemDemoMain() {
    }

    /**
     * Parses options, creates each selected problem and runs the generic solver with the requested seed sequence. The special identifier all preserves catalog order.
     * @param args optional problem identifier followed by option-value pairs
     * @throws IllegalArgumentException for invalid options or unknown problem
     */
    public static void main(String[] args) {
        Options options = Options.parse(args);
        List<String> ids = "all".equals(options.problemId)
                ? ProblemCatalog.ids() : List.of(options.problemId);
        GeneticAlgorithm algorithm = new GeneticAlgorithm();
        for (String id : ids) {
            OptimizationProblem<?> problem = ProblemCatalog.create(id);
            run(algorithm, problem, options);
        }
    }

    /**
     * Runs one problem for the configured number of seeds, using seed plus zero-based run index with checked addition. Prints best objective, generations, evaluations and solution per run, then minimum, running mean and maximum of best scores.
     * @param <S> representation type
     * @param algorithm generic solver
     * @param problem catalog objective
     * @param options validated run configuration
     * @throws ArithmeticException for seed overflow
     */
    private static <S> void run(GeneticAlgorithm algorithm, OptimizationProblem<S> problem, Options options) {
        double minimum = Double.POSITIVE_INFINITY;
        double maximum = Double.NEGATIVE_INFINITY;
        double mean = 0.0;
        System.out.printf(Locale.ROOT,
                "%n%s | population=%d generations=%d tournament=%d crossover=%.3f mutation=%.3f runs=%d%n",
                problem.name(), options.population, options.generations, options.tournament,
                options.crossover, options.mutation, options.runs);
        for (int run = 0; run < options.runs; run++) {
            long runSeed = Math.addExact(options.seed, run);
            OptimizationConfig config = new OptimizationConfig(options.population, options.generations,
                    options.tournament, options.crossover, options.mutation, runSeed);
            OptimizationResult<S> result = algorithm.solve(problem, config);
            minimum = Math.min(minimum, result.getBestFitness());
            maximum = Math.max(maximum, result.getBestFitness());
            mean = mean * (run / (double) (run + 1)) + result.getBestFitness() / (run + 1.0);
            System.out.printf(Locale.ROOT,
                    "  run=%d seed=%d bestFitness=%.10g generations=%d evaluations=%d bestSolution=%s%n",
                    run + 1, runSeed, result.getBestFitness(), result.getGenerations(),
                    result.getEvaluations(), result.getBestSolution());
        }
        System.out.printf(Locale.ROOT, "  family summary: best=%.10g mean=%.10g worst=%.10g%n",
                minimum, mean, maximum);
    }

    /**
     * Mutable options parsed before execution; repeated option names overwrite earlier values.
     */
    private static final class Options {
        /**
         * Default case-sensitive catalog identifier onemax.
         */
        private String problemId = "onemax";
        /**
         * Default generation budget of 150.
         */
        private int generations = 150;
        /**
         * Default population size of 80.
         */
        private int population = 80;
        /**
         * Default tournament size of three.
         */
        private int tournament = 3;
        /**
         * Default crossover probability of 0.9.
         */
        private double crossover = 0.9;
        /**
         * Default mutation probability of 0.04.
         */
        private double mutation = 0.04;
        /**
         * Default first-run seed of 12345.
         */
        private long seed = 12345L;
        /**
         * Default number of independent seeded runs of one.
         */
        private int runs = 1;

        /**
         * Parses optional leading problem identifier and subsequent option-value pairs, checking tournament size against population size.
         * @param args command-line tokens
         * @return validated options
         * @throws IllegalArgumentException for missing, unknown or invalid options
         */
        private static Options parse(String[] args) {
            Options options = new Options();
            int index = 0;
            if (args.length > 0 && !args[0].startsWith("--")) {
                options.problemId = args[index++];
            }
            while (index < args.length) {
                String name = args[index++];
                if (index >= args.length) {
                    throw new IllegalArgumentException("Missing value for " + name + ". " + usage());
                }
                String value = args[index++];
                switch (name) {
                    case "--generations":
                        options.generations = parseNonNegativeInt(value, name);
                        break;
                    case "--population":
                        options.population = parsePositiveInt(value, name);
                        break;
                    case "--tournament":
                        options.tournament = parsePositiveInt(value, name);
                        break;
                    case "--crossover":
                        options.crossover = parseRate(value, name);
                        break;
                    case "--mutation":
                        options.mutation = parseRate(value, name);
                        break;
                    case "--seed":
                        options.seed = parseLong(value, name);
                        break;
                    case "--runs":
                        options.runs = parsePositiveInt(value, name);
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown option '" + name + "'. " + usage());
                }
            }
            if (options.tournament > options.population) {
                throw new IllegalArgumentException("--tournament must not exceed --population.");
            }
            return options;
        }

        /**
         * Parses a signed integer and rejects negative values.
         * @param value option text
         * @param name option name for diagnostics
         * @return nonnegative integer
         * @throws IllegalArgumentException for malformed or negative input
         */
        private static int parseNonNegativeInt(String value, String name) {
            int parsed = parseInteger(value, name);
            if (parsed < 0) throw new IllegalArgumentException(name + " must not be negative.");
            return parsed;
        }

        /**
         * Parses a signed integer and rejects zero and negative values.
         * @param value option text
         * @param name option name for diagnostics
         * @return positive integer
         * @throws IllegalArgumentException for malformed or nonpositive input
         */
        private static int parsePositiveInt(String value, String name) {
            int parsed = parseInteger(value, name);
            if (parsed <= 0) throw new IllegalArgumentException(name + " must be positive.");
            return parsed;
        }

        /**
         * Parses a decimal Java int with option-specific error reporting.
         * @param value option text
         * @param name option name
         * @return parsed int
         * @throws IllegalArgumentException for malformed or overflowing value
         */
        private static int parseInteger(String value, String name) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid integer for " + name + ": " + value, exception);
            }
        }

        /**
         * Parses a decimal Java long with option-specific error reporting.
         * @param value option text
         * @param name option name
         * @return parsed long
         * @throws IllegalArgumentException for malformed or overflowing value
         */
        private static long parseLong(String value, String name) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid integer for " + name + ": " + value, exception);
            }
        }

        /**
         * Parses a finite probability in the inclusive interval [0, 1].
         * @param value option text
         * @param name option name
         * @return validated probability
         * @throws IllegalArgumentException for malformed, nonfinite or out-of-range input
         */
        private static double parseRate(String value, String name) {
            final double parsed;
            try {
                parsed = Double.parseDouble(value);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid rate for " + name + ": " + value, exception);
            }
            if (!Double.isFinite(parsed) || parsed < 0.0 || parsed > 1.0) {
                throw new IllegalArgumentException(name + " must be between zero and one.");
            }
            return parsed;
        }

        /**
         * Returns the command-line syntax used in diagnostics.
         * @return usage text
         */
        private static String usage() {
            return "Usage: ProblemDemoMain [problem-id|all] [--generations N] [--population N] "
                    + "[--tournament N] [--crossover RATE] [--mutation RATE] [--seed N] [--runs N]";
        }
    }
}
