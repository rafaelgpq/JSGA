# JSGA Phase Continuation Status

This living guide is the current snapshot. Historical reports retain the evidence and limitations of their own reviews.

## Current snapshot

- **Last accepted packet:** P8-C at `cc57e9d39aa8a278bc6daf2288f5d4516db35f5c`; second opt-in neural-weight consumer. Phase7 stays closed at `1d1e383aa24ddf0467cabce40e41c51be95021b8`; Phase6 stays closed.
- **Last accepted packet:** P8-E-R1 evidence-seal recovery, accepted at `733e5eae41aa146411e9a1a97e37daf86ab0c8e4` (parent `26fa239`). ADR 0002 selects bounded integer assignment (26/39) as a decision; implementation is not authorized.
- **Current packet:** P8-I-R1 corrective recovery of the P8-I bounded integer assignment family gate (corrects the median ratio range to 0.74–0.91 and documentation only), SUBMITTED FOR INDEPENDENT REVIEW (not accepted). P8-I itself remains submitted, not accepted. Adds public-JAR examples, a correctness and timing benchmark and a README under `examples/integer-assignment/`, and updates the representation doc and this status. Persistent checkpoint codecs remain deferred. Phase 8 remains open; ADR 0002 remains Proposed; P8-CLOSE and Phase 9 not started.
- **Previous packet:** P8-H shared integer assignment operators and opt-in typed consumers, ACCEPTED FOR ADVANCEMENT. Adds one package-private helper, two typed adapters and their tests; migrates only the loops of the two legacy consumers. No codecs, no generic engine, no public API change.
- **Previous packet:** P8-G immutable bounded `IntegerAssignment`, accepted for continuation at `6c00f7a`.
- **Earlier packet:** P8-F-R2 final integer assignment characterization, submitted for review (sealed; see below).
- **Earlier packet:** P8-D-R1 targeted real-vector family gate recovery, submitted for review (not accepted; family and Phase 8 remain open). Corrects the benchmark (raw-bit parity, counting wrapper, trace digests, RNG probe, solve-only timing). Adds two standalone examples, `examples/real-vector/README.md`, and updates the design and status docs. No production, test, build or dependency changes.
- **Accepted and closed:** Foundation /Phase0B, Phases2–7. **Phase8 and the real-vector family remain open.**
- **Current packet:** P8-C second typed neural-weight consumer, READY FOR REVIEW after recorded checks. Adds only RealVectorNeuralNetworkProblem and its test, plus current design/status updates. Existing RealVector/continuous bridge, list consumers, runner/defaults/policies, binary, build and fixtures remain unchanged.
- **Domain distinction:** neural initialization is near[-1,1], evaluation/crossover accept finite correctly sized weights without[-5,5] bounds, and mutation projects to[-5,5] even at rate0. Typed null/rate checks are explicit; legacy validation is unchanged.
- **Current measurements:** actual configured D results below; earlier measurements remain historical.
- **Next:** independent review of P8-F characterization. Do not self-close Phase 8. Other families remain decision-gated; Phases 9–11 have not started. No completion percentage or fixed future packet count is inferred.

## Measured results (P8-D-R2 configured run)

Final `bash ./mvnw clean verify`: BUILD SUCCESS. 94 suites / 787 tests / 0 failures / 0 errors / 0 skips. Baseline (P8-C) and current builds have 138 identical class entries. Current-JAR correctness: 48 configurations, 192 solves, independently validated. Timing (current JAR): 960 measured solves, 480 pairs over two fresh JVMs; legacy median 1.400 ms, typed median 1.800 ms, median paired typed/legacy ratio 1.266. This sample shows no speedup. The 1.2375 (R1) and 1.212 (P8-D) ratios are historical and not combined.

## Measured results (P8-D configured run, historical)

