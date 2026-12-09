# Test catalog: com.rafaelgpq.jsga

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## DeterministicCrowdingIntegrationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/DeterministicCrowdingIntegrationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `generationLimitOneReportsOnlyTheEvaluatedInitialPopulation` | generation Limit One Reports Only The Evaluated Initial Population | PASS | 65 |
| `oddRandomPopulationMatchesIndependentTraceAndReportingLeavesItUnchanged` | odd Random Population Matches Independent Trace And Reporting Leaves It Unchanged | PASS | 73 |
| `singletonNeverVariesOrConsumesDraws` | singleton Never Varies Or Consumes Draws | PASS | 97 |
| `rejectsPersistenceBeforeReadingOrCreatingRunFiles(String)[1]` | rejects Persistence Before Reading Or Creating Run Files | PASS | 112 |
| `rejectsPersistenceBeforeReadingOrCreatingRunFiles(String)[2]` | rejects Persistence Before Reading Or Creating Run Files | PASS | 112 |
| `manualCliTransitionMatchesSeed73Oracle` | manual Cli Transition Matches Seed73 Oracle | PASS | 55 |

## GeneticOperatorIntegrationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/GeneticOperatorIntegrationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `simulatorStopsOnConfiguredConvergenceAndLowDiversity` | simulator Stops On Configured Convergence And Low Diversity | PASS | 192 |
| `simulatorWritesOptionalSchemaMeasurementsToSeparateFile` | simulator Writes Optional Schema Measurements To Separate File | PASS | 243 |
| `simulatorMigratesIslandsAfterPartialGapCreatesTheNewGeneration` | simulator Migrates Islands After Partial Gap Creates The New Generation | PASS | 110 |
| `simulatorValidatesDiversityStrategyAndSupportsRandomInitialization` | simulator Validates Diversity Strategy And Supports Random Initialization | PASS | 173 |
| `simulatorWiresEveryPhaseFourSelectionStrategy` | simulator Wires Every Phase Four Selection Strategy | PASS | 58 |
| `simulatorEvaluatesConfiguredRandomImmigrants` | simulator Evaluates Configured Random Immigrants | PASS | 91 |
| `simulatorAppliesPartialGenerationalGapAndReevaluatesImmigrants` | simulator Applies Partial Generational Gap And Reevaluates Immigrants | PASS | 74 |
| `simulatorWritesOptionalGaOutputReportThatReportGeneratorCanSummarize` | simulator Writes Optional Ga Output Report That Report Generator Can Summarize | PASS | 217 |
| `simulatorAppliesCrowdingAndFitnessSharingStrategies` | simulator Applies Crowding And Fitness Sharing Strategies | PASS | 130 |
| `simulatorRunsEveryConfiguredCrossoverAndMutationCombination` | simulator Runs Every Configured Crossover And Mutation Combination | PASS | 31 |
| `consensusReplacementAndCrowdingProduceIdenticalSeededCheckpoints` | consensus Replacement And Crowding Produce Identical Seeded Checkpoints | PASS | 148 |

## MainSimulatorIsolationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorIsolationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `overlappingRunsMatchStandaloneReferencesInBothCompletionOrders` | overlapping Runs Match Standalone References In Both Completion Orders | PASS | 55 |

## MainSimulatorProblemTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorProblemTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `simulatorRejectsMismatchedProblemAndDpeModes` | simulator Rejects Mismatched Problem And Dpe Modes | PASS | 50 |
| `checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun` | checkpoint Restart Replays The Same Next Generation As An Uninterrupted Run | PASS | 91 |
| `simulatorUsesConfiguredParameterizedProblemAndDpe` | simulator Uses Configured Parameterized Problem And Dpe | PASS | 27 |
| `simulatorWritesCheckpointAndResumesAtSavedGeneration` | simulator Writes Checkpoint And Resumes At Saved Generation | PASS | 61 |

## MainSimulatorRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `failureAfterSetupLeavesGlobalRngUntouched` | failure After Setup Leaves Global Rng Untouched | PASS | 275 |
| `twoPointSwapCrowdingReplacesZeroPopulationWithNonzeroGenome` | two Point Swap Crowding Replaces Zero Population With Nonzero Genome | PASS | 113 |
| `dpeZoomRecordsSegmentsAndFactorsForGenerationOne` | dpe Zoom Records Segments And Factors For Generation One | PASS | 172 |
| `adaptiveBitFlipNonAdaptiveCompletesAndCheckpoints` | adaptive Bit Flip Non Adaptive Completes And Checkpoints | PASS | 163 |
| `retainedPreChangeOracleCheckpointIsReproduced` | retained Pre Change Oracle Checkpoint Is Reproduced | PASS | 58 |
| `uniformCrossoverWithGaussianMutationCompletesAndCheckpoints` | uniform Crossover With Gaussian Mutation Completes And Checkpoints | PASS | 144 |
| `repeatedRunsAreIdenticalAcrossUnrelatedRunsAndGlobalReplacement` | repeated Runs Are Identical Across Unrelated Runs And Global Replacement | PASS | 86 |
| `adaptiveBitFlipAdaptiveCompletesAndCheckpoints` | adaptive Bit Flip Adaptive Completes And Checkpoints | PASS | 154 |
| `oldCheckpointWithoutRngSnapshotFallsBackToConfiguredSeed` | old Checkpoint Without Rng Snapshot Falls Back To Configured Seed | PASS | 249 |
| `gaussianCacheSurvivesRestartAndMatchesUninterruptedRun` | gaussian Cache Survives Restart And Matches Uninterrupted Run | PASS | 215 |

## MainSimulatorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `mainRunsFromTheSuppliedConfigurationAndHonorsTheGenerationCap` | main Runs From The Supplied Configuration And Honors The Generation Cap | PASS | 49 |
| `shouldHandleSingleIndividualPopulation` | should Handle Single Individual Population | PASS | 186 |
| `mainStopsAfterConfiguredStagnationAndAllowsDisablingEarlyTermination` | main Stops After Configured Stagnation And Allows Disabling Early Termination | PASS | 123 |
| `countOnesRejectsNullGene` | count Ones Rejects Null Gene | PASS | 206 |
| `getBestIndexShouldSelectTheLowestOfNegativeFitnessValues` | get Best Index Should Select The Lowest Of Negative Fitness Values | PASS | 195 |
| `mainRejectsMoreThanOneConfigurationPath` | main Rejects More Than One Configuration Path | PASS | 161 |
| `getBestIndex_ShouldReturnIndexOfLowestFitness` | get Best Index Should Return Index Of Lowest Fitness | PASS | 32 |
| `countOnes_ShouldReturnNegativeCountOfOnes` | count Ones Should Return Negative Count Of Ones | PASS | 43 |
| `getBestIndexRejectsEmptyAndNullPopulationsAndNonFiniteFitness` | get Best Index Rejects Empty And Null Populations And Non Finite Fitness | PASS | 168 |
| `mainStopsAtConfiguredObjectiveEvaluationLimit` | main Stops At Configured Objective Evaluation Limit | PASS | 88 |
| `mainRejectsInvalidConfigurationBeforePrintingOrStartingTheRun` | main Rejects Invalid Configuration Before Printing Or Starting The Run | PASS | 141 |

## PersistentIslandCheckpointTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/PersistentIslandCheckpointTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `writesLiteralVersionOneBytesAndReadsBackIndependentOrderedState` | writes Literal Version One Bytes And Reads Back Independent Ordered State | PASS | 57 |
| `randomSingletonsRoundTripWithoutMigrationAndRestoresOwnTheirPaddedArrays` | random Singletons Round Trip Without Migration And Restores Own Their Padded Arrays | PASS | 145 |
| `restoresAllFourGaussianFieldsIncludingCacheValueWithoutConsumingTheNextDraw` | restores All Four Gaussian Fields Including Cache Value Without Consuming The Next Draw | PASS | 125 |
| `incompatibleInitializationAndLegacyFormatsCannotMutateAnExistingRun` | incompatible Initialization And Legacy Formats Cannot Mutate An Existing Run | PASS | 178 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[1]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[2]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[3]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[4]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[5]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[6]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[7]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[8]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[9]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[10]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[11]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[12]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[13]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[14]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[15]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[16]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[17]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[18]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[19]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[20]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[21]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[22]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[23]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[24]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsMalformedRecordsEvenWithAValidPayloadDigest(String, String, String)[25]` | rejects Malformed Records Even With AValid Payload Digest | PASS | 105 |
| `rejectsTruncationTrailingBytesUnboundedLinesAndDigestMismatch` | rejects Truncation Trailing Bytes Unbounded Lines And Digest Mismatch | PASS | 114 |

## PersistentIslandIntegrationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/PersistentIslandIntegrationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `zeroStepResumeWritesSameStateWithoutRepeatingBoundaryAndRejectsEarlierTarget` | zero Step Resume Writes Same State Without Repeating Boundary And Rejects Earlier Target | PASS | 131 |
| `cliSplitBeforeOrAfterMigrationMatchesEverySubsequentBoundaryAndFinalBytes(int)[1]` | cli Split Before Or After Migration Matches Every Subsequent Boundary And Final Bytes | PASS | 71 |
| `cliSplitBeforeOrAfterMigrationMatchesEverySubsequentBoundaryAndFinalBytes(int)[2]` | cli Split Before Or After Migration Matches Every Subsequent Boundary And Final Bytes | PASS | 71 |
| `cliSplitBeforeOrAfterMigrationMatchesEverySubsequentBoundaryAndFinalBytes(int)[3]` | cli Split Before Or After Migration Matches Every Subsequent Boundary And Final Bytes | PASS | 71 |
| `rejectsIncompatiblePersistentOptionsBeforeCreatingACheckpoint` | rejects Incompatible Persistent Options Before Creating ACheckpoint | PASS | 176 |
| `gaussianResumeKeepsNonemptyCacheAndMatchesAcrossMigration` | gaussian Resume Keeps Nonempty Cache And Matches Across Migration | PASS | 102 |
| `incompatibleOrMalformedRestartAndUnrelatedOutputFailBeforeAnyOutput` | incompatible Or Malformed Restart And Unrelated Output Fail Before Any Output | PASS | 146 |
| `legacyCliStillWritesAndRestartsTheSinglePopulationFormat` | legacy Cli Still Writes And Restarts The Single Population Format | PASS | 184 |

## PersistentIslandRunnerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/PersistentIslandRunnerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `singletonIslandsSelectTheirOnlyParentAndMigrateWithoutPairing` | singleton Islands Select Their Only Parent And Migrate Without Pairing | PASS | 121 |
| `gaussianMutationKeepsEachIslandsCacheInItsOwnSnapshot` | gaussian Mutation Keeps Each Islands Cache In Its Own Snapshot | PASS | 260 |
| `interleavedSessionsOwnTheirStreamsAndLeaveTheGlobalGeneratorAlone` | interleaved Sessions Own Their Streams And Leave The Global Generator Alone | PASS | 62 |
| `ringUsesFrozenOutboundRowsPreservesSourcesAndHonorsBothSizeCaps` | ring Uses Frozen Outbound Rows Preserves Sources And Honors Both Size Caps | PASS | 184 |
| `uninterruptedEvolutionMatchesEveryLiteralReplayBoundary` | uninterrupted Evolution Matches Every Literal Replay Boundary | PASS | 238 |
| `migrationBreaksSourceCutoffAndRecipientTiesInLocalSlotOrder` | migration Breaks Source Cutoff And Recipient Ties In Local Slot Order | PASS | 220 |
| `randomInitializationUsesLiteralIslandStreamsAndClearsTailPadding` | random Initialization Uses Literal Island Streams And Clears Tail Padding | PASS | 103 |
| `fullTournamentSelectsOnlyWithinItsIslandBeforeMigration` | full Tournament Selects Only Within Its Island Before Migration | PASS | 32 |
| `rejectsInvalidShapeRatesAndManualGenomesBeforeRun` | rejects Invalid Shape Rates And Manual Genomes Before Run | PASS | 270 |
| `snapshotChangesCannotReachSiblingsHistoryOrTheLiveRun` | snapshot Changes Cannot Reach Siblings History Or The Live Run | PASS | 134 |
| `migrationUsesCleanCachesAndKeepsDirectEvaluationHistory` | migration Uses Clean Caches And Keeps Direct Evaluation History | PASS | 158 |

## TestPropertyFilesTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/TestPropertyFilesTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `retainsLastValueSemanticsAndExplicitPathOverrides` | retains Last Value Semantics And Explicit Path Overrides | PASS | 28 |
| `roundTripsWindowsPathsWithoutInterpretingEscapeSequences` | round Trips Windows Paths Without Interpreting Escape Sequences | PASS | 17 |

