# Evaluation accounting in JSGA

This document characterizes the implementations reviewed at `66fd555928f8b5174e27e90c35e48075bd177c62`, with P6-D1 contract tests. It defines the existing counting boundaries before later statistics and stopping work. It introduces no new runtime policy or claim of equivalence to GAucsd C.

## Counting boundaries

| Path | What its published count represents | What it does not establish |
| --- | --- | --- |
| Generic `OptimizationResult.getEvaluations()` | Successful finite objective evaluations made directly by `GeneticAlgorithm` during initialization and child production | Unique solutions, all objective work hidden inside operators, or an attempted-call ledger after failure |
| Binary `FitnessEvaluator.evaluate(population)` | Successful finite evaluations of dirty individuals in that returned batch | Population size, clone count, sharing recalculations, or an atomic batch when a callback fails |
| Binary `MainSimulator` cumulative ledger | Initial/load evaluations plus returned counts from subsequent evaluator batches, with saved history added when available | A strict per-call evaluation cap or reconstruction of missing checkpoint history |
| `MeasureEngine.update(population, totalTrials)` | The explicitly supplied cumulative ledger | Objective calls made by measurement itself |
| Legacy `MeasureEngine.update(population)` | Previous measurement trials plus the observed population size | A measured objective-call total when fitness is cached |

An evaluation means one invocation at the corresponding runner/evaluator boundary. A callback can perform arbitrarily much work internally. These counts do not measure distance calculations, local-search proposals, elapsed time, or every call a custom operator might make directly to an objective.

## Generic runner

Source: `src/main/java/com/rafaelgpq/jsga/optimization/GeneticAlgorithm.java` and `OptimizationResult.java`.

All solve overloads share the same runner. Initialization evaluates the full initial population, including when the configured generation budget is zero or the initial best solution is already solved. Each completed generation retains one elite without reevaluation and evaluates every one of the other child slots once. Identity/no-op variation and repeated references to the same immutable solution do not skip those evaluations. Mutation is called even at mutation rate zero; the crossover gate and existing draw semantics are unchanged.

For a successfully returned run under this current one-elite policy, population size N and G completed reproduction generations give E = N + G × (N − 1). For N=4 and G=3, E=13; for G=0, E=4. This is a characterization of this policy, not a formula for alternative replacement policies or the binary engine.

Prepared selection reads cached scores. Preparing or sampling tournament, roulette, SUS, or linear rank does not add objective evaluations. Both objective directions have the same accounting rule.

A solution found in the first child does not interrupt the generation. The runner completes the remaining child slots before checking its solved condition. For N=4, a first-generation solution still returns G=1 and E=7.

If a callback throws or returns a nonfinite score, solve throws and publishes no `OptimizationResult`. External callback observers can record attempts, but the current API returns no partial result or attempted-call ledger. No transactional rollback is promised.

Custom variation may invoke `problem.evaluate` independently. For a four-member, one-generation fixture with one extra objective call inside each of three mutation callbacks, the runner reports seven evaluations while the external observer records ten objective calls. A future evaluation budget must specify how such work is metered before claiming a universal objective-call cap.

## Binary evaluation, caching, and sharing

Source: `src/main/java/com/rafaelgpq/jsga/evaluation/FitnessEvaluator.java`, `model/SimpleIndividual.java`, and `model/PopulationFactory.java`.

Only individuals whose `needsEvaluation` flag is true invoke the objective. After a finite result, raw fitness and adjusted fitness are stored, the flag is cleared, and the successful batch count increases. Evaluating an already clean population returns zero. Cloning preserves the cached scores and dirty flag. Dirty flags, rather than uniqueness of genomes or object identities, govern reevaluation.

A four-member contract fixture returns batches [4, 0, 1, 0, 0, 4]: initial evaluation, clean repeat, one explicitly dirtied individual, clean repeat, clean clone, and clone marked wholly dirty. The observed objective-call total is nine.

Low-level gene edits require the appropriate invalidation by their caller. Callers must maintain dirty flags when changing genomes; DPE and genetic operators manage invalidation on their mutation paths. This audit does not introduce automatic invalidation or bless arbitrary gene edits that leave stale fitness marked clean.