Configured `bash ./mvnw clean verify`: exit 0. Fresh Surefire: 94 suites / 787 tests / 0 failures / 0 errors / 0 skips (unchanged from C; no new JUnit tests). Root JaCoCo: LINE 4046 covered / 65 missed (98.42%); BRANCH 2490 covered / 211 missed (92.19%). The existing 95/85 gates pass unchanged.

Public JAR: `RealVectorFamilyExample` compiled with `--release 17` against only the copied `jsga-1.0-SNAPSHOT.jar` and ran with `PASSED`.

Fair benchmark (not a speed certification), P8-D-R1: correctness covers 48 configurations and 192 solves with raw final bits, traces, callbacks, statistics and RNG probe matching in all four-way groups. Timing (solve-only region) ran 960 measured solves (480 pairs) over two fresh JVMs. Legacy median 1.436 ms; typed median 1.845 ms; median paired typed/legacy ratio 1.2375. This sample shows no speedup. The earlier P8-D timing (ratio 1.212) included setup and is historical only. Class-entry comparison against P8-C shows 138 identical classes; the runnable public examples match across both JARs in en/US and de/DE.

## Historical measured results (P8-C configured run)

Configured `bash ./mvnw clean verify`: exit0; focused group exit0.

Fresh Surefire: 94 suites / 787 tests / 0 failures / 0 errors / 0 skips (775 accepted +12 new methods). One new opt-in neural adapter; legacy/previous typed production unchanged.

Root JaCoCo: BRANCH 2490 covered / 211 missed = 92.19%; LINE 4046 covered / 65 missed = 98.42%. Existing95/85 gates pass unchanged.

Consumer/runner class counters: {"com/rafaelgpq/jsga/optimization/GeneticAlgorithm": {"BRANCH": {"covered": 49, "missed": 1}, "LINE": {"covered": 107, "missed": 0}}, "com/rafaelgpq/jsga/optimization/problems/ContinuousFunctionProblem": {"BRANCH": {"covered": 43, "missed": 1}, "LINE": {"covered": 48, "missed": 1}}, "com/rafaelgpq/jsga/optimization/problems/NeuralNetworkWeightProblem": {"BRANCH": {"covered": 62, "missed": 8}, "LINE": {"covered": 67, "missed": 1}}, "com/rafaelgpq/jsga/optimization/problems/RealVectorContinuousProblem": {"BRANCH": {"covered": 8, "missed": 0}, "LINE": {"covered": 20, "missed": 0}}, "com/rafaelgpq/jsga/optimization/problems/RealVectorNeuralNetworkProblem": {"BRANCH": {"covered": 6, "missed": 0}, "LINE": {"covered": 18, "missed": 0}}, "com/rafaelgpq/jsga/representation/RealVector": {"BRANCH": {"covered": 14, "missed": 0}, "LINE": {"covered": 21, "missed": 0}}}. Explained coverage deltas are test-driven; no blanket100% requirement.

Actual runtime/Maven logs:

```text
java version "25.0.1" 2025-10-21 LTS
Java(TM) SE Runtime Environment (build 25.0.1+8-LTS-27)
Java HotSpot(TM) 64-Bit Server VM (build 25.0.1+8-LTS-27, mixed mode, sharing)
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

Compiler release17 is unchanged; a later-JDK build does not certify Java17 runtime execution.

Golden SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`. Legacy production/APIs/list consumers, runner/policies, binary, build, prior tests and fixtures are unchanged. Accepted RealVector/continuous bridge are unchanged. New RealVectorNeuralNetworkProblem is opt-in, preserving neural initialization/finite evaluation/mutation-projection differences; typed null/rate guards are explicit. Family examples/public-JAR/codec decisions and fair benchmark evidence remain next after review.

## Historical measured results (P8-B configured run)

Configured `bash ./mvnw clean verify`: exit0; focused group exit0.

Fresh Surefire: 93 suites / 775 tests / 0 failures / 0 errors / 0 skips (754 accepted +21 new methods). Two new opt-in types; legacy production unchanged.

