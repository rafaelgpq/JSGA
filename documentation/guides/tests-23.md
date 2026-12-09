# Test catalog: com.rafaelgpq.jsga.recombine.crossover

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## CrossoverFactoryRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/CrossoverFactoryRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `invalidInputsRejectClearlyWithoutConsumingSuppliedRandomness` | invalid Inputs Reject Clearly Without Consuming Supplied Randomness | PASS | 83 |
| `onePointTypeForwardsSuppliedGeneratorExactly` | one Point Type Forwards Supplied Generator Exactly | PASS | 24 |
| `typeNamesAreTrimmedAndCaseInsensitiveInBothOverloads` | type Names Are Trimmed And Case Insensitive In Both Overloads | PASS | 68 |
| `twoPointTypeForwardsSuppliedGeneratorExactly` | two Point Type Forwards Supplied Generator Exactly | PASS | 39 |
| `legacyFactoryOperatorsStayLateBoundAfterReseeding` | legacy Factory Operators Stay Late Bound After Reseeding | PASS | 102 |
| `uniformTypeForwardsSuppliedGeneratorExactly` | uniform Type Forwards Supplied Generator Exactly | PASS | 54 |

## CrossoverOperatorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/CrossoverOperatorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `noOpOnePointCrossoverReturnsIndependentCleanClonesForSingleBitGenes` | no Op One Point Crossover Returns Independent Clean Clones For Single Bit Genes | PASS | 97 |
| `onePointAndTwoPointCrossoverPreserveTheirExpectedSegmentShapes` | one Point And Two Point Crossover Preserve Their Expected Segment Shapes | PASS | 60 |
| `crossoverRejectsInvalidLengthsNullParentsAndUnsupportedTypes` | crossover Rejects Invalid Lengths Null Parents And Unsupported Types | PASS | 161 |
| `operatorsClearUnusedParentPaddingAndInvalidateFitnessWhenNormalizationChangesBytes` | operators Clear Unused Parent Padding And Invalidate Fitness When Normalization Changes Bytes | PASS | 114 |
| `crossoverTypesHandleByteAndCutBoundariesAcrossGenomeLengths` | crossover Types Handle Byte And Cut Boundaries Across Genome Lengths | PASS | 129 |
| `crossoverTypesExchangeOnlyLogicalLociAndDoNotModifyParents` | crossover Types Exchange Only Logical Loci And Do Not Modify Parents | PASS | 25 |

## OnePointCrossoverRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/OnePointCrossoverRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns` | legacy Constructor Resolves Global Generator When Crossover Runs | PASS | 79 |
| `injectedPathIgnoresGlobalGeneratorState` | injected Path Ignores Global Generator State | PASS | 53 |
| `lengthTwoAndBoundaryCutsUseExactValidScriptedValues` | length Two And Boundary Cuts Use Exact Valid Scripted Values | PASS | 118 |
| `invalidInputsAreRejectedWithoutConsumingRandomness` | invalid Inputs Are Rejected Without Consuming Randomness | PASS | 141 |
| `injectedGeneratorDeterminesCutOffspringAndDrawConsumption` | injected Generator Determines Cut Offspring And Draw Consumption | PASS | 23 |
| `singletonLengthReturnsUnchangedCleanOffspringWithoutDraws` | singleton Length Returns Unchanged Clean Offspring Without Draws | PASS | 102 |

## TwoPointCrossoverRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/TwoPointCrossoverRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `injectedGeneratorDeterminesSegmentOffspringAndDrawConsumption` | injected Generator Determines Segment Offspring And Draw Consumption | PASS | 23 |
| `legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns` | legacy Constructor Resolves Global Generator When Crossover Runs | PASS | 140 |
| `reversedAndEqualRawDrawsMapToTheSameOrderedSegment` | reversed And Equal Raw Draws Map To The Same Ordered Segment | PASS | 51 |
| `injectedPathIgnoresGlobalGeneratorState` | injected Path Ignores Global Generator State | PASS | 115 |
| `endpointCutsAndSingletonUseExactBoundsAndTwoDraws` | endpoint Cuts And Singleton Use Exact Bounds And Two Draws | PASS | 72 |
| `invalidInputsAreRejectedWithoutConsumingRandomness` | invalid Inputs Are Rejected Without Consuming Randomness | PASS | 99 |

## UniformCrossoverRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/UniformCrossoverRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `legacyConstructorResolvesGlobalGeneratorWhenCrossoverRuns` | legacy Constructor Resolves Global Generator When Crossover Runs | PASS | 123 |
| `injectedPathIgnoresGlobalGeneratorState` | injected Path Ignores Global Generator State | PASS | 95 |
| `injectedGeneratorDeterminesSwapsOffspringAndDrawConsumption` | injected Generator Determines Swaps Offspring And Draw Consumption | PASS | 24 |
| `invalidInputsAreRejectedWithoutConsumingRandomness` | invalid Inputs Are Rejected Without Consuming Randomness | PASS | 79 |
| `identicalParentsStillConsumeOneDrawPerBit` | identical Parents Still Consume One Draw Per Bit | PASS | 63 |
| `drawEqualToHalfRetainsTheBit` | draw Equal To Half Retains The Bit | PASS | 51 |