Fitness sharing recalculates adjusted fitness from cached raw fitness after the evaluation pass, including a pass with zero objective calls. Changing the population's composition can therefore change adjusted scores without increasing the evaluation count. The retained sharing fixture uses raw scores [-8, -8, -4], then a clean cloned subset with raw scores [-8, -4]; it observes the adjusted score changing from -6 to -8 with zero new objective calls.

A later failure can leave earlier individuals successfully cached and earlier statistics callbacks applied. The failing invocation returns no batch count; the failing individual remains dirty when its nonfinite score is rejected. Retrying is not an atomic rollback/replay of the entire original batch.

## Binary simulator and restart ledger

Source: `src/main/java/com/rafaelgpq/jsga/MainSimulator.java` and `checkpoint/CheckpointReader.java`, `CheckpointWriter.java`, and `CheckpointState.java`.

The simulator evaluates the loaded population once. With a known saved count, the starting ledger is saved history plus actual evaluations required on load. With no saved count, the ledger starts with evaluations performed on load; earlier history remains unknown. A legacy checkpoint's missing count is not evidence of zero historical work.

Each produced population contributes the actual evaluator return value. DPE can dirty changed individuals. When enabled, diversity handling is followed by another evaluator pass, whose actual return value is added as well. Clean clones need not contribute new calls. Measurement, reports, best-set tracking, and checkpoint writing receive the cumulative ledger rather than estimating it from population size.

Checkpoint records preserve raw fitness, adjusted fitness, and dirty flags. Known evaluation counts round-trip in the header. The legacy format can omit the count and RNG snapshot; count-history availability and RNG fallback are separate concerns.

The binary simulator observes generation indices from zero through `max.generations - 1`; it does not reproduce after the final observation. A fresh uninterrupted run with no early stop therefore has one fewer reproduction step than observed generations. The generic result's generations instead count completed reproduction steps. Their names do not imply interchangeable iteration formulas.

Restart remains restricted to its supported subset. Configuration validation rejects DPE, schema analysis, and unsupported stateful stagnation/convergence history on restart. Generic runner checkpoints are not implemented. This packet does not extend persistence support.

## Measurement, statistics, and stopping

Source: `src/main/java/com/rafaelgpq/jsga/measure/MeasureEngine.java`, `track/StatisticsTracker.java`, `core/DoneChecker.java`, and `config/FlagConfigurator.java`.

The explicit measurement overload accepts a nondecreasing cumulative total. Repeated observations can keep that total unchanged while incrementing the number of observations. The legacy overload adds population size for each observation. With four clean individuals and two observations, explicit totals can remain four while the legacy overload reaches eight; neither measurement call invokes an objective.

MeasureEngine's online/offline aggregates summarize population observations. Optional FitnessEvaluator statistics hooks run for successful dirty evaluations. Those sampling boundaries differ; detailed statistics names and consolidation belong in the following statistics packet. MainSimulator uses the explicit measurement overload.

When enabled, binary done checking compares the cumulative ledger with a positive trial limit at observation boundaries. It occurs after initialization or completed produced-population evaluation passes. The limit is not enforced before each callback, so a batch can cross the configured threshold. A zero trial limit disables that particular limit. The generic runner currently offers a generation budget and a solved predicate, not an evaluation-budget setting.

No strict evaluation cap, configurable generic elitism, generic checkpoint support, or new stopping criterion is introduced here. They require separately scoped semantics and tests.

## Retained evidence

The new `EvaluationAccountingContractTest` directly asserts the following behavior without Mockito, reflection, global RNG edits, locale changes, or output capture:

- Generic counts across both directions, all solve overloads, and all four prepared selection policies, with shared immutable solution references and zero-rate variation.
- Zero-generation and initially solved initialization; completion of the generation after a solved first child.
- Binary dirty-cache/clone batches, sharing on a clean subset, and explicit versus legacy measurement totals.
- Partial binary failure, generic failure without a result, and custom-operator objective calls outside the runner's own counter.

Existing integration evidence includes:

