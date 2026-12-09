# Phase 6 Shared Semantics Review (P6-G)

**Status: READY FOR FINAL PHASE 6 REVIEW.** This report does not approve itself, close Phase 6, start Phase 7, or claim full engine/GAlib unification. Final commit identity belongs in the external final record to avoid a self-referential commit hash.

## Accepted implementation and documentation-only gate

Accepted implementation checkpoint: `a5dff3ff50e7eb9dff596acc03e58329a2af0b02` (P6-F). P6-E2 and P6-E3 remain accepted. This gate changes only README.md, PHASE-CONTINUATION-STATUS.md and this report. Production, tests, resources, build/wrapper/dependencies and fixtures are unchanged.

Accepted Phase 6 work comprises shared direction-aware FitnessWeights, prepared ParentSelection/ParentSampler contracts, tournament/roulette/SUS/linear-rank policies and runner wiring, explicit evaluation accounting, statistics semantics, immutable ObjectiveStatistics, opt-in observations, and direct evaluation budgets with termination reasons. The GAucsd-derived binary engine remains available with its separate behavior and limits.

The current status guide now has one last-accepted entry and no longer calls implemented evaluation budgets pending. Current TSP/VRP stopping prose distinguishes the unlimited default examples from an enabled cap. README distinguishes generic MIN/MAX raw objectives from binary minimization/adjusted fitness, removes unsupported C-equivalence assertions, and links the current contracts. Historical reports and compatibility evidence are preserved.

## Accepted configured build, explicitly reused

This gate reuses the successful P6-F run after verifying its tested inputs, complete manifest, logs, source ZIP, XML, protected hashes and unchanged code/build/test tree. It does not claim a new clean Maven run or new JUnit tests.

- Command: `bash ./mvnw clean verify`, exit 0, BUILD SUCCESS.
- Runtime: Oracle Java 25.0.1; Maven wrapper 3.9.6; compiler release 17.
- Surefire: **85 suites / 676 tests / 0 failures / 0 errors / 0 skips**.
- JaCoCo root LINE: **3,904 covered / 65 missed = 98.36%**; root BRANCH: **2,410 / 219 = 91.67%**.
- Configured gates remain 95% line / 85% branch and pass.
- Changed F classes: OptimizationConfig 30/0 lines, 26/0 branches; OptimizationResult 12/0 lines; TerminationReason 4/0 lines; GeneticAlgorithm 88/0 lines, 37/1 branches.
- The runner's remaining missed branch is the defensive null-name arm, also present in E3. This is not evidence of a missing budget case or a reason to change validation merely for coverage.
- All 92 F evidence checksums verify and cover the complete supplied bundle. Its source ZIP contains 238 regular files matching accepted HEAD byte for byte; directory entries are separate.
- Accepted F source ZIP SHA-256: `58ff4bce528db039d55721898152b1f1660385ca2bca07c189cb40c171ce80f3`.
- Golden fixture SHA-256 remains `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

F did not include the requested separate run-summary file. Its actual COMMANDS.json, versions, focused/full logs, fresh XML, source ZIP and complete verified manifest supply the accepted evidence. The gate's external RUN-RECORD.md summarizes both that reused basis and its newly executed checks; it is not represented as an original historical F receipt.

## Claim-to-evidence map

| Claim | Retained test method | Asserted behavior |
| --- | --- | --- |
| Direction-aware weights and frozen legacy bits | `FitnessWeightsTest#matchesFrozenMinimizeAndMaximizeBitOracles` | Literal raw-bit oracles for MIN/MAX mappings |
| Prepared score snapshots | `TournamentParentSelectionTest#prepareCopiesScoresSoMutatingTheSourceListHasNoEffect` | Copied scores survive caller edits |
| Roulette seeded runner replay | `RouletteParentSelectionTest#sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces` | Literal parent traces and next RNG sentinel |
| SUS seeded runner replay | `StochasticUniversalParentSelectionTest#sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces` | Lazy correlated rounds and runner replay |
| Linear-rank tie semantics | `LinearRankParentSelectionTest#nontrivialTieGroupsReceiveTheirMeanOrdinalWeights` | Equal-score groups receive their mean ranks |
| Direct evaluation counts | `EvaluationAccountingContractTest#genericCountsEveryChildSlotForAllOverloadsAndBuiltInPolicies` | One elite and every nonelite slot counted |
| Binary cache accounting | `EvaluationAccountingContractTest#binaryCachingAndCloningUseDirtyFlagsRatherThanChildOrGenotypeCounts` | Dirty flags, not population or genome uniqueness, govern calls |
| Immutable snapshots | `ObjectiveStatisticsTest#laterArrayEditsAndOtherSnapshotsDoNotAlterAnExistingSnapshot` | A later input-array mutation cannot change a retained summary |
| Observed default compatibility | `GeneticAlgorithmObservationTest#allPoliciesKeepLiteralParentsResultsAndRandomSentinelsWithObservation` | All four policies retain fixed MIN/MAX traces and RNG states |
| Legacy numeric acceptance | `GeneticAlgorithmObservationTest#threeLegacyOverloadsDoNotComputeAnUnrepresentableOptionalSummary` | Legacy paths do not calculate optional statistics |
| Budget admission and no extra work | `GeneticAlgorithmEvaluationBudgetTest#insufficientRemainderStopsBeforePreparationSamplingOrAnyGateDraw` | Denied generation returns before selection or randomness |
| Budget/solved precedence | `GeneticAlgorithmEvaluationBudgetTest#solvedFirstChildStillCompletesGenerationAndWinsBothLimitTies` | Complete generation then solved wins simultaneous limits |
| Budgeted real-domain replay | `GeneticAlgorithmEvaluationBudgetTest#budgetedTspAndContinuousRunsReplayAgainstTheSameCompletedGenerationReference` | Typed TSP and continuous runs match a same-generation reference |

