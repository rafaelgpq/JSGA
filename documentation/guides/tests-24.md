# Test catalog: com.rafaelgpq.jsga.recombine.mutation

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## BinaryMutationRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/BinaryMutationRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `swapMovesBitsToScriptedPositionsAndKeepsOrderedDraws` | swap Moves Bits To Scripted Positions And Keeps Ordered Draws | PASS | 110 |
| `bitFlipUsesOneDoublePerBitAndStrictlyLessThanRate` | bit Flip Uses One Double Per Bit And Strictly Less Than Rate | PASS | 19 |
| `injectedBitFlipIgnoresGlobalStateAndLegacyBitFlipFollowsGlobalStream` | injected Bit Flip Ignores Global State And Legacy Bit Flip Follows Global Stream | PASS | 208 |
| `swapRateZeroAndSingletonConsumeNoRandomness` | swap Rate Zero And Singleton Consume No Randomness | PASS | 160 |
| `swapGateEqualityRejectsWithoutIntegerDraws` | swap Gate Equality Rejects Without Integer Draws | PASS | 123 |
| `swapRawSecondPositionBelowFirstIsUsedAsIs` | swap Raw Second Position Below First Is Used As Is | PASS | 136 |
| `bitFlipRateOneStillConsumesOneDoublePerBit` | bit Flip Rate One Still Consumes One Double Per Bit | PASS | 49 |
| `adaptiveBitFlipClampsAdjustedRateToOneWithoutSkippingBitDraws` | adaptive Bit Flip Clamps Adjusted Rate To One Without Skipping Bit Draws | PASS | 87 |
| `adaptiveBitFlipAdjustsRateThenFlipsBits` | adaptive Bit Flip Adjusts Rate Then Flips Bits | PASS | 62 |
| `adaptiveBitFlipDisabledUsesNoAdaptationDraw` | adaptive Bit Flip Disabled Uses No Adaptation Draw | PASS | 75 |
| `injectedOperatorsRejectInvalidInputsBeforeConsumingRandomness` | injected Operators Reject Invalid Inputs Before Consuming Randomness | PASS | 177 |
| `adaptiveBitFlipBaseRateZeroConsumesNoRandomness` | adaptive Bit Flip Base Rate Zero Consumes No Randomness | PASS | 99 |
| `swapIdenticalBitValuesLeaveCleanCloneWithoutGenotypeChange` | swap Identical Bit Values Leave Clean Clone Without Genotype Change | PASS | 148 |
| `bitFlipRateZeroConsumesNoRandomness` | bit Flip Rate Zero Consumes No Randomness | PASS | 36 |

## GaussianMutationRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/GaussianMutationRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `invalidInputsRejectBeforeAnyDrawAndNullRandomIsRejected` | invalid Inputs Reject Before Any Draw And Null Random Is Rejected | PASS | 86 |
| `allPerturbationsAtOrBelowThresholdConsumeGaussiansOnly` | all Perturbations At Or Below Threshold Consume Gaussians Only | PASS | 46 |
| `rateOneRetainsConditionalDoubleDraws` | rate One Retains Conditional Double Draws | PASS | 59 |
| `zeroRateConsumesNoRandomnessAndKeepsCleanParentUnchanged` | zero Rate Consumes No Randomness And Keeps Clean Parent Unchanged | PASS | 34 |
| `gaussianCallOrderAndThresholdEqualityMatchTheContract` | gaussian Call Order And Threshold Equality Match The Contract | PASS | 17 |
| `dirtyParentWithoutPerturbationKeepsGeneAndState` | dirty Parent Without Perturbation Keeps Gene And State | PASS | 72 |

## MutationFactoryRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/MutationFactoryRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `injectedInstancesIgnoreLaterGlobalReplacement` | injected Instances Ignore Later Global Replacement | PASS | 122 |
| `adaptiveFlagSelectsAdaptiveAndPlainBitFlipBehavior` | adaptive Flag Selects Adaptive And Plain Bit Flip Behavior | PASS | 59 |
| `swapForwardsSuppliedGeneratorToIntegerDraws` | swap Forwards Supplied Generator To Integer Draws | PASS | 76 |
| `bitFlipForwardsSuppliedGeneratorAndDrawsPerBit` | bit Flip Forwards Supplied Generator And Draws Per Bit | PASS | 45 |
| `invalidArgumentsRejectWithoutDrawingFromSuppliedGenerator` | invalid Arguments Reject Without Drawing From Supplied Generator | PASS | 100 |
| `legacyInstancesFollowReseedsAndUseRestoredStateWithoutReinitializing` | legacy Instances Follow Reseeds And Use Restored State Without Reinitializing | PASS | 158 |
| `gaussianForwardsSuppliedGeneratorToGaussianDraws` | gaussian Forwards Supplied Generator To Gaussian Draws | PASS | 88 |

## MutationOperatorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/MutationOperatorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `mutationFactoriesNormalizeSupportedNamesAndRejectInvalidSettings` | mutation Factories Normalize Supported Names And Reject Invalid Settings | PASS | 141 |
| `gaussianMutationProducesValidDirtyOffspringWhenTheSeededPerturbationChangesBits` | gaussian Mutation Produces Valid Dirty Offspring When The Seeded Perturbation Changes Bits | PASS | 127 |
| `mutationsRejectNullAndIncorrectlyPackedGenes` | mutations Reject Null And Incorrectly Packed Genes | PASS | 177 |
| `zeroMutationRateReturnsAnIndependentCleanCloneForEveryMutationType` | zero Mutation Rate Returns An Independent Clean Clone For Every Mutation Type | PASS | 72 |
| `mutationClearsUnusedPaddingAndMarksTheGenomeDirty` | mutation Clears Unused Padding And Marks The Genome Dirty | PASS | 224 |
| `adaptiveBitFlipCapsTheAdjustedRateAtOne` | adaptive Bit Flip Caps The Adjusted Rate At One | PASS | 38 |
| `mutationsRejectMismatchedGeneShapes` | mutations Reject Mismatched Gene Shapes | PASS | 161 |
| `swapMutationSelectsDistinctLociWhenAValidSwapIsPossible` | swap Mutation Selects Distinct Loci When AValid Swap Is Possible | PASS | 103 |
| `swapMutationPreservesTheNumberOfSetBitsAndSourceGenome` | swap Mutation Preserves The Number Of Set Bits And Source Genome | PASS | 90 |
| `swapMutationDoesNotAttemptAnImpossibleOneLocusSwap` | swap Mutation Does Not Attempt An Impossible One Locus Swap | PASS | 116 |
| `disabledAdaptiveFlagUsesExactlyTheBaseBitFlipRate` | disabled Adaptive Flag Uses Exactly The Base Bit Flip Rate | PASS | 49 |
| `bitFlipAtRateOneFlipsEveryLogicalBitAndKeepsPaddingClear` | bit Flip At Rate One Flips Every Logical Bit And Keeps Padding Clear | PASS | 25 |
| `bitFlipMutationUsesTheConfiguredIntermediatePerBitProbability` | bit Flip Mutation Uses The Configured Intermediate Per Bit Probability | PASS | 60 |
| `mutationTypesHandleByteBoundariesWithoutTouchingPadding` | mutation Types Handle Byte Boundaries Without Touching Padding | PASS | 201 |

