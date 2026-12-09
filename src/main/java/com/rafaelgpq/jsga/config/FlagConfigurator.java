package com.rafaelgpq.jsga.config;

import com.rafaelgpq.jsga.dpe.DPEConfiguration;
import com.rafaelgpq.jsga.problem.ProblemFactory;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Properties;
import java.util.function.IntPredicate;
import java.util.function.DoublePredicate;

/**
 * Loads Java Properties and validates packed-simulator configuration. Typed getters trim values and reject malformed numeric and Boolean input rather than silently using defaults. Validation checks known settings and mode compatibility, not every possible unknown key or all runtime I/O conditions.
 */
public class FlagConfigurator {

    /**
     * Loaded key-value configuration; retained privately after construction.
     */
    private final Properties props;

    /**
     * Loads the file through Properties.load(InputStream), using its ISO-8859-1 and Unicode-escape conventions. Does not perform semantic validation until validate is called.
     * @param configPath nonblank filename
     * @throws IOException for read failure
     * @throws IllegalArgumentException for blank path or malformed property escapes
     */
    public FlagConfigurator(String configPath) throws IOException {
        if (configPath == null || configPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Configuration path must not be empty.");
        }
        props = new Properties();
        try (FileInputStream in = new FileInputStream(configPath)) {
            props.load(in);
        }
    }

