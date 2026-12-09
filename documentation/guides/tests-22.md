# Test catalog: com.rafaelgpq.jsga.recombine.core

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## RecombinationRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/core/RecombinationRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `injectedPipelineMatchesFixedSeed42Oracle` | injected Pipeline Matches Fixed Seed42 Oracle | PASS | 105 |
| `oddPrefixGatesFloorHalfPairsAndMutatesEveryPrefixIndividual` | odd Prefix Gates Floor Half Pairs And Mutates Every Prefix Individual | PASS | 242 |
| `emptyPopulationAndZeroOffspringConsumeNoRandomness` | empty Population And Zero Offspring Consume No Randomness | PASS | 204 |
| `unconfiguredInjectedUseRejectedWithoutRandomness` | unconfigured Injected Use Rejected Without Randomness | PASS | 297 |
| `injectedPipelineIgnoresLaterGlobalReseedAndRestore` | injected Pipeline Ignores Later Global Reseed And Restore | PASS | 125 |
| `legacyPipelineBuiltBeforeSeedingFollowsLaterGlobalSeed` | legacy Pipeline Built Before Seeding Follows Later Global Seed | PASS | 152 |
| `overloadWithoutOffspringCountUsesWholePopulation` | overload Without Offspring Count Uses Whole Population | PASS | 275 |
| `crossoverRateZeroConsumesGateDrawsWithoutCrossing` | crossover Rate Zero Consumes Gate Draws Without Crossing | PASS | 265 |
| `invalidOffspringCountAndNullPopulationRejectedWithoutRandomness` | invalid Offspring Count And Null Population Rejected Without Randomness | PASS | 309 |
| `injectedPipelineMatchesFixedSeed991Oracle` | injected Pipeline Matches Fixed Seed991 Oracle | PASS | 115 |
| `legacyPipelineBuiltBeforeRestoreUsesRestoredPendingGaussianStateImmediately` | legacy Pipeline Built Before Restore Uses Restored Pending Gaussian State Immediately | PASS | 170 |
| `legacyPipelineMatchesFixedSeed42Oracle` | legacy Pipeline Matches Fixed Seed42 Oracle | PASS | 75 |
| `rejectsNullInjectedGeneratorImmediately` | rejects Null Injected Generator Immediately | PASS | 291 |
| `legacyPipelineMatchesFixedSeed991Oracle` | legacy Pipeline Matches Fixed Seed991 Oracle | PASS | 90 |
| `malformedPopulationRejectedWithoutRandomnessOrChanges` | malformed Population Rejected Without Randomness Or Changes | PASS | 326 |
| `singletonPrefixIsMutatedOnceWithoutShuffleOrGateDraws` | singleton Prefix Is Mutated Once Without Shuffle Or Gate Draws | PASS | 220 |
| `crossoverRateOneConsumesGateDrawsAndCrossesEveryPair` | crossover Rate One Consumes Gate Draws And Crosses Every Pair | PASS | 270 |
| `exactPairingGateAndMutationOrderTrace` | exact Pairing Gate And Mutation Order Trace | PASS | 39 |

## RecombinationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/core/RecombinationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `requiresConfigurationAndRejectsInvalidOperatorSettings` | requires Configuration And Rejects Invalid Operator Settings | PASS | 56 |
| `rejectsMalformedOffspringGenomeAndNullMutationResultWithoutReplacingSourceIndividuals` | rejects Malformed Offspring Genome And Null Mutation Result Without Replacing Source Individuals | PASS | 194 |
| `configuredOperatorsInvalidateChangedOffspringAndPreserveParents` | configured Operators Invalidate Changed Offspring And Preserve Parents | PASS | 28 |
| `zeroCrossoverRateDoesNotInvokeCrossoverOrInvalidateUnchangedIndividuals` | zero Crossover Rate Does Not Invoke Crossover Or Invalidate Unchanged Individuals | PASS | 95 |
| `invalidReconfigurationLeavesThePreviousValidConfigurationIntact` | invalid Reconfiguration Leaves The Previous Valid Configuration Intact | PASS | 116 |
| `protectsPopulationFromInPlaceMutationImplementations` | protects Population From In Place Mutation Implementations | PASS | 221 |
| `rejectsMalformedCrossoverResultsBeforeReplacingTheParentPair` | rejects Malformed Crossover Results Before Replacing The Parent Pair | PASS | 143 |
| `rejectsNullOffspringAndMalformedPopulationBeforeChangingIt` | rejects Null Offspring And Malformed Population Before Changing It | PASS | 161 |

