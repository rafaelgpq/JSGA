# JSGA Phase Continuation Status

## Phase 12 private acceptance and integration — December 9, 2026

Checkpoint L accepted independently: all 236 Java files reviewed; 3,727 named declaration/component entries accounted for; 1,022 tests in 104 suites pass, 98.49% line and 90.92% branch coverage. Public, developer and test JavaDoc generated; zero actionable test warnings (118 implicit-constructor warnings). The accepted Phase 12 integration is documentation-only and retains executable Java behavior. The final local checkpoint is identified by annotated tag `phase-12-private-complete` once created and reviewed. See the [acceptance record](documentation/maintainer/PHASE12-PRIVATE-ACCEPTANCE.md) for provenance and remaining publication gates. All earlier phase decisions below are historical where superseded. Deferred engineering and scientific projects remain separate; public distribution, final Windows verification after authorized publication, and native qualification are not approved.


## Phase 11 private closure decision — December 9, 2026

This current decision supersedes earlier Phase 11 entry/status statements below;
retain the historical record and all remaining Phase 12 and release gates.

- Accepted unchanged production baseline: `20fe84e7d86add813af17c6e6d8922b074b65df9`
  (`phase-10-private-complete`). No Java, test, configuration or build changes
  are promoted. The historical baseline evidence records 1,022 passing tests
  in 104 suites. The live historical target JAR is not a newly verified artifact.
- The separate optimized Phase 11 candidate passed fresh Windows Maven
  verification: 1,024 tests in 105 suites, no failures/errors/skips, 97.66%
  line and 90.04% branch coverage. Scientific histories were reproduced in
  the scoped experiments. These results are not baseline test counts or
  proof of a qualified performance improvement. Preserve the candidate,
  Step 1–3 evidence, Bridges A–C and negative results privately, outside Git.
- The Mac read-only audit matched the Phase 10 Git identity and all 245
  archived core paths (1 raw match, 244 LF-normalized matches, none missing
  or different). The 14 Finder metadata files were ignored and untracked;
  accept them without deleting them. Preserve the external evidence tree.
  Recheck the live repository before the documentation-only checkpoint.
  Audit ZIP SHA-256: `f0507cb3546c88d9418d28df82e99b6b80fdc11f69e60e54468603598213c6b6`.
- Native ETW, all-CPU accounting, exact disk/file attribution, ISR/DPC,
  monitoring overhead and unqualified performance changes remain deferred
  and locked. Preserve existing GAucsd-derived and GAlib-inspired supported
  scopes; no claim of a full GAlib port or universal scientific superiority.
- This is a private technical disposition only. Public redistribution remains
  blocked pending GAucsd rights, attribution and approved notices. Final
  Windows verification of the authorized Phase 12 publication remains open.
- After independent verification of the local documentation-only commit
  and annotated `phase-11-private-complete` tag, obtain explicit Phase 12
  approval. Phase 12 is comprehensive documentation (including scientific
  reproducibility), marketing and adoption planning; no runtime changes or
  public publication without the applicable approvals. Preserve the
  post-Phase-12 project-manager and numbered-roadmap requirements.


This living guide is the current snapshot. Historical reports retain the evidence and limitations of their own reviews.

## Current Phase 10 decision

- **P10-E accepted, P10-F skipped:** Option B is controlling. Exact DPE restart
  and all remaining nonessential GAucsd/GAlib enhancements are deferred.
- **P10-G accepted:** Use the consolidated regression and compatibility
  preflight and its reuse decision.
- **P10-H and recovery:** Preflight accepted. Preserve the original execution
  FAIL-STOP at the generated DPE log and the R1 FAIL-STOP at synthetic fixture
  setup. The maintainer accepted R2's private configuration-only candidate.
  Its two isolated offline JARs
  matched byte-for-byte at
  `1e6d491ffeebc30f6fcf8569157ef78e82cb8321ae46322dc43318b6f4109085`.
  All 1,022 tests in 104 suites passed with exact identities, six exact
  coverage counters and no adverse outcomes. All 22 packaged CLI dispositions
  passed on Java 17 and Java 21. The Java 17 scope was external consumers.
