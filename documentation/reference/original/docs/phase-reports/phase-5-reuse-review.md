# Phase 5 Reuse Review (P5-C)

**Status:** READY FOR FINAL PHASE 5 REVIEW

This report records evidence. It does not approve Phase 5 and does not start Phase 6. Final documentation-commit identity is kept in the external run record.

## Scope

Accepted packets:

- P5-A / P5-A1: typed N-Queens adapter with exact scoring, solved-at-initialization stopping, and RNG ownership tests.
- P5-B1: overflow-safe VRP capacity arithmetic (`(long) load + demand > capacity`).
- P5-B2 / P5-B2A: typed VRP adapter with complete lifecycle and validation tests. Accepted at `a0ff215d71bf63d173f801b59de47f5798781354`.

P5-C changed only:

- `docs/PERMUTATION_GUIDE.md`
- `PHASE-CONTINUATION-STATUS.md`
- `docs/phase-reports/phase-5-reuse-review.md`

No Java production, test, Javadoc, resource, fixture, build, wrapper, workflow, or dependency file changed.

## Current results

Command: `bash ./mvnw clean verify`, Oracle JDK 25.0.1, Maven wrapper 3.9.6, compiler `release 17`.

- 74 suites, 554 tests, 0 failures, 0 errors, 0 skipped. No test-count increase.
- LINE: 3,647 covered / 66 missed = 98.22% (gate 95%).
- BRANCH: 2,276 covered / 219 missed = 91.22% (gate 85%).

## Example verification

- `PermutationTspExample` and `PermutationReuseExample` were extracted from `docs/PERMUTATION_GUIDE.md`.
- Both compiled with `javac --release 17` against `target/jsga-1.0-SNAPSHOT.jar` (exit 0).
- US, US repeat, and German-host (`de`/`DE`) runs each exited 0. Their full outputs matched each other and the guide's expected output.
- The size-8 N-Queens results finish with one conflict, not a solved board. The size-4 seed-8 case stops immediately. The zero-score VRP singleton still runs the full budget.

## Claim-to-evidence table

| Claim | Class#method | Actual assertion |
| --- | --- | --- |
| N-Queens exact scoring | PermutationNQueensProblemTest#evaluatesFixedRowOraclesAndMatchesLegacyScorer | Fixed row oracles match the legacy scorer |
| N-Queens solved at initialization | PermutationNQueensProblemTest#solvedDuringInitializationSkipsVariation | 0 generations, 8 evaluations, no crossover or mutation calls |
| N-Queens full budget counts | PermutationNQueensProblemTest#fullBudgetRunWithoutVariationUsesExactCounts | 5 generations, 43 evaluations, 35 mutation calls |
| N-Queens RNG ownership | PermutationNQueensProblemTest#sharedRngIsPassedToInitializationAndBothOperators | Replay equality; a fresh RNG instance gives a distinct run |
| Capacity overflow needs separate routes | VehicleRoutingProblemCapacityTest#overflowingLoadRequiresSeparateRoutesWhenFleetAvailable | Score 6.0 |
| Overflow still penalized | VehicleRoutingProblemCapacityTest#overflowingLoadStillIncursFleetPenalty | Score 17.0 |
| Exact capacity does not split | VehicleRoutingProblemCapacityTest#exactCapacityDoesNotSplit | Score 4.0 |
| Load reset after a full route | VehicleRoutingProblemCapacityTest#loadResetAllowsNextRouteToFillExactly | Expected route totals |
| Typed VRP literal oracles and legacy match | PermutationVehicleRoutingProblemTest#evaluatesLiteralGreedySplitOraclesAndMatchesLegacyScorer | Literal values (e.g. 41, 12) and legacy equality for fleets 1–3 |
| Typed VRP singleton and overflow | PermutationVehicleRoutingProblemTest#scoresSingleCustomerAndLargeDemandOverflowCases | Singleton 0.0 and not solved; overflow 6.0 (2 vehicles), 17.0 (1 vehicle) |
| Solve paths and replay | PermutationVehicleRoutingProblemTest#solvePathsAgreeAcrossConfiguredAndRawOperators | Configured, raw, and delegated solves agree |
| Zero-score singleton full budget | PermutationVehicleRoutingProblemTest#zeroScoreSingletonStillRunsFullBudgetAndCallsSelectedOperators | Full generation budget and selected operators are called |
| Typed TSP exact children | PermutationTspProblemTest#typedCrossoverRowsMatchExactChildrenAndDistances | Exact child rows and distances |
| Binary golden output | GoldenRunSphereTest#goldenRunProducesExactFixtureOutputInUsAndGermanLocales | German output equals US output; US equals fixture exactly |

## Preservation

- Golden fixture SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867` (unchanged).
- `git diff --exit-code a0ff215d71bf63d173f801b59de47f5798781354 -- src pom.xml mvnw mvnw.cmd .mvn .github jsga.properties` passes.

## Limits

- No new unit tests or coverage increase in P5-C.
- Legacy list-based paths are not claimed equal to typed trajectories. The VRP overflow fix is an intentional boundary correction.
- No original-C equivalence, complete GAlib port, general VRP optimality, universal thread safety, generic checkpoint support, or release readiness is claimed.
- The generic runner has tournament selection, one elite, and a generation limit only.
- Easy routing fixtures do not prove operator equivalence or comparative performance.
- Java 17 runtime certification is not claimed; the build used JDK 25 with `release 17`.
- The P5-B2A evidence folder is missing on this machine. It is not reconstructed.
- Phases 6–11 remain. Existing representations elsewhere in JSGA do not establish those phases as complete.
