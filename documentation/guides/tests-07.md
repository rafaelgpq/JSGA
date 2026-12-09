# Test catalog: com.rafaelgpq.jsga.dpe

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## DPEConfigurationRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEConfigurationRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `legacyFactoryEnginesAlsoKeepConfigurationStateIsolated` | legacy Factory Engines Also Keep Configuration State Isolated | PASS | 110 |
| `injectedFactoryRejectsNullGeneratorWithoutConsumingDraws` | injected Factory Rejects Null Generator Without Consuming Draws | PASS | 46 |
| `injectedFactoryEngineReproducesExactZoomWithSuppliedDraws` | injected Factory Engine Reproduces Exact Zoom With Supplied Draws | PASS | 31 |
| `configurationEnginesOwnIndependentMutableState` | configuration Engines Own Independent Mutable State | PASS | 92 |
| `legacyFactoryEngineIsLateBoundToGlobalStream` | legacy Factory Engine Is Late Bound To Global Stream | PASS | 57 |

## DPEConfigurationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEConfigurationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `createsValidatedEngineFromDisabledAndEnabledSegments` | creates Validated Engine From Disabled And Enabled Segments | PASS | 19 |
| `rejectsNonIncreasingOutOfRangeAndTooNarrowSegments` | rejects Non Increasing Out Of Range And Too Narrow Segments | PASS | 44 |
| `rejectsMissingMismatchedAndMalformedArrays` | rejects Missing Mismatched And Malformed Arrays | PASS | 34 |

## DPEngineRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEngineRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `decodeParametersIsDeterministicAndConsumesNoDraws` | decode Parameters Is Deterministic And Consumes No Draws | PASS | 100 |
| `zoomTailUsesSuppliedDrawsAndKeepsBoundaryUnflipped` | zoom Tail Uses Supplied Draws And Keeps Boundary Unflipped | PASS | 30 |
| `injectedEngineBuiltBeforeGlobalReplacementUsesOnlySuppliedRng` | injected Engine Built Before Global Replacement Uses Only Supplied Rng | PASS | 130 |
| `activeSegmentWithoutZoomConsumesNoDrawsAndLeavesStateUnchanged` | active Segment Without Zoom Consumes No Draws And Leaves State Unchanged | PASS | 63 |
| `legacyEngineBuiltBeforeGlobalReplacementUsesCurrentGlobalStream` | legacy Engine Built Before Global Replacement Uses Current Global Stream | PASS | 160 |
| `rejectsNullGeneratorAndInvalidStateWithoutConsumingDraws` | rejects Null Generator And Invalid State Without Consuming Draws | PASS | 112 |
| `disabledSegmentNeverDrawsOrWritesLog` | disabled Segment Never Draws Or Writes Log | PASS | 85 |

## DPEngineTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEngineTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `decodingRejectsInvalidSegmentsAndNonFiniteDecodedValues` | decoding Rejects Invalid Segments And Non Finite Decoded Values | PASS | 142 |
| `decodesContiguousParameterSegmentsUsingConfiguredScales` | decodes Contiguous Parameter Segments Using Configured Scales | PASS | 114 |
| `disabledSegmentsAreSkippedAndZoomHandlesCrossByteSegments` | disabled Segments Are Skipped And Zoom Handles Cross Byte Segments | PASS | 124 |
| `applyRejectsIndividualsWithInvalidConfiguredGenomeShape` | apply Rejects Individuals With Invalid Configured Genome Shape | PASS | 170 |
| `zoomsRareAllelesAndWritesTheAdjustedRange` | zooms Rare Alleles And Writes The Adjusted Range | PASS | 76 |
| `zoomsBothRareAlleleDirectionsAndTheAlternateAllele` | zooms Both Rare Allele Directions And The Alternate Allele | PASS | 163 |
| `rejectsIncompleteConfigurationAndMismatchedPopulations` | rejects Incomplete Configuration And Mismatched Populations | PASS | 98 |
| `validatesEveryConfigurationAndRuntimeStateBoundary` | validates Every Configuration And Runtime State Boundary | PASS | 24 |

