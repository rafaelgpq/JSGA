package com.rafaelgpq.jsga.config;

/**
 * Default values for packed-simulator properties and compatibility constants. These are fallback values, not a claim that every historical flag has a live consumer; effective behavior depends on the code path and supplied properties.
 */
public class Constants {
    /**
     * Fallback total packed population size of 50 individuals.
     */
    public static final int DEFAULT_POPSIZE = 50;
    /**
     * Fallback logical packed genome width of 30 bits.
     */
    public static final int DEFAULT_LENGTH = 30;
    /**
     * Fallback maximum generation setting of 1000; ordinary runs observe indices from zero, persistent islands interpret it as a target epoch.
     */
    public static final int DEFAULT_MAX_GENERATIONS = 1000;
    /**
     * Fallback crossover gate probability of 0.6.
     */
    public static final double DEFAULT_CROSSOVER_RATE = 0.6;
    /**
     * Fallback mutation rate of 0.005; operator-specific interpretation applies.
     */
    public static final double DEFAULT_MUTATION_RATE = 0.005;
    /**
     * Fallback single-point crossover identifier.
     */
    public static final String DEFAULT_CROSSOVER_TYPE = "onepoint";
    /**
     * Fallback packed bit-flip mutation identifier.
     */
    public static final String DEFAULT_MUTATION_TYPE = "bitflip";
    /**
     * Fallback packed tournament selection identifier.
     */
    public static final String DEFAULT_SELECTION_TYPE = "tournament";
    /**
     * Fallback random population initialization mode.
     */
    public static final String DEFAULT_INITIALIZATION_TYPE = "random";
    /**
     * Fallback selection parameter of 1.0, whose semantics depend on the selected policy.
     */
    public static final double DEFAULT_SELECTION_PARAMETER = 1.0;
    /**
     * Enables ordinary elitism by default; restricted diversity modes require it to be disabled.
     */
    public static final boolean DEFAULT_ELITISM_ENABLED = true;
    /**
     * Fallback generation-gap fraction of one, indicating full replacement before optional elitism.
     */
    public static final double DEFAULT_GAP_SIZE = 1.0;
    /**
     * Historical default experiment-count constant; not a loop bound in MainSimulator.
     */
    public static final int DEFAULT_TOTAL_EXPERIMENTS = 1;
    /**
     * Historical total-trials constant; not the active termination.trial_limit default.
     */
    public static final long DEFAULT_TOTAL_TRIALS = 5000L;
    /**
     * Historical reporting or measurement interval constant; not the report.interval fallback.
     */
    public static final int DEFAULT_INTERVAL = 500;
    /**
     * Historical measurement-window default; the ordinary simulator explicitly supplies its window policy.
     */
    public static final int DEFAULT_WINDOW_SIZE = -1;
    /**
     * Historical best-save capacity constant; MainSimulator constructs its own archive capacity.
     */
    public static final int DEFAULT_SAVESIZE = 1;
    /**
     * Historical maximum-spin constant retained for compatibility.
     */
    public static final int DEFAULT_MAXSPIN = 2;
    /**
     * Historical dump-frequency constant retained for compatibility.
     */
    public static final int DEFAULT_DUMP_FREQ = 0;
    /**
     * Historical dump-count constant retained for compatibility.
     */
    public static final int DEFAULT_NUM_DUMPS = 1;
    /**
     * Fallback legacy options string; not a replacement for explicit Boolean property validation.
     */
    public static final String DEFAULT_OPTIONS = "Aclu";
    /**
     * Fallback root random seed for repeatable packed runs.
     */
    public static final long DEFAULT_SEED = 123456789L;
    /**
     * Enables ordinary done-condition handling by default; restricted diversity modes disable it.
     */
    public static final boolean DEFAULT_DONE_TERMINATION_ENABLED = true;
    /**
     * Zero disables the ordinary stagnation-generation termination limit.
     */
    public static final int DEFAULT_STAGNATION_GENERATIONS = 0;
    /**
     * Zero disables the ordinary trial-limit termination condition.
     */
    public static final long DEFAULT_TRIAL_LIMIT = 0L;

    // Convergence control thresholds
    /**
     * Enables ordinary convergence checks by default.
     */
    public static final boolean DEFAULT_CONV_ENABLED = true;
    /**
     * Fallback threshold fraction used by the convergence checker.
     */
    public static final double DEFAULT_CONV_THRESHOLD = 0.88;
    /**
     * Zero disables the consecutive convergence-stagnation limit.
     */
    public static final int DEFAULT_MAXCONV = 0;
    /**
     * Fallback minimum generation index before convergence analysis can trigger its configured condition.
     */
    public static final int DEFAULT_MINGEN_BEFORE_CHECK = 5;

    // Bias and diversity control
    /**
     * Fallback dominant-genotype fraction limit; ordinary simulator may stop when bias exceeds it.
     */
    public static final double DEFAULT_MAXBIAS = 0.5;
    /**
     * Fallback fitness-dispersion limit; ordinary simulator may stop when sigma is below it.
     */
    public static final double DEFAULT_SIGMA_FACTOR = 1.0;

    /**
     * Disables the ConvergenceChecker helper bias gate; MainSimulator performs a separate configured check.
     */
    public static final boolean BIAS_CHECK_ENABLED = false;
    /**
     * Disables the ConvergenceChecker helper sigma gate; MainSimulator performs a separate configured check.
     */
    public static final boolean SIGMA_CHECK_ENABLED = false;

    /**
     * Fallback count threshold used by convergence and DPE logic.
     */
    public static final int DEFAULT_FEW_THRESHOLD = 2;

    // Report output (GAucsd report.c / measure.c parity)
    /**
     * Disables ordinary report output by default.
     */
    public static final boolean DEFAULT_REPORT_ENABLED = false;
    /**
     * Fallback filename for the ordinary whitespace-separated statistics report.
     */
    public static final String DEFAULT_REPORT_FILE = "ga_output.txt";
    /**
     * Fallback interval of one generation between report records.
     */
    public static final int DEFAULT_REPORT_INTERVAL = 1;

    /**
     * Prevents construction of the constants holder.
     */
    private Constants() {}
}