- **P10-I accepted for reviewed integration:** The maintainer confirmed the
  reviewer actually inspected the uploaded ZIP, checksum, 17 entries, CRC,
  all 16 manifest digests, standalone report and manifest, exact four-path
  diff and preservation inventories. The accepted live configuration matches
  the private candidate. The live target JAR predates integration.
- **Verification provenance:** The successful builds and runtime checks were
  executed by Codex in the private P10-H sequence. In P10-CLOSE, Codex
  verified archived XML, JARs, logs and fixtures by reading preserved bytes.
  Earlier conversation claims of independent archive or XML inspection
  without actual inspection are not relied on. Acceptance and independent
  artifact inspection are recorded separately. Preserve all sealed reports.
- **Release and preservation:** GAucsd redistribution rights, attribution and
  approved notice packaging remain unresolved. Public redistribution is
  blocked. The standing content-only Finder exception applies exclusively to
  `/Users/rafaelpadron/IdeaProjects/JSGA-EVIDENCE/.DS_Store` with mode 0644.
  Preserve original inventories, leave that file untouched and record each
  observed change separately.
- **P10-CLOSE accepted:** The maintainer confirmed the independent Python
  review of the uploaded ZIP, all 23 entries, CRC, all 22 manifest digests,
  standalone records, actual configuration diff and preservation inventories.
  Phase 10 is privately technically complete.
- **Private checkpoint and next review:** P10-CHECKPOINT is a local-only commit
  and annotated tag `phase-10-private-complete`. Public release approval and
  final Windows verification remain outstanding, along with GAucsd rights,
  attribution and approved notices. Stop for independent checkpoint review and
  explicit authorization before Phase 11. Follow the
  [controlling roadmap](docs/JSGA-Current-Review-and-Authoritative-Remaining-Phases.md)
  for Phase 11 measured optimization, post-completion Phases 11-II and 11-III,
  repository-only Finder cleanup before Phase 12, comprehensive Phase 12
  documentation, final ThinkPad verification and the exact post-Phase-12
  manager and numbered roadmap requirements. Future test hygiene can scope
  the golden Sphere DPE log to temporary output. No Phase 11 work has started.

## Current snapshot

