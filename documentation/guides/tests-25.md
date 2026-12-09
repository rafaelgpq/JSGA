# Test catalog: com.rafaelgpq.jsga.report

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## GaOutputWriterTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/report/GaOutputWriterTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `appendGenerationRejectsInvalidArguments` | append Generation Rejects Invalid Arguments | PASS | 49 |
| `acceptsARelativeFileNameWithoutAParentDirectory` | accepts ARelative File Name Without AParent Directory | PASS | 86 |
| `writesNineColumnRowsThatReportGeneratorCanSummarize` | writes Nine Column Rows That Report Generator Can Summarize | PASS | 20 |
| `initializeTruncatesPreviousContentBeforeANewRun` | initialize Truncates Previous Content Before ANew Run | PASS | 38 |

## ReportGeneratorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/report/ReportGeneratorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `rejectsNumericHeaderRowsAfterDataAndRejectsNullOrMissingPaths` | rejects Numeric Header Rows After Data And Rejects Null Or Missing Paths | PASS | 84 |
| `ignoresBlankCommentAndHeaderRowsAndReadsExtraColumns` | ignores Blank Comment And Header Rows And Reads Extra Columns | PASS | 73 |
| `returnsZeroVarianceForOneRowAndRejectsMalformedDataAfterHeader` | returns Zero Variance For One Row And Rejects Malformed Data After Header | PASS | 41 |
| `summaryReturnsDefensiveCopiesAndMainPrintsOrReportsNoData` | summary Returns Defensive Copies And Main Prints Or Reports No Data | PASS | 98 |
| `rejectsShortNonFiniteAndInvalidNumericRows` | rejects Short Non Finite And Invalid Numeric Rows | PASS | 54 |
| `computesColumnMeansAndSampleVariancesAndIgnoresHeader` | computes Column Means And Sample Variances And Ignores Header | PASS | 26 |

