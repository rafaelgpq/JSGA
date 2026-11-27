package com.rafaelgpq.jsga.optimization;

/** The stopping rule that ended a successfully returned generic run. */
public enum TerminationReason {
    /** The problem reported the current best fitness as solved. */
    SOLVED,
    /** The configured number of completed reproduction generations was reached. */
    GENERATION_LIMIT,
    /** The direct-evaluation budget cannot admit the next complete offspring generation. */
    EVALUATION_BUDGET
}