- **P8-K accepted:** The independent reviewer accepted the binary compatibility decision under amended CODEX-10. The review archive is `JSGA-P8-K-REVIEW.zip`, SHA-256 `1ae139b869a975b81e0710784cd5e0e5f764a9ec4499ae1202eb0a2658986885`.
- **Phase 8 independently accepted and published:** The reviewer accepted P8-CLOSE on December 1, 2026, with archive SHA-256 `5621b252f7e20a66ef2726abf5b3135211d95143a252af4b04d5bceb1b20171e`. The published `phase-8-complete` checkpoint is `7bee1faf4af156515fbe0848547993b081ead475`.
- **Phase 9 independently accepted:** P9-A through P9-G are independently accepted. The reviewer accepted P9-CLOSE on December 1, 2026 (America/New_York), with review archive SHA-256 `1c02aa941068c7f4ddcc82aa7fe8d0889bcdd36ad9ed3f44bc1147386460716d`. Publication requires separate remote verification. Phase 10 requires verified publication and separate authorization. See the [controlling continuation](docs/JSGA-Current-Review-and-Authoritative-Remaining-Phases.md).
- **Archived Phase 9 verification:** P9-G ran one approved outside-sandbox `bash ./mvnw clean verify`, exit 0, on December 1, 2026 local time (December 2 UTC). Temurin 21.0.13.1 and Maven Wrapper 3.9.6 compiled main and test sources for release 17. The 1,022 tests in 104 suites retain all 992 P9-F identities plus 30, with zero failures, errors or skips. Coverage was 4,743/4,816 lines (98.48%) and 2,894/3,183 branches (90.92%), passing the 95% and 85% floors. The GAucsd golden fixture SHA-256 remains `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`. Closure compared archived results with existing local reports.
- **Diversity scope:** `crowding` remains an alias for consensus replacement. The legacy `island_model` partitions, migrates and merges within a generation. The opt-in `persistent_islands` mode evolves fixed, possibly uneven packed MaxOnes islands sequentially with deterministic ring migration and versioned exact restart, including the Gaussian cache. Opt-in `deterministic_crowding` pairs evaluated packed MaxOnes slots at random, compares each matched child to its parent by raw fitness, retains the parent on fitness ties and preserves any odd unpaired slot. Legacy selection resampling and global replacement are bypassed. Reporting is supported with zeroed convergence columns. Checkpoint and restart for this selector are rejected before outputs are created.
- **Families:** Real vector and bounded integer assignment are satisfied. Preserve permutation and symbolic regression. Defer subset generalization until there is demonstrated benefit, expression-tree generalization until a second authentic consumer or shared operator, and generic persistent checkpoint codecs until a concrete consumer needs exact restart. ADR 0002 remains accepted as a decision. Typed crowding and parallel islands are outside accepted Phase 9 scope.
- **Historical verification:** Original Gate D FAILED, CODEX-08 FAILED and CODEX-09 INCOMPLETE. Exact historical reproduction PASS and amended CODEX-10 PASS are separate dispositions. The accepted correction to the P8-J negative-control reference points to `gD-negctl-drop-identity-v2` in external evidence. Sealed records retain their original wording.
- **Integer-assignment benchmark:** The historical legacy/typed median ratio across six configurations was **0.7397–0.9112**. The typed path was slower in every configuration in that run, with no speedup claim.
- **Toolchain:** Temurin Java 21 is the official runtime/build JDK, with compilation release 17. Earlier runtime records below remain historical.

## Historical measured results (P8-D-R2 configured run)

Final `bash ./mvnw clean verify`: BUILD SUCCESS. 94 suites / 787 tests / 0 failures / 0 errors / 0 skips. Baseline (P8-C) and P8-D-R2 builds have 138 identical class entries. P8-D-R2 JAR correctness: 48 configurations, 192 solves, independently validated. Timing (P8-D-R2 JAR): 960 measured solves, 480 pairs over two fresh JVMs; legacy median 1.400 ms, typed median 1.800 ms, median paired typed/legacy ratio 1.266. This sample shows no speedup. The 1.2375 (R1) and 1.212 (P8-D) ratios are historical and not combined.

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