- `FitnessEvaluatorTest#evaluatesOnlyDirtyIndividualsAndReturnsTheNumberOfObjectiveCalls`
- `FitnessEvaluatorTest#countsAndReportsEverySuccessfulEvaluationToStatistics`
- `FitnessEvaluatorTest#rejectsNonFiniteFitnessAndLeavesIndividualDirty`
- `FitnessEvaluatorTest#fitnessSharingRecalculatesEveryAdjustedScoreFromCachedRawFitness`
- `MeasureEngineTest#tracksMinimizationMetricsAndCumulativeObjectiveEvaluationCount`
- `MeasureEngineTest#implicitTrialCountsAndNegativeWindowUseTheSigmaFormula`
- `MainSimulatorTest#mainRunsFromTheSuppliedConfigurationAndHonorsTheGenerationCap`
- `MainSimulatorTest#mainStopsAtConfiguredObjectiveEvaluationLimit`
- `MainSimulatorProblemTest#simulatorWritesCheckpointAndResumesAtSavedGeneration`
- `MainSimulatorProblemTest#checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun`
- `MainSimulatorRngTest#gaussianCacheSurvivesRestartAndMatchesUninterruptedRun`
- `CheckpointRoundTripTest#roundTripsRandomSnapshotAndEvaluationCount`
- `FlagConfiguratorTest#restartRejectsStatefulTerminationHistory`
- `FlagConfiguratorTest#validateRequiresRestartCheckpointAndValidSchemaOutput`

These are JSGA behavior assertions. The descriptions of source-only boundaries above remain explicitly scoped to the reviewed implementation. This document contains no claim of Java 17 runtime certification, new full-suite measurements, or direct GAucsd C equivalence.

## P6-F — current generic evaluation budgets and termination reasons

This section describes the generic runner after P6-F. Earlier sections retain the P6-D1 audit at its named checkpoint; their statements that an evaluation-budget setting was not yet available are historical. Binary evaluator, measurement, trial-limit and restart semantics above remain unchanged.

The original six-argument OptimizationConfig constructor disables evaluation-budget stopping (`maxEvaluations = 0`). A new seven-argument constructor appends a `long maxEvaluations` after `seed`; `getMaxEvaluations()` exposes it. Zero means unlimited. Negative values and positive values smaller than the configured population size N are rejected when the configuration is constructed. A positive budget therefore always permits the entire initial population. A zero-generation or initially solved run still evaluates all N initial slots.

The hard cap covers only successful finite objective calls made directly by GeneticAlgorithm. It does not meter arbitrary objective calls inside operators, observers, local search, or the objective itself. Such work can make an external objective-call total exceed the runner's cap. This setting is not a cap on elapsed time, attempted calls on failure, unique solutions, binary evaluator batches, or all work performed by user callbacks.

Under the current one-elite replacement policy, each complete reproduction generation needs N-1 direct evaluations. Before preparing selection or drawing any next-generation randomness, the runner admits that generation only if at least N-1 evaluations remain. It checks `maxEvaluations - evaluations < N - 1`, avoiding addition overflow. It returns the last complete population's incumbent rather than creating a partial generation. No sampler is prepared and no generation gate, variation, evaluation, or extra observation occurs for a denied generation. Thus E = N + G*(N-1) still holds, E never exceeds a positive cap, and an unused remainder is allowed. N=4 with cap=8 completes one generation and returns E=7; cap=6 returns the initialized population at G=0 and E=4.

OptimizationResult retains its four existing public getters and adds `getTerminationReason()`, returning one of:

| Reason | Meaning |
| --- | --- |
| `SOLVED` | The problem's existing solved predicate accepted the best fitness at a completed-population boundary |
| `GENERATION_LIMIT` | The configured number of completed reproduction generations was reached |
| `EVALUATION_BUDGET` | The positive budget cannot admit the next entire offspring generation |

Precedence preserves the existing execution order. Deliver the initial optional observation, then check solved. If not solved, the generation limit is checked before next-generation budget admission. After any admitted complete generation, update the incumbent and counters, deliver its optional observation, then check solved. Solved therefore wins at a just-completed generation even if both limits are reached there. For an unsolved run at its generation limit, GENERATION_LIMIT wins an exact-budget tie; with maxGenerations=0 and cap=N it also wins. EVALUATION_BUDGET applies only when another generation is otherwise allowed but cannot fit. It need not mean the numeric cap was fully consumed.

