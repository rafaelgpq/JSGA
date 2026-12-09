# Test catalog: com.rafaelgpq.jsga.diversity

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## CrowdingRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/CrowdingRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `strictCutoffKeepsDistanceEqualToThresholdAndReplacesOnlyEligibleMember` | strict Cutoff Keeps Distance Equal To Threshold And Replaces Only Eligible Member | PASS | 59 |
| `invalidConfigurationAndPopulationRejectWithoutConsumingDraws` | invalid Configuration And Population Reject Without Consuming Draws | PASS | 108 |
| `injectedStrategyIgnoresGlobalReseedAndRestore` | injected Strategy Ignores Global Reseed And Restore | PASS | 150 |
| `suppliedGeneratorReplacesEligibleMembersExceptFirstBestInAscendingOrder` | supplied Generator Replaces Eligible Members Except First Best In Ascending Order | PASS | 25 |
| `emptyThresholdZeroAndSingletonEligibleCasesDrawNothing` | empty Threshold Zero And Singleton Eligible Cases Draw Nothing | PASS | 85 |
| `legacyStrategyFollowsLateGlobalReseedAndRestore` | legacy Strategy Follows Late Global Reseed And Restore | PASS | 162 |

## DeterministicCrowdingTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/DeterministicCrowdingTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `zeroRateStillGatesOnceAndEvaluatesUnchangedChildrenExactlyOnceEach` | zero Rate Still Gates Once And Evaluates Unchanged Children Exactly Once Each | PASS | 158 |
| `invalidParentsAndRatesFailBeforeDrawingOrCallingAnyOperators` | invalid Parents And Rates Fail Before Drawing Or Calling Any Operators | PASS | 222 |
| `rejectsInvalidOperatorOutputsAndNonfiniteChildScores` | rejects Invalid Operator Outputs And Nonfinite Child Scores | PASS | 247 |
| `nineBitMatchingIgnoresPaddingThatWouldReverseTheAssignment` | nine Bit Matching Ignores Padding That Would Reverse The Assignment | PASS | 86 |
| `singletonReturnsADetachedUnchangedRecordWithoutAnyCalls` | singleton Returns ADetached Unchanged Record Without Any Calls | PASS | 206 |
| `directAndCrossedAssignmentsKeepWinnersInTheirMatchedParentSlots` | direct And Crossed Assignments Keep Winners In Their Matched Parent Slots | PASS | 42 |
| `repeatedReferencesAndReusedOperatorResultsBecomeIndependentSlots` | repeated References And Reused Operator Results Become Independent Slots | PASS | 174 |
| `bothChildrenCanWinIndependentlyUsingRawRatherThanAdjustedScores` | both Children Can Win Independently Using Raw Rather Than Adjusted Scores | PASS | 71 |
| `equalDistanceUsesDirectPairingAndEqualRawFitnessKeepsTheParent` | equal Distance Uses Direct Pairing And Equal Raw Fitness Keeps The Parent | PASS | 54 |
| `shuffleAndCallbacksFollowExactOrderAndTheOddSlotIsUntouched` | shuffle And Callbacks Follow Exact Order And The Odd Slot Is Untouched | PASS | 104 |
| `seededRealCrossoverMutationAndEvaluatorMatchLiteralSurvivorsAndLeaveGlobalRngUntouched` | seeded Real Crossover Mutation And Evaluator Match Literal Survivors And Leave Global Rng Untouched | PASS | 271 |

## DiversityStrategyTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/DiversityStrategyTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `crowdingHandlesEmptyAndDisabledCasesAndValidatesGenomeAndFitness` | crowding Handles Empty And Disabled Cases And Validates Genome And Fitness | PASS | 198 |
| `fitnessSharingPenalizesCrowdedMinimizationNichesForPositiveAndNegativeObjectives` | fitness Sharing Penalizes Crowded Minimization Niches For Positive And Negative Objectives | PASS | 166 |
| `islandMigrationMovesElitesSimultaneouslyAndPreservesPopulationSize` | island Migration Moves Elites Simultaneously And Preserves Population Size | PASS | 68 |
| `migrationBreaksSourceCutoffAndDestinationTiesByLocalSlotOrder` | migration Breaks Source Cutoff And Destination Ties By Local Slot Order | PASS | 110 |
| `fitnessSharingHandlesZeroFitnessAndRejectsInvalidConfigurationAndGenomes` | fitness Sharing Handles Zero Fitness And Rejects Invalid Configuration And Genomes | PASS | 257 |
| `migrationSizeIsLimitedByEachSourceAndDestinationSize` | migration Size Is Limited By Each Source And Destination Size | PASS | 120 |
| `crowdingReplacesConsensusClonesButPreservesAtLeastTheBestIndividual` | crowding Replaces Consensus Clones But Preserves At Least The Best Individual | PASS | 51 |
| `immigrantsAllowZeroReplacementsAndRejectMalformedPopulation` | immigrants Allow Zero Replacements And Reject Malformed Population | PASS | 237 |
| `diversityStrategiesRejectInvalidPopulations` | diversity Strategies Reject Invalid Populations | PASS | 186 |
| `unevenRingMigratesTwoFrozenElitesAndPreservesCachedStateAndOwnership` | uneven Ring Migrates Two Frozen Elites And Preserves Cached State And Ownership | PASS | 85 |
| `islandModelValidatesConfigurationAndPopulationShape` | island Model Validates Configuration And Population Shape | PASS | 130 |
| `randomImmigrantsReplaceDistinctIndividualsWithDirtyValidGenomes` | random Immigrants Replace Distinct Individuals With Dirty Valid Genomes | PASS | 30 |
| `islandModelSkipsMigrationWhenNotDueDisabledOrOnlyOneIsland` | island Model Skips Migration When Not Due Disabled Or Only One Island | PASS | 292 |
| `fitnessSharingUsesRawFitnessAndCanBeRepeatedWithoutCompounding` | fitness Sharing Uses Raw Fitness And Can Be Repeated Without Compounding | PASS | 149 |

## RandomImmigrantsRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/RandomImmigrantsRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `singletonReplacementUsesOnlyByteDraws` | singleton Replacement Uses Only Byte Draws | PASS | 98 |
| `zeroCountStillConsumesShuffleDrawsWithoutReplacements` | zero Count Still Consumes Shuffle Draws Without Replacements | PASS | 66 |
| `invalidConfigurationAndPopulationRejectWithoutConsumingDraws` | invalid Configuration And Population Reject Without Consuming Draws | PASS | 112 |
| `suppliedGeneratorDrivesDescendingShuffleAndReplacementBytes` | supplied Generator Drives Descending Shuffle And Replacement Bytes | PASS | 25 |
| `injectedStrategyIgnoresGlobalReseedAndRestore` | injected Strategy Ignores Global Reseed And Restore | PASS | 148 |
| `emptyAndSingletonZeroCountDrawNothing` | empty And Singleton Zero Count Draw Nothing | PASS | 85 |
| `legacyStrategyFollowsLateGlobalReseedAndRestore` | legacy Strategy Follows Late Global Reseed And Restore | PASS | 160 |