Root JaCoCo: BRANCH 2481 covered / 214 missed = 92.06%; LINE 4028 covered / 65 missed = 98.41%. Existing95/85 gates pass unchanged.

Consumer/runner class counters: {"com/rafaelgpq/jsga/optimization/GeneticAlgorithm": {"BRANCH": {"covered": 49, "missed": 1}, "LINE": {"covered": 107, "missed": 0}}, "com/rafaelgpq/jsga/optimization/problems/ContinuousFunctionProblem": {"BRANCH": {"covered": 43, "missed": 1}, "LINE": {"covered": 48, "missed": 1}}, "com/rafaelgpq/jsga/optimization/problems/RealVectorContinuousProblem": {"BRANCH": {"covered": 8, "missed": 0}, "LINE": {"covered": 20, "missed": 0}}, "com/rafaelgpq/jsga/representation/RealVector": {"BRANCH": {"covered": 14, "missed": 0}, "LINE": {"covered": 21, "missed": 0}}}. Explained coverage deltas are test-driven; no blanket100% requirement.

Actual runtime/Maven logs:

```text
java version "25.0.1" 2025-10-21 LTS
Java(TM) SE Runtime Environment (build 25.0.1+8-LTS-27)
Java HotSpot(TM) 64-Bit Server VM (build 25.0.1+8-LTS-27, mixed mode, sharing)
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

Compiler release17 is unchanged; a later-JDK build does not certify Java17 runtime execution.

Golden SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`. Legacy production/APIs/list consumers, runner/policies, binary, build, prior tests and fixtures are unchanged. New RealVector and RealVectorContinuousProblem are opt-in; finite-span/rate/null checks are explicit typed-boundary rules. Neural typed adaptation and shared domain/operator extraction remain future review decisions.

## Historical measured results (P8-A configured run)

Configured `bash ./mvnw clean verify`: exit0; focused group exit0.

Fresh Surefire: 91 suites / 754 tests / 0 failures / 0 errors / 0 skips (736 accepted +18 contract methods). No production change.

Root JaCoCo: BRANCH 2457 covered / 216 missed = 91.92%; LINE 3987 covered / 65 missed = 98.40%. Existing95/85 gates pass unchanged.

Consumer/runner class counters: {"com/rafaelgpq/jsga/optimization/GeneticAlgorithm": {"BRANCH": {"covered": 49, "missed": 1}, "LINE": {"covered": 107, "missed": 0}}, "com/rafaelgpq/jsga/optimization/problems/ContinuousFunctionProblem": {"BRANCH": {"covered": 41, "missed": 3}, "LINE": {"covered": 48, "missed": 1}}, "com/rafaelgpq/jsga/optimization/problems/NeuralNetworkWeightProblem": {"BRANCH": {"covered": 59, "missed": 11}, "LINE": {"covered": 67, "missed": 1}}}. Explained coverage deltas are test-driven; no blanket100% requirement.

Actual runtime/Maven logs:

```text
java version "25.0.1" 2025-10-21 LTS
Java(TM) SE Runtime Environment (build 25.0.1+8-LTS-27)
Java HotSpot(TM) 64-Bit Server VM (build 25.0.1+8-LTS-27, mixed mode, sharing)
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

Compiler release17 is unchanged; a later-JDK build does not certify Java17 runtime execution.

Golden SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`. Source, legacy APIs, list consumers, policies, binary, build, prior tests and fixtures are unchanged; P8-A only characterizes existing behavior and records the real-vector design decision.

## Historical measured results (P7-D final gate)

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