The packaged golden/restart/RNG tests remain part of the configured suite. These assertions establish JSGA behavior within their tested cases, not exact original-C equivalence or universal convergence.

## Contract limits and deferred work

- Binary MainSimulator and typed GeneticAlgorithm remain separate loops. No full engine or GAlib integration is claimed.
- Binary measurement uses adjusted fitness and distinct observation aggregates. ObjectiveStatistics describes one population's cached raw objective scores with explicit generation/evaluation metadata; it does not evaluate, retain an automatic history, or turn MeasureEngine into a maximization API.
- Observations are opt-in, synchronous and delivered after full initialization and every completed generation before solved checks. Legacy unobserved overloads retain their numeric acceptance. Callback/snapshot/objective failures return no partial OptimizationResult.
- The six-argument OptimizationConfig keeps budgets disabled. A positive seventh maxEvaluations argument must fit the full initial population. Each complete one-elite generation needs N-1 remaining direct runner evaluations; denied generations do no selection, gate, variation, evaluation or extra observation. A remainder may remain unused.
- Successful runs still satisfy E=N+G*(N-1). The cap does not universally meter arbitrary objective work inside operators, observers, local search or the objective itself. Binary trial_limit remains a boundary check that can be crossed by a completed batch.
- Solved is checked at completed-population boundaries after observation. Solved wins at a just-completed boundary; an unsolved generation-limit tie wins before admission of a next generation. No new stagnation/target policy, cancellation, timeout, configurable elitism or generic checkpoint is implemented.
- Binary restart retains its supported subset and history restrictions; generic checkpoints are absent. No new persistence format is introduced.
- Compiler release 17 and class-file major version 61 do not certify running on a Java 17 JVM. Runtime certification, broader JAR/release compatibility and benchmarks remain release-readiness work.
- No performance or optimality guarantee, whole-library thread-safety guarantee, complete cross-seed statistical study, or original-C oracle claim is made.

## Newly executed public-JAR and example checks

The following section is generated only after actual successful gate execution. It records the local commands/results separately from the reused configured build.

- Actual gate start: `a5dff3ff50e7eb9dff596acc03e58329a2af0b02`.
- Gate verification commands and exit codes: see external COMMANDS.json; all 12 commands exited 0.
- Java runtime: `java version "25.0.1" 2025-10-21 LTS`.
- Compiler: `javac 25.0.1`; public consumers compiled with --release 17.
- Packaged JAR SHA-256: `ab4e443751b42ec0fb8790252e967fa394bb55008960d8574f4ce2f2f71031db`; project class-file major versions: 61.
- Two unchanged guide examples matched their complete documented output under US, US repeat and German-host locale settings (six program executions).
- The public-JAR consumer passed 16 MIN/MAX/selector/seed fixture cases and 16 typed-TSP/continuous cases, under the same three locale settings (three executions).
- These checks add no repository JUnit methods or new JaCoCo totals; the 676-test configured basis remains explicitly reused.
- Final gate commit, source archive byte comparison and complete checksum manifest are recorded externally after the documentation-only commit.

## Review disposition and next step

P6-G is ready for final reviewer acceptance. Phase 6 is not self-closed. If accepted, the next phase is Phase 7, evolution/replacement policies, with scope defined before implementation. Phases 8–11 remain. Nothing has been pushed and no Phase 7 implementation has started.
