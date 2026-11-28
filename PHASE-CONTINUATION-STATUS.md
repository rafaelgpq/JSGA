# JSGA Phase Continuation Status

This living guide is the current snapshot. Historical reports retain the evidence and limitations of their own reviews.

## Current snapshot

- **Last accepted packet:** P7-C at `4122e2d49fd58753464fa5624897c081b0f702e3`. P7-A and P7-B remain accepted; Phase 6 is closed at `b55b24aa6a5a6f23687c1cb3b8c10f9a73f2836e`.
- **Accepted and closed:** Foundation / Phase 0B, Phases 2–6. **Phase 7 is open pending final P7-D review.**
- **Current packet:** P7-D examples/integration/final Phase 7 gate, **READY FOR REVIEW** after successful recorded checks. It changes documentation only. All production/test/build/fixture inputs and legacy defaults remain unchanged.
- **Current behavior:** old solve forms retain one elite. Named solveWithReplacement enables generational E or deterministic first-worst one-child steady-state. A rejected child still spends one direct evaluation and completes a cycle. Best-ever results are distinct from survivor-population statistics.
- **Current measurements:** see the actual configured gate results below and [the Phase 7 report](docs/phase-reports/phase-7-evolution-policies-review.md). Older P7-A/P6 measurements below are historical, not this run.
- **Next:** reviewer acceptance closes Phase 7; then scope Phase 8 individually. Phases 8–11 have not started. No completion percentage or exact future packet count is inferred.

## Measured results (P7-D configured gate)

Command: `bash ./mvnw clean verify`, exit 0; focused command also exit 0.

Tests: 90 suites / 736 tests / 0 failures / 0 errors / 0 skips; unchanged configured baseline.

Root JaCoCo: BRANCH 2454 covered / 219 missed = 91.81%; LINE 3987 covered / 65 missed = 98.40%. Gates remain 95% line / 85% branch and pass.

Project classes: {"com/rafaelgpq/jsga/optimization/EvaluatedSolution": {"BRANCH": {"covered": 2, "missed": 0}, "LINE": {"covered": 5, "missed": 0}}, "com/rafaelgpq/jsga/optimization/GeneticAlgorithm": {"BRANCH": {"covered": 49, "missed": 1}, "LINE": {"covered": 107, "missed": 0}}, "com/rafaelgpq/jsga/optimization/replacement/GenerationalReplacement": {"BRANCH": {"covered": 20, "missed": 0}, "LINE": {"covered": 38, "missed": 0}}, "com/rafaelgpq/jsga/optimization/replacement/SteadyStateReplacement": {"BRANCH": {"covered": 10, "missed": 0}, "LINE": {"covered": 25, "missed": 0}}}. Remaining explained defensive misses do not imply a new defect or a 100% coverage requirement.

Actual runtime/compiler/Maven version logs:

```text
java version "25.0.1" 2025-10-21 LTS
Java(TM) SE Runtime Environment (build 25.0.1+8-LTS-27)
Java HotSpot(TM) 64-Bit Server VM (build 25.0.1+8-LTS-27, mixed mode, sharing)
javac 25.0.1
WARNING: A restricted method in java.lang.System has been called
WARNING: java.lang.System::load has been called by org.fusesource.jansi.internal.JansiLoader in an unnamed module (file:/Users/rafaelpadron/.m2/wrapper/dists/apache-maven-3.9.6/a53741d1/lib/jansi-2.4.0.jar)
WARNING: Use --enable-native-access=ALL-UNNAMED to avoid a warning for callers in this module
WARNING: Restricted methods will be blocked in a future release unless native access is enabled

Apache Maven 3.9.6 (bc0240f3c744dd6b6ec2920b3cd08dcc295161ae)
Maven home: /Users/rafaelpadron/.m2/wrapper/dists/apache-maven-3.9.6/a53741d1
Java version: 25.0.1, vendor: Oracle Corporation, runtime: /Library/Java/JavaVirtualMachines/jdk-25.jdk/Contents/Home
Default locale: en_US, platform encoding: UTF-8
OS name: "mac os x", version: "26.1", arch: "x86_64", family: "mac"
```

Compile target: release17; project/consumer class-file major61. The runtime logs report the actual JVM; no Java17 runtime certification is inferred.

All 18 commands exit0: three version commands, focused test group, configured clean verify, one external consumer compilation, and 12 exact-output JVM runs (four programs x three locale/repeat environments).

