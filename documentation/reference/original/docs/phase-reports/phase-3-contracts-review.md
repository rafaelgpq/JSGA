# Phase 3 Contracts Review (P3-C)

Status: **READY FOR FINAL PHASE 3 REVIEW** (not self-approved).

## Base and scope

- Accepted base commit: `2dd681904ea970119913245415cc54eaacf9aacd` (P3-B/B1 accepted).
- Files added: `src/test/java/com/rafaelgpq/jsga/optimization/GeneticAlgorithmDomainIntegrationTest.java`, `docs/phase-reports/phase-3-contracts-review.md`.
- SHA-256 of the integration test used in verification: `664cbaa1e7c6ef31279195a9c9b637214f4a18936ef0faaf87fe21d5346d80a6`.
- No production, POM, or fixture changes. The final commit hash is reported in the packet report.

## Evidence table

| Claim | Evidence (Class#method) | Inspected assertion |
| --- | --- | --- |
| Objective direction honored for min/max | `GeneticAlgorithmObjectiveDirectionTest#initialBestHonorsDefaultExplicitMinimizeAndMaximize` | Asserts best score for default, explicit MINIMIZE, and MAXIMIZE |
| Seeded parent traces are exact | `GeneticAlgorithmObjectiveDirectionTest#tournamentSelectionUsesTheResolvedDirectionForSeededParents` | Compares seeded parent sequence for each direction |
| Signed-zero and tie handling | `ObjectiveDirectionTest#signedZerosTieInBothDirections`, `GeneticAlgorithmObjectiveDirectionTest#negativeSignedZeroDoesNotReplaceFirstPositiveZeroIncumbent` | Ties do not replace the first incumbent |
| Non-finite score rejection | `ObjectiveDirectionTest#rejectsNonfiniteArgumentsInEitherPosition` | Non-finite arguments are rejected |
| Typed override and default delegation | `GeneticAlgorithmOperatorContractTest#twoArgumentSolveMatchesExplicitProblemOperatorsForSameSeed`, `#explicitOperatorsOverrideLegacyProblemVariationInBothDirections` | Two-argument and explicit paths match for the same seed; explicit operators override legacy variation |
| Zero-rate semantics | `GeneticAlgorithmOperatorContractTest#zeroCrossoverRateStillDrawsTournamentsAndGateAndCallsMutationWithZeroRate` | Tournaments and gate still drawn; mutation called with rate 0 |
| Single RNG ownership | `GeneticAlgorithmOperatorContractTest#oneOwnedRandomInstanceIsSuppliedToInitializationAndBothOperators` | Initialization and operator RNG are identical objects (P3-B1 correction) |
| Null validation | `GeneticAlgorithmOperatorContractTest#nullOperatorsAreRejectedBeforeAnyProblemCallEvenAtZeroRate`, `#nullCrossoverResultFailsBeforeMutationAtFullRate`, `#nullMutationResultFailsBeforeChildEvaluation` | Null operators and results are rejected at the documented points |
| Non-finite mutant score | `GeneticAlgorithmOperatorContractTest#nonfiniteScoreFromSuppliedMutationIsRejectedAfterCallbackRuns` | Rejection after the callback runs |
| No-op elitism on ties | `GeneticAlgorithmOperatorContractTest#identityNoOpOperatorsRetainTheFirstIncumbentOnTies` | First incumbent retained |
| TSP default vs explicit operators, immutable parents | `GeneticAlgorithmDomainIntegrationTest#tspDefaultAndExplicitOperatorsPreserveImmutableParents` | Complete result and parent-trace equality; tours validated as permutations of 0..4; parents unchanged; unmodifiable results |
| Real-vector default vs explicit operators | `GeneticAlgorithmDomainIntegrationTest#realVectorDefaultAndExplicitOperatorsPreserveImmutableParents` | Vectors finite and within [-2.0, 3.0]; final score re-verified against the domain |
| TSP utility operators independent of problem variation | `GeneticAlgorithmDomainIntegrationTest#tspUtilityOperatorsRunIndependentlyOfProblemVariation` | Legacy variation throws; repeat run with same seed matches |

Per-run callback counts asserted (observed explicit path): 8 initialization, 35 crossover, 35 mutation, 43 evaluations, 5 generations; mutation rate 0.25 forwarded on every call. RNG identity for initialization, crossover, and mutation is one shared object per run.

## Verification (actual results)

| Item | Result |
| --- | --- |
| Focused group | `bash ./mvnw test -Dtest=GeneticAlgorithmDomainIntegrationTest,GeneticAlgorithmOperatorContractTest,GeneticAlgorithmObjectiveDirectionTest,ObjectiveDirectionTest,OptimizationFrameworkTest,OptimizationProblemsTest,MainSimulatorRngTest,MainSimulatorIsolationTest,GoldenRunSphereTest,CheckpointRoundTripTest`: exit 0, 64 tests, 0 failures |
| Clean verify | `bash ./mvnw clean verify`: exit 0, BUILD SUCCESS |
| Suites / tests | 65 suites / 440 tests / 0 failures / 0 errors / 0 skips (packaged Surefire XML) |
| LINE | 3,405 covered / 68 missed; 98.04% (JaCoCo report) |
| BRANCH | 2,149 covered / 230 missed; 90.33% (JaCoCo report) |
| Gates | 95% line / 85% branch, unchanged |
| Golden fixture SHA-256 | `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867` (unchanged) |
| Java / Maven | Local JDK 25.0.1; POM `maven-compiler-plugin` `<release>17</release>` |

## Compatibility

- The binary engine remains available with its established semantics.
- Generic problems retain default minimization and the two-argument `solve`.
- Generic `Random` and binary `RandomGenerator` boundaries remain explicit.

## Limits

- Immutable-solution obligations are contractual, verified only for the list-based domains tested here.
- No universal copying, no full engine unification, no whole-library thread-safety claim.
- No original-C equivalence claim.
- No new checkpoint scope.
- Build ran on JDK 25 with release 17; this is not Java 17 runtime certification.
- Existing ordered-crossover utilities do not establish that the planned validated permutation/PMX subsystem is complete.

## Next phase

The permutation subsystem (Phase 4), only after Phase 3 is accepted.