- **Phase8 current work:** [REAL_VECTOR_DESIGN.md](docs/REAL_VECTOR_DESIGN.md) records accepted RealVector/RealVectorContinuousProblem and the new opt-in RealVectorNeuralNetworkProblem. Existing continuous/neural List<Double> APIs and all prior types remain unchanged. No separate domain/operator catalog, registry or generic checkpoint codec is added.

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
| Phase 7 / P7-D | Accepted, closed | Final configured/public-JAR/guide-example gate (1d1e383) |
| Phase 7 — Evolution policies | Accepted, closed | Cached slots, generational/steady-state replacement and explicit runner integration |
| Phase 8 / P8-A | Accepted | Exact existing consumer baseline (c39f3fc) |
| Phase 8 / P8-B | Accepted | Immutable RealVector and opt-in continuous bridge (e37d9a3) |
| Phase 8 / P8-C | Accepted | Second neural-vector consumer (cc57e9d) |
| Phase 8 / P8-D-R2 family gate | Accepted (c8e5050) | Real-vector family closed: public-JAR examples, fair benchmark, CountSelected correction; codec and performance work deferred |
| Phase 8 / P8-E | Accepted (733e5ea after P8-E-R1 seal recovery) | Representation family decision and ADR 0002 (decision accepted; implementation not authorized) |
| Phase 8 / P8-F | Submitted for review; not accepted | Integer assignment characterization: 36 new JUnit 5 tests, `docs/INTEGER_ASSIGNMENT_CHARACTERIZATION.md` |
| Phase 8 / P8-F-R1 | Submitted for independent review; not accepted | Complete deterministic characterization: operator audit gaps, all 18 scenarios with full traces; 823 to 833 test identities; P8-F pending; Phase 8 open |
| Phase 8 / P8-F-R2 | Submitted for independent review; not accepted | Final integer assignment characterization: 837 test identities in 96 suites; 18 scenarios executed twice against literals; operator audit gaps closed; P8-F and P8-F-R1 pending; Phase 8 open |
| Phase 8 / P8-H | Accepted for advancement | Shared package-private integer assignment operators and two opt-in typed adapters (`IntegerAssignmentGraphColoringProblem`, `IntegerAssignmentBinPackingProblem`); legacy consumers delegate loops with unchanged RNG order; 18 scenarios x 2 consumers pinned to sealed traces; no codecs; Phase 8 open |
| Phase 8 / P8-I-R1 | Corrective docs-only recovery submitted for independent review; not accepted. Median ratio range corrected to 0.74–0.91 |
| Phase 8 / P8-I | Submitted for independent review; not accepted | Integer assignment family gate: public-JAR examples, correctness matrix (36 executions), paired timing benchmark (60 pairs), README; persistent codecs deferred; Phase 8 open; ADR 0002 Proposed |
| Phase 8 / P8-G | Accepted | Immutable bounded `IntegerAssignment` value type with 24 JUnit 5 tests and `docs/INTEGER_ASSIGNMENT_REPRESENTATION.md`; 861 tests in 97 suites; Phase 8 open | Immutable bounded `IntegerAssignment` value type with 24 JUnit 5 tests and `docs/INTEGER_ASSIGNMENT_REPRESENTATION.md`; 861 tests in 97 suites; no consumer migration, operators or codecs; Phase 8 open |
| Phase 8 — Additional representations | Open; real-vector family under investigation | Other families remain individually decision-gated |
| Phase 9 — Diversity and islands | Not started | Accurate definitions, deterministic migration and persistence |
| Phase 10 — Release readiness | Not started | Runtime/release certification, attribution, examples and benchmarks |
| Phase 11 — Measured optimization | Not started | Profile actual bottlenecks and preserve behavior |

## Verification commands

```bash
bash ./mvnw clean verify
git status --short
git log --oneline -5
```

The final gate compiles the two unchanged permutation-guide programs, the new replacement example and a standalone integration consumer against the produced JAR only, with javac --release 17. Runtime/JAR versions, commands, exits, outputs and XML are recorded in external evidence. Compiler target/class-file checks are not Java 17 runtime certification. Source archives and checksum manifests are finalized only after the one local documentation commit. Nothing is pushed automatically. Historical P7-D records above describe that accepted gate, not a new P8-A consumer-compilation claim.
