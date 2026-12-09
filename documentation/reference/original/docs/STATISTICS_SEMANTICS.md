# Statistics semantics and snapshot boundaries

P6-E1 records the statistics behavior inspected at `1aa2a189be346205427ad8d34d58ba202a4f9bd9`, following [evaluation accounting](EVALUATION_ACCOUNTING.md). It retains compatibility tests before a separately scoped statistics implementation. It adds no runtime snapshot API, observer, aggregate implementation, configuration flag, or persistence format.

## Current statistics are not one interchangeable counter

| Component | Score source and sampling boundary | Current meaning |
| --- | --- | --- |
| Binary `MeasureEngine` | `Individual.getFitness()`, once per population observation | Adjusted population fitness; minimization-oriented statistics |
| Optional `FitnessEvaluator` / `StatisticsTracker` hooks | Raw finite objective result, once per successfully evaluated dirty individual | Calls `incrementTrials`, `updateBest`, `accumulateOnSum(raw)`, and `accumulateOffSum(getBest())`; the supplied tracker owns its aggregate implementation |
| Generic `OptimizationResult` | Cached objective fitness in the runner's selected incumbent | Best solution/fitness, completed reproduction generations, and direct runner evaluations; no population mean, deviation, or history API |

MainSimulator uses MeasureEngine with the explicit cumulative evaluation ledger. Its normal evaluator construction uses the sharing configuration and does not install a StatisticsTracker. The optional interface is not a second concrete statistics engine that can be silently substituted into the simulator.

Source anchors: `src/main/java/com/rafaelgpq/jsga/measure/MeasureEngine.java`, `evaluation/FitnessEvaluator.java`, `track/StatisticsTracker.java`, `MainSimulator.java`, and `optimization/OptimizationResult.java`.

## Exact MeasureEngine meanings

Let an accepted observation t contain n fitness values f(t,i), and let T be the number of accepted observations. The implementation uses minimization for the population best.

- Current average A(t) is the arithmetic mean of the current observation's `getFitness()` values.
- Current population best B(t) is the minimum current `getFitness()` value.
- `getOnline()` is the arithmetic mean of A(1) through A(T). Each observation has one vote.
- `getOffline()` is the arithmetic mean of B(1) through B(T). It is not the mean of the best-ever incumbent sequence.
- `getGeneration()` is T, the number of accepted observations. Trace output labels its first observation Gen 0; the getter returns 1 after that observation.
- `getTrials()` uses the explicit supplied cumulative ledger. Equal ledger values are allowed across repeated observations. The legacy one-argument update instead adds observed population size; see the accounting document.

Population sizes and evaluation deltas do not weight the online/offline means. Observing [-8, -4] at ledger 2 and [2, 4, 6] at ledger 102 yields current average 4, online -1, offline -3, observations 2, and trials 102. The pooled mean of all five fitness values would be 0; that is a different metric.

For observations [-8, -6] followed by [-4, -2], offline is (-8 + -4) / 2 = -6. The best-ever incumbent is -8 after both observations; averaging that incumbent sequence would instead give -8. Preserve the distinction in plots and field names even when elitism happens to make both sequences agree.

## The worst reference is configuration-dependent

`getWorst()` is a reference used by the legacy measurement policy, not always the current population maximum.

| `windowSize` | Meaning |
| --- | --- |
| 0 | Maximum observed fitness over the accepted observation history |
| Positive W | Maximum of the most recent W population maxima, using only populated window entries |
| -1 | Current average + `sigFactor` × current sample standard deviation |

The sample standard deviation uses the n−1 denominator, with zero for a singleton. For [-4, -2], the mean is -3 and sample deviation is sqrt(2). With sigma factor 1, the reference is -3 + sqrt(2), not the population maximum -2. For singleton [-5], the reference is -5.

For successive population maxima [-2, -4, -6, -8], a two-observation window gives references [-2, -2, -4, -6]. The zero-window historical reference remains -2 throughout. These decreasing maxima explicitly test expiration of older values.

The existing implementation scales values during its statistics calculation and rejects statistics outside the finite numeric range. For [-Double.MAX_VALUE, Double.MAX_VALUE], the sample deviation exceeds the finite double range. A successful new observation is not published on this rejection. This is a bounded existing numeric policy, not a guarantee of exact real-number arithmetic for every double-valued dataset.

## Raw objectives and adjusted scores remain distinct

Fitness sharing can change adjusted fitness without invoking the objective again. MeasureEngine reads adjusted `getFitness()`, not `getRawFitness()`.

