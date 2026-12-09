package com.rafaelgpq.jsga.optimization;

/**
 * Stopping rule for a successfully returned generic optimization run. Exceptions abort the run rather than producing a termination reason.
 */
public enum TerminationReason {
    /**
     * The problem's solved predicate accepted the best-ever directly evaluated score.
     */
    SOLVED,
    /**
     * The maximum completed replacement cycles were reached without a solved result.
     */
    GENERATION_LIMIT,
    /**
     * The remaining direct-evaluation budget could not admit a complete planned offspring batch; some budget may be unused.
     */
    EVALUATION_BUDGET
}
