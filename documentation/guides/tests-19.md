# Test catalog: com.rafaelgpq.jsga.optimization.statistics

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## ObjectiveStatisticsTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/statistics/ObjectiveStatisticsTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `repeatedLargestFiniteValuesDoNotOverflowTheMean` | repeated Largest Finite Values Do Not Overflow The Mean | PASS | 52 |
| `subnormalScoresHaveRepresentableMeanAndDeviation` | subnormal Scores Have Representable Mean And Deviation | PASS | 97 |
| `metadataIsExplicitAndDoesNotInventEvaluationCounts` | metadata Is Explicit And Does Not Invent Evaluation Counts | PASS | 136 |
| `laterArrayEditsAndOtherSnapshotsDoNotAlterAnExistingSnapshot` | later Array Edits And Other Snapshots Do Not Alter An Existing Snapshot | PASS | 120 |
| `singletonHasZeroSampleDeviation` | singleton Has Zero Sample Deviation | PASS | 43 |
| `largeOffsetDoesNotEraseTheSmallSampleSpread` | large Offset Does Not Erase The Small Sample Spread | PASS | 90 |
| `everyPositionRejectsNaNAndEitherInfinity` | every Position Rejects Na NAnd Either Infinity | PASS | 164 |
| `symmetricExtremeScoresHaveFiniteDeviationAtTheLargestRepresentableValue` | symmetric Extreme Scores Have Finite Deviation At The Largest Representable Value | PASS | 61 |
| `minimizationHasFixedPopulationMetricsAndExplicitMetadata` | minimization Has Fixed Population Metrics And Explicit Metadata | PASS | 20 |
| `signedZeroTiesKeepTheFirstScoreButAggregatesUsePositiveZero` | signed Zero Ties Keep The First Score But Aggregates Use Positive Zero | PASS | 107 |
| `smallIntegerGridMatchesTheIndependentPairwiseVarianceIdentity` | small Integer Grid Matches The Independent Pairwise Variance Identity | PASS | 212 |
| `invalidMetadataNullsAndEmptyInputAreRejected` | invalid Metadata Nulls And Empty Input Are Rejected | PASS | 148 |
| `compensatedMeanRetainsTheSmallCancellationTermInBothOrders` | compensated Mean Retains The Small Cancellation Term In Both Orders | PASS | 80 |
| `extremeExponentSpreadPreservesARepresentableMeanAfterCancellation` | extreme Exponent Spread Preserves ARepresentable Mean After Cancellation | PASS | 201 |
| `overflowingRawDifferenceStillAllowsARepresentableSummary` | overflowing Raw Difference Still Allows ARepresentable Summary | PASS | 70 |
| `negativeAndMixedScoresHaveLiteralArithmeticExpectations` | negative And Mixed Scores Have Literal Arithmetic Expectations | PASS | 37 |
| `maximizationReversesBestAndWorstWithoutChangingMeanOrDeviation` | maximization Reverses Best And Worst Without Changing Mean Or Deviation | PASS | 30 |
| `cachedRawObjectiveSnapshotRemainsDistinctFromLegacyAdjustedMeasurement` | cached Raw Objective Snapshot Remains Distinct From Legacy Adjusted Measurement | PASS | 176 |