The retained fixture evaluates genes with raw scores [-8, -8, -4]. Sharing produces adjusted scores [-6, -6, -4]. Measuring that population yields current mean -16/3, online -16/3, offline -6, and historical worst -4. It does not report raw mean -20/3 or raw best -8. The objective callback count remains three; measurement changes no genes, cached raw/adjusted values, or dirty flags.

A later edit of the source population does not retroactively change values already computed by MeasureEngine. Another update creates a new observation and updates its mutable aggregate state. The engine itself is not an immutable historical snapshot or stored run history.

## Rejections and output switches

Rejected inputs, decreasing ledgers, and nonfinite statistics leave the currently published average, online/offline values, worst reference, ledger, observation count, and rolling history unchanged. The contract test compares a rejected-update sequence with a clean reference sequence through subsequent valid observations; no private-field inspection is needed.

Online/offline tracking switches control their trace visibility. Their values are still computed when those switches are false. Trace itself remains opt-in. P6-E1 uses trace=false and makes no output, locale, or global RNG changes. Existing output formatting and canonical fixture bytes remain unchanged.

## Design decisions for the next implementation packet

These are semantic requirements for separately reviewed future snapshot/observer work, not claims that those APIs now exist:

1. Separate an immutable population observation from any mutable run-history accumulator. A snapshot retains scalar values or defensive copies; it must not retain a mutable Population, solution object, callback, or RNG solely to recompute statistics later.
2. Label score basis explicitly. Raw objective statistics, sharing-adjusted fitness, and selection weights are different quantities. Generic objective snapshots use objective scores; a binary compatibility adapter must label and preserve the legacy adjusted-score meaning rather than silently changing reports.
3. Carry objective direction explicitly in new objective statistics. The current binary measurement contract remains minimization-oriented; a new MAX implementation must use direction-aware best/worst comparisons without rewriting accepted binary behavior.
4. Distinguish zero-based observation index, completed reproduction generations, and cumulative evaluations. Do not reuse the MeasureEngine observation count as the generic runner's reproduction count or infer evaluations from population size.
5. Use unambiguous names for current-population best, best-ever incumbent, current mean, mean of observation means, and mean of observation bests. Optional evaluation-weighted metrics need their own names and sampling boundary.
6. Declare sample versus population deviation and singleton behavior. Validate finite inputs and define the overflow/rejection policy before a new numeric implementation is accepted; compatibility changes require explicit tests rather than a silent algorithm swap.
7. Build observations from already cached scores. Snapshot construction and observation delivery must not evaluate solutions, consume RNG draws, alter dirty flags, or change the objective ledger.
8. Define observation timing and ownership before wiring an observer into solve. Preserve existing overloads, default traces, result values, and early-stop behavior. No extra observation may cause another objective evaluation.
9. Keep history allocation and observers opt-in. Do not add an unbounded stored history by default. Failed observations must not corrupt previously published aggregate state.
10. Treat checkpoint history and benchmark exports as separate support decisions. Current checkpoints do not certify persistence of a new accumulator or observer. A benchmark must label adjusted/raw scores and observation/evaluation axes explicitly.

P6-E2 should implement a narrowly scoped immutable objective-score snapshot and its numeric/ownership tests, then plan opt-in generic-runner integration. Its exact API and allowed paths must be reviewed in its handoff. No P6-E2 production code is authorized by this document. Stopping/evaluation-budget work and the final Phase 6 integration gate follow the statistics work.

## Evidence and limits

`StatisticsSemanticsContractTest` retains eight fixed contract tests for observation weighting, current-best versus best-ever, window expiration, sample deviation/singletons, adjusted-score measurement, cached measurements, atomic rejection, and output-switch computation semantics.

Existing tests remain in place, including `MeasureEngineTest#tracksMinimizationMetricsAndCumulativeObjectiveEvaluationCount`, `MeasureEngineTest#implicitTrialCountsAndNegativeWindowUseTheSigmaFormula`, `MeasureEngineTest#rejectsInvalidWindowsAndDoesNotCommitAnInvalidObservation`, and `EvaluationAccountingContractTest#explicitMeasurementUsesTheSuppliedLedgerWhileLegacyMeasurementCountsObservations`.

The audit describes JSGA code and retained assertions. It does not independently establish equivalence with GAucsd C or GAlib, introduce maximization into MeasureEngine, or certify new runtime/JAR compatibility. Full build and coverage measurements belong to the actual packet run record and current status guide.

## P6-E2 — available immutable objective-score snapshot

The E1 sections above retain the inspected legacy behavior and design requirements. P6-E2 adds `com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics` as a standalone immutable value; it does not wire snapshots into either runner.

