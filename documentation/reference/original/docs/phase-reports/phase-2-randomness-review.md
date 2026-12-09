# Phase 2 Randomness Review (P2-D)

**Status:** READY FOR FINAL PHASE 2 REVIEW. This status is not self-approved; acceptance is reserved for Rafael/ChatGPT review.

## Base and tested worktree

- Accepted base commit: `630db3630ca309e86e1f60dc4d96eb7d4c8c5da9` (P2-C3/C3A).
- Tested worktree adds one test file to that base: `src/test/java/com/rafaelgpq/jsga/MainSimulatorIsolationTest.java`.
- SHA-256 of the new test file used in verification: `b1ac58bce074f953cb177428bc376bcf0ad65c131d8957b80c185df2ff12f37b`.
- The final commit is reported in the packet response, not recorded here, to avoid a self-referential amendment loop.

## Acceptance evidence

| Requirement | Evidence (class#method) |
| --- | --- |
| Generator sequences | `StatefulRandomTest#primitiveSequenceMatchesRecordedOracle`, `StatefulRandomTest#cachedGaussianIsReturnedWithoutConsumingPrimitiveDraws`, `StatefulRandomTest#snapshotContinuesPrimitiveSequenceAfterRestore` |
| Legacy facade and injected ownership | `StatefulRandomTest#legacyFacadeDelegatesToStatefulRandom`, `UniformCrossoverRngTest#injectedPathIgnoresGlobalGeneratorState`, `UniformCrossoverRngTest#legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns`, `CrowdingRngTest#injectedStrategyIgnoresGlobalReseedAndRestore`, `RandomImmigrantsRngTest#legacyStrategyFollowsLateGlobalReseedAndRestore` |
| DPE configuration isolation | `DPEConfigurationRngTest#configurationEnginesOwnIndependentMutableState`, `DPEConfigurationRngTest#legacyFactoryEnginesAlsoKeepConfigurationStateIsolated`, `DPEngineRngTest#injectedEngineBuiltBeforeGlobalReplacementUsesOnlySuppliedRng` |
| Complete MainSimulator wiring | `MainSimulatorRngTest#retainedPreChangeOracleCheckpointIsReproduced`, `MainSimulatorRngTest#failureAfterSetupLeavesGlobalRngUntouched`, `MainSimulatorRngTest#repeatedRunsAreIdenticalAcrossUnrelatedRunsAndGlobalReplacement` |
| Sequential and overlapping independence | `MainSimulatorRngTest#repeatedRunsAreIdenticalAcrossUnrelatedRunsAndGlobalReplacement`, `MainSimulatorIsolationTest#overlappingRunsMatchStandaloneReferencesInBothCompletionOrders` |
| Supported checkpoint replay | `CheckpointRoundTripTest#roundTripsRandomSnapshotAndEvaluationCount`, `CheckpointRoundTripTest#rejectsInvalidCheckpointHeadersPopulationAndRandomState`, `MainSimulatorRngTest#gaussianCacheSurvivesRestartAndMatchesUninterruptedRun`, `MainSimulatorRngTest#oldCheckpointWithoutRngSnapshotFallsBackToConfiguredSeed` |
| Golden output (US and German locale) | `GoldenRunSphereTest` |
| DPE/schema restart and history restrictions | `FlagConfiguratorTest#validateRequiresRestartCheckpointAndValidSchemaOutput`, `FlagConfiguratorTest#restartRejectsStatefulTerminationHistory` |

The new `MainSimulatorIsolationTest` runs real MainSimulator invocations in one JVM. Two runs are paused on their first evaluation by deterministic gates. Both completion orders (A then B, B then A) are executed. The legacy global RNG is perturbed between releases and must remain unchanged. Each completed checkpoint is compared exactly to its own standalone reference: generation, evaluation count, all four RNG longs, and every genome, fitness, raw fitness, and needsEvaluation flag.

## Build and test results

Command: `bash ./mvnw clean verify`. Exit code 0. The build JVM was Java 25.0.1 (Oracle), Maven 3.9.6 via wrapper, compiler `<release>17</release>` from the POM.

- Focused run: `bash ./mvnw -q test -Dtest=MainSimulatorIsolationTest,MainSimulatorRngTest,MainSimulatorTest,MainSimulatorProblemTest,GoldenRunSphereTest,CheckpointRoundTripTest,FlagConfiguratorTest`. Exit code 0.
- Full suite: 61 suites, 415 tests, 0 failures, 0 errors, 0 skipped. The baseline was 60 suites / 414 tests; the difference is the one new class with one test.
- JaCoCo LINE: 3,390 covered / 68 missed (98.03%). Gate: 95%. Met.
- JaCoCo BRANCH: 2,141 covered / 230 missed (90.30%). Gate: 85%. Met.
- Golden fixture SHA-256 `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`, unchanged.

Qualification: this is a JDK 25 build targeting release 17. It is not a Java 17 runtime certification.

## C4 audit disposition

Reconfirmed read-only against the reviewed source:

- `MainSimulator` has no executable `RandomUtils` or fallback RNG use; it selects the injected APIs.
- Legacy operator, recombination, DPE, and diversity constructors intentionally retain late-bound global behavior for existing callers.
- `DecodeUtils` keeps its public legacy alias API. The current production DPE caller uses `aliasFlag=false`, so that path makes no global draw. The alias API is not labeled universally unreachable.
- `RandomInitializer`'s seed constructor owns its own `java.util.Random`. The binary lifecycle supplies `StatefulRandom` instead.
- The generic `GeneticAlgorithm` creates its existing run-local `java.util.Random`. Its seeded behavior is unchanged.

No production edit is needed. No unexpected live path was found.

## Practical limits

- This establishes isolated RNG ownership with distinct run resources within one JVM. It does not establish whole-library thread safety, nor equivalence to the original C implementation.
- Unsupported histories remain unsupported. DPE restart remains rejected. Best-ever archives and full statistical histories are not certified as restored.
- The interleaving test uses a test-only objective and ThreadLocal gate; no production hooks, sleeps, or child JVMs.

## Next project phase

Phase 3 (shared typed contracts) begins only after Rafael/ChatGPT accepts Phase 2. It has not been started.
