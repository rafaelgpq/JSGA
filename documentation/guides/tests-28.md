# Test catalog: com.rafaelgpq.jsga.selection

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## FitnessWeightedSelectorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/FitnessWeightedSelectorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `everySelectorRejectsInvalidPoolsAndCopiesSelections` | every Selector Rejects Invalid Pools And Copies Selections | PASS | 83 |
| `rankAndTournamentSelectionPreferTheMinimumFitness` | rank And Tournament Selection Prefer The Minimum Fitness | PASS | 68 |
| `susSelectionHandlesNegativeFitnessAndFavorsMinimum` | sus Selection Handles Negative Fitness And Favors Minimum | PASS | 38 |
| `rouletteSelectionHandlesNegativeFitnessAndFavorsMinimum` | roulette Selection Handles Negative Fitness And Favors Minimum | PASS | 24 |
| `weightedSelectorsSampleUniformlyWhenFitnessesAreTied` | weighted Selectors Sample Uniformly When Fitnesses Are Tied | PASS | 51 |
| `rejectsEmptyOrNonFiniteSourceFitness` | rejects Empty Or Non Finite Source Fitness | PASS | 122 |

## FitnessWeightsTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/FitnessWeightsTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `uniformAndSingletonScoresGiveExactProbabilities` | uniform And Singleton Scores Give Exact Probabilities | PASS | 50 |
| `preservesInputScoresAndReturnsIndependentFreshArrays` | preserves Input Scores And Returns Independent Fresh Arrays | PASS | 102 |
| `matchesFrozenMinimizeAndMaximizeBitOracles` | matches Frozen Minimize And Maximize Bit Oracles | PASS | 40 |
| `extremeNegativeAndSubnormalScoresStayFiniteAndNormalized` | extreme Negative And Subnormal Scores Stay Finite And Normalized | PASS | 62 |
| `rejectsNullEmptyAndNonfiniteInputsInBothDirections` | rejects Null Empty And Nonfinite Inputs In Both Directions | PASS | 81 |

## GapHandlerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/GapHandlerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `arrayGapResultIsIndependentOfGlobalRandomUtilsSeed` | array Gap Result Is Independent Of Global Random Utils Seed | PASS | 244 |
| `legacySampleGapSupportsZeroAndFullReplacementAndValidatesArguments` | legacy Sample Gap Supports Zero And Full Replacement And Validates Arguments | PASS | 139 |
| `populationGapResultIsIndependentOfGlobalRandomUtilsSeed` | population Gap Result Is Independent Of Global Random Utils Seed | PASS | 209 |
| `nullGeneratorIsRejectedForSingletonPopulationsOnBothOverloads` | null Generator Is Rejected For Singleton Populations On Both Overloads | PASS | 255 |
| `partialGapCombinesSelectedOffspringWithUniqueClonedSurvivors` | partial Gap Combines Selected Offspring With Unique Cloned Survivors | PASS | 28 |
| `zeroAndFullGapHaveExpectedReplacementCounts` | zero And Full Gap Have Expected Replacement Counts | PASS | 51 |
| `populationGapHandlerFisherYatesExactSequence` | population Gap Handler Fisher Yates Exact Sequence | PASS | 180 |
| `fractionalGapTruncatesLikeGAucsdAndSupportsSingletonPopulations` | fractional Gap Truncates Like GAucsd And Supports Singleton Populations | PASS | 68 |
| `arrayGapHandlerFisherYatesExactSequence` | array Gap Handler Fisher Yates Exact Sequence | PASS | 228 |
| `rejectsInvalidGapInputsAndMalformedLegacySamples` | rejects Invalid Gap Inputs And Malformed Legacy Samples | PASS | 84 |
| `legacySampleGapRejectsNullRandomGenerator` | legacy Sample Gap Rejects Null Random Generator | PASS | 161 |
| `legacySampleGapRetainsSelectedPrefixAndFillsTheRemainingSlotsWithSurvivors` | legacy Sample Gap Retains Selected Prefix And Fills The Remaining Slots With Survivors | PASS | 128 |
| `gapHandlerRejectsNullRandomGenerator` | gap Handler Rejects Null Random Generator | PASS | 312 |

## RankSelectorRngConsumptionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/RankSelectorRngConsumptionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `rankSelectorConsumesExactNumberOfDrawsFromSuppliedGenerator` | rank Selector Consumes Exact Number Of Draws From Supplied Generator | PASS | 31 |
| `rankSelectorRejectsNullRandomGenerator` | rank Selector Rejects Null Random Generator | PASS | 97 |
| `scriptedRandomGeneratorThrowsOnExhaustion` | scripted Random Generator Throws On Exhaustion | PASS | 107 |
| `rankSelectorProducesHandCalculatedExactSequence` | rank Selector Produces Hand Calculated Exact Sequence | PASS | 137 |
| `rankSelectorProducesConsistentSelectionWithScriptedRng` | rank Selector Produces Consistent Selection With Scripted Rng | PASS | 47 |
| `rankSelectorIgnoresGlobalRandomUtilsState` | rank Selector Ignores Global Random Utils State | PASS | 70 |

## ScriptedRandomGeneratorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/ScriptedRandomGeneratorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `assertRequestedBoundsFailsOnMismatch` | assert Requested Bounds Fails On Mismatch | PASS | 96 |
| `nextIntBoundValidatesValueAgainstBound` | next Int Bound Validates Value Against Bound | PASS | 52 |
| `getIntConsumption` | get Int Consumption | PASS | 180 |
| `assertDoubleConsumption` | assert Double Consumption | PASS | 110 |
| `rejectsNullIntArray` | rejects Null Int Array | PASS | 162 |
| `nextDoubleReturnsScriptedValues` | next Double Returns Scripted Values | PASS | 22 |
| `nextDoubleThrowsWhenExhausted` | next Double Throws When Exhausted | PASS | 32 |
| `assertIntConsumption` | assert Int Consumption | PASS | 123 |
| `getDoubleConsumption` | get Double Consumption | PASS | 169 |
| `defensivelyCopiesToubles` | defensively Copies Toubles | PASS | 135 |
| `defensivelyCopiesToInts` | defensively Copies To Ints | PASS | 145 |
| `nextIntBoundThrowsWhenExhausted` | next Int Bound Throws When Exhausted | PASS | 72 |
| `rejectsNullDoubleArray` | rejects Null Double Array | PASS | 155 |
| `mixedDoubleAndIntConsumption` | mixed Double And Int Consumption | PASS | 191 |
| `tracksBoundsSequence` | tracks Bounds Sequence | PASS | 82 |
| `nextIntBoundRejectsZeroOrNegativeBound` | next Int Bound Rejects Zero Or Negative Bound | PASS | 63 |
| `nextIntBoundReturnsScriptedValues` | next Int Bound Returns Scripted Values | PASS | 42 |

## SelectionWeightsTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/SelectionWeightsTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `producesNormalizedWeightsForZeroTiedAndExtremeFitnessValues` | produces Normalized Weights For Zero Tied And Extreme Fitness Values | PASS | 28 |
| `preservesLegacyMinimizationBitsAndFitnessFields` | preserves Legacy Minimization Bits And Fitness Fields | PASS | 46 |
| `validatesSourcePopulationAndFitness` | validates Source Population And Fitness | PASS | 13 |

## StochasticUniversalSamplingSelectorRngConsumptionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/StochasticUniversalSamplingSelectorRngConsumptionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `rejectsNullRandomGenerator` | rejects Null Random Generator | PASS | 117 |
| `susSelectorConsumesOneInitialDrawFromSuppliedGenerator` | sus Selector Consumes One Initial Draw From Supplied Generator | PASS | 30 |
| `susSelectorNonDegeneratePopulationProducesHandCalculatedSequence` | sus Selector Non Degenerate Population Produces Hand Calculated Sequence | PASS | 211 |
| `susIgnoresGlobalRandomUtilsState` | sus Ignores Global Random Utils State | PASS | 69 |
| `susProducesConsistentSelectionWithScriptedRng` | sus Produces Consistent Selection With Scripted Rng | PASS | 46 |
| `susWithMinimizationFavorsLowerFitness` | sus With Minimization Favors Lower Fitness | PASS | 96 |
| `susSelectorDegeneratePopulationSelectsAllFromBetterParent` | sus Selector Degenerate Population Selects All From Better Parent | PASS | 144 |