    /**
     * Parses a trimmed signed decimal int or the supplied fallback if absent.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @return parsed integer
     * @throws IllegalArgumentException for malformed or out-of-range integer
     */
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, Integer.toString(defaultValue)));
        } catch (NumberFormatException e) {
            throw invalidValue(key, e);
        }
    }

    /**
     * Parses a trimmed signed decimal long or the supplied fallback if absent.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @return parsed long
     * @throws IllegalArgumentException for malformed or out-of-range long
     */
    public long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(getString(key, Long.toString(defaultValue)));
        } catch (NumberFormatException e) {
            throw invalidValue(key, e);
        }
    }

    /**
     * Parses a finite Java double; NaN and infinity are rejected even when syntactically valid.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @return finite numeric value
     * @throws IllegalArgumentException for malformed or nonfinite value
     */
    public double getDouble(String key, double defaultValue) {
        try {
            double value = Double.parseDouble(getString(key, Double.toString(defaultValue)));
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Invalid value for '" + key + "': expected a finite number.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw invalidValue(key, e);
        }
    }

    /**
     * Accepts only true or false ignoring case after trimming; malformed present values are not treated as false.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @return parsed Boolean
     * @throws IllegalArgumentException for other values
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = getString(key, Boolean.toString(defaultValue)).toLowerCase(Locale.ROOT);
        if ("true".equals(value)) return true;
        if ("false".equals(value)) return false;
        throw new IllegalArgumentException("Invalid value for '" + key + "': expected true or false.");
    }

    /**
     * Returns the trimmed configured string or trimmed fallback; an explicitly empty property remains empty.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @return trimmed value
     */
    public String getString(String key, String defaultValue) {
        return props.getProperty(key, defaultValue).trim();
    }

    /**
     * Validates positive dimensions, operator choices and rates, initialization, enabled feature prerequisites, restart compatibility, termination settings and diversity-mode restrictions. Does not execute a run or prove files can be opened. Ordinary restart rejects DPE, schema and unsupported history-dependent termination combinations.
     * @throws IllegalArgumentException for invalid or incompatible settings
     */
    public void validate() {
        int populationSize = getInt("population.size", Constants.DEFAULT_POPSIZE);
        requireIntRange("population.size", populationSize, value -> value > 0,
                "must be greater than zero");
        int geneLength = getInt("gene.length", Constants.DEFAULT_LENGTH);
        requireIntRange("gene.length", geneLength,
                value -> value > 0, "must be greater than zero");
        requireIntRange("max.generations", getInt("max.generations", Constants.DEFAULT_MAX_GENERATIONS),
                value -> value > 0, "must be greater than zero");
        requireDoubleRange("crossover.rate", getDouble("crossover.rate", Constants.DEFAULT_CROSSOVER_RATE),
                value -> value >= 0.0 && value <= 1.0, "must be between 0 and 1");
        requireDoubleRange("mutation.rate", getDouble("mutation.rate", Constants.DEFAULT_MUTATION_RATE),
                value -> value >= 0.0 && value <= 1.0, "must be between 0 and 1");

        String crossoverType = getString("crossover.type", Constants.DEFAULT_CROSSOVER_TYPE)
                .toLowerCase(Locale.ROOT);
        requireChoice("crossover.type", crossoverType, "onepoint", "twopoint", "uniform");

        String mutationType = getString("mutation.type", Constants.DEFAULT_MUTATION_TYPE)
                .toLowerCase(Locale.ROOT);
        requireChoice("mutation.type", mutationType, "bitflip", "swap", "gaussian", "adaptivebitflip");

        String selectionType = getString("selection.type", Constants.DEFAULT_SELECTION_TYPE)
                .toLowerCase(Locale.ROOT);
        requireChoice("selection.type", selectionType, "tournament", "roulette", "rank", "sus");
        requireDoubleRange("selection.parameter", getDouble("selection.parameter", Constants.DEFAULT_SELECTION_PARAMETER),
                value -> value > 0.0 && value <= 1.0, "must be greater than 0 and at most 1");
        requireDoubleRange("gap.size", getDouble("gap.size", Constants.DEFAULT_GAP_SIZE),
                value -> value >= 0.0 && value <= 1.0, "must be between 0 and 1");

        String initializationType = getString("initialization.type", Constants.DEFAULT_INITIALIZATION_TYPE)
                .toLowerCase(Locale.ROOT);
        requireChoice("initialization.type", initializationType, "random", "manual");
        if ("manual".equals(initializationType)) {
            String genes = getString("initialization.genes", "");
            if (genes.isEmpty()) {
                throw new IllegalArgumentException(
                        "Configuration 'initialization.genes' is required when initialization.type=manual.");
            }
            for (String entry : genes.split(",", -1)) {
                String gene = entry.trim();
                if (!gene.matches("[01]+")) {
                    throw new IllegalArgumentException(
                            "Invalid binary value in configuration 'initialization.genes': '" + gene + "'.");
                }
                if (gene.length() != geneLength) {
                    throw new IllegalArgumentException("Every value in 'initialization.genes' must have length "
                            + geneLength + "; found " + gene.length() + ".");
                }
            }
        }

        String diversityType = getString("diversity.strategy", "").toLowerCase(Locale.ROOT);
        if ("persistent_islands".equals(diversityType)) {
            validatePersistentIslands(populationSize, initializationType, selectionType, crossoverType, mutationType);
        }
        if ("deterministic_crowding".equals(diversityType)) {
            validateDeterministicCrowding(populationSize, initializationType, mutationType);
        }
        getBoolean("elitism.enabled", Constants.DEFAULT_ELITISM_ENABLED);
        getBoolean("mutation.adaptive", false);
        getBoolean("diversity.enabled", false);
        getBoolean("fitness_sharing.enabled", false);
        getBoolean("convergence.enabled", Constants.DEFAULT_CONV_ENABLED);
        getBoolean("dpe.enabled", false);
        getBoolean("dpe.gray", false);
        boolean checkpointEnabled = getBoolean("checkpoint.enabled", false);
        boolean restartEnabled = getBoolean("restart.enabled", false);
        if (checkpointEnabled && getString("checkpoint.file", "").isEmpty()) {
            throw new IllegalArgumentException(
                    "Configuration 'checkpoint.file' is required when checkpoint.enabled=true.");
        }
        if (checkpointEnabled) {
            requireIntRange("checkpoint.interval", getInt("checkpoint.interval", 1),
                    value -> value > 0, "must be greater than zero");
        }
        if (restartEnabled) {
            String restartFile = getString("restart.file", "");
            if (restartFile.isEmpty()) {
                throw new IllegalArgumentException(
                        "Configuration 'restart.file' is required when restart.enabled=true.");
            }
            if (getBoolean("dpe.enabled", false)) {
                throw new IllegalArgumentException(
                        "Restart is not supported with DPE because adaptive DPE history is not checkpointed.");
            }
            if (getBoolean("schema.enabled", false)) {
                throw new IllegalArgumentException(
                        "Restart is not supported with schema tracking because its generation history is not resumed.");
            }
            if (getInt("termination.stagnation.generations", Constants.DEFAULT_STAGNATION_GENERATIONS) > 0) {
                throw new IllegalArgumentException(
                        "Restart is not supported with stagnation termination because its history is not checkpointed.");
            }
            if (getBoolean("convergence.enabled", Constants.DEFAULT_CONV_ENABLED)
                    && getInt("convergence.maxconv", Constants.DEFAULT_MAXCONV) > 0) {
                throw new IllegalArgumentException(
                        "Restart is not supported with convergence stagnation because its history is not checkpointed.");
            }
        }
        String problem = getString("problem", ProblemFactory.DEFAULT_PROBLEM);
        if (problem.isEmpty()) {
            throw new IllegalArgumentException("Configuration 'problem' must not be empty.");
        }
        if (getBoolean("dpe.enabled", false)) {
            DPEConfiguration.from(this, geneLength);
            requireIntRange("dpe.frequency", getInt("dpe.frequency", 10), value -> value > 0,
                    "must be greater than zero");
            requireIntRange("dpe.few.threshold", getInt("dpe.few.threshold", Constants.DEFAULT_FEW_THRESHOLD),
                    value -> value > 0 && value <= getInt("population.size", Constants.DEFAULT_POPSIZE),
                    "must be between one and population.size");
            if (getString("dpe.log", "dpe.log").isEmpty()) {
                throw new IllegalArgumentException("Configuration 'dpe.log' must not be empty when DPE is enabled.");
            }
        }
        boolean schemaEnabled = getBoolean("schema.enabled", false);
        if (schemaEnabled) {
            String schemaFile = getString("schema.file", "");
            if (schemaFile.isEmpty()) {
                throw new IllegalArgumentException(
                        "Configuration 'schema.file' is required when schema.enabled=true.");
            }
            String schemaOutput = getString("schema.output", "");
            if (!schemaOutput.isEmpty()
                    && java.nio.file.Path.of(schemaFile).toAbsolutePath().normalize()
                    .equals(java.nio.file.Path.of(schemaOutput).toAbsolutePath().normalize())) {
                throw new IllegalArgumentException("Configuration 'schema.output' must not overwrite schema.file.");
            }
            getDouble("schema.worst_fitness", 0.0);
        }
        getBoolean("termination.done.enabled", Constants.DEFAULT_DONE_TERMINATION_ENABLED);
        requireIntRange("termination.stagnation.generations",
                getInt("termination.stagnation.generations", Constants.DEFAULT_STAGNATION_GENERATIONS),
                value -> value >= 0, "must not be negative");
        requireLongRange("termination.trial_limit",
                getLong("termination.trial_limit", Constants.DEFAULT_TRIAL_LIMIT),
                value -> value >= 0L, "must not be negative");

        if (!diversityType.isEmpty()) {
            requireChoice("diversity.strategy", diversityType,
                    "random_immigrants", "consensus_replacement", "crowding", "fitness_sharing", "island_model",
                    "persistent_islands", "deterministic_crowding");
        }
        if (getBoolean("diversity.enabled", false) && diversityType.isEmpty()) {
            throw new IllegalArgumentException("Configuration 'diversity.strategy' is required when diversity is enabled.");
        }
        if (getBoolean("diversity.enabled", false) && "fitness_sharing".equals(diversityType)
                && !getBoolean("fitness_sharing.enabled", false)) {
            throw new IllegalArgumentException(
                    "Configuration 'fitness_sharing.enabled' must be true when diversity.strategy=fitness_sharing.");
        }

        requireIntRange("random_immigrants.count", getInt("random_immigrants.count", 0),
                value -> value >= 0 && value <= getInt("population.size", Constants.DEFAULT_POPSIZE),
                "must be between zero and population.size");
        requireDoubleRange("crowding.similarity.threshold", getDouble("crowding.similarity.threshold", 0.3),
                value -> value >= 0.0 && value <= 1.0, "must be between 0 and 1");
        requireDoubleRange("fitness_sharing.niche_radius", getDouble("fitness_sharing.niche_radius", 0.3),
                value -> value > 0.0, "must be greater than zero");
        requireIntRange("island.count", getInt("island.count", 2), value -> value > 0,
                "must be greater than zero");
        requireIntRange("island.migration.interval", getInt("island.migration.interval", 10),
                value -> value > 0, "must be greater than zero");
        requireIntRange("island.migration.size", getInt("island.migration.size", 1),
                value -> value >= 0, "must not be negative");

        requireIntRange("convergence.few.threshold", getInt("convergence.few.threshold", Constants.DEFAULT_FEW_THRESHOLD),
                value -> value >= 0, "must not be negative");
        requireIntRange("convergence.min_generations",
                getInt("convergence.min_generations", Constants.DEFAULT_MINGEN_BEFORE_CHECK),
                value -> value >= 0, "must not be negative");
        requireDoubleRange("convergence.threshold", getDouble("convergence.threshold", Constants.DEFAULT_CONV_THRESHOLD),
                value -> value >= 0.0, "must not be negative");
        requireIntRange("convergence.maxconv", getInt("convergence.maxconv", Constants.DEFAULT_MAXCONV),
                value -> value >= 0, "must not be negative");
        requireDoubleRange("maxbias", getDouble("maxbias", Constants.DEFAULT_MAXBIAS),
                value -> value >= 0.0 && value <= 1.0, "must be between 0 and 1");
        requireDoubleRange("sigma.factor", getDouble("sigma.factor", Constants.DEFAULT_SIGMA_FACTOR),
                value -> value >= 0.0, "must not be negative");

        boolean reportEnabled = getBoolean("report.enabled", Constants.DEFAULT_REPORT_ENABLED);
        if (reportEnabled) {
            if (getString("report.file", Constants.DEFAULT_REPORT_FILE).isEmpty()) {
                throw new IllegalArgumentException(
                        "Configuration 'report.file' must not be empty when report.enabled=true.");
            }
            requireIntRange("report.interval", getInt("report.interval", Constants.DEFAULT_REPORT_INTERVAL),
                    value -> value > 0, "must be greater than zero");
        }
    }

    /**
     * Enforces packed MaxOnes deterministic crowding restrictions, full gap and exact manual genome count. Disallows adaptive mutation, elitism, sharing, DPE, schema, checkpoint/restart and early termination.
     * @param populationSize configured total size
     * @param initializationType normalized mode
     * @param mutationType normalized mutation identifier
     * @throws IllegalArgumentException for unsupported combination
     */
    private void validateDeterministicCrowding(int populationSize, String initializationType, String mutationType) {
        String mode = "deterministic_crowding";
        requireChoice("diversity.enabled", Boolean.toString(getBoolean("diversity.enabled", false)), "true");
        requireChoice("problem", getString("problem", ProblemFactory.DEFAULT_PROBLEM), ProblemFactory.DEFAULT_PROBLEM);
        requireChoice("mutation.type", mutationType, "bitflip", "swap", "gaussian");
        requireDoubleRange("gap.size", getDouble("gap.size", Constants.DEFAULT_GAP_SIZE), value -> value == 1.0,
                "must be one in deterministic_crowding");
        if ("manual".equals(initializationType)
                && getString("initialization.genes", "").split(",", -1).length != populationSize) {
            throw new IllegalArgumentException(
                    "Configuration 'initialization.genes' must have population.size entries in deterministic_crowding.");
        }
        requireDisabled("mutation.adaptive", false, mode);
        requireDisabled("elitism.enabled", Constants.DEFAULT_ELITISM_ENABLED, mode);
        requireDisabled("dpe.enabled", false, mode);
        requireDisabled("fitness_sharing.enabled", false, mode);
        requireDisabled("schema.enabled", false, mode);
        requireDisabled("checkpoint.enabled", false, mode);
        requireDisabled("restart.enabled", false, mode);
        requireDisabled("termination.done.enabled", Constants.DEFAULT_DONE_TERMINATION_ENABLED, mode);
        requireDisabled("convergence.enabled", Constants.DEFAULT_CONV_ENABLED, mode);
        requireIntRange("termination.stagnation.generations",
                getInt("termination.stagnation.generations", Constants.DEFAULT_STAGNATION_GENERATIONS),
                value -> value == 0, "must be zero in deterministic_crowding");
        requireLongRange("termination.trial_limit", getLong("termination.trial_limit", Constants.DEFAULT_TRIAL_LIMIT),
                value -> value == 0L, "must be zero in deterministic_crowding");
        isTraceEnabled();
    }

    /**
     * Enforces packed MaxOnes persistent-island restrictions: tournament selection, one-point crossover, bitflip or Gaussian mutation, full gap, legal island count and migration size, exact manual genome count, and disabled incompatible reporting and termination features. The runner also validates migration interval and state at runtime.
     * @param populationSize configured total size
     * @param initializationType normalized mode
     * @param selectionType normalized selection identifier
     * @param crossoverType normalized crossover identifier
     * @param mutationType normalized mutation identifier
     * @throws IllegalArgumentException for unsupported combination
     */
    private void validatePersistentIslands(int populationSize, String initializationType, String selectionType,
                                           String crossoverType, String mutationType) {
        requireChoice("diversity.enabled", Boolean.toString(getBoolean("diversity.enabled", false)), "true");
        requireChoice("problem", getString("problem", ProblemFactory.DEFAULT_PROBLEM), ProblemFactory.DEFAULT_PROBLEM);
        requireChoice("selection.type", selectionType, "tournament");
        requireChoice("crossover.type", crossoverType, "onepoint");
        requireChoice("mutation.type", mutationType, "bitflip", "gaussian");
        requireDoubleRange("gap.size", getDouble("gap.size", Constants.DEFAULT_GAP_SIZE), value -> value == 1.0,
                "must be one in persistent_islands");
        requireIntRange("island.count", getInt("island.count", 2), value -> value >= 2 && value <= populationSize,
                "must be between two and population.size in persistent_islands");
        requireIntRange("island.migration.size", getInt("island.migration.size", 1),
                value -> value >= 0 && value <= populationSize,
                "must be between zero and population.size in persistent_islands");
        if ("manual".equals(initializationType) && getString("initialization.genes", "").split(",", -1).length != populationSize) {
            throw new IllegalArgumentException("Configuration 'initialization.genes' must have population.size entries in persistent_islands.");
        }
        requireDisabled("elitism.enabled", Constants.DEFAULT_ELITISM_ENABLED);
        requireDisabled("termination.done.enabled", Constants.DEFAULT_DONE_TERMINATION_ENABLED);
        requireDisabled("convergence.enabled", Constants.DEFAULT_CONV_ENABLED);
        requireDisabled("dpe.enabled", false);
        requireDisabled("fitness_sharing.enabled", false);
        requireDisabled("schema.enabled", false);
        requireDisabled("report.enabled", Constants.DEFAULT_REPORT_ENABLED);
        requireIntRange("termination.stagnation.generations",
                getInt("termination.stagnation.generations", Constants.DEFAULT_STAGNATION_GENERATIONS),
                value -> value == 0, "must be zero in persistent_islands");
        requireLongRange("termination.trial_limit", getLong("termination.trial_limit", Constants.DEFAULT_TRIAL_LIMIT),
                value -> value == 0, "must be zero in persistent_islands");
        isTraceEnabled();
    }

    /**
     * Rejects an enabled Boolean setting for persistent islands.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @throws IllegalArgumentException when enabled or malformed
     */
    private void requireDisabled(String key, boolean defaultValue) {
        requireDisabled(key, defaultValue, "persistent_islands");
    }

    /**
     * Rejects an enabled Boolean setting for the named restricted mode.
     * @param key property identifier
     * @param defaultValue fallback when absent
     * @param mode mode name for diagnostic
     * @throws IllegalArgumentException when enabled or malformed
     */
    private void requireDisabled(String key, boolean defaultValue, String mode) {
        if (getBoolean(key, defaultValue)) {
            throw new IllegalArgumentException("Configuration '" + key + "' must be disabled in " + mode + ".");
        }
    }

    /**
     * Requires exact equality with one of the supplied normalized identifiers.
     * @param key property identifier
     * @param value candidate value
     * @param choices supported identifiers
     * @throws IllegalArgumentException if no choice matches
     */
    private static void requireChoice(String key, String value, String... choices) {
        for (String choice : choices) {
            if (choice.equals(value)) return;
        }
        throw new IllegalArgumentException("Invalid value for '" + key + "': '" + value
                + "'. Expected one of " + String.join(", ", choices) + ".");
    }

    /**
     * Tests a parsed integer against a caller-defined predicate.
     * @param key property identifier
     * @param value parsed integer
     * @param predicate admissibility rule
     * @param requirement diagnostic requirement
     * @throws IllegalArgumentException if the predicate rejects
     */
    private static void requireIntRange(String key, int value, IntPredicate predicate, String requirement) {
        if (!predicate.test(value)) {
            throw new IllegalArgumentException("Invalid value for '" + key + "': " + value + "; " + requirement + ".");
        }
    }

    /**
     * Tests a parsed double against a caller-defined predicate; finiteness is checked by the getter.
     * @param key property identifier
     * @param value parsed double
     * @param predicate admissibility rule
     * @param requirement diagnostic requirement
     * @throws IllegalArgumentException if the predicate rejects
     */
    private static void requireDoubleRange(String key, double value, DoublePredicate predicate, String requirement) {
        if (!predicate.test(value)) {
            throw new IllegalArgumentException("Invalid value for '" + key + "': " + value + "; " + requirement + ".");
        }
    }

    /**
     * Tests a parsed long against a caller-defined predicate.
     * @param key property identifier
     * @param value parsed long
     * @param predicate admissibility rule
     * @param requirement diagnostic requirement
     * @throws IllegalArgumentException if the predicate rejects
     */
    private static void requireLongRange(String key, long value,
                                         java.util.function.LongPredicate predicate, String requirement) {
        if (!predicate.test(value)) {
            throw new IllegalArgumentException("Invalid value for '" + key + "': " + value + "; " + requirement + ".");
        }
    }

    /**
     * Constructs a property-specific exception preserving the original parse failure.
     * @param key property identifier
     * @param cause failed numeric conversion
     * @return exception for the caller to throw
     */
    private static IllegalArgumentException invalidValue(String key, NumberFormatException cause) {
        return new IllegalArgumentException("Invalid numeric value for '" + key + "'.", cause);
    }

    // Standard GA Option Flags
    /**
     * Reads trace, default false, through strict Boolean parsing.
     * @return whether trace is enabled
     */
    public boolean isTraceEnabled() {
        return getBoolean("trace", false);
    }

    /**
     * Reads log, default false, through strict Boolean parsing; this getter alone does not create logs.
     * @return configured log flag
     */
    public boolean isLogEnabled() {
        return getBoolean("log", false);
    }

    /**
     * Reads best, default true, through strict Boolean parsing.
     * @return configured best flag
     */
    public boolean isBestEnabled() {
        return getBoolean("best", true);
    }

    /**
     * Reads the trimmed legacy options string.
     * @return configured options or the compatibility default
     */
    public String getOptions() {
        return getString("options", Constants.DEFAULT_OPTIONS);
    }
}