No mid-generation solved check is introduced. A solved first child still finishes every admitted child slot, then observes and stops. A successful observed run still delivers G+1 immutable snapshots, with no duplicate final snapshot on budget termination. Legacy unobserved overloads still do not construct ObjectiveStatistics and keep their finite-objective numeric acceptance. Observer or objective exceptions propagate; an unsuccessful solve publishes no partial OptimizationResult or termination reason.

For example, `new OptimizationConfig(8, 5, 3, 0.8, 0.4, 42L, 22L)` can complete two reproduction generations, E=22, and then returns EVALUATION_BUDGET unless the problem is solved earlier. The same six-argument configuration remains unlimited by evaluations. Both objective directions and all existing solve overloads use this admission rule. Seeded reference tests retain tournament, roulette, SUS and linear-rank parent traces and RNG sentinels.

No binary trial_limit behavior changes: it remains a boundary check that can be crossed by a completed batch, rather than this generic generation-admission cap. No generic CLI setting, checkpoint format, configurable elite count, stagnation/target policy, cancellation, timeout, result history, or observer-driven stopping is added in P6-F.

## P7-B — policy-planned direct evaluations (current explicit replacement API)

The named solveWithReplacement entry points add opt-in replacement. The existing solve entry points still use the one-elite default and preserve the P6-F behavior above. This section extends that accounting to explicit policies; earlier one-elite formulas are not a universal formula for every replacement policy.

An otherwise allowed cycle calls offspringCount(N) once, requiring a positive int M. Planning precedes budget admission and allocates no offspring list. A positive budget admits the cycle only when maxEvaluations-evaluations >= M; otherwise no mating preparation, child allocation/evaluation, replacement or duplicate observation occurs. The plan itself has been called. Custom M may exceed N; 2L*M is the exact long parent-pick budget. Every admitted child slot is directly evaluated once, including duplicate solution references, identity variation or a child later discarded by replacement.

For completed cycles with counts M1..MG, successful results publish E=N+sum(Mg). Fixed generational E elites require M=N-E, so E_direct=N+G*(N-E). Default E=1 retains N+G*(N-1). The positive cap still must fit full initialization N; zero disables it. Unused remainder, generation-limit precedence and solved-after-complete-cycle behavior remain explicit. Neither replacement nor observation adds a direct objective evaluation by the runner. Arbitrary extra work inside custom callbacks remains outside this meter.

Replacement validates a complete N-member list of supplied evaluated-wrapper identities; repeated supplied identities are permitted, while foreign or rewrapped cached-score records are rejected. All directly evaluated children count toward the best-ever result/solved check even when discarded. The published observations summarize the actual survivor population and may have a worse best score than the retained result incumbent. Failure after child evaluation returns no partial result or partial-generation snapshot and does not roll back the objective work already done.

Binary dirty-flag evaluation, trial_limit boundary checks and supported checkpoint/restart semantics are unchanged. No generic persistence or universal objective-work cap is introduced.

## P7-C — rejected steady-state children still count

The opt-in SteadyStateReplacement plans M=1 and replaces the first worst parent only when the child's cached raw score is strictly better. Tied or worse children are rejected from the survivor population, but the runner has already directly evaluated the child. Every completed cycle therefore advances generation/evaluation metadata even after rejection: E_direct=N+G, with two parent picks per admitted cycle and G+1 observed snapshots.

For N=4, cap=7 and a generation limit above three, three cycles fit, whether their children are accepted or rejected. The result reports G=3/E=7/EVALUATION_BUDGET, with no fourth child evaluation or duplicate final observation. Default one-elite generational replacement still uses N+G*(N-1). A cycle count is not an equal-work comparison across these policies.

The P7-B budget admission, full initialization, solved/limit precedence, best-ever result, survivor-snapshot, direct-call-only metering and failure rules remain unchanged. No count is refunded on rejection. No binary trial-limit or persistence change is made.