Golden SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`; built JAR SHA-256: `229bdda3a3c02ad063ec4372456358ada748a4e7ceb6a4b8cc4a641904a61d9e`. All source/test/build/fixture files and existing guide example blocks are unchanged.

## Historical measured results (P7-A configured run)

Command: `bash ./mvnw clean verify` (recorded by `run-p7a.py`), Maven wrapper 3.9.6, Java/javac 25.0.1, compiler `release 17`. Verify exit 0, VERIFY_PASSED.

- Tests: 87 suites / 693 tests (676 accepted + 2 `EvaluatedSolutionTest` + 15 `GenerationalReplacementTest`), 0 failures, 0 errors, 0 skipped.
- Global JaCoCo: LINE 3,947 covered / 65 missed; BRANCH 2,432 covered / 219 missed.
- New classes: `EvaluatedSolution` LINE 5/0, BRANCH 2/0; `GenerationalReplacement` LINE 38/0, BRANCH 20/0.
- Golden SHA-256 unchanged: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

### Historical P6-F notes (not the current gate)

Earlier P6-F numbers are kept in the Phase 6 history report.
- Focused group: exit 0.
- LINE: 3,904 covered / 65 missed = 98.36% (gate 95%). BRANCH: 2,410 covered / 219 missed = 91.67% (gate 85%).
- `GeneticAlgorithm` runner: 88/0 lines, 37/1 branches. The remaining missed branch is the null-name arm at the name guard (informational, as in E3).
- Protected E2 snapshot class/test, E3 observation test, statistics document and golden fixture are unchanged; the generic runner itself changed intentionally in F.

## Measured results (P6-E3 verify, historical)

Command: `bash ./mvnw clean verify`, Maven wrapper 3.9.6, runtime Oracle Java 25.0.1, compiler `release 17`. Exit code 0.

- Tests: 84 suites / 659 tests (645 E2 + 14 `GeneticAlgorithmObservationTest`), 0 failures, 0 errors, 0 skipped.
- Focused group before the full run: exit 0 (includes the 14 new observation tests).
- LINE: 3,885 covered / 65 missed = 98.35% (gate 95%; global JaCoCo XML report counter).
- BRANCH: 2,400 covered / 219 missed = 91.64% (gate 85%).
- `GeneticAlgorithm` runner: 81/0 lines, 33/1 branches. The one missed runner branch is not yet identified.
- E2 baseline: 3,874/65 lines, 2,396/219 branches. The E2 status text's "91.62%" truncated the exact value; this packet uses normal rounding.
- Golden fixture `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` SHA-256 unchanged: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.
- E1 baseline: 3,801/65 lines, 2,353/218 branches; `MeasureEngine` is 94/1 lines and 51/5 branches (unchanged, not 100% class coverage).

## Measured results (P6-E2 verify, historical)

- Tests: 83 suites / 645 tests (627 E1 + 18 `ObjectiveStatisticsTest`), 0 failures, 0 errors, 0 skipped.
- LINE: 3,874 covered / 65 missed = 98.35%. BRANCH: 2,396 covered / 219 missed = 91.62% (as recorded in E2).
- `ObjectiveStatistics`: 67/0 lines, 41/1 branches; `ObjectiveStatistics$CompensatedSum` is 6/0 lines and 2/0 branches.
- `LinearRankParentSelection` (P6-C3 baseline): 38/38 lines and 20/20 branches covered; its anonymous sampler: 11/11 lines and 6/6 branches covered.
- `StochasticUniversalParentSelection`: 12/12 lines and 4/4 branches covered; its anonymous sampler: 13/13 lines and 8/8 branches covered.
- `RouletteParentSelection`: 12/12 lines and 4/4 branches covered; its anonymous sampler: 14/14 lines and 6/6 branches covered.
- `TournamentParentSelection`: 23/23 lines and 12/12 branches covered; its anonymous sampler: 12/12 lines and 6/6 branches covered.
- Golden fixture `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

## Scope

- **Binary engine:** characterized packed-binary GAucsd-derived engine, supported DPE/schema behavior and restricted checkpoint replay; unchanged by Phase 7. Direct original-C equivalence remains unverified. See [compatibility boundaries](docs/GAUCSD_COMPATIBILITY.md).
- **Typed domains:** immutable Permutation, PMX/OX/swap, typed TSP/N-Queens/VRP adapters, and existing legacy/list and continuous problems remain. No new representation or domain is added by the gate.
- **Generic runner:** explicit MIN/MAX, typed variation, four prepared parent selectors, run-owned RNG, optional immutable survivor snapshots, direct-evaluation caps and termination reasons. Old solve overloads retain one-elite generational replacement. Named solveWithReplacement allows generational E or deterministic one-child strict first-worst steady-state. E_direct=N+sum(Mg); rejected steady children still count. Policies use cached scores; result best-ever and current-population observations remain separate. Generic checkpoints are not implemented.
- **Contracts and examples:** [evolution policies](docs/EVOLUTION_POLICIES.md), [replacement examples](docs/REPLACEMENT_EXAMPLES.md), [permutation guide](docs/PERMUTATION_GUIDE.md), [accounting](docs/EVALUATION_ACCOUNTING.md), [statistics](docs/STATISTICS_SEMANTICS.md). Hidden callback/local-search work is not universally metered.

