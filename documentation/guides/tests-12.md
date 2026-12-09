# Test catalog: com.rafaelgpq.jsga.measure

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## MeasureEngineTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/measure/MeasureEngineTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `traceHonorsOnlineAndOfflineOutputFlags` | trace Honors Online And Offline Output Flags | PASS | 121 |
| `rejectsNullIndividualsOverflowAndGenerationCounterExhaustion` | rejects Null Individuals Overflow And Generation Counter Exhaustion | PASS | 98 |
| `handlesSingletonAndRejectsInvalidUpdates` | handles Singleton And Rejects Invalid Updates | PASS | 53 |
| `positiveWindowUsesOnlyObservedNegativeFitnessValues` | positive Window Uses Only Observed Negative Fitness Values | PASS | 69 |
| `tracksMinimizationMetricsAndCumulativeObjectiveEvaluationCount` | tracks Minimization Metrics And Cumulative Objective Evaluation Count | PASS | 32 |
| `traceCanReportBothOnlineAndOfflineMetrics` | trace Can Report Both Online And Offline Metrics | PASS | 137 |
| `rejectsInvalidWindowsAndDoesNotCommitAnInvalidObservation` | rejects Invalid Windows And Does Not Commit An Invalid Observation | PASS | 83 |
| `implicitTrialCountsAndNegativeWindowUseTheSigmaFormula` | implicit Trial Counts And Negative Window Use The Sigma Formula | PASS | 20 |

## StatisticsSemanticsContractTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/measure/StatisticsSemanticsContractTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `offlineAveragesCurrentPopulationBestsRatherThanBestEverIncumbents` | offline Averages Current Population Bests Rather Than Best Ever Incumbents | PASS | 29 |
| `measurementReadsAdjustedFitnessWithoutReevaluatingOrChangingIndividuals` | measurement Reads Adjusted Fitness Without Reevaluating Or Changing Individuals | PASS | 69 |
| `rejectedObservationsLeaveAllPublishedMetricsAndTheRollingHistoryUnchanged` | rejected Observations Leave All Published Metrics And The Rolling History Unchanged | PASS | 117 |
| `sigmaReferenceUsesSampleDeviationAndAZeroDeviationForSingletons` | sigma Reference Uses Sample Deviation And AZero Deviation For Singletons | PASS | 57 |
| `onlineAndOfflineGiveEachObservationOneVoteRegardlessOfSizeOrEvaluationDelta` | online And Offline Give Each Observation One Vote Regardless Of Size Or Evaluation Delta | PASS | 16 |
| `onlineAndOfflineOutputFlagsDoNotDisableTheirComputation` | online And Offline Output Flags Do Not Disable Their Computation | PASS | 145 |
| `cachedMeasurementsDoNotTrackLaterPopulationEditsUntilAnotherObservation` | cached Measurements Do Not Track Later Population Edits Until Another Observation | PASS | 98 |
| `positiveWindowExpiresOldMaximaWhileZeroWindowKeepsTheHistoricalMaximum` | positive Window Expires Old Maxima While Zero Window Keeps The Historical Maximum | PASS | 40 |

