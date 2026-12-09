# Test catalog: com.rafaelgpq.jsga.optimization.operator.permutation

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## OrderedCrossoverTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/operator/permutation/OrderedCrossoverTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `typedReferenceDelegatesToRandomizedCrossover` | typed Reference Delegates To Randomized Crossover | PASS | 79 |
| `equalSeedsProduceIdenticalSequencesAndOperatorReuseDoesNotShareRandomness` | equal Seeds Produce Identical Sequences And Operator Reuse Does Not Share Randomness | PASS | 195 |
| `invalidCutsAreRejected` | invalid Cuts Are Rejected | PASS | 147 |
| `randomizedCallsUseTwoBoundedDrawsAndSampleExpectedIntervals` | randomized Calls Use Two Bounded Draws And Sample Expected Intervals | PASS | 63 |
| `explicitCutsProduceExactCyclicOffspring` | explicit Cuts Produce Exact Cyclic Offspring | PASS | 27 |
| `emptyIntervalsAtBoundariesAndFullIntervalReturnExpectedParents` | empty Intervals At Boundaries And Full Interval Return Expected Parents | PASS | 163 |
| `identicalParentsStillMakeTwoDrawsAndReturnTheSameOrder` | identical Parents Still Make Two Draws And Return The Same Order | PASS | 99 |
| `nullRandomIsRejectedForOrdinaryEmptyAndSingletonParents` | null Random Is Rejected For Ordinary Empty And Singleton Parents | PASS | 122 |
| `randomizedSizeTwoParentsUseExactBoundsAndCount` | randomized Size Two Parents Use Exact Bounds And Count | PASS | 71 |
| `emptyAndSingletonRandomizedCallsReturnEqualParentsWithoutDraws` | empty And Singleton Randomized Calls Return Equal Parents Without Draws | PASS | 89 |
| `smallExhaustiveGridPreservesUniverseSegmentAndCyclicOutsideOrder` | small Exhaustive Grid Preserves Universe Segment And Cyclic Outside Order | PASS | 217 |
| `nullParentsAreRejectedOnBothOverloads` | null Parents Are Rejected On Both Overloads | PASS | 107 |
| `emptyAndFullIntervalsReturnSecondAndFirstParents` | empty And Full Intervals Return Second And First Parents | PASS | 42 |
| `mismatchedUniverseIsRejectedBeforeAnyDrawOnBothOverloads` | mismatched Universe Is Rejected Before Any Draw On Both Overloads | PASS | 132 |
| `explicitEmptyAndSingletonIntervalsReturnEqualValidPermutations` | explicit Empty And Singleton Intervals Return Equal Valid Permutations | PASS | 52 |
| `parentsAndHashCodesAreUnchangedAndOutputCannotAliasState` | parents And Hash Codes Are Unchanged And Output Cannot Alias State | PASS | 176 |

## PartiallyMappedCrossoverTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/operator/permutation/PartiallyMappedCrossoverTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `typedReferenceDelegatesToRandomizedCrossover` | typed Reference Delegates To Randomized Crossover | PASS | 66 |
| `smallExhaustiveGridPreservesUniverseSegmentAndOutsideIdentifiers` | small Exhaustive Grid Preserves Universe Segment And Outside Identifiers | PASS | 172 |
| `invalidCutsAreRejected` | invalid Cuts Are Rejected | PASS | 103 |
| `nullRandomIsRejectedEvenForEmptyAndSingletonParents` | null Random Is Rejected Even For Empty And Singleton Parents | PASS | 95 |
| `equalSeedsProduceIdenticalSequencesAndStatelessOperatorDoesNotShareRandomness` | equal Seeds Produce Identical Sequences And Stateless Operator Does Not Share Randomness | PASS | 161 |
| `invalidParentsAreRejectedBeforeAnyDraw` | invalid Parents Are Rejected Before Any Draw | PASS | 76 |
| `identicalParentsStillMakeTwoDrawsAndReturnTheSameOrder` | identical Parents Still Make Two Draws And Return The Same Order | PASS | 129 |
| `randomizedCallUsesTwoBoundedDrawsAndSamplesExpectedIntervals` | randomized Call Uses Two Bounded Draws And Samples Expected Intervals | PASS | 58 |
| `emptyAndSingletonRandomizedCallsReturnEqualParentsWithoutDraws` | empty And Singleton Randomized Calls Return Equal Parents Without Draws | PASS | 119 |
| `explicitCutsProduceExactOffspringIncludingMappingChains` | explicit Cuts Produce Exact Offspring Including Mapping Chains | PASS | 27 |
| `emptyAndFullIntervalsReturnSecondAndFirstParents` | empty And Full Intervals Return Second And First Parents | PASS | 40 |
| `parentsAndHashCodesAreUnchangedAndOutputCannotAliasState` | parents And Hash Codes Are Unchanged And Output Cannot Alias State | PASS | 142 |

## SwapMutationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/operator/permutation/SwapMutationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `typedReferenceExecutesSuccessfulOracle` | typed Reference Executes Successful Oracle | PASS | 59 |
| `gateAtRateIsRejectedAndOnlyTheGateIsDrawn` | gate At Rate Is Rejected And Only The Gate Is Drawn | PASS | 38 |
| `rateOneAlwaysSwapsWhileStillDrawingTheGate` | rate One Always Swaps While Still Drawing The Gate | PASS | 50 |
| `gateJustBelowRateSwapsAndJustAboveRateDoesNot` | gate Just Below Rate Swaps And Just Above Rate Does Not | PASS | 43 |
| `fixedSwapsUseExactPositionsEventOrderAndBounds` | fixed Swaps Use Exact Positions Event Order And Bounds | PASS | 26 |
| `inputIsNeverChangedAndExportedChildCannotAliasState` | input Is Never Changed And Exported Child Cannot Alias State | PASS | 122 |
| `interleavedCallersOnSharedOperatorMatchTheirStandaloneSequences` | interleaved Callers On Shared Operator Match Their Standalone Sequences | PASS | 142 |
| `freshEqualSeedsProduceEqualRepeatedSequences` | fresh Equal Seeds Produce Equal Repeated Sequences | PASS | 135 |
| `zeroRateAndDegenerateSizesReturnEqualValuesWithoutDraws` | zero Rate And Degenerate Sizes Return Equal Values Without Draws | PASS | 107 |
| `nullSolutionOrRandomIsRejectedBeforeAnyRandomness` | null Solution Or Random Is Rejected Before Any Randomness | PASS | 68 |
| `invalidRatesAreRejectedWithoutDraws` | invalid Rates Are Rejected Without Draws | PASS | 86 |
| `finiteGridSwapsExactlyTwoDistinctPositionsForEveryScriptedCase` | finite Grid Swaps Exactly Two Distinct Positions For Every Scripted Case | PASS | 160 |

