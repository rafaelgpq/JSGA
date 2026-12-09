# Phase 7 evolution policies — final review record

## Scope and accepted basis

P7-C is accepted at `4122e2d49fd58753464fa5624897c081b0f702e3`; P7-B at `71439247d46550913175ecadfa2bee339d7a50ed`; P7-A at `8ba90e8653e8582c4958d969e9fb475ddf0844b2`. Phase 6 remains closed. P7-D changes exactly five documentation paths: README.md, PHASE-CONTINUATION-STATUS.md, docs/EVOLUTION_POLICIES.md, docs/REPLACEMENT_EXAMPLES.md and this report. It changes no Java source or test, runner/default/API, binary/checkpoint behavior, build/dependency, fixture or coverage threshold.

## What Phase 7 establishes

- EvaluatedSolution retains a nonnull immutable solution reference with a finite cached raw score. Lists contain slots, including duplicate identities; wrappers do not deep-copy arbitrary solution objects.
- GenerationalReplacement(E) plans N-E children for N>=2 and 0<=E<N. Best E parents are ordered stably, followed by all children in supplied order. Poor children can replace nonelite parents. Both signed zeros tie.
- SteadyStateReplacement plans one child. Only a strictly better child replaces the first worst parent in that parent's original slot. Equal/worse children are rejected; rejection still spends one runner evaluation and completes a cycle. Neither concrete policy evaluates or consumes RNG draws.
- Named solveWithReplacement opts into policies; old solve overloads retain the one-elite generational default. One planned count governs complete-batch budget admission, 2L*M mating picks, child work and accounting. Survivors must be exact supplied wrapper identities, exactly N. Best-ever uses all directly evaluated children; observations describe actual survivors. No partial result or rollback is promised on callback failure.
- Direct evaluations are N+sum(Mg), generational N+G*(N-E), steady-state N+G. Positive caps admit only whole batches; rejected children are not refunded. Initialization is complete, solved wins at completed boundaries, then the generation limit, then planning/admission of another cycle. Hidden callback/local-search work is not universally metered.

## Actual current gate results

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

## Consumer checks and runnable examples

The gate compiles the exact ReplacementPoliciesExample block and both unchanged permutation-guide programs (PermutationTspExample and PermutationReuseExample) plus Phase7ConsumerCheck with javac --release 17 against only the freshly built JAR. It runs each program twice in English/US and once in German/DE in separate JVMs, verifies exact expected stdout, and records all command exits. Class-file major versions of project/consumer classes must be 61. No target/classes, repository test class or test dependency is on the consumer classpath. Consumer code does not change the JVM default locale.

Phase7ConsumerCheck covers 12 standalone survivor cases, 16 MIN/MAX seeded literal accounting fixtures, 128 domain replay pairs (four domains x four selectors x four replacements x two seeds), 32 legacy-versus-explicit-one-elite pairs, and seven stopping/identity/admission boundaries. Domains are typed TSP with NONE local search, N-Queens, VRP and continuous Rastrigin. It checks direct-call traces, G+1 snapshot metadata, shared RNG identity within a run, fresh RNG identity across runs and the next random value. Explicit result-score validation invokes the objective only after the measured run and is outside its ledger.

The TSP example with N=8, cap=22 and maxGenerations=100 yields E0: G1/E16, E1: G2/E22, E2: G2/E20, steady-state: G14/E22. All return distance14 on this easy fixture. Different cycles or used cap amounts are not equal work, convergence guarantees or a benchmark result.

## Retained tests and evidence

A/B/C tests remain unchanged: EvaluatedSolutionTest, GenerationalReplacementTest, GeneticAlgorithmReplacementTest, SteadyStateReplacementTest and GeneticAlgorithmSteadyStateTest; selection/operator/direction/observation/budget/domain and binary/golden/replay regressions remain configured. The A/B/C independent grids and literal traces retain tie/order, extreme scores, duplicate slots, ownership and count guarantees. P7-D adds external consumer evidence, not filler JUnit methods or production features.

COMMANDS.json records argv, logs, timestamps and actual exits; GATE-RESULT.json records actual fresh XML/root counters, class counters, JAR/fixture/input/document hashes and consumer output. XML and built JAR copies, runtime logs and extracted consumer sources/classes are retained externally. The post-commit finalizer writes the full commit, verifies exactly five documentation paths, compares every regular source ZIP byte with HEAD, and creates a complete verified checksum manifest. A historical evidence directory is not required and no receipts are reconstructed.

## Limits and review disposition

Compile target 17 and major61 do not certify Java17 runtime execution. Later-JDK execution is recorded honestly; runtime/release matrix work remains Phase10. Binary and generic loops remain separate; no generic checkpointing, original-C equivalence, full GAlib integration, whole-library thread-safety, universal work meter or comparative performance claim is made. Existing standard MIT attribution and compatibility limitations remain unchanged.

**P7-D checks passed; Phase 7 is submitted for final reviewer acceptance. It is not self-closed.** No push or Phase8 work is authorized by this gate. After reviewer acceptance, scope the next justified Phase8 representation packet; Phases9–11 remain.