`fromObjectiveScores(completedGenerations, evaluations, direction, scores)` summarizes a nonempty finite array of cached raw objective scores. It reports explicit completed reproduction generations and cumulative evaluations, population size, MIN/MAX direction, current best/worst, arithmetic mean and sample standard deviation (n−1; singleton zero). Metadata must be nonnegative; no evaluation count is inferred from population size. Callers supply raw objective scores; the factory cannot infer whether arbitrary numeric inputs came from sharing or selection weights.

The value copies its input during construction, retains only scalars and direction, and stores no solution, Population, callback, RNG or history. Strict best/worst ties retain the first score, including signed zero. Mean/deviation zero is canonical positive zero. Power-of-two scaled compensated arithmetic handles ordinary cases; a rare wide-exponent mean fallback uses exact BigDecimal input accumulation and DECIMAL128 division. Corrected residuals define sample deviation. Computed nonfinite summaries are rejected; double rounding, including underflow to zero, remains possible.

There is no best-ever accumulator, online/offline aggregate, observer, default run history, checkpoint format, automatic budget enforcement or MeasureEngine replacement in E2. The existing binary measurement continues to use adjusted fitness. Opt-in generic-runner observations are planned for a separately reviewed E3 packet and must preserve existing outputs, RNG draws and evaluation counts.

## P6-E3 — opt-in generic-runner observations

The six-argument `GeneticAlgorithm.solve(problem, config, crossover, mutation, parentSelection, observer)` adds a required `Consumer<? super ObjectiveStatistics>` to explicitly observed runs. Existing two-, four-, and five-argument overloads remain unobserved and do not calculate ObjectiveStatistics, allocate score arrays for observations, or acquire the optional snapshot's numeric restrictions.

The observer runs synchronously on the calling thread after full initialization and after each fully completed reproduction generation, before that population's solved check. A successful run with G completed generations delivers G+1 snapshots: completedGenerations 0 through G. A zero-generation or initially solved run still delivers its fully evaluated initial snapshot. A solution found in the first child still completes the generation before observation and stopping.

Each snapshot uses cached raw objective scores in population order, including the elite and every child slot, the direction resolved once for that run, and the runner's actual generation/evaluation counters. Library observation delivery adds no objective evaluation or RNG draw. It does not change selection preparation budgets, lazy draws, variation gates, or evaluation-count semantics. Callback code that performs its own objective calls, RNG draws, or mutations has its own side effects; it is not a universal metered evaluation boundary.

No observer or history is stored in runner fields. Callers may retain the immutable snapshots themselves. Nested calls using the same stateless runner keep their own RNGs and observers. No asynchronous execution, automatic plotting, history store, best-ever aggregate, observer-driven stopping, binary adapter, or new checkpoint support is added.

All collaborators are validated before initialization. An observer's unchecked exception propagates unchanged and aborts the observed run. Snapshot construction also can fail, for example when finite scores have an unrepresentable sample deviation; the failing snapshot is not delivered and no result is returned. Earlier delivered snapshots remain valid. Failed initialization or a failed child evaluation does not publish a partial population. The existing unobserved overloads retain their prior numeric acceptance, including finite scores whose optional sample deviation would overflow. The six-argument overload must not silently skip an invalid summary or weaken ObjectiveStatistics validation.

## P7-B — observations with explicit replacement

The observed solveWithReplacement form keeps synchronous initial and completed-cycle delivery, using cached raw scores and actual direct-evaluation metadata. The unobserved named form, like every legacy unobserved solve, constructs no ObjectiveStatistics. The legacy solve overloads remain on the default one-elite policy.

An explicit replacement cycle produces its planned M children, validates the N supplied-identity survivors, copies the survivor list, updates the best-ever incumbent from all directly evaluated children, increments completed generations and then publishes the survivor snapshot before checking solved. Snapshot best/worst/mean/deviation describe that survivor population, not all generated children or the global incumbent. With zero elites, parents [1,2,3,4] and children [10,20,30,40] under minimization, the final snapshot's best is 10 while the result's best-ever fitness remains 1. A solved child that a custom policy discards remains a valid result incumbent and can cause SOLVED after the full cycle, even when the survivor snapshot does not contain it.

Successful G-cycle runs still publish G+1 snapshots. Metadata uses N+sum(Mg), not an assumed N+G*(N-1) for every explicit policy. A denied budget plan publishes no duplicate final snapshot. Planning, child, replacement or snapshot validation failure publishes no partial-generation snapshot; observer exceptions propagate unchanged. Earlier immutable snapshots remain valid. Numeric restrictions of optional summaries, raw-versus-adjusted statistics, hidden-callback-work boundaries and binary measurement behavior are unchanged.