- **Real vector:** [Real-vector design](docs/REAL_VECTOR_DESIGN.md) records the accepted opt-in continuous and neural-weight adapters. Neural initialization is near `[-1,1]`, evaluation and crossover accept finite correctly sized weights without `[-5,5]` bounds, and mutation projects to `[-5,5]` even at rate zero. Typed null/rate checks remain explicit, with legacy validation and APIs preserved.
- **Binary compatibility:** Keep the GAucsd packed engine and the six Boolean-list consumers (OneMax, Knapsack, MaxSAT, MaxCut, SetCover and FeatureSelection) with their existing helpers and specialized semantics. The assessed equivalence covers explicit logical index alignment and count with extent, orientation and padding accounted for. Storage formats, RNG draw sequences, and evolutionary trajectories retain their separate semantics. The decision introduces no adapter, wrapper or shared engine. Existing DPE, schema and restricted checkpoint replay behavior is preserved. See [ADR 0002](docs/adr/0002-next-representation-family.md) and [GAucsd compatibility boundaries](docs/GAUCSD_COMPATIBILITY.md). Direct original-C equivalence remains unverified.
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
| Phase 8 / P8-D-R1 | Historical corrective submission without separate acceptance | Corrected real-vector benchmark method and supplied standalone examples. The later P8-D-R2 family gate was accepted. |
| Phase 8 / P8-D-R2 family gate | Accepted (c8e5050) | Real-vector family closed: public-JAR examples, fair benchmark, CountSelected correction; codec and performance work deferred |
| Phase 8 / P8-E | Accepted (733e5ea after P8-E-R1 seal recovery) | Representation family decision and ADR 0002 (decision accepted; implementation not authorized) |
| Phase 8 / P8-F | Historical characterization | Baseline integer-assignment characterization and 36 JUnit 5 tests. The series evidence is accepted for present closure through the reviewed P8-K audit. |
| Phase 8 / P8-F-R1 | Historical characterization | Expanded deterministic operator audit and ordered traces for 18 scenarios. |
| Phase 8 / P8-F-R2 | Historical characterization | Final sealed characterization source and literal expectations. P8-K checked 36 historical executions against 18 keyed expectations. |
| Phase 8 / P8-G | Accepted for continuation (`6c00f7a`) | Immutable bounded `IntegerAssignment` value type, 24 JUnit 5 tests and representation guide. Its configured run had 861 tests in 97 suites. |
| Phase 8 / P8-H | Accepted for advancement | Shared package-private operators, two opt-in typed adapters and preserved legacy API/RNG draw order. |
| Phase 8 / P8-I | Accepted with corrections | Public-JAR examples, 36 correctness executions, 60 paired timing samples and deferred persistent codecs. |
| Phase 8 / P8-I-R1 | Historical correction and artifact omission | Corrected documentation and the median range to 0.7397–0.9112. Required final build artifacts were omitted. |
| Phase 8 / P8-I-R2 | Sealed artifact recovery | Supplied the complete archived JAR, test and coverage artifacts. |
| Phase 8 / P8-K | Accepted under amended CODEX-10 | Binary compatibility decision and archived verification, with earlier gate failures preserved as recorded above. |
| Phase 8 — Additional representations | Independently accepted and closed December 1, 2026 | Real vector and bounded integer assignment satisfied. Other dispositions and deferrals are recorded above. |
| Phase 9 — Diversity and islands | Independently accepted December 1, 2026. Publication requires remote verification. | Consensus alias parity, transient and persistent islands, packed parent-based deterministic crowding, typed persistence deferred |
| Phase 10 — Release readiness | Private technical completion accepted in P10-CLOSE | Local-only P10-CHECKPOINT. GAucsd rights, attribution, approved notices, Windows verification and public release remain gated. |
| Phase 11 — Measured optimization | Not started | Profile actual bottlenecks and preserve behavior |
| Phase 12 — Final documentation | Mandatory, not started | Complete Markdown necessity review, external historical evidence, comprehensive Javadoc, README, scientific references and QGISE methodology |

## Evidence and next review

The P8-F series was historically submitted without a separate independent acceptance record. Its characterization evidence is accepted for present Phase 8 closure on the strength of reviewed P8-K. No retroactive packet acceptance or date is assigned. The accepted P8-K review archive and the separate P8-CLOSE packet retain the evidence and remaining provenance limits.

P8-CLOSE is documentation-only. Its checks cover the authorized Markdown diff, unchanged HEAD and index, and preservation of prior evidence. The configured-run metrics in this guide come from their named historical packets.

The final P9-G review archive SHA-256 is `6c4b3889704bac46afe192752a734fc6a9be407113c6bb128d014bfb1b4a7ab2`. The independently accepted Phase 9 closure reconciles that evidence. The separate Git checkpoint must verify the remote branch and peeled milestone tag against the accepted commit.

Phase 12 requires an exhaustive Markdown necessity review, external preservation of historical evidence, meaningful and comprehensive Javadoc and purpose comments for applicable public, private and test declarations, public and internal Javadoc generation, an excellent README, scientific references, and QGISE methodology documentation. P8-CLOSE does not implement Phase 12.