## Remaining steps

| Step | Status | Outcome / next goal |
| --- | --- | --- |
| Foundation / Phase 0B, R1–R9 | Accepted, closed | Stable baseline and trustworthy evidence |
| Phase 2 — Run-scoped randomness | Accepted, closed | Isolated reproducible runs and replay |
| Phase 3 — Shared typed contracts | Accepted, closed | Objectives and typed variation contracts |
| Phase 4 — Permutation subsystem | Accepted, closed | Immutable permutations, PMX/OX/swap, typed TSP |
| Phase 5 / P5-A, P5-A1 | Accepted, closed | Typed N-Queens |
| Phase 5 / P5-B1 | Accepted, closed | Overflow-safe VRP capacity arithmetic |
| Phase 5 / P5-B2, P5-B2A | Accepted, closed | Typed VRP reuse |
| Phase 5 / P5-C | Accepted, closed | Documentation, verified examples, completion evidence |
| Phase 6 / P6-A | Accepted, closed | Shared direction-aware fitness weights; legacy minimization bits preserved |
| Phase 6 / P6-B1 | Accepted, closed | Prepared parent-sampling contracts and standalone with-replacement tournament (`3ae5e039…` with B1A) |
| Phase 6 / P6-B2/B2A | Accepted, closed | Five-argument `GeneticAlgorithm.solve` with `ParentSelection`; default tournament preserved; retained lifetime/RNG-ownership assertions (`cc931fd…`) |
| Phase 6 / P6-C1 | Accepted, closed | Optional `RouletteParentSelection` with shared `FitnessWeights`, ordered subtraction, one double per pick, independent budgets, and runner replay coverage (`7f1be4a…`) |
| Phase 6 / P6-C2 | Accepted, closed | Optional `StochasticUniversalParentSelection` with shared weights, one lazy phase per M-pick round, FMA threshold, and runner replay coverage (`3e7c99b…`) |
| Phase 6 / P6-C3 | Accepted, closed | Optional `LinearRankParentSelection` with N..1 ordinal weights, equal-score mean ranks, original-index wheel, and fixed runner traces (`66fd555…`) |
| Phase 6 / P6-D1 | Accepted, closed | Evaluation-accounting contracts and audit, no production change (`1aa2a18…`) |
| Phase 6 / P6-E1 | Accepted, closed | Eight statistics contract tests and observation/snapshot boundary design; no production change (`9eb9e58…`) |
| Phase 6 / P6-E2 | Accepted, closed | Standalone immutable `ObjectiveStatistics` for cached raw objective scores with explicit metadata, MIN/MAX best/worst, sample deviation and 18 tests (`e0b46db…`) |
| Phase 6 / P6-E3 | Accepted, closed | Opt-in six-argument generic-runner observation overload delivering `ObjectiveStatistics` snapshots; legacy overloads unobserved; 14 tests; no default history |
| Phase 6 / P6-F | Accepted, closed | Optional hard direct-evaluation cap and explicit TerminationReason; 676 tests pass; cap is not a total-runtime or callback-work meter (`a5dff3f…`) |
| Phase 6 / P6-G — Final gate | Accepted, closed | Documentation consistency, public-JAR/guide-example checks and complete traceable evidence (`b55b24a…`) |
| Phase 6 — Shared semantics | Accepted, closed | Final gate b55b24a; not reopened |
| Phase 7 / P7-A | Accepted | Cached evaluated slots and generational replacement (8ba90e8) |
| Phase 7 / P7-B | Accepted | Named opt-in runner integration; legacy defaults preserved (7143924) |
| Phase 7 / P7-C | Accepted | Deterministic strict first-worst one-child replacement (4122e2d) |
| Phase 7 / P7-D | Ready for final review | Configured verify, external-JAR consumers, exact guide output, evidence and documentation |
| Phase 7 — Evolution policies | Open pending reviewer acceptance | Gate completion does not self-close the phase |
| Phase 8 — Additional representations | Not started | Individually justified representation families |
| Phase 9 — Diversity and islands | Not started | Accurate definitions, deterministic migration and persistence |
| Phase 10 — Release readiness | Not started | Runtime/release certification, attribution, examples and benchmarks |
| Phase 11 — Measured optimization | Not started | Profile actual bottlenecks and preserve behavior |

## Verification commands

```bash
bash ./mvnw clean verify
git status --short
git log --oneline -5
```

The final gate compiles the two unchanged permutation-guide programs, the new replacement example and a standalone integration consumer against the produced JAR only, with javac --release 17. Runtime/JAR versions, commands, exits, outputs and XML are recorded in external evidence. Compiler target/class-file checks are not Java 17 runtime certification. Source archives and checksum manifests are finalized only after the one local documentation commit. Nothing is pushed automatically.
